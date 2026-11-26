package com.mateusfrmacedo.glyphcontrol;

import android.annotation.SuppressLint;
import android.media.*;
import android.media.projection.MediaProjection;
import android.os.SystemClock;

final class AudioSampler {
    interface Listener {void onLevels(AudioAnalyzer.Levels levels);void onError(String message);}
    private volatile boolean running;
    private AudioRecord recorder;
    private Thread thread;
    @SuppressLint("MissingPermission") // Activity requests RECORD_AUDIO before dispatching either audio mode.
    void start(MediaProjection projection,Listener listener){
        int rate=44100;
        int min=AudioRecord.getMinBufferSize(rate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
        if(min<=0)throw new IllegalStateException("Formato de áudio indisponível");
        AudioFormat format=new AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_IN_MONO).build();
        AudioRecord.Builder builder=new AudioRecord.Builder().setAudioFormat(format).setBufferSizeInBytes(Math.max(min*2,8192));
        if(projection==null)builder.setAudioSource(MediaRecorder.AudioSource.MIC);
        else builder.setAudioPlaybackCaptureConfig(new AudioPlaybackCaptureConfiguration.Builder(projection)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA).addMatchingUsage(AudioAttributes.USAGE_GAME).addMatchingUsage(AudioAttributes.USAGE_UNKNOWN).build());
        recorder=builder.build();
        if(recorder.getState()!=AudioRecord.STATE_INITIALIZED){recorder.release();recorder=null;throw new IllegalStateException("Não foi possível iniciar o áudio");}
        try{recorder.startRecording();}catch(RuntimeException e){recorder.release();recorder=null;throw e;}
        if(recorder.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING){recorder.release();recorder=null;throw new IllegalStateException("Captura de áudio não iniciada");}
        running=true;
        AudioRecord input=recorder;
        thread=new Thread(()->{
            short[] buffer=new short[1024];AudioAnalyzer analyzer=new AudioAnalyzer();
            try{
                while(running){
                    int count=input.read(buffer,0,buffer.length,AudioRecord.READ_BLOCKING);
                    if(!running)break;
                    if(count<0){listener.onError("A captura de áudio foi interrompida");break;}
                    if(count>0)listener.onLevels(analyzer.analyze(buffer,count,rate,SystemClock.elapsedRealtime()));
                }
            }catch(RuntimeException e){if(running)listener.onError("Áudio indisponível. Confira as permissões.");}
            finally{try{input.stop();}catch(RuntimeException ignored){}input.release();}
        },"GlyphAudio");
        thread.start();
    }
    void stop(){
        running=false;
        if(recorder!=null){try{recorder.stop();}catch(RuntimeException ignored){}recorder=null;}
        if(thread!=null){thread.interrupt();thread=null;}
    }
}
