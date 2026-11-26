package com.mateusfrmacedo.glyphcontrol;

/** In-memory PCM analysis only. No recording, files, networking or speech recognition. */
public final class AudioAnalyzer {
    public record Levels(float rms,float low,float mid,float high,float beat) {}
    private double average=.015;
    private float envelope;
    private long lastBeat=-1000;
    public Levels analyze(short[] samples,int count,int sampleRate,long time){
        int n=Integer.highestOneBit(count);
        if(n<32)return new Levels(0,0,0,0,0);
        double[] real=new double[n],imag=new double[n];double square=0,mean=0;
        for(int i=0;i<n;i++)mean+=samples[i]/32768.0;mean/=n;
        for(int i=0;i<n;i++){
            double s=samples[i]/32768.0-mean;square+=s*s;
            real[i]=s*(.5-.5*Math.cos(2*Math.PI*i/(n-1)));
        }
        float raw=(float)Math.sqrt(square/n);
        fft(real,imag);
        double[] energy=new double[3];
        for(int i=1;i<n/2;i++){
            double hz=(double)i*sampleRate/n;
            if(hz<45||hz>10000)continue;
            int band=hz<250?0:hz<2000?1:2;
            energy[band]+=(real[i]*real[i]+imag[i]*imag[i])/(n*(double)n);
        }
        if(raw>Math.max(.015,average*1.55)&&time-lastBeat>220){envelope=1;lastBeat=time;}
        else envelope*=.90f;
        average=.94*average+.06*raw;
        return new Levels(scale(raw),scale((float)Math.sqrt(energy[0])*2),scale((float)Math.sqrt(energy[1])*2),scale((float)Math.sqrt(energy[2])*2),envelope);
    }
    private static float scale(float v){return (float)Math.min(1,Math.log1p(18*v)/Math.log(5));}
    private static void fft(double[] real,double[] imag){
        int n=real.length;
        for(int i=1,j=0;i<n;i++){
            int bit=n>>1;for(; (j&bit)!=0;bit>>=1)j^=bit;j^=bit;
            if(i<j){double t=real[i];real[i]=real[j];real[j]=t;}
        }
        for(int len=2;len<=n;len<<=1){
            double angle=-2*Math.PI/len,wr=Math.cos(angle),wi=Math.sin(angle);
            for(int offset=0;offset<n;offset+=len){
                double ur=1,ui=0;
                for(int i=0;i<len/2;i++){
                    int a=offset+i,b=a+len/2;
                    double vr=real[b]*ur-imag[b]*ui,vi=real[b]*ui+imag[b]*ur;
                    real[b]=real[a]-vr;imag[b]=imag[a]-vi;real[a]+=vr;imag[a]+=vi;
                    double next=ur*wr-ui*wi;ui=ur*wi+ui*wr;ur=next;
                }
            }
        }
    }
}
