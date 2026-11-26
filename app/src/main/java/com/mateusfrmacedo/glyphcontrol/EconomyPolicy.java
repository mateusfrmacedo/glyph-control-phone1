package com.mateusfrmacedo.glyphcontrol;

/** Separates frame animation from an occasional-flash wait. Zero delay means no polling. */
public final class EconomyPolicy {
    public record Plan(boolean waiting,boolean holdCpu,boolean scheduleAlarm,int frameDelayMillis,int countdownDelayMillis) {}
    public static Plan plan(boolean enabled,boolean ambient,boolean preview,boolean flashing,
                            boolean visible,boolean timer,boolean motion,boolean wakeUpSensor){
        boolean waiting=enabled&&ambient&&!preview&&!flashing;
        return new Plan(waiting,!waiting||motion&&!wakeUpSensor,waiting&&timer,
            waiting?0:ambient&&!flashing?200:50,waiting&&visible?1000:0);
    }
}
