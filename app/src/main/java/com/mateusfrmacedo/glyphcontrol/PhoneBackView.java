package com.mateusfrmacedo.glyphcontrol;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.function.IntConsumer;

/** The supplied unlit photograph is kept intact; native strokes illuminate the selected LEDs. */
public final class PhoneBackView extends View {
    private final Bitmap photo;
    private final Path[] paths=new Path[15];
    private final Region[] hit=new Region[5];
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private int[] lights=new int[15];
    private final Rect source=new Rect(435,330,1165,1840);
    private final RectF destination=new RectF();
    private float scale;
    private IntConsumer callback;
    public PhoneBackView(Context context){
        super(context);setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        photo=BitmapFactory.decodeResource(getResources(),R.drawable.phone_back);
        for(int i=0;i<15;i++)paths[i]=new Path();
        Path a=paths[0];a.moveTo(646,451);a.cubicTo(640,355,494,357,494,456);a.lineTo(494,602);a.cubicTo(494,699,644,699,644,601);a.lineTo(644,568);
        paths[1].moveTo(1054,434);paths[1].lineTo(925,587);
        paths[2].moveTo(1091,829);paths[2].cubicTo(943,642,674,644,497,843);
        paths[3].moveTo(497,843);paths[3].quadTo(492,853,493,865);paths[3].lineTo(493,1291);
        paths[4].moveTo(493,1291);paths[4].cubicTo(614,1510,941,1508,1104,1300);
        paths[5].moveTo(1104,1300);paths[5].lineTo(1104,1089);
        paths[6].moveTo(799,1754);paths[6].lineTo(799,1764);
        for(int i=0;i<8;i++){float bottom=1702-i*20;paths[7+i].moveTo(799,bottom);paths[7+i].lineTo(799,bottom-20);}
        Paint stroke=new Paint();stroke.setStyle(Paint.Style.STROKE);stroke.setStrokeWidth(130);stroke.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<5;i++){
            Path combined=new Path();for(int channel:EffectEngine.ZONES[i])combined.addPath(paths[channel]);
            Path outline=new Path();stroke.getFillPath(combined,outline);hit[i]=new Region();hit[i].setPath(outline,new Region(400,300,1200,1880));
        }
        setContentDescription("Traseira do Nothing Phone (1). Toque nas faixas das câmeras, diagonal, arco central, barra inferior ou ponto para alternar as luzes. Controles por nome disponíveis na aba Configurações.");
        setFocusable(true);
    }
    public void onRegion(IntConsumer listener){callback=listener;}
    public void lights(int[] values){if(java.util.Arrays.equals(lights,values))return;lights=values.clone();invalidate();}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float h=Math.min(getHeight()-12f,(getWidth()-24f)*source.height()/source.width());
        float w=h*source.width()/source.height();
        destination.set((getWidth()-w)/2,(getHeight()-h)/2,(getWidth()+w)/2,(getHeight()+h)/2);
        paint.setBlendMode(null);paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);
        canvas.save();Path outline=new Path();outline.addRoundRect(destination,w*.10f,w*.10f,Path.Direction.CW);canvas.clipPath(outline);
        canvas.drawBitmap(photo,new Rect(0,0,photo.getWidth(),photo.getHeight()),destination,paint);canvas.restore();
        scale=w/source.width();
        canvas.save();canvas.translate(destination.left,destination.top);canvas.scale(scale,scale);canvas.translate(-source.left,-source.top);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
        for(int i=0;i<15;i++){
            if(lights[i]<=0)continue;
            float level=Math.min(1,lights[i]/4095f);
            int white=150+Math.round(105*(float)Math.sqrt(level));
            paint.setColor(Color.rgb(white,white,white));paint.setShadowLayer(18,0,0,Color.argb(Math.round(210*level),235,243,255));
            paint.setStrokeWidth(22);canvas.drawPath(paths[i],paint);paint.clearShadowLayer();
        }
        canvas.restore();
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        if(event.getAction()==MotionEvent.ACTION_DOWN)return true;
        if(event.getAction()==MotionEvent.ACTION_UP){
            performClick();
            if(scale<=0||!destination.contains(event.getX(),event.getY()))return true;
            int x=(int)((event.getX()-destination.left)/scale+source.left),y=(int)((event.getY()-destination.top)/scale+source.top);
            for(int i=0;i<5;i++)if(hit[i].contains(x,y)){
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);if(callback!=null)callback.accept(i);break;
            }return true;
        }return super.onTouchEvent(event);
    }
    @Override public boolean performClick(){super.performClick();return true;}
}
