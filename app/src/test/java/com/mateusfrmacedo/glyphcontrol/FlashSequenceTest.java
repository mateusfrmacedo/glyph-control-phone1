package com.mateusfrmacedo.glyphcontrol;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class FlashSequenceTest {
    @Test public void fixedChoiceUsesOnlySelectedEffectEvenWithAllRandomOptionsEnabled(){
        for(int effect=0;effect<5;effect++)assertEquals(1<<effect,FlashConfig.effectChoices(false,31,effect));
    }
    @Test public void fixedChoiceWorksWithoutAnyRandomOptionsSelected(){assertEquals(4,FlashConfig.effectChoices(false,0,2));}
    @Test public void randomChoicePreservesItsListAndRejectsEmptyList(){
        assertEquals(21,FlashConfig.effectChoices(true,21,3));
        try{FlashConfig.effectChoices(true,0,0);fail("Empty random list accepted");}catch(IllegalArgumentException expected){}
    }
    @Test public void pulsesHaveExactOnOffBoundariesAndFinishDark(){
        FlashConfig cfg=new FlashConfig(1,false,300,250,3,40,1);
        FlashSequence seq=new FlashSequence(cfg,new Random(1));
        assertEquals(1400,cfg.durationMillis());assertArrayEquals(new int[15],seq.frame(0));
        seq.start(1000);
        for(int t:new int[]{0,299,550,849,1100,1399})assertEquals(1638,seq.frame(1000+t)[0]);
        for(int t:new int[]{-1,300,549,850,1099,1400,1500})assertArrayEquals(new int[15],seq.frame(1000+t));
        assertFalse(seq.active(2400));
    }
    @Test public void everyPatternRespectsAllowedRegionsAndBrightness(){
        for(int mask=1;mask<=31;mask++)for(int pattern=0;pattern<5;pattern++){
            FlashSequence seq=new FlashSequence(new FlashConfig(mask,false,1000,200,2,40,1<<pattern),new Random(1));seq.start(0);
            for(int t=0;t<2300;t+=37){
                int[] frame=seq.frame(t);
                for(int zone=0;zone<5;zone++)for(int channel:EffectEngine.ZONES[zone]){
                    assertTrue(frame[channel]>=0&&frame[channel]<=1638);
                    if((mask&(1<<zone))==0)assertEquals(0,frame[channel]);
                }
            }
        }
    }
    @Test public void randomCombinationsAreNonemptyAllowedAndStableWithinBurst(){
        FlashSequence seq=new FlashSequence(new FlashConfig(3,true,300,200,2,100,1),new Random(51));
        Set<String> seen=new HashSet<>();
        for(int i=0;i<100;i++){
            long time=i*1000;seq.start(time);int[] frame=seq.frame(time);
            assertTrue(frame[0]>0||frame[1]>0);
            for(int c=2;c<15;c++)assertEquals(0,frame[c]);
            assertArrayEquals(frame,seq.frame(time+500));seen.add(Arrays.toString(frame));
        }
        assertEquals(3,seen.size());
    }
    @Test public void eachTriggerDrawsAnAllowedEffectWithoutImmediateRepeat(){
        FlashSequence seq=new FlashSequence(new FlashConfig(31,false,1000,200,1,100,21),new Random(42));
        FlashSequence.Pattern previous=null;Set<FlashSequence.Pattern> seen=new HashSet<>();
        for(int i=0;i<100;i++){
            seq.start(i*2000);assertTrue((21&(1<<seq.pattern().ordinal()))!=0);assertNotEquals(previous,seq.pattern());
            previous=seq.pattern();seen.add(previous);
        }
        assertEquals(3,seen.size());
    }
    @Test public void savingOptionsCanPreservePreviousEffectForNextDraw(){
        FlashSequence seq=new FlashSequence(new FlashConfig(31,false,500,200,1,100,3),new Random(1),FlashSequence.Pattern.PULSE);
        seq.start(0);assertEquals(FlashSequence.Pattern.BREATHE,seq.pattern());
    }
    @Test public void singleEnabledEffectCanRepeat(){
        FlashSequence seq=new FlashSequence(new FlashConfig(31,false,500,200,1,100,8),new Random(1));
        for(int i=0;i<10;i++){seq.start(i*1000);assertEquals(FlashSequence.Pattern.CHASE,seq.pattern());}
    }
    @Test public void fiveEffectsProduceDifferentLightFrames(){
        Set<String> frames=new HashSet<>();
        for(int i=0;i<5;i++){
            FlashSequence seq=new FlashSequence(new FlashConfig(31,false,1000,200,1,100,1<<i),new Random(1));
            seq.start(0);frames.add(Arrays.toString(seq.frame(350)));assertArrayEquals(new int[15],seq.frame(1000));
        }
        assertEquals(5,frames.size());
    }
    @Test public void disabledZonesOrEffectsAndInvalidTimingAreRejected(){
        int[][] invalid={{0,300,200,3,75,31},{31,300,200,3,75,0},{31,99,200,3,75,31},{31,300,2001,3,75,31},{31,300,200,11,75,31},{31,300,200,3,0,31}};
        for(int[] v:invalid){try{new FlashConfig(v[0],true,v[1],v[2],v[3],v[4],v[5]);fail("Invalid flash accepted");}catch(IllegalArgumentException expected){}}
    }
}
