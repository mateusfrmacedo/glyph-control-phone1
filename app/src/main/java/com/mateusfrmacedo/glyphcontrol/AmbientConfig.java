package com.mateusfrmacedo.glyphcontrol;

import java.util.Random;

/** Minute ranges are bounded to avoid overflow and accidental rapid flashes. */
public record AmbientConfig(boolean timer,boolean random,boolean motion,int minutes,int minimum,int maximum) {
    public AmbientConfig {
        if(minutes<1||minutes>1440||minimum<1||maximum>1440||maximum<minimum)
            throw new IllegalArgumentException("Use intervalos de 1 a 1440 minutos; máximo deve ser maior ou igual ao mínimo.");
    }
    public long nextDelay(Random rng){return 60000L*(random?minimum+rng.nextInt(maximum-minimum+1):minutes);}
}
