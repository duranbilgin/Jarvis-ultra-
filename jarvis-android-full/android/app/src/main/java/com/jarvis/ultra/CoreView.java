package com.jarvis.ultra;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.view.View;

/** Project a rotating spherical lattice into a multilayer instrument dial. */
public final class CoreView extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wave=new Path();
    private final float d;
    private final PowerManager power;
    private float[] land=new float[0];
    private boolean globe;
    private final float[] sphere=new float[540*3];
    private final float[] sine=new float[180],cosine=new float[180];
    private String state="HAZIR",clock="",battery="";
    private int accent=0xff57e7ff;
    private float amplitude,level;
    private long change,lastSample,now;
    private boolean reduced,eco,compact,dashboard;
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
        for(int i=0;i<sphere.length/3;i++){
            double a=i*2.39996323, y=1-(2*i+1.)/(sphere.length/3), k=Math.sqrt(1-y*y);
            sphere[i*3]=(float)(k*Math.cos(a));sphere[i*3+1]=(float)y;sphere[i*3+2]=(float)(k*Math.sin(a));
        }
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
    void observe(java.util.function.Consumer<String> onChange){
        observer=observer==null?onChange:observer.andThen(onChange);onChange.accept(state);
    }
    void dashboard(boolean enabled){dashboard=enabled;invalidate();}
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
            case "DİNLİYOR":accent=0xff00ffaa;break;
            case "KONUŞUYOR":accent=0xff39a6ff;break;
            case "DÜŞÜNÜYOR":case "ÇÖZÜMLÜYOR":accent=0xffa855f7;break;
            case "HATA":case "DURDU":accent=0xffff334f;break;
            case "UYKU MODU":accent=0xff22539b;break;
            case "GÜNCELLENİYOR":accent=0xffe6f7ff;break;
            case "HAZIR":accent=getContext().getSharedPreferences("appearance",0).getInt("accent",0xff00d9ff);break;
            default:accent=0xffffaa00;
        }
        setContentDescription("JARVIS • "+state);
        invalidate();
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        r=Math.max(1,Math.min(w*(dashboard?.47f:.32f),(h-((compact||dashboard)?0:24*d))*.46f));
        halo=new RadialGradient(0,0,r*1.36f,new int[]{0x995adfff,0x382b90ff,0x170ea1ee,0x000050ff},
                new float[]{0,.35f,.68f,1},Shader.TileMode.CLAMP);
        orb=new RadialGradient(-.05f*r,-.08f*r,.45f*r,
                new int[]{0xffffffff,0xffa0ffff,0xf314cce7,0x92104cac,0xc006224d},
                new float[]{0,.075f,.25f,.64f,1},Shader.TileMode.CLAMP);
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
        float speed=state.equals("UYKU MODU")?.26f:state.equals("DÜŞÜNÜYOR")?1.75f:state.equals("HAZIR")?.62f:1f;
        float t=moving?(now%360000L)/1000f*speed:0;
        amplitude+=(level-amplitude)*.25f;
        level*=.95f;
        float pulse=moving?(float)Math.sin(t*2.2f):0;
        if(state.equals("HATA")&&moving)accent=(pulse>0?0xffff334f:0xff9c3349);
        float activity=state.equals("DİNLİYOR")?amplitude:working?.44f+.22f*pulse:.11f;
        float cx=getWidth()/2f,cy=(getHeight()-((compact||dashboard)?0:24*d))/2;
        c.save();c.translate(cx,cy);
        p.setStyle(Paint.Style.FILL);p.setShader(halo);p.setAlpha(210+(int)(30*pulse));
        c.drawCircle(0,0,r*1.35f,p);p.setShader(null);
        if(!compact&&!dashboard&&cx-r>61*d&&r>54*d){
            for(int side=-1;side<=1;side+=2){
                float mid=side*(cx+r)/2;
                p.setTypeface(Typeface.MONOSPACE);
                label(c,side<0?"PİL":"SAAT",mid,-5*d,9,0xff6dabc8);
                label(c,side<0?battery:clock,mid,11*d,13,0xffdcfaff);
                p.setStrokeWidth(d);
                for(int i=0;i<12;i++){
                    float x=mid+(i-5.5f)*3.2f*d;
                    p.setColor(i%3==0?0xff4ddfff:0xff1c566f);
                    c.drawLine(x,19*d,x,(i%3==0?24:22)*d,p);
                }
            }
        }
        ring(c,.93f,.8f,0xff246889);ring(c,.79f,1,0xff20536f);
        ring(c,.66f,.7f,0xff358aa7);ring(c,.47f,.7f,0xff2bcddd);
        for(int i=0;i<180;i++){
            float len=i%15==0?1.045f:i%5==0?1.01f:.983f;
            p.setColor(i%15==0?accent:i%5==0?0xff46aeca:0xff215372);
            p.setStrokeWidth(d*(i%15==0?1.5f:.65f));
            c.drawLine(.955f*r*cosine[i],.955f*r*sine[i],r*len*cosine[i],r*len*sine[i],p);
        }
        arcs(c,.876f,10*t,3,85,4,0x5027a4cd);
        arcs(c,.876f,10*t,3,25,3,accent);
        arcs(c,.823f,-16*t,4,57,1,0xff7bddff);
        arcs(c,.72f,22*t,18,13,2,0xff2084ae);
        arcs(c,.71f,22*t,3,23,2,0xffa0ffff);
        arcs(c,.50f,-38*t,6,39,1.5f,accent);
        if(moving&&now-change<1100){
            float f=(now-change)/1100f;
            ring(c,.35f+f*.7f,1.2f,((int)(175*(1-f))<<24)|(accent&0xffffff));
        }
        for(int band=0;band<3;band++){
            wave.rewind();
            for(int i=0;i<180;i++){
                float q=r*(.588f+.012f*band+(.02f+activity*.078f)*(float)Math.sin(i*Math.PI/15+t*3+band*1.9f));
                if(i==0)wave.moveTo(q,0);else wave.lineTo(q*cosine[i],q*sine[i]);
            }
            wave.close();
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.85f*d);
            p.setColor((band==0?0xd0000000:0x57000000)|(accent&0xffffff));c.drawPath(wave,p);
        }
        float f=(dashboard?.76f:.393f)+.012f*pulse+.037f*activity;
        p.setStyle(Paint.Style.FILL);p.setShader(orb);p.setAlpha(255);
        c.drawCircle(0,0,r*f,p);p.setShader(null);
        float[] nodes=globe?land:sphere;
        double angle=t*.84;
        if(globe){
            angle=moving?(System.currentTimeMillis()%120000)*Math.PI/60000:0;
            f=dashboard?.76f:.53f;
            p.setColor(0xff061f37);c.drawCircle(0,0,r*f,p);
            p.setColor(0xff153e59);p.setStrokeWidth(.6f*d);
            for(int i=-3;i<=3;i++){
                float edge=r*f*(float)Math.sqrt(1-i*i/16f);
                c.drawLine(-edge,r*f*i/4,edge,r*f*i/4,p);
            }
        }
        float cos=(float)Math.cos(angle),sin=(float)Math.sin(angle);
        for(int i=0;i<nodes.length;i+=eco?6:3){
            float x=nodes[i]*cos-nodes[i+2]*sin,y=nodes[i+1],z=nodes[i]*sin+nodes[i+2]*cos;
            if(globe&&z<0)continue;
            p.setColor(globe?accent:((int)(140+110*z)<<24)|(z>0?0xc4ffff:0x408ac9));
            c.drawCircle(r*f*(x*.94f-y*.342f),r*f*(x*.342f+y*.94f),d*(.65f+.4f*z),p);
        }
        ring(c,f,1,accent);
        for(int i=0;i<3;i++){
            c.save();c.rotate(t*(i%2==0?16:-18)+i*60);
            p.setStrokeWidth(.8f*d);p.setColor(0xb5bdffff);
            float orbit=r*(dashboard?.95f:.51f);
            c.drawOval(-orbit,-orbit*.35f,orbit,orbit*.35f,p);
            p.setStyle(Paint.Style.FILL);c.drawCircle(orbit,0,1.7f*d,p);
            p.setStyle(Paint.Style.STROKE);c.restore();
        }
        c.restore();
        p.setTypeface(Typeface.DEFAULT_BOLD);
        if(!compact&&!dashboard)label(c,state,cx,getHeight()-6*d,12,accent);
        if(isShown()&&getWindowVisibility()==VISIBLE)
            postInvalidateDelayed(!moving?5000:eco?92:working?16:32);
    }
}
