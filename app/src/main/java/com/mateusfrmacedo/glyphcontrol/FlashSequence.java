package com.mateusfrmacedo.glyphcontrol;

import java.util.Random;

/** A burst chooses its regions once and emits explicit dark frames between pulses. */
public final class FlashSequence {
    public enum Pattern {
        PULSE("Piscar juntas"),BREATHE("Respirar"),ALTERNATE("Alternar luzes"),CHASE("Percorrer luzes"),FILL("Preencher luzes");
        public final String title;
        Pattern(String title){this.title=title;}
    }
    private final FlashConfig config;
    private final Random random;
    private long started=-1;
    private int selected;
    private Pattern pattern;
    private int[] channels=new int[0];
    public FlashSequence(FlashConfig config,Random random){this(config,random,null);}
    public FlashSequence(FlashConfig config,Random random,Pattern previous){this.config=config;this.random=random;this.pattern=previous;}
    public void start(long now){
        started=now;selected=config.zones();
        java.util.ArrayList<Pattern> options=new java.util.ArrayList<>();
        for(Pattern item:Pattern.values())if((config.patterns()&(1<<item.ordinal()))!=0)options.add(item);
        if(options.size()>1)options.remove(pattern);
        pattern=options.get(random.nextInt(options.size()));
        if(config.randomCombination()){
            int bits=1+random.nextInt((1<<Integer.bitCount(config.zones()))-1);
            selected=0;int position=0;
            for(int zone=0;zone<5;zone++)if((config.zones()&(1<<zone))!=0){
                if((bits&(1<<position))!=0)selected|=1<<zone;
                position++;
            }
        }
        java.util.ArrayList<Integer> active=new java.util.ArrayList<>();
        for(int zone=0;zone<5;zone++)if((selected&(1<<zone))!=0)for(int channel:EffectEngine.ZONES[zone])active.add(channel);
        channels=active.stream().mapToInt(Integer::intValue).toArray();
    }
    public Pattern pattern(){return pattern;}
    public boolean active(long now){return started>=0&&now>=started&&now-started<config.durationMillis();}
    public int[] frame(long now){
        int[] frame=new int[15];
        if(!active(now)||(now-started)%(config.pulseMillis()+config.pauseMillis())>=config.pulseMillis())return frame;
        float progress=((now-started)%(config.pulseMillis()+config.pauseMillis()))/(float)config.pulseMillis();
        int power=4095*config.brightness()/100;
        switch(pattern){
            case PULSE: for(int channel:channels)frame[channel]=power;break;
            case BREATHE: for(int channel:channels)frame[channel]=(int)(power*Math.sin(Math.PI*progress));break;
            case ALTERNATE:
                int side=progress<.5f?0:1;
                for(int i=0;i<channels.length;i++)if(channels.length==1||i%2==side)frame[channels[i]]=power;break;
            case CHASE:
                int head=Math.min(channels.length-1,(int)(progress*channels.length));
                frame[channels[head]]=power;if(head>0)frame[channels[head-1]]=power/3;break;
            case FILL:
                int count=Math.min(channels.length,1+(int)(progress*channels.length));
                for(int i=0;i<count;i++)frame[channels[i]]=power;break;
        }
        return frame;
    }
}
