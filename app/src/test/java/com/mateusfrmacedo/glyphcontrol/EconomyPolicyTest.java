package com.mateusfrmacedo.glyphcontrol;

import org.junit.Test;
import static org.junit.Assert.*;

public class EconomyPolicyTest {
    @Test public void hiddenTimerWaitHasNoCpuLockOrPolling(){
        var p=EconomyPolicy.plan(true,true,false,false,false,true,false,false);
        assertTrue(p.waiting());assertTrue(p.scheduleAlarm());assertFalse(p.holdCpu());
        assertEquals(0,p.frameDelayMillis());assertEquals(0,p.countdownDelayMillis());
    }
    @Test public void visibleTimerOnlyUpdatesCountdownOncePerSecond(){
        var p=EconomyPolicy.plan(true,true,false,false,true,true,false,false);
        assertEquals(0,p.frameDelayMillis());assertEquals(1000,p.countdownDelayMillis());assertFalse(p.holdCpu());
    }
    @Test public void wakeUpMotionSensorDoesNotRequireContinuousCpu(){
        var p=EconomyPolicy.plan(true,true,false,false,false,false,true,true);
        assertTrue(p.waiting());assertFalse(p.holdCpu());assertFalse(p.scheduleAlarm());assertEquals(0,p.frameDelayMillis());
    }
    @Test public void ordinaryMotionSensorKeepsDetectionAvailableWithoutPolling(){
        var p=EconomyPolicy.plan(true,true,false,false,false,false,true,false);
        assertTrue(p.holdCpu());assertEquals(0,p.frameDelayMillis());assertEquals(0,p.countdownDelayMillis());
    }
    @Test public void activeBurstAndOneShotTestKeepAnimationRunning(){
        for(boolean preview:new boolean[]{false,true}){
            var p=EconomyPolicy.plan(true,true,preview,true,true,true,false,false);
            assertFalse(p.waiting());assertTrue(p.holdCpu());assertFalse(p.scheduleAlarm());assertEquals(50,p.frameDelayMillis());
        }
    }
    @Test public void disabledEconomyPreservesPreviousWaitCadence(){
        var p=EconomyPolicy.plan(false,true,false,false,false,true,false,false);
        assertFalse(p.waiting());assertTrue(p.holdCpu());assertEquals(200,p.frameDelayMillis());assertFalse(p.scheduleAlarm());
    }
    @Test public void MusicAndOtherEffectsAreUnaffected(){
        var p=EconomyPolicy.plan(true,false,false,false,false,false,false,false);
        assertFalse(p.waiting());assertEquals(50,p.frameDelayMillis());assertTrue(p.holdCpu());assertFalse(p.scheduleAlarm());
    }
    @Test public void CombinedTimerAndMotionStillSchedulesTimer(){
        var p=EconomyPolicy.plan(true,true,false,false,false,true,true,false);
        assertTrue(p.scheduleAlarm());assertTrue(p.holdCpu());assertEquals(0,p.frameDelayMillis());
    }
}
