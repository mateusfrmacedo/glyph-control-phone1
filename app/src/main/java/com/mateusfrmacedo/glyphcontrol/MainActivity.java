package com.mateusfrmacedo.glyphcontrol;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.projection.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class MainActivity extends Activity {
    private static final int BG=0xff090a0b, PANEL=0xff181a1d, MUTED=0xff999da4, ACCENT=0xfff35143;
    private Typeface dotFont;
    private GlyphService service;
    private boolean bound,updating;
    private GlyphService.State current;
    private PhoneBackView phone;
    private TextView status,footer,playing,flashSummary;
    private final FrameLayout[] pages=new FrameLayout[3];
    private final TextView[] tabs=new TextView[3];
    private final Map<EffectEngine.Mode,View> cards=new EnumMap<>(EffectEngine.Mode.class);
    private EffectEngine.Mode lastMode,pending;
    private int pendingMask,selectedTab;
    private boolean lastRunning,pendingTest;
    private SeekBar light,speed,gain;
    private Switch keep,ambientEnabled,timer,motion;
    private RadioGroup timing;
    private EditText minutes,minimum,maximum;
    private LinearLayout fixedFields,randomFields;
    private final ServiceConnection connection=new ServiceConnection(){
        public void onServiceConnected(ComponentName n,IBinder b){service=((GlyphService.LocalBinder)b).service();service.listen(MainActivity.this::render);}
        public void onServiceDisconnected(ComponentName n){service=null;status.setText("Serviço interrompido · reabra o app");}
    };
    private android.content.SharedPreferences prefs(){return getSharedPreferences("settings",0);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        dotFont=getResources().getFont(R.font.ndot55);
        if(state!=null){selectedTab=state.getInt("tab",0);String value=state.getString("pending");if(value!=null)pending=EffectEngine.Mode.valueOf(value);pendingMask=state.getInt("mask");pendingTest=state.getBoolean("testFlash");}
        LinearLayout root=column();root.setBackgroundColor(BG);setContentView(root);
        root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(20)+bars.left,bars.top,dp(20)+bars.right,Math.max(bars.bottom,insets.getInsets(WindowInsets.Type.ime()).bottom));return insets;});
        LinearLayout heading=row();root.addView(heading,new LinearLayout.LayoutParams(-1,dp(57)));
        TextView title=label("GLYPH / CONTROL",23,Color.WHITE);title.setTypeface(dotFont);heading.addView(title,new LinearLayout.LayoutParams(0,-1,1));
        TextView version=label("PHONE (1)\n2.2.0",10,MUTED);version.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);heading.addView(version);
        status=label("Conectando…",12,MUTED);status.setMaxLines(2);root.addView(status,new LinearLayout.LayoutParams(-1,dp(37)));
        LinearLayout navigation=row();root.addView(navigation,new LinearLayout.LayoutParams(-1,dp(46)));
        String[] names={"CONTROLE","EFEITOS","CONFIGURAÇÕES"};
        for(int i=0;i<3;i++){final int index=i;tabs[i]=label(names[i],11,Color.WHITE);tabs[i].setGravity(Gravity.CENTER);tabs[i].setTypeface(Typeface.DEFAULT,Typeface.BOLD);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(38),1);lp.setMargins(0,0,i<2?dp(5):0,0);navigation.addView(tabs[i],lp);tabs[i].setOnClickListener(v->tab(index));}
        FrameLayout body=new FrameLayout(this);root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        for(int i=0;i<3;i++){pages[i]=new FrameLayout(this);body.addView(pages[i],new FrameLayout.LayoutParams(-1,-1));}
        buildControl();buildEffects();buildSettings();
        LinearLayout bottom=row();footer=label("Toque nas luzes da traseira",11,MUTED);footer.setMaxLines(2);bottom.addView(footer,new LinearLayout.LayoutParams(0,dp(51),1));
        TextView stop=label("■  PARAR",12,ACCENT);stop.setPadding(dp(14),0,0,0);stop.setGravity(Gravity.CENTER);bottom.addView(stop,new LinearLayout.LayoutParams(-2,dp(51)));stop.setOnClickListener(v->{if(service!=null)service.stopEverything("Luzes e sensores desligados");});root.addView(bottom);
        tab(selectedTab);
    }
    private void buildControl(){
        LinearLayout layout=column();pages[0].addView(layout,new FrameLayout.LayoutParams(-1,-1));
        TextView hint=label("TOQUE NAS FAIXAS PARA LIGAR / DESLIGAR",10,MUTED);hint.setGravity(Gravity.CENTER);layout.addView(hint,new LinearLayout.LayoutParams(-1,dp(28)));
        phone=new PhoneBackView(this);layout.addView(phone,new LinearLayout.LayoutParams(-1,0,1));phone.onRegion(this::toggle);
        LinearLayout buttons=row();layout.addView(buttons);
        button(buttons,"LIGAR TUDO",true,()->request(EffectEngine.Mode.MANUAL,31));
        button(buttons,"APAGAR",false,()->{if(service!=null)service.stopEverything("Todas as luzes apagadas");});
        light=slider(layout,"Brilho",100,prefs().getInt("brightness",75),()->parameters());
    }
    private void buildEffects(){
        LinearLayout list=scroll(pages[1]);
        playing=label("Escolha um efeito",12,MUTED);list.addView(playing);
        speed=slider(list,"Velocidade",2700,3000-prefs().getInt("period",1200),()->parameters());
        gain=slider(list,"Sensibilidade do som / movimento",90,Math.round((prefs().getFloat("sensitivity",2)-.5f)*20),()->parameters());
        int group=-1;
        for(EffectEngine.Mode mode:EffectEngine.Mode.values()){
            if(mode==EffectEngine.Mode.MANUAL||mode==EffectEngine.Mode.AMBIENT)continue;
            if(mode.input!=group){group=mode.input;String text=group==0?"ANIMAÇÕES":group==1?"SOM DO AMBIENTE · MICROFONE":group==2?"MÚSICA DO CELULAR · ÁUDIO INTERNO":"INCLINAÇÃO E MOVIMENTO";TextView section=label(text,10,MUTED);section.setPadding(0,dp(20),0,dp(10));list.addView(section);}
            LinearLayout card=column();card.setPadding(dp(15),dp(9),dp(15),dp(10));card.setBackground(shape(PANEL,0xff292c30));
            TextView name=label(mode.title,18,Color.WHITE);name.setTypeface(dotFont);card.addView(name);card.addView(label(mode.description,12,MUTED));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);list.addView(card,lp);
            card.setOnClickListener(v->request(mode,0));card.setFocusable(true);card.setContentDescription(mode.title+". "+mode.description+". Ativar efeito");cards.put(mode,card);
        }
    }
    private void buildSettings(){
        LinearLayout list=scroll(pages[2]);
        section(list,"CONTINUAR AO SAIR");
        keep=switcher(list,"Manter ativo ao minimizar",prefs().getBoolean("keep",true));
        list.addView(label("Mantém uma notificação com botão Parar. Não continua após Forçar parada ou reiniciar o celular. O controle Glyph com tela apagada depende do Nothing OS e precisa ser testado no aparelho.",12,MUTED));
        list.addView(label("Efeitos, áudio e sensores ativos aumentam o consumo da bateria.",12,MUTED));
        keep.setOnCheckedChangeListener((v,checked)->prefs().edit().putBoolean("keep",checked).apply());
        section(list,"ECONOMIA DE BATERIA");
        Switch economy=switcher(list,"Modo econômico entre flashes",prefs().getBoolean("economy",true));
        list.addView(label("Aplica-se aos flashes ocasionais. Pausa o processamento entre disparos e permite que o Android durma. Com a tela apagada, o disparo pode atrasar. Monitorar movimento mantém consumo adicional. Desative para priorizar a cadência dos intervalos.",12,MUTED));
        economy.setOnCheckedChangeListener((view,enabled)->{if(service!=null)service.setEconomy(enabled);else prefs().edit().putBoolean("economy",enabled).apply();});
        section(list,"FLASHES OCASIONAIS");
        ambientEnabled=switcher(list,"Ativar flashes ocasionais",false);
        list.addView(label("Use um efeito fixo ou sorteie um efeito a cada disparo. Configure o intervalo, o movimento ou os dois.",12,MUTED));
        timer=switcher(list,"Disparar por intervalo",prefs().getBoolean("ambientTimer",true));
        timing=new RadioGroup(this);timing.setOrientation(RadioGroup.VERTICAL);
        RadioButton fixed=new RadioButton(this);fixed.setId(R.id.fixed_interval);fixed.setText("A cada X minutos");fixed.setTextColor(Color.WHITE);timing.addView(fixed);
        RadioButton random=new RadioButton(this);random.setId(R.id.random_interval);random.setText("Sortear o intervalo");random.setTextColor(Color.WHITE);timing.addView(random);list.addView(timing);
        fixedFields=column();minutes=number(fixedFields,"Intervalo em minutos",prefs().getInt("ambientMinutes",5));list.addView(fixedFields);
        randomFields=column();minimum=number(randomFields,"Mínimo de minutos",prefs().getInt("ambientMin",2));maximum=number(randomFields,"Máximo de minutos",prefs().getInt("ambientMax",15));list.addView(randomFields);
        timing.check(prefs().getBoolean("ambientRandom",false)?R.id.random_interval:R.id.fixed_interval);timing.setOnCheckedChangeListener((r,id)->timingFields());timingFields();
        motion=switcher(list,"Disparar ao mover / sacudir",prefs().getBoolean("ambientMotion",false));
        list.addView(label("Movimentos rápidos disparam um flash; há uma pausa de 5 segundos entre disparos por movimento. Intervalos aceitos: 1 a 1440 minutos.",12,MUTED));
        flashSummary=label(flashDescription(),12,MUTED);list.addView(flashSummary);
        button(list,"PERSONALIZAR FLASHES",false,this::customizeFlash);
        button(list,"TESTAR FLASH AGORA",false,()->request(EffectEngine.Mode.AMBIENT,0,true));
        list.addView(label("O teste usa as opções salvas e mostra a sequência na aba Controle. Se os flashes ocasionais estiverem ativos, o agendamento é mantido.",12,MUTED));
        button(list,"SALVAR CONFIGURAÇÕES",false,()->{hideKeyboard();if(saveAmbient()){if(ambientEnabled.isChecked())request(EffectEngine.Mode.AMBIENT,0);else toast("Configurações salvas");}});
        ambientEnabled.setOnCheckedChangeListener((v,checked)->{
            if(updating)return;
            if(checked){if(saveAmbient())request(EffectEngine.Mode.AMBIENT,0);else{updating=true;ambientEnabled.setChecked(false);updating=false;}}
            else if(service!=null&&current!=null&&current.mode()==EffectEngine.Mode.AMBIENT)service.stopEverything("Flashes ocasionais desativados");
        });
        section(list,"CONTROLE POR NOME");
        String[] zones={"Câmeras","Faixa diagonal","Arco central","Barra inferior","Ponto inferior"};
        LinearLayout accessibility=row();list.addView(accessibility);
        for(int i=0;i<zones.length;i++){final int zone=i;button(list,zones[i],false,()->toggle(zone));}
        section(list,"LIBERAÇÃO E PERMISSÕES");
        button(list,"LIBERAR GLYPH POR USB",false,this::help);
        button(list,"RECONECTAR GLYPH",false,()->{if(service!=null)service.reconnect();});
        button(list,"AJUSTES DO ANDROID",false,()->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
        list.addView(label("Música usa captura de áudio autorizada pelo Android; alguns players bloqueiam o acesso. A captura pode terminar ao bloquear a tela. Som ambiente usa o microfone e pode ouvir a música pelo alto-falante. Nenhum áudio é salvo ou enviado. Sem permissão de internet.",12,MUTED));
        list.addView(label("Glyph Control 2.2.0 · Phone (1) · Android 14+\nÍcone e referência visual fornecidos por você. Projeto independente, sem vínculo com a Nothing.",11,MUTED));
    }
    private String flashDescription(){
        String effect=prefs().getBoolean("flashEffectRandom",true)?Integer.bitCount(prefs().getInt("flashPatterns",31))+" efeitos no sorteio":FlashSequence.Pattern.values()[prefs().getInt("flashFixedEffect",0)].title+" (fixo)";
        return Integer.bitCount(prefs().getInt("flashZones",31))+" regiões · "+effect+"\n"+
            prefs().getInt("flashCount",3)+" pulsos de "+prefs().getInt("flashPulse",600)+" ms · pausa "+prefs().getInt("flashPause",250)+" ms · brilho "+prefs().getInt("flashBrightness",75)+"%";
    }
    private void customizeFlash(){
        hideKeyboard();
        ScrollView scroll=new ScrollView(this);LinearLayout form=column();form.setPadding(dp(22),0,dp(22),dp(12));scroll.addView(form);
        section(form,"REGIÕES PERMITIDAS");
        String[] names={"Câmeras","Faixa diagonal","Arco central","Barra inferior","Ponto inferior"};
        CheckBox[] regions=new CheckBox[5];
        for(int i=0;i<5;i++)regions[i]=check(form,names[i],(prefs().getInt("flashZones",31)&(1<<i))!=0);
        Switch random=switcher(form,"Sortear combinação de regiões",prefs().getBoolean("flashRandom",true));
        form.addView(label("Ativado: cada disparo sorteia uma combinação entre as regiões permitidas. Desativado: usa todas as regiões marcadas.",12,MUTED));
        section(form,"EFEITO DO FLASH");
        Switch randomEffect=switcher(form,"Sortear efeito a cada disparo",prefs().getBoolean("flashEffectRandom",true));
        form.addView(label("Desative o sorteio para usar sempre um efeito escolhido.",12,MUTED));
        LinearLayout randomFields=column(),fixedFields=column();form.addView(randomFields);form.addView(fixedFields);
        randomFields.addView(label("Efeitos permitidos no sorteio",13,MUTED));
        CheckBox[] patterns=new CheckBox[5];
        for(var item:FlashSequence.Pattern.values())patterns[item.ordinal()]=check(randomFields,item.title,(prefs().getInt("flashPatterns",31)&(1<<item.ordinal()))!=0);
        randomFields.addView(label("O efeito é sorteado em cada disparo por tempo, movimento ou teste. Com duas ou mais opções, o ciclo ativo evita repetir o efeito anterior.",12,MUTED));
        fixedFields.addView(label("Efeito escolhido",13,MUTED));
        Spinner fixedEffect=new Spinner(this);fixedEffect.setContentDescription("Efeito fixo");
        String[] effectNames=Arrays.stream(FlashSequence.Pattern.values()).map(item->item.title).toArray(String[]::new);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,effectNames);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);fixedEffect.setAdapter(adapter);
        fixedEffect.setSelection(prefs().getInt("flashFixedEffect",0));fixedFields.addView(fixedEffect,new LinearLayout.LayoutParams(-1,dp(48)));
        Runnable effectFields=()->{randomFields.setVisibility(randomEffect.isChecked()?View.VISIBLE:View.GONE);fixedFields.setVisibility(randomEffect.isChecked()?View.GONE:View.VISIBLE);};
        randomEffect.setOnCheckedChangeListener((view,enabled)->effectFields.run());effectFields.run();
        section(form,"SEQUÊNCIA E INTENSIDADE");
        SeekBar duration=flashSlider(form,"Duração de cada pulso",100,2000,50,prefs().getInt("flashPulse",600)," ms");
        SeekBar pause=flashSlider(form,"Pausa entre pulsos",100,2000,50,prefs().getInt("flashPause",250)," ms");
        SeekBar count=flashSlider(form,"Quantidade de pulsos",1,10,1,prefs().getInt("flashCount",3),"");
        SeekBar power=flashSlider(form,"Brilho dos flashes",1,100,1,prefs().getInt("flashBrightness",75),"%");
        form.addView(label("O brilho dos flashes é independente dos outros efeitos. Use pulsos mais longos para ver o percurso das animações.",12,MUTED));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Personalizar flashes").setView(scroll).setNegativeButton("Cancelar",null).setPositiveButton("Salvar",null).create();
        dialog.setOnShowListener(ignored->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{
            int zones=0,effects=0;for(int i=0;i<5;i++){if(regions[i].isChecked())zones|=1<<i;if(patterns[i].isChecked())effects|=1<<i;}
            try{
                int choices=FlashConfig.effectChoices(randomEffect.isChecked(),effects,fixedEffect.getSelectedItemPosition());
                FlashConfig config=new FlashConfig(zones,random.isChecked(),100+duration.getProgress()*50,100+pause.getProgress()*50,1+count.getProgress(),1+power.getProgress(),choices);
                prefs().edit().putInt("flashZones",config.zones()).putBoolean("flashRandom",config.randomCombination()).putInt("flashPulse",config.pulseMillis()).putInt("flashPause",config.pauseMillis()).putInt("flashCount",config.pulses()).putInt("flashBrightness",config.brightness()).putInt("flashPatterns",effects).putBoolean("flashEffectRandom",randomEffect.isChecked()).putInt("flashFixedEffect",fixedEffect.getSelectedItemPosition()).apply();
                if(service!=null&&current!=null&&current.running()&&current.mode()==EffectEngine.Mode.AMBIENT)service.reloadFlashConfig();
                flashSummary.setText(flashDescription());dialog.dismiss();toast("Opções dos flashes salvas");
            }catch(IllegalArgumentException e){toast(e.getMessage());}
        }));dialog.show();
    }
    private CheckBox check(LinearLayout form,String title,boolean value){CheckBox box=new CheckBox(this);box.setText(title);box.setTextColor(Color.WHITE);box.setTextSize(14);box.setChecked(value);box.setMinHeight(dp(44));form.addView(box);return box;}
    private SeekBar flashSlider(LinearLayout form,String title,int min,int max,int step,int value,String unit){
        TextView caption=label(title+": "+value+unit,13,MUTED);form.addView(caption);
        SeekBar bar=new SeekBar(this);bar.setMax((max-min)/step);bar.setProgress((value-min)/step);bar.setContentDescription(title);form.addView(bar,new LinearLayout.LayoutParams(-1,dp(42)));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar seek,int progress,boolean user){caption.setText(title+": "+(min+progress*step)+unit);}public void onStartTrackingTouch(SeekBar seek){}public void onStopTrackingTouch(SeekBar seek){}});return bar;
    }
    private void timingFields(){boolean random=timing.getCheckedRadioButtonId()==R.id.random_interval;fixedFields.setVisibility(random?View.GONE:View.VISIBLE);randomFields.setVisibility(random?View.VISIBLE:View.GONE);}
    private boolean saveAmbient(){
        try{
            AmbientConfig cfg=new AmbientConfig(timer.isChecked(),timing.getCheckedRadioButtonId()==R.id.random_interval,motion.isChecked(),Integer.parseInt(minutes.getText().toString()),Integer.parseInt(minimum.getText().toString()),Integer.parseInt(maximum.getText().toString()));
            if(!cfg.timer()&&!cfg.motion())throw new IllegalArgumentException("Ative intervalo ou movimento para disparar os flashes");
            prefs().edit().putBoolean("ambientTimer",cfg.timer()).putBoolean("ambientRandom",cfg.random()).putBoolean("ambientMotion",cfg.motion()).putInt("ambientMinutes",cfg.minutes()).putInt("ambientMin",cfg.minimum()).putInt("ambientMax",cfg.maximum()).apply();return true;
        }catch(IllegalArgumentException e){toast(e instanceof NumberFormatException?"Preencha os minutos com números inteiros":e.getMessage());return false;}
    }
    private void toggle(int zone){
        int mask=current!=null&&current.running()&&current.mode()==EffectEngine.Mode.MANUAL?current.mask():0;
        mask^=1<<zone;
        if(mask==0){if(service!=null)service.stopEverything("Todas as luzes apagadas");}else request(EffectEngine.Mode.MANUAL,mask);
    }
    private void parameters(){if(updating||light==null||speed==null||gain==null)return;int brightness=light.getProgress(),period=3000-speed.getProgress();float sensitivity=.5f+gain.getProgress()/20f;if(service!=null)service.parameters(brightness,period,sensitivity);}
    private void request(EffectEngine.Mode mode,int mask){
        request(mode,mask,false);
    }
    private void request(EffectEngine.Mode mode,int mask,boolean testFlash){
        if(service==null){toast("Aguarde a conexão do controle");return;}
        pending=mode;pendingMask=mask;pendingTest=testFlash;
        ArrayList<String> permissions=new ArrayList<>();
        if((mode.input==1||mode.input==2)&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)permissions.add(Manifest.permission.RECORD_AUDIO);
        if(!prefs().getBoolean("notificationAsked",false)&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){permissions.add(Manifest.permission.POST_NOTIFICATIONS);prefs().edit().putBoolean("notificationAsked",true).apply();}
        if(!permissions.isEmpty()){requestPermissions(permissions.toArray(new String[0]),17);return;}
        continueRequest();
    }
    private void continueRequest(){
        if(pending==null)return;
        if(pending.input==2){
            new AlertDialog.Builder(this).setTitle("Reagir à música do celular").setMessage("O Android pedirá autorização de compartilhamento para liberar o áudio interno. Este app analisa somente o áudio na memória, sem salvar som ou imagens. Alguns apps bloqueiam essa captura.\n\nDepois de autorizar, inicie a música no player.")
                .setNegativeButton("Cancelar",(d,w)->pending=null).setPositiveButton("Autorizar áudio",(d,w)->{
                    try{startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay()),18);}catch(RuntimeException e){toast("Captura de áudio indisponível");pending=null;}
                }).show();
        }else dispatch(null,RESULT_CANCELED);
    }
    private void dispatch(Intent projection,int result){
        if(pending==null)return;
        Intent command=new Intent(this,GlyphService.class).putExtra("mode",pending.name()).putExtra("mask",pendingMask).putExtra("testFlash",pendingTest);
        if(projection!=null)command.putExtra("projection",projection).putExtra("result",result);
        try{startForegroundService(command);if(pendingTest)tab(0);}catch(RuntimeException e){toast("Não foi possível iniciar. Reabra o app e confira as permissões.");}
        pending=null;
    }
    @Override public void onRequestPermissionsResult(int request,String[] names,int[] results){
        super.onRequestPermissionsResult(request,names,results);
        if(request==17&&pending!=null){
            if((pending.input==1||pending.input==2)&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){toast("Autorize o áudio para usar esse efeito");pending=null;return;}continueRequest();
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==18){if(result==RESULT_OK&&data!=null)dispatch(data,result);else{pending=null;toast("Captura de música não autorizada");}}}
    private void render(GlyphService.State value){
        current=value;status.setText(value.hardware());status.setTextColor(value.hardwareReady()?0xffa9d7ba:MUTED);
        status.setVisibility(value.hardware().isBlank()?View.GONE:View.VISIBLE);
        footer.setText(value.note());phone.lights(value.frame());
        playing.setText(value.running()?"EM EXECUÇÃO · "+value.mode().title:"Escolha um efeito");
        updating=true;ambientEnabled.setChecked(value.running()&&value.mode()==EffectEngine.Mode.AMBIENT&&!value.previewOnly());
        light.setEnabled(!(value.running()&&value.mode()==EffectEngine.Mode.AMBIENT));
        if(!light.isPressed()&&!speed.isPressed()&&!gain.isPressed()){light.setProgress(value.brightness());speed.setProgress(3000-value.period());gain.setProgress(Math.round((value.sensitivity()-.5f)*20));}updating=false;
        if(lastMode!=value.mode()||lastRunning!=value.running()){
            for(var entry:cards.entrySet()){boolean active=value.running()&&entry.getKey()==value.mode();entry.getValue().setBackground(shape(active?0xff2c1b1a:PANEL,active?ACCENT:0xff292c30));}
            lastMode=value.mode();lastRunning=value.running();
        }
    }
    private void tab(int index){hideKeyboard();selectedTab=index;for(int i=0;i<3;i++){pages[i].setVisibility(i==index?View.VISIBLE:View.GONE);tabs[i].setBackground(shape(i==index?0xffececee:PANEL,0));tabs[i].setTextColor(i==index?BG:MUTED);}}
    @Override protected void onStart(){super.onStart();bound=bindService(new Intent(this,GlyphService.class),connection,BIND_AUTO_CREATE);}
    @Override protected void onStop(){
        if(service!=null){service.listen(null);if(!prefs().getBoolean("keep",true))service.stopEverything("Controle pausado ao sair");}
        if(bound){unbindService(connection);bound=false;}service=null;super.onStop();
    }
    @Override protected void onSaveInstanceState(Bundle state){state.putInt("tab",selectedTab);if(pending!=null)state.putString("pending",pending.name());state.putInt("mask",pendingMask);state.putBoolean("testFlash",pendingTest);super.onSaveInstanceState(state);}
    private void help(){
        String command="adb shell settings put global nt_glyph_interface_debug_enable 1";
        new AlertDialog.Builder(this).setTitle("Liberar o Glyph").setMessage("No Phone (1) com Android 14+, ative a depuração USB e autorize o computador. Execute no terminal com ADB:\n\n"+command+"\n\nReabra este app ou toque em Reconectar Glyph. A autorização de teste expira em 48 horas; repita o comando quando necessário.\n\nO serviço mantém o controle ao minimizar, sujeito às restrições do Nothing OS. Use Parar para encerrar. Se o SDK não estiver conectado, a traseira mostra somente uma prévia visual.")
            .setPositiveButton("Entendi",null).setNeutralButton("Copiar comando",(d,w)->{getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("ADB",command));toast("Comando copiado");}).show();
    }
    private void hideKeyboard(){View focused=getCurrentFocus();if(focused!=null){getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(focused.getWindowToken(),0);focused.clearFocus();}}
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    private TextView label(String text,int size,int color){TextView v=new TextView(this);v.setText(text);v.setTextColor(color);v.setTextSize(size);v.setPadding(0,dp(4),0,dp(4));v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    private GradientDrawable shape(int fill,int border){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(12));if(border!=0)d.setStroke(dp(1),border);return d;}
    private LinearLayout scroll(FrameLayout page){ScrollView s=new ScrollView(this);s.setFillViewport(true);s.setClipToPadding(false);s.setPadding(0,0,0,dp(12));LinearLayout list=column();s.addView(list,new ScrollView.LayoutParams(-1,-2));page.addView(s,new FrameLayout.LayoutParams(-1,-1));return list;}
    private void section(LinearLayout parent,String text){TextView v=label(text,12,MUTED);v.setTypeface(dotFont);v.setPadding(0,dp(23),0,dp(9));parent.addView(v);}
    private Switch switcher(LinearLayout parent,String text,boolean checked){Switch v=new Switch(this);v.setText(text);v.setTextColor(Color.WHITE);v.setTextSize(14);v.setPadding(0,dp(10),0,dp(10));v.setMinHeight(dp(48));v.setChecked(checked);parent.addView(v,new LinearLayout.LayoutParams(-1,-2));return v;}
    private EditText number(LinearLayout parent,String text,int value){parent.addView(label(text,12,MUTED));EditText v=new EditText(this);v.setSingleLine(true);v.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);v.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);v.setOnEditorActionListener((field,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_DONE){hideKeyboard();return true;}return false;});v.setText(String.valueOf(value));v.setTextColor(Color.WHITE);v.setTextSize(16);v.setContentDescription(text);parent.addView(v,new LinearLayout.LayoutParams(-1,dp(48)));return v;}
    private void button(LinearLayout parent,String text,boolean primary,Runnable action){TextView b=label(text,14,primary?BG:Color.WHITE);b.setGravity(Gravity.CENTER);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setBackground(shape(primary?0xffededee:PANEL,primary?0:0xff303238));b.setPadding(dp(10),0,dp(10),0);b.setFocusable(true);b.setContentDescription(text);b.setOnClickListener(v->action.run());LinearLayout.LayoutParams lp=parent.getOrientation()==LinearLayout.HORIZONTAL?new LinearLayout.LayoutParams(0,dp(44),1):new LinearLayout.LayoutParams(-1,dp(44));lp.setMargins(0,dp(5),dp(4),dp(5));parent.addView(b,lp);}
    private SeekBar slider(LinearLayout parent,String text,int max,int value,Runnable change){TextView heading=label(text,12,MUTED);parent.addView(heading);SeekBar s=new SeekBar(this);s.setMax(max);s.setProgress(value);s.setContentDescription(text);parent.addView(s,new LinearLayout.LayoutParams(-1,dp(32)));s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int p,boolean user){if(user)change.run();}public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){change.run();}});return s;}
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
}
