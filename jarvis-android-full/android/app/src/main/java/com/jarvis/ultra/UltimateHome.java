package com.jarvis.ultra;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Native portrait dashboard; the transcript is an independent screen. */
final class UltimateHome extends ScrollView {
    private final Hud h;
    private final LinearLayout body;
    private final TextView state, request, reply, mode, network;
    UltimateHome(MainActivity app, View header, CoreView core, Runnable keyboard,
                 Runnable camera, Runnable analysis, Runnable history, Runnable mic) {
        super(app);
        h=new Hud(app);
        setFillViewport(true);setVerticalScrollBarEnabled(false);
        setBackgroundColor(0xff02070d);
        body=h.stack();body.setPadding(h.dp(2),0,h.dp(2),h.dp(11));addView(body);
        body.addView(header);
        LinearLayout chips=h.row();
        mode=chip("Model: Yerel");network=chip("Ağ durumu");
        h.split(chips,network,mode);body.addView(chips,h.space(4));
        core.dashboard(true);
        body.addView(core,new LinearLayout.LayoutParams(-1,h.dp(225),1));
        View wave=new View(app) {
            private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c) {
                float center=getWidth()/2f,base=getHeight()/2f;
                p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(h.dp(2));
                for(int i=-38;i<=38;i++){
                    float envelope=1-Math.abs(i)/39f;
                    float amplitude=.8f+envelope*(2.4f+4*(float)Math.pow(Math.sin(i*.47),2));
                    p.setColor((Math.round(65+190*envelope)<<24)|0x00d9ff);
                    float x=center+i*getWidth()/82f;
                    c.drawLine(x,base-h.dp(amplitude),x,base+h.dp(amplitude),p);
                }
            }
        };
        body.addView(wave,new LinearLayout.LayoutParams(-1,h.dp(18)));
        state=h.text("EMRİNİZDEYİM",24,0xffe6f7ff,true);
        state.setGravity(Gravity.CENTER);
        state.setLetterSpacing(.08f);state.setMinHeight(h.dp(33));
        state.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(state,h.space(2));
        LinearLayout latest=h.stack();latest.setPadding(h.dp(13),h.dp(10),h.dp(13),h.dp(10));
        latest.setBackground(h.shape(0xff071827,0xff1d7791,15));
        request=summary(latest,"Son komut","Henüz komut yok");
        View separator=new View(app);separator.setBackgroundColor(0xff214a61);
        LinearLayout.LayoutParams rule=new LinearLayout.LayoutParams(-1,h.dp(1));
        rule.topMargin=h.dp(7);rule.bottomMargin=h.dp(7);latest.addView(separator,rule);
        reply=summary(latest,"Son yanıt","Henüz yanıt yok");
        body.addView(latest,h.space(8));
        LinearLayout quick=h.row();
        h.split(quick,button("Klavye",15,keyboard,false),button("Kamera",21,camera,false),
            button("Ekran Analizi",13,analysis,false),button("Geçmiş",11,history,false));
        body.addView(quick,h.space(8));
        TextView m=button("Mikrofon",6,mic,true);m.setTextSize(19);m.setLetterSpacing(.03f);
        m.setMinHeight(h.dp(56));m.setCompoundDrawables(new Glyph(6,h.dp(25),0xffe6f7ff),null,null,null);
        m.setCompoundDrawablePadding(h.dp(10));m.setPadding(h.dp(18),0,h.dp(18),0);
        m.setGravity(Gravity.CENTER);m.setShadowLayer(h.dp(5),0,0,0xff0084c2);
        GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff105577,0xff072739,0xff092034});
        fill.setCornerRadius(h.dp(26));fill.setStroke(h.dp(2),0xff00d9ff);
        m.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x66a4f9ff),fill,null));
        LinearLayout.LayoutParams button=new LinearLayout.LayoutParams(-1,-2);
        button.topMargin=h.dp(10);button.leftMargin=h.dp(31);button.rightMargin=h.dp(31);
        body.addView(m,button);
        syncEnvironment();
    }
    private TextView chip(String text) {
        TextView t=h.text(text,12,0xffb4edf8,true);t.setMinHeight(h.dp(27));
        t.setGravity(Gravity.CENTER);t.setBackground(h.shape(0xff071827,0xff20536f,18));
        return t;
    }
    private TextView summary(LinearLayout owner,String title,String placeholder) {
        owner.addView(h.text(title,11,0xff9ecee2,false));
        TextView line=h.text(placeholder,15,0xffe6f7ff,true);line.setMaxLines(2);
        line.setEllipsize(android.text.TextUtils.TruncateAt.END);owner.addView(line,h.space(3));
        return line;
    }
    private TextView button(String name,int glyph,Runnable action,boolean primary) {
        TextView t=h.action(name,false,action);t.setTextSize(11);t.setMinHeight(h.dp(53));
        t.setBackground(h.tap(0xff071827,0xff20536f,11));
        if(!primary){
            t.setPadding(h.dp(2),h.dp(6),h.dp(2),h.dp(6));
            t.setCompoundDrawables(null,new Glyph(glyph,h.dp(20),0xff9be8ff),null,null);
            t.setCompoundDrawablePadding(h.dp(2));
        }
        return t;
    }
    void status(String value) { state.setText(value.equals("HAZIR")?"EMRİNİZDEYİM":value); }
    void command(String value) { request.setText(value); }
    void answer(String value) { if(!value.isEmpty())reply.setText(value); }
    void onlineModel(boolean active){mode.setText(active?"Model: Çevrimiçi":"Model: Yerel");}
    void syncEnvironment(){
        try {
            android.net.ConnectivityManager cm=getContext().getSystemService(android.net.ConnectivityManager.class);
            android.net.Network active=cm.getActiveNetwork();
            android.net.NetworkCapabilities c=active==null?null:cm.getNetworkCapabilities(active);
            network.setText(c!=null&&c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)?"Bağlantı var":"Çevrimdışı");
        } catch(RuntimeException e) { network.setText("Ağ durumu bilinmiyor"); }
    }
}
