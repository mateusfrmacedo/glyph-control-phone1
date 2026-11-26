package com.mateusfrmacedo.glyphcontrol;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.hardware.*;
import android.media.projection.*;
import android.os.*;
import com.nothing.ketchum.*;
import java.util.Arrays;

/** Owns the session independently from the activity; never restarts capture without consent. */
public final class GlyphService extends Service implements SensorEventListener {
    public static final String STOP="com.mateusfrmacedo.glyphcontrol.STOP";
    private static final String CHANNEL="glyph_active";
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final LocalBinder binder=new LocalBinder();
    private final EffectEngine engine=new EffectEngine();
    private final EffectEngine.Input input=new EffectEngine.Input();
    private GlyphManager manager;
    private boolean initialized,connected,session,running,foreground;
    private EffectEngine.Mode mode=EffectEngine.Mode.MANUAL;
    private int mask,period=1200,brightness=75;
    private float sensitivity=2;
    private long started,audioStarted,lastSignal;
    private int[] frame=new int[15],lastFrame;
    private String hardware="Conectando ao Glyph…",note="Toque nas regiões para controlar";
    private AudioSampler sampler;
    private volatile AudioAnalyzer.Levels levels=new AudioAnalyzer.Levels(0,0,0,0,0);
    private MediaProjection projection;
    private MediaProjection.Callback projectionCallback;
    private SensorManager sensors;
    private boolean gravityKnown;
    private float gx,gy,gz;
    private PowerManager.WakeLock wakeLock;
    private Listener listener;
    private AmbientConfig ambient;
    private final java.util.Random random=new java.util.Random();
    private long nextFlash,lastFlash=-10000;
    private FlashSequence flashes;
    private boolean previewOnly;
    public interface Listener {void onState(State state);}
    public record State(EffectEngine.Mode mode,boolean running,int mask,int[] frame,boolean hardwareReady,
                        String hardware,String note,float audio,int brightness,int period,float sensitivity,boolean previewOnly) {}
    public final class LocalBinder extends Binder {public GlyphService service(){return GlyphService.this;}}
    @Override public IBinder onBind(Intent intent){return binder;}
    @Override public void onCreate(){
        super.onCreate();
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Controle Glyph ativo",NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Efeito em execução. Use Parar para apagar as luzes e encerrar os sensores.");
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
        sensors=getSystemService(SensorManager.class);
        var preferences=getSharedPreferences("settings",0);
        brightness=preferences.getInt("brightness",75);period=preferences.getInt("period",1200);
        sensitivity=preferences.getFloat("sensitivity",2);
        connect();
    }
    private void connect(){
        if(!Common.is20111()){hardware="Prévia visual · este aparelho não é um Phone (1)";emit();return;}
        manager=GlyphManager.getInstance(getApplicationContext());
        try{
            initialized=true;
            manager.init(new GlyphManager.Callback(){
                public void onServiceConnected(ComponentName name){handler.post(()->{connected=true;hardware="Glyph disponível · escolha uma luz ou efeito";if(running)openSession();emit();});}
                public void onServiceDisconnected(ComponentName name){handler.post(()->{connected=false;session=false;hardware="Glyph desconectado · reabra ou reconecte";lastFrame=null;emit();});}
            });
            handler.postDelayed(()->{if(!connected){hardware="Glyph sem conexão · confira a liberação por USB";emit();}},5000);
        }catch(RuntimeException e){hardware="Glyph indisponível · confira a liberação por USB";emit();}
    }
    public void reconnect(){
        if(manager!=null&&initialized){closeSession();try{manager.unInit();}catch(RuntimeException ignored){}}
        initialized=false;connected=false;hardware="Reconectando ao Glyph…";connect();emit();
    }
    private void openSession(){
        if(session||!connected||manager==null)return;
        try{
            if(!manager.register(Glyph.DEVICE_20111)){hardware="Sem autorização Glyph · ative o modo de teste por USB";return;}
            manager.openSession();session=true;lastFrame=null;
            hardware="SDK Glyph conectado";
        }catch(Exception e){session=false;hardware="Não foi possível abrir a sessão Glyph";}
    }
    private void closeSession(){
        if(manager!=null&&session){
            try{manager.turnOff();manager.closeSession();}catch(Exception ignored){}
        }
        session=false;lastFrame=null;
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null||STOP.equals(intent.getAction())){stopEverything("Luzes e sensores desligados");return START_NOT_STICKY;}
        EffectEngine.Mode requested;
        try{requested=EffectEngine.Mode.valueOf(intent.getStringExtra("mode"));}catch(Exception e){stopEverything("Efeito inválido");return START_NOT_STICKY;}
        boolean testFlash=requested==EffectEngine.Mode.AMBIENT&&intent.getBooleanExtra("testFlash",false);
        if(testFlash&&running&&mode==EffectEngine.Mode.AMBIENT&&!previewOnly){
            reloadFlashConfig();flashes.start(SystemClock.elapsedRealtime());handler.removeCallbacks(tick);handler.post(tick);return START_NOT_STICKY;
        }
        cleanupInputs();handler.removeCallbacks(tick);
        mode=requested;mask=intent.getIntExtra("mask",0)&31;previewOnly=testFlash;
        try{
            if(mode==EffectEngine.Mode.AMBIENT){
                var settings=getSharedPreferences("settings",0);
                ambient=new AmbientConfig(settings.getBoolean("ambientTimer",true),settings.getBoolean("ambientRandom",false),settings.getBoolean("ambientMotion",false),settings.getInt("ambientMinutes",5),settings.getInt("ambientMin",2),settings.getInt("ambientMax",15));
                if(!previewOnly&&!ambient.timer()&&!ambient.motion())throw new IllegalStateException("Ative intervalo ou acelerômetro nas configurações");
                nextFlash=SystemClock.elapsedRealtime()+ambient.nextDelay(random);lastFlash=-10000;
                reloadFlashConfig();
            }
            int types=ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
            if(mode.input==1)types|=ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
            if(mode.input==2)types|=ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION;
            startForeground(1,notification(),types);foreground=true;
            running=true;started=SystemClock.elapsedRealtime();audioStarted=started;lastSignal=started;
            if(mode.input==1)startAudio(null);
            if(mode.input==2){
                Intent grant=intent.getParcelableExtra("projection",Intent.class);
                int result=intent.getIntExtra("result",Activity.RESULT_CANCELED);
                if(grant==null||result!=Activity.RESULT_OK)throw new IllegalStateException("Autorize a captura de áudio para usar música");
                projection=getSystemService(MediaProjectionManager.class).getMediaProjection(result,grant);
                projectionCallback=new MediaProjection.Callback(){@Override public void onStop(){
                    if(projection!=null)stopEverything("Captura encerrada pelo Android. Autorize novamente para continuar.");
                }};
                projection.registerCallback(projectionCallback,handler);
                startAudio(projection);
            }
            if(mode.input==3&&(mode!=EffectEngine.Mode.AMBIENT||!previewOnly&&ambient.motion())){
                Sensor sensor=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                if(sensor==null||!sensors.registerListener(this,sensor,SensorManager.SENSOR_DELAY_GAME))throw new IllegalStateException("Acelerômetro indisponível neste aparelho");
            }
            acquireWakeLock();openSession();
            note=mode==EffectEngine.Mode.MANUAL?"Toque em uma região para ligar ou desligar":mode.input==1?"Microfone ativo · áudio processado somente na memória":mode.input==2?"Áudio interno ativo · inicie a música em outro app":mode.input==3?"Mova ou incline o telefone": "Efeito em execução";
            if(previewOnly)flashes.start(SystemClock.elapsedRealtime());handler.post(tick);
        }catch(Exception e){stopEverything(e instanceof SecurityException?"Permissão negada. Autorize o áudio e tente novamente.":e.getMessage()==null?"Não foi possível iniciar o efeito":e.getMessage());}
        return START_NOT_STICKY;
    }
    private void startAudio(MediaProjection media){
        AudioSampler current=new AudioSampler();sampler=current;
        current.start(media,new AudioSampler.Listener(){
            public void onLevels(AudioAnalyzer.Levels value){levels=value;}
            public void onError(String message){handler.post(()->{if(sampler==current)stopEverything(message);});}
        });
    }
    private final Runnable tick=new Runnable(){public void run(){
        if(!running)return;
        long now=SystemClock.elapsedRealtime();
        AudioAnalyzer.Levels audio=levels;
        input.level=audio.rms();input.low=audio.low();input.mid=audio.mid();input.high=audio.high();input.beat=audio.beat();
        if(mode.input==1||mode.input==2){
            if(audio.rms()>.01f){lastSignal=now;note=mode.input==2?"Recebendo áudio interno":"Recebendo som pelo microfone";}
            else if(now-lastSignal>7000)note=mode.input==2?"Sem áudio: inicie a música. Alguns apps bloqueiam a captura.":"Aguardando som · ajuste a sensibilidade se necessário";
        }
        if(mode==EffectEngine.Mode.AMBIENT){
            if(previewOnly&&!flashes.active(now)){stopEverything("Teste concluído · luzes apagadas");return;}
            if(!previewOnly&&!flashes.active(now)){
                if(ambient.timer()&&now>=nextFlash){flashes.start(now);lastFlash=now;nextFlash=now+ambient.nextDelay(random);}
                else if(ambient.motion()&&input.shake>.3f&&now-lastFlash>5000){flashes.start(now);lastFlash=now;}
            }
            long seconds=Math.max(0,(nextFlash-now+999)/1000);
            note=previewOnly?"Testando: "+flashes.pattern().title:(flashes.active(now)?flashes.pattern().title+" · ":"")+(ambient.timer()?"Próximo flash em "+seconds/60+"min "+seconds%60+"s":"Sem disparo por tempo")+(ambient.motion()?" · movimento ativo":"");
        }
        frame=mode==EffectEngine.Mode.AMBIENT?flashes.frame(now):engine.frame(mode,now-started,period,brightness,sensitivity,mask,input);
        input.shake*=.88f;
        if(session&&!Arrays.equals(frame,lastFrame)){
            try{
                boolean any=false;for(int value:frame)if(value>0){any=true;break;}
                if(any){
                    GlyphFrame.Builder builder=new GlyphFrame.Builder(Glyph.DEVICE_20111);
                    for(int i=0;i<15;i++)builder.buildChannel(i,frame[i]);
                    manager.toggle(builder.build());
                }else manager.turnOff();
                lastFrame=frame.clone();
            }catch(RuntimeException e){closeSession();hardware="Falha no Glyph · reconecte nas configurações";}
        }
        emit();handler.postDelayed(this,mode==EffectEngine.Mode.AMBIENT&&!flashes.active(now)?200:50);
    }};
    private Notification notification(){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,GlyphService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(com.mateusfrmacedo.glyphcontrol.R.drawable.ic_glyph)
            .setContentTitle("Glyph · "+mode.title).setContentText(mode.input==1?"Microfone ativo · toque em Parar para encerrar":mode.input==2?"Reação ao áudio interno · captura autorizada":"Controle ativo ao sair da tela · toque em Parar para encerrar")
            .setContentIntent(open).addAction(new Notification.Action.Builder(null,"Parar",stop).build()).setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_SERVICE).build();
    }
    private final Runnable renewWakeLock=()->{if(running)acquireWakeLock();};
    private void acquireWakeLock(){
        if(wakeLock==null){wakeLock=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"GlyphControl:effects");wakeLock.setReferenceCounted(false);}
        wakeLock.acquire(60*60*1000L);handler.removeCallbacks(renewWakeLock);handler.postDelayed(renewWakeLock,30*60*1000L);
    }
    private void cleanupInputs(){
        sensors.unregisterListener(this);gravityKnown=false;input.x=input.y=input.z=input.shake=0;
        if(sampler!=null){sampler.stop();sampler=null;}
        levels=new AudioAnalyzer.Levels(0,0,0,0,0);
        if(projection!=null){
            MediaProjection old=projection;projection=null;
            if(projectionCallback!=null)old.unregisterCallback(projectionCallback);
            old.stop();projectionCallback=null;
        }
    }
    public void stopEverything(String message){
        running=false;handler.removeCallbacks(tick);handler.removeCallbacks(renewWakeLock);
        cleanupInputs();closeSession();frame=new int[15];mask=0;note=message;
        if(wakeLock!=null&&wakeLock.isHeld())wakeLock.release();
        if(foreground){stopForeground(STOP_FOREGROUND_REMOVE);foreground=false;}
        emit();stopSelf();
    }
    public void parameters(int light,int duration,float gain){
        brightness=Math.max(0,Math.min(100,light));period=Math.max(300,Math.min(3000,duration));sensitivity=Math.max(.5f,Math.min(5,gain));
        getSharedPreferences("settings",0).edit().putInt("brightness",brightness).putInt("period",period).putFloat("sensitivity",sensitivity).apply();emit();
    }
    public void reloadFlashConfig(){
        var settings=getSharedPreferences("settings",0);
        var previous=flashes==null?null:flashes.pattern();
        flashes=new FlashSequence(new FlashConfig(settings.getInt("flashZones",31),settings.getBoolean("flashRandom",true),settings.getInt("flashPulse",600),settings.getInt("flashPause",250),settings.getInt("flashCount",3),settings.getInt("flashBrightness",75),settings.getInt("flashPatterns",31)),random,previous);
    }
    public State state(){return new State(mode,running,mask,frame.clone(),session,hardware,note,levels.rms(),brightness,period,sensitivity,previewOnly);}
    public void listen(Listener value){listener=value;emit();}
    private void emit(){if(listener!=null)listener.onState(state());}
    @Override public void onSensorChanged(SensorEvent event){
        float x=event.values[0],y=event.values[1],z=event.values[2];
        if(!gravityKnown){gx=x;gy=y;gz=z;gravityKnown=true;}
        else {gx=.88f*gx+.12f*x;gy=.88f*gy+.12f*y;gz=.88f*gz+.12f*z;}
        input.x=gx;input.y=gy;input.z=gz;
        float delta=(float)Math.sqrt((x-gx)*(x-gx)+(y-gy)*(y-gy)+(z-gz)*(z-gz));
        if(delta>3)input.shake=Math.min(1,(delta-3)/9);
    }
    @Override public void onAccuracyChanged(Sensor sensor,int accuracy){}
    @Override public void onTaskRemoved(Intent root){if(!getSharedPreferences("settings",0).getBoolean("keep",true))stopEverything("Controle encerrado");}
    @Override public void onDestroy(){
        listener=null;stopEverything("Controle encerrado");handler.removeCallbacksAndMessages(null);
        if(manager!=null&&initialized){try{manager.unInit();}catch(RuntimeException ignored){}}
        super.onDestroy();
    }
}
