package com.mateusfrmacedo.glyphcontrol;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;

public class EngineTest {
    @Test public void allModesKeepHardwareValuesInRange(){
        EffectEngine engine=new EffectEngine();EffectEngine.Input input=new EffectEngine.Input();
        input.level=.8f;input.low=.3f;input.mid=.5f;input.high=.9f;input.beat=1;input.shake=.9f;input.x=-8;input.y=8;input.flash=1;
        for(var mode:EffectEngine.Mode.values())for(int t=0;t<30000;t+=73){
            int[] frame=engine.frame(mode,t,300,75,5,31,input);assertEquals(15,frame.length);
            for(int value:frame)assertTrue(mode+": "+value,value>=0&&value<=3071);
        }
    }
    @Test public void manualToggleMaskOnlyLightsRequestedZones(){
        int[] f=new EffectEngine().frame(EffectEngine.Mode.MANUAL,0,1000,100,1,1<<3,new EffectEngine.Input());
        for(int i=0;i<15;i++)assertEquals(i>=7?4095:0,f[i]);
    }
    @Test public void silenceDoesNotLightAudioModes(){
        for(var mode:new EffectEngine.Mode[]{EffectEngine.Mode.MUSIC,EffectEngine.Mode.BEAT,EffectEngine.Mode.SOUND,EffectEngine.Mode.CLAP})
            assertArrayEquals(new int[15],new EffectEngine().frame(mode,100,1000,100,5,31,new EffectEngine.Input()));
    }
    @Test public void idleAmbientStaysDarkAndFlashChangesOverTime(){
        EffectEngine engine=new EffectEngine();EffectEngine.Input in=new EffectEngine.Input();
        assertArrayEquals(new int[15],engine.frame(EffectEngine.Mode.AMBIENT,0,1000,100,1,31,in));
        in.flash=1;int[] a=engine.frame(EffectEngine.Mode.AMBIENT,100,1000,100,1,31,in),b=engine.frame(EffectEngine.Mode.AMBIENT,300,1000,100,1,31,in);
        assertTrue(Arrays.stream(a).sum()>0);assertFalse(Arrays.equals(a,b));
    }
    @Test public void inclinationChangesTheBar(){
        EffectEngine.Input in=new EffectEngine.Input();in.y=-9.81f;
        int[] a=new EffectEngine().frame(EffectEngine.Mode.LEVEL,0,1000,100,1,0,in);in.y=9.81f;
        int[] b=new EffectEngine().frame(EffectEngine.Mode.LEVEL,0,1000,100,1,0,in);
        for(int i=7;i<15;i++){assertEquals(0,a[i]);assertEquals(4095,b[i]);}
    }
    @Test public void pcmSilenceProducesNoFalseBeat(){
        AudioAnalyzer analyzer=new AudioAnalyzer();for(int i=0;i<100;i++){
            var level=analyzer.analyze(new short[1024],1024,44100,i*24);assertEquals(0,level.rms(),.00001);assertEquals(0,level.beat(),.00001);
        }
    }
    @Test public void spectrumDistinguishesBassMidAndTreble(){
        int[] hz={100,1000,5000};
        for(int band=0;band<3;band++){
            short[] samples=new short[2048];for(int i=0;i<samples.length;i++)samples[i]=(short)(14000*Math.sin(2*Math.PI*hz[band]*i/44100));
            var value=new AudioAnalyzer().analyze(samples,samples.length,44100,1000);
            float[] values={value.low(),value.mid(),value.high()};for(int other=0;other<3;other++)if(other!=band)assertTrue(values[band]>values[other]*5);
        }
    }
    @Test public void fixedMinutesAreConvertedWithoutOverflow(){assertEquals(86400000,new AmbientConfig(true,false,false,1440,1,1).nextDelay(new Random()));}
    @Test public void randomIntervalStaysWithinRangeAndVaries(){
        AmbientConfig cfg=new AmbientConfig(true,true,false,5,2,15);Random rng=new Random(24);Set<Long> seen=new HashSet<>();
        for(int i=0;i<1000;i++){long d=cfg.nextDelay(rng);assertTrue(d>=120000&&d<=900000);seen.add(d);}assertEquals(14,seen.size());
    }
    @Test public void invalidIntervalIsRejected(){
        for(int[] values:new int[][]{{0,1,2},{5,9,2},{1441,1,2},{5,1,1441}}){
            try{new AmbientConfig(true,true,true,values[0],values[1],values[2]);fail("Invalid range accepted");}catch(IllegalArgumentException expected){}
        }
    }
}
