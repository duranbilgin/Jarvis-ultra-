package com.jarvis.ultra;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.view.View;

/** Animated polar contours. Sampled harmonics let each frame reuse all vertex buffers. */
public final class CoreView extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private final PowerManager power;
    private float[] land=new float[0];
    private boolean globe;
    private final float[] bloom=new float[180],bend=new float[180],twist=new float[180];
    private final Path[] ribbons=new Path[32];
    private int ribbonColor;
    private Shader ribbon;
    private static final float[] BARS={.033f,.094f,.157f,.082f,.13f,.059f,.03f};
    private final float[] sine=new float[180],cosine=new float[180];
    private String state="HAZIR",clock="",battery="";
    private int accent=0xff57e7ff;
    private float amplitude,level;
    private long change,lastSample,now;
    private boolean reduced,eco,compact;
    private java.util.function.Consumer<String> observer;
    private Shader halo,orb;
    private float r;
    private final java.text.SimpleDateFormat time=new java.text.SimpleDateFormat("HH:mm",java.util.Locale.ROOT);

    public CoreView(Context context){
        super(context);
        d=getResources().getDisplayMetrics().density;
        power=context.getSystemService(PowerManager.class);
        for(int i=0;i<180;i++){
            double a=Math.PI*i/90;
            sine[i]=(float)Math.sin(a);cosine[i]=(float)Math.cos(a);
        }
        for(int i=0;i<ribbons.length;i++)ribbons[i]=new Path();
        try(java.io.BufferedReader in=new java.io.BufferedReader(new java.io.InputStreamReader(context.getAssets().open("earth.json")))){
            org.json.JSONArray data=new org.json.JSONArray(in.readLine());
            land=new float[data.length()*3];
            for(int i=0;i<data.length();i++){
                org.json.JSONArray node=data.getJSONArray(i);
                double a=Math.toRadians(node.getDouble(0)),b=Math.toRadians(node.getDouble(1));
                land[3*i]=(float)(Math.sin(a)*Math.cos(b));
                land[3*i+1]=(float)-Math.sin(b);
                land[3*i+2]=(float)(Math.cos(a)*Math.cos(b));
            }
            globe=context.getSharedPreferences("appearance",0).getBoolean("globe",false);
            setContentDescription("Çekirdek ve dünya görünümü arasında geçiş");
            setOnClickListener(v->{
                globe=!globe;context.getSharedPreferences("appearance",0).edit().putBoolean("globe",globe).apply();invalidate();
            });
        }catch(Exception ignored){globe=false;}
        setState(state);
    }

    public void theme(int color){
        getContext().getSharedPreferences("appearance",0).edit().putInt("accent",color).apply();
        setState(state);
    }
    void observe(java.util.function.Consumer<String> onChange){observer=onChange;observer.accept(state);}
    void preview(boolean earth){
        compact=true;globe=earth;
        setOnClickListener(null);setClickable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        invalidate();
    }
    public void motion(boolean off){reduced=off;invalidate();}
    public void signal(float db){level=Math.max(0,Math.min(1,(db+2)/13));invalidate();}
    public void setState(String value){
        state=value;
        if(observer!=null)observer.accept(state);
        level=0;
        change=SystemClock.uptimeMillis();
        switch(value){
            case "DİNLİYOR":accent=0xff54ffbe;break;
            case "KONUŞUYOR":accent=0xffb9a5ff;break;
            case "HAZIR":accent=getContext().getSharedPreferences("appearance",0).getInt("accent",0xff68f3d7);break;
            case "DURDU":accent=0xffff8986;break;
            default:accent=0xffffc46b;
        }
        setContentDescription("YANKI • "+state);
        invalidate();
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        r=Math.max(1,Math.min(w*.32f,(h-(compact?0:24*d))*.46f));
        halo=new RadialGradient(0,0,r*1.45f,new int[]{0x00001624,0x2735cbad,0x36187c9f,0x113b4e8b,0x00133752},
                new float[]{0,.33f,.51f,.76f,1},Shader.TileMode.CLAMP);
        orb=new RadialGradient(-r*.05f,-r*.09f,.47f*r,
                new int[]{0x6441cec0,0x44206e84,0x220a2249,0x0007213a},
                new float[]{0,.31f,.68f,1},Shader.TileMode.CLAMP);
        bubble();
    }
    private void bubble(){
        lastSample=SystemClock.uptimeMillis();
        clock=time.format(new java.util.Date());
        int percent=getContext().getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        battery=percent>=0&&percent<=100?"%"+percent:"—";
        eco=power.isPowerSaveMode();
    }

    private void ring(Canvas c,float scale,float width,int color){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width*d);p.setColor(color);
        c.drawCircle(0,0,r*scale,p);
    }
    private void arcs(Canvas c,float size,float phase,int count,float extent,float width,int color){
        float q=size*r;
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width*d);p.setColor(color);
        for(int i=0;i<count;i++)c.drawArc(-q,-q,q,q,phase+i*360f/count,extent,false,p);
    }
    private void label(Canvas c,String text,float x,float y,float size,int color){
        p.setStyle(Paint.Style.FILL);p.setTextSize(size*d);p.setColor(color);
        p.setTextAlign(Paint.Align.CENTER);c.drawText(text,x,y,p);
    }

    @Override protected void onDraw(Canvas c){
        if(r<=1)return;
        now=SystemClock.uptimeMillis();
        if(now-lastSample>5000)bubble();
        boolean moving=!reduced&&ValueAnimator.areAnimatorsEnabled();
        boolean working=!state.equals("HAZIR");
        float t=moving?(now%360000L)/1000f:0;
        amplitude+=(level-amplitude)*.25f;
        level*=.95f;
        float pulse=moving?(float)Math.sin(t*2.2f):0;
        float activity=state.equals("DİNLİYOR")?amplitude:working?.44f+.22f*pulse:.11f;
        float cx=getWidth()/2f,cy=(getHeight()-(compact?0:24*d))/2;
        c.save();c.translate(cx,cy);
        p.setStyle(Paint.Style.FILL);p.setShader(halo);p.setAlpha(210+(int)(30*pulse));
        c.drawCircle(0,0,r*1.35f,p);p.setShader(null);
        if(!compact&&cx-r>55*d&&r>49*d){
            p.setTypeface(Typeface.MONOSPACE);
            for(int side=-1;side<=1;side+=2){
                float mid=side*(cx+r)/2;
                label(c,side<0?"PİL":"SAAT",mid,-7*d,9,0xff8faec2);
                label(c,side<0?battery:clock,mid,10*d,14,0xffdfedff);
                p.setStrokeWidth(1.3f*d);
                for(int i=0;i<9;i++){
                    float x=mid+(i-4)*4*d;
                    p.setColor(i%4==0?accent:0xff2d5567);
                    c.drawLine(x,17*d,x,(i%4==0?21:19)*d,p);
                }
            }
        }
        if(ribbon==null||ribbonColor!=accent){
            ribbonColor=accent;
            ribbon=new SweepGradient(0,0,new int[]{0xffb19aff,0xff7786ff,0xff3bdfff,
                    0xffbefff7,accent,0xff6dc1ff,0xffb19aff},null);
        }
        // One quiet instrument scale, independent of the continuously moving contours.
        ring(c,.983f,.55f,0x512f7893);
        p.setStrokeWidth(.9f*d);
        for(int i=0;i<180;i+=2){
            float edge=i%10==0?1.04f:1.008f;
            p.setColor(i%10==0?0x997acfc6:0x585ca7bf);
            c.drawLine(.996f*r*cosine[i],.996f*r*sine[i],r*edge*cosine[i],r*edge*sine[i],p);
        }
        p.setStrokeCap(Paint.Cap.ROUND);
        arcs(c,.982f,-10*t-15,2,24,1.2f,accent);
        arcs(c,.942f,14*t+42,2,15,.85f,0xffbfabff);
        if(moving&&now-change<950){
            float f=(now-change)/950f;
            ring(c,.25f+f*.72f,1.4f,((int)(140*(1-f))<<24)|(accent&0xffffff));
        }
        float a=(float)Math.sin(.78*t),b=(float)Math.cos(.78*t);
        float e=(float)Math.sin(.49*t),f=(float)Math.cos(.49*t);
        float g=(float)Math.sin(-.62*t),h=(float)Math.cos(-.62*t);
        for(int i=0;i<180;i++){
            int j=3*i%180,k=2*i%180,m=5*i%180;
            bloom[i]=.674f+.077f*(b*sine[j]+a*cosine[j])+.027f*(f*cosine[m]-e*sine[m]);
            bend[i]=.115f*(h*sine[k]+g*cosine[k])+.046f*cosine[i];
            twist[i]=.061f*(g*sine[m]-h*cosine[m]);
        }
        p.setShader(ribbon);
        p.setStyle(Paint.Style.STROKE);
        int n=eco||compact?18:ribbons.length;
        float motion=activity*.046f+pulse*.014f;
        for(int layer=0;layer<n;layer++){
            Path trace=ribbons[layer];
            float u=2f*layer/(n-1)-1;
            float lip=(1-u*u),width=.083f*u+motion;
            trace.rewind();
            for(int i=0;i<180;i++){
                float q=r*(bloom[i]+width+bend[i]*u+twist[i]*lip);
                float x=q*cosine[i],y=q*sine[i];
                if(i==0)trace.moveTo(x,y);else trace.lineTo(x,y);
            }
            trace.close();
            if(layer==0||layer==n-1||layer==n/2){
                p.setStrokeWidth(5*d);p.setAlpha(25);c.drawPath(trace,p);
                p.setStrokeWidth(1.18f*d);p.setAlpha(232);
            }else {
                p.setStrokeWidth(.66f*d);
                p.setAlpha((int)(65+55*u*u)+(n==18?28:0));
            }
            c.drawPath(trace,p);
        }
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        if(globe)world(c,moving);
        else{
            p.setShader(orb);p.setAlpha(255);c.drawCircle(0,0,.53f*r,p);p.setShader(null);
            for(int i=0;i<BARS.length;i++){
                float x=(i-3)*.057f*r;
                float extra=(float)Math.sin(t*(working?6:2)+i*1.3);
                float y=r*BARS[i]*(1+.12f*extra+.76f*activity*(.7f+extra*.4f));
                p.setColor((0x38000000|(accent&0xffffff)));p.setStrokeWidth(r*.067f);c.drawLine(x,-y,x,y,p);
                p.setColor(i==2||i==3?0xffe9fffc:i>4?0xffc2b9ff:accent);
                p.setStrokeWidth(Math.max(d,r*.032f));c.drawLine(x,-y,x,y,p);
            }
        }
        p.setStrokeCap(Paint.Cap.BUTT);
        c.restore();
        p.setTypeface(Typeface.DEFAULT_BOLD);
        if(!compact)label(c,state,cx,getHeight()-6*d,12,accent);
        if(isShown()&&getWindowVisibility()==VISIBLE){
            if(!moving||state.equals("DURDU"))postInvalidateDelayed(5000);
            else if(eco)postInvalidateDelayed(88);
            else if(working)postInvalidateOnAnimation();
            else postInvalidateDelayed(28);
        }
    }
    private void world(Canvas c,boolean moving){
        double angle=moving?(System.currentTimeMillis()%120000)*Math.PI/60000:0;
        float f=r*.43f,cos=(float)Math.cos(angle),sin=(float)Math.sin(angle);
        p.setColor(0xff072437);c.drawCircle(0,0,f,p);
        p.setColor(0xff124356);p.setStrokeWidth(.6f*d);
        for(int i=-3;i<=3;i++){
            float edge=f*(float)Math.sqrt(1-i*i/16f);
            c.drawLine(-edge,f*i/4,edge,f*i/4,p);
        }
        for(int i=0;i<land.length;i+=eco?6:3){
            float x=land[i]*cos-land[i+2]*sin,y=land[i+1],z=land[i]*sin+land[i+2]*cos;
            if(z<0)continue;
            p.setColor(accent);
            c.drawCircle(f*(x*.94f-y*.342f),f*(x*.342f+y*.94f),d*(.65f+.4f*z),p);
        }
        ring(c,.43f,.85f,accent);
    }
}
