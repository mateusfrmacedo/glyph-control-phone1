package com.mateusfrmacedo.glyphcontrol;

import java.util.Arrays;

/** Deterministic engine. Values are 0..4095, matching the Nothing SDK channels. */
public final class EffectEngine {
    public static final int[][] ZONES={{0},{1},{2,3,4,5},{7,8,9,10,11,12,13,14},{6}};
    public enum Mode {
        MANUAL("Controle manual","Toque nas luzes da traseira",0),
        BREATHE("Respirar","Brilho suave, aumentando e diminuindo",0),
        ORBIT("Órbita","As cinco regiões se acendem em sequência",0),
        COMET("Cometa","Um rastro percorre os 15 canais",0),
        FILL("Encher a barra","A barra inferior sobe e desce",0),
        HEART("Batimento","Dois pulsos, como um coração",0),
        RAIN("Chuva de luz","Pontos suaves em posições alternadas",0),
        ALTERNATE("Alternar","Duas combinações de luz em alternância",0),
        SOS("SOS","Sequência luminosa em código Morse",0),
        SOUND("Som · intensidade","O microfone transforma sons em brilho",1),
        CLAP("Som · palmas","Picos de som disparam pulsos de luz",1),
        MUSIC("Música · equalizador","Graves, médios e agudos do áudio interno",2),
        BEAT("Música · batidas","As luzes acompanham os picos da música",2),
        LEVEL("Inclinação · nível","Incline para preencher a barra inferior",3),
        TILT("Inclinação · direção","A luz segue a direção da inclinação",3),
        SHAKE("Movimento · sacudir","Movimentos rápidos disparam as luzes",3),
        AMBIENT("Flashes ocasionais","Intervalos e movimento configuráveis",3);
        public final String title, description;
        public final int input; // 0: time, 1: microphone, 2: playback capture, 3: accelerometer
        Mode(String t,String d,int i){title=t;description=d;input=i;}
    }
    public static final class Input {
        public float level,low,mid,high,beat,x,y,z,shake,flash;
    }
    public int[] frame(Mode mode,long elapsed,int period,int brightness,float gain,int mask,Input input){
        int[] out=new int[15];
        double phase=(double)elapsed/Math.max(200,period);
        switch(mode){
            case MANUAL:
                for(int i=0;i<5;i++)if((mask&(1<<i))!=0)zone(out,i,1);break;
            case BREATHE: all(out,(float)(0.04+0.96*(1-Math.cos(phase*Math.PI*2))/2));break;
            case ORBIT: zone(out,(int)phase%5,1);break;
            case COMET:
                int[] order={0,1,2,3,4,5,14,13,12,11,10,9,8,7,6};
                int head=(int)(phase*3)%15;
                for(int i=0;i<4;i++)out[order[(head-i+15)%15]]=(int)(4095*Math.pow(.48,i));break;
            case FILL:
                int count=(int)Math.round((1-Math.cos(phase*Math.PI))*4);
                for(int i=0;i<count;i++)out[7+i]=4095;out[6]=1000;break;
            case HEART:
                double p=phase%1;all(out,p<.12||p>.24&&p<.36?1:0);break;
            case RAIN:
                long tick=(long)(phase*4);
                for(int i=0;i<15;i++){
                    long seed=(tick*1103515245L+i*12345L)^(tick+i*71L);
                    if(Math.floorMod(seed,7)<2)out[i]=1000+(int)Math.floorMod(seed,3096);
                }break;
            case ALTERNATE:
                if((int)phase%2==0){zone(out,0,1);zone(out,2,1);}else{zone(out,1,1);zone(out,3,1);zone(out,4,1);}break;
            case SOS:
                // Three short, three long, three short; a three-unit word gap.
                int unit=(int)(phase*4)%34;
                boolean on=unit<6&&unit%2==0 ||unit>=8&&unit<20&&(unit-8)%4<3 ||unit>=22&&unit<28&&(unit-22)%2==0;
                all(out,on?1:0);break;
            case SOUND: all(out,level(input.level,gain));break;
            case CLAP: all(out,level(input.beat,gain));break;
            case MUSIC:
                zone(out,0,level(input.low,gain));zone(out,1,level(input.high,gain));
                zone(out,2,level(input.mid,gain));zone(out,4,level(input.beat,gain));
                for(int i=0;i<8;i++)out[7+i]=level(input.level,gain)*8>i?4095:0;break;
            case BEAT:
                all(out,level(input.beat,gain));break;
            case LEVEL:
                float fill=Math.max(0,Math.min(1,(input.y/9.81f+1)/2));
                for(int i=0;i<8;i++)out[7+i]=fill*8>i?4095:0;
                out[6]=1800;zone(out,2,Math.min(1,Math.abs(input.x)/9.81f));break;
            case TILT:
                float strength=Math.min(1,(Math.abs(input.x)+Math.abs(input.y))/9.81f);
                if(Math.abs(input.x)>Math.abs(input.y))zone(out,input.x>0?0:1,strength);
                else zone(out,input.y>0?3:2,strength);
                out[6]=Math.abs(input.z)>8?1000:0;break;
            case SHAKE: all(out,level(input.shake,gain));break;
            case AMBIENT:
                if(input.flash>0){
                    long t=elapsed/200;
                    for(int i=0;i<15;i++)if(Math.floorMod(mix(t*31+i*739L),5)<2)out[i]=(int)(4095*input.flash);
                    out[(int)(t%15)]=(int)(4095*input.flash);
                }break;
        }
        for(int i=0;i<15;i++)out[i]=(int)(out[i]*Math.max(0,Math.min(100,brightness))/100.0);
        return out;
    }
    private static float level(float value,float gain){return Math.max(0,Math.min(1,(value-.008f)*gain));}
    private static long mix(long value){value^=value>>>16;value*=0x45d9f3bL;value^=value>>>16;return value;}
    private static void all(int[] out,float value){Arrays.fill(out,(int)(4095*Math.max(0,Math.min(1,value))));}
    private static void zone(int[] out,int zone,float value){for(int c:ZONES[zone])out[c]=(int)(4095*Math.max(0,Math.min(1,value)));}
}
