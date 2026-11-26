package com.mateusfrmacedo.glyphcontrol;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import com.nothing.ketchum.*;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ArrayList<Button> controls = new ArrayList<>();
    private final CheckBox[] regions = new CheckBox[5];
    private final int[][] channels = {{0}, {1}, {2,3,4,5}, {7,8,9,10,11,12,13,14}, {6}};
    private GlyphManager manager;
    private TextView status;
    private boolean connected, active, ready, initialized;
    private int generation, speed = 600;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(16,16,16));
        getWindow().setNavigationBarColor(Color.rgb(16,16,16));
        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(24),dp(24),dp(24),dp(24));
        layout.setBackgroundColor(Color.rgb(16,16,16));
        scroll.addView(layout); setContentView(scroll);
        text(layout, "GLYPH CONTROL", 28);
        text(layout, "NOTHING PHONE (1) · v1.0.0", 12);
        status = text(layout, "Conectando ao Glyph…", 16);
        text(layout, "Selecione as regiões", 20);
        String[] names = {"A · Câmeras", "B · Faixa diagonal", "C · Arco central", "D · Barra inferior", "E · Ponto inferior"};
        for (int i=0;i<5;i++) {
            final int index=i;
            regions[i]=new CheckBox(this);
            regions[i].setText(names[i]); regions[i].setTextColor(Color.WHITE);
            regions[i].setChecked(getPreferences(0).getBoolean("region"+i,true));
            regions[i].setPadding(0,dp(4),0,dp(4)); layout.addView(regions[i]);
            regions[i].setOnCheckedChangeListener((b,checked)-> {
                getPreferences(0).edit().putBoolean("region"+index,checked).apply();
                if (ready) stop();
            });
        }
        action(layout,"LIGAR SELECIONADAS",()-> { cancelEffect(); showSelected(); });
        action(layout,"APAGAR TUDO",this::stop);
        action(layout,"PULSAR",()->startEffect(false));
        action(layout,"SEQUÊNCIA",()->startEffect(true));
        text(layout,"Velocidade dos efeitos",16);
        SeekBar tempo=new SeekBar(this); tempo.setMax(1200); tempo.setProgress(900); layout.addView(tempo);
        tempo.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s,int p,boolean user){speed=1500-p;}
            public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
        });
        Button help=new Button(this); help.setText("COMO LIBERAR O GLYPH"); layout.addView(help);
        help.setOnClickListener(v->help());
        text(layout,"Mantenha o app aberto e a tela ligada. Ao sair, as luzes são apagadas. Sem anúncios e sem acesso à internet.",14);
        enable(false);
        if (!Common.is20111()) {status.setText("Este app foi feito para o Nothing Phone (1).");return;}
        manager=GlyphManager.getInstance(getApplicationContext());
        try {
            initialized=true;
            manager.init(new GlyphManager.Callback() {
                public void onServiceConnected(ComponentName name) {runOnUiThread(()-> {connected=true;if(active) open();});}
                public void onServiceDisconnected(ComponentName name) {runOnUiThread(()-> {
                    connected=false;ready=false;cancelEffect();enable(false);status.setText("Glyph desconectado. Reabra o app para tentar novamente.");
                });}
            });
            handler.postDelayed(()-> {if(active&&!connected)status.setText("Sem conexão com o Glyph. Confira a liberação em COMO LIBERAR O GLYPH.");},5000);
        } catch (RuntimeException e) {failure();}
    }
    @Override public void onResume(){super.onResume();active=true;if(connected)open();}
    private void open(){
        if(ready)return;
        try {
            if(!manager.register(Glyph.DEVICE_20111)){failure();return;}
            manager.openSession();ready=true;enable(true);
            status.setText("Glyph conectado · pronto para controlar");
        } catch(Exception e){failure();}
    }
    private void failure(){ready=false;cancelEffect();enable(false);status.setText("Glyph indisponível. Ative o modo de teste pelo computador e reabra o app.");}
    private void enable(boolean value){for(Button b:controls)b.setEnabled(value);}
    private void cancelEffect(){generation++;getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}
    private void stop(){cancelEffect();if(manager!=null&&ready){try{manager.turnOff();status.setText("Todas as luzes apagadas");}catch(RuntimeException e){failure();}}}
    private int[] selected(){
        ArrayList<Integer> result=new ArrayList<>();
        for(int i=0;i<regions.length;i++)if(regions[i].isChecked())for(int c:channels[i])result.add(c);
        int[] output=new int[result.size()];for(int i=0;i<output.length;i++)output[i]=result.get(i);return output;
    }
    private void display(int[] lights){
        GlyphFrame.Builder builder=new GlyphFrame.Builder(Glyph.DEVICE_20111);
        for(int c:lights)builder.buildChannel(c);
        manager.toggle(builder.build());
    }
    private void showSelected(){
        if(!ready)return;
        if(selected().length==0){stop();status.setText("Selecione pelo menos uma região");return;}
        try{display(selected());getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);status.setText("Regiões selecionadas acesas");}catch(RuntimeException e){failure();}
    }
    private void startEffect(boolean sequence){
        cancelEffect();if(!ready)return;
        if(selected().length==0){stop();status.setText("Selecione pelo menos uma região");return;}
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        final int token=generation;
        status.setText(sequence?"Sequência em execução":"Pulsação em execução");
        handler.post(new Runnable(){int step;
            public void run(){
                if(token!=generation||!ready||!active)return;
                try{
                    if(sequence){
                        int i=step%5;while(!regions[i].isChecked()){step++;i=step%5;}display(channels[i]);
                    }else if(step%2==0)display(selected());else manager.turnOff();
                    step++;handler.postDelayed(this,speed);
                }catch(RuntimeException e){failure();}
            }
        });
    }
    @Override public void onPause(){
        active=false;stop();
        if(manager!=null&&ready){try{manager.closeSession();}catch(Exception ignored){}}ready=false;enable(false);
        super.onPause();
    }
    @Override public void onDestroy(){handler.removeCallbacksAndMessages(null);if(manager!=null&&initialized){try{manager.unInit();}catch(RuntimeException ignored){}}super.onDestroy();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(LinearLayout parent,String value,int size){TextView t=new TextView(this);t.setText(value);t.setTextColor(Color.LTGRAY);t.setTextSize(size);t.setPadding(0,dp(8),0,dp(12));parent.addView(t);return t;}
    private void action(LinearLayout parent,String title,Runnable task){Button b=new Button(this);b.setText(title);parent.addView(b);controls.add(b);b.setOnClickListener(v->task.run());}
    private void help(){
        String command="adb shell settings put global nt_glyph_interface_debug_enable 1";
        new AlertDialog.Builder(this).setTitle("Liberar o controle Glyph").setMessage("Requer Nothing Phone (1) com Android 14 ou superior.\n\n1. Ative as opções do desenvolvedor e a depuração USB.\n2. Conecte ao computador e autorize a depuração.\n3. Com o ADB instalado, execute:\n\n"+command+"\n\n4. Reabra este app.\n\nA liberação dura 48 horas. Depois, repita o comando. O app controla as luzes enquanto estiver aberto. Esta versão usa a chave de teste oficial da Nothing.")
            .setPositiveButton("ENTENDI",null).setNeutralButton("COPIAR COMANDO",(d,w)->{((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("ADB",command));Toast.makeText(this,"Comando copiado",Toast.LENGTH_SHORT).show();}).show();
    }
}
