package com.mateusfrmacedo.glyphcontrol;

/** Settings for a single occasional-light burst, independent from its trigger schedule. */
public record FlashConfig(int zones,boolean randomCombination,int pulseMillis,int pauseMillis,int pulses,int brightness,int patterns) {
    public FlashConfig {
        if(zones<1||zones>31)throw new IllegalArgumentException("Selecione pelo menos uma região para os flashes");
        if(pulseMillis<100||pulseMillis>2000||pauseMillis<100||pauseMillis>2000)
            throw new IllegalArgumentException("Duração e pausa devem estar entre 100 e 2000 ms");
        if(pulses<1||pulses>10)throw new IllegalArgumentException("Escolha de 1 a 10 pulsos");
        if(brightness<1||brightness>100)throw new IllegalArgumentException("Escolha brilho de 1 a 100%");
        if(patterns<1||patterns>31)throw new IllegalArgumentException("Selecione pelo menos um efeito para o sorteio");
    }
    public long durationMillis(){return (long)pulses*pulseMillis+(long)(pulses-1)*pauseMillis;}
    public static int effectChoices(boolean randomEffect,int allowed,int fixed){
        if(randomEffect){
            if(allowed<1||allowed>31)throw new IllegalArgumentException("Selecione pelo menos um efeito para o sorteio");
            return allowed;
        }
        if(fixed<0||fixed>=FlashSequence.Pattern.values().length)throw new IllegalArgumentException("Escolha um efeito válido");
        return 1<<fixed;
    }
}
