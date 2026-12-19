package com.jarvis.ultra;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Full-window themed content page mounted in the activity; not a dialog. */
final class FullPanel {
    final MainActivity app;
    final Hud h;
    final LinearLayout body;
    private final FrameLayout host,layer;
    private final IdentityHashMap<View,Integer> oldAccessibility=new IdentityHashMap<>();
    private final IdentityHashMap<View,Integer> oldVisibility=new IdentityHashMap<>();
    private boolean attached;
    private FullPanel(MainActivity app,FrameLayout host,String title,String sub){
        this.app=app;this.host=host;h=new Hud(app);
        layer=new FrameLayout(app);
        layer.setTag(this);
        layer.setBackgroundColor(Hud.INK);
        layer.setClickable(true);
        if(Build.VERSION.SDK_INT>=28)layer.setAccessibilityPaneTitle(title);
        LinearLayout screen=h.stack();
        layer.addView(screen,new FrameLayout.LayoutParams(-1,-1));
        View graph=new View(app){
            final Paint line=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c){
                super.onDraw(c);
                line.setStrokeWidth(h.dp(1));line.setColor(0x281b6d90);
                for(float y=h.dp(14);y<getHeight();y+=h.dp(23))c.drawLine(0,y,getWidth(),y,line);
                for(float x=h.dp(14);x<getWidth();x+=h.dp(23))c.drawLine(x,0,x,getHeight(),line);
            }
        };
        layer.addView(graph,0,new FrameLayout.LayoutParams(-1,-1));

        LinearLayout bar=h.row();
        bar.setPadding(h.dp(11),h.dp(7),h.dp(11),h.dp(7));
        bar.setBackground(h.shape(0xff071827,0xff163749,14));
        TextView back=h.action("Geri",false,this::close);
        back.setTextSize(12);
        back.setCompoundDrawables(new Glyph(10,h.dp(15),Hud.CYAN),null,null,null);
        back.setCompoundDrawablePadding(h.dp(4));
        bar.addView(back,new LinearLayout.LayoutParams(h.dp(64),h.dp(48)));
        TextView mark=h.text("J.A.R.V.I.S.   /   ULTIMATE",12,Hud.CYAN,true);
        mark.setLetterSpacing(.1f);mark.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams markParams=new LinearLayout.LayoutParams(0,-2,1);
        markParams.leftMargin=h.dp(7);bar.addView(mark,markParams);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);
        bp.setMargins(h.dp(11),h.dp(8),h.dp(11),0);screen.addView(bar,bp);

        ScrollView scroller=new ScrollView(app);
        scroller.setFillViewport(true);
        scroller.setClipToPadding(false);
        scroller.setVerticalScrollBarEnabled(false);
        screen.addView(scroller,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout page=h.stack();page.setPadding(h.dp(15),h.dp(13),h.dp(15),h.dp(21));
        scroller.addView(page,new ScrollView.LayoutParams(-1,-2));
        LinearLayout header=h.stack();
        header.setPadding(h.dp(16),h.dp(13),h.dp(16),h.dp(14));
        GradientDrawable hero=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff0d2d43,0xff071827,0xff06101c});
        hero.setCornerRadius(h.dp(17));hero.setStroke(h.dp(1),0xff246786);
        header.setBackground(hero);
        TextView eyebrow=h.text("KOMUTA AĞI",10,Hud.CYAN,true);eyebrow.setLetterSpacing(.16f);header.addView(eyebrow);
        TextView headline=h.text(title,25,Hud.WHITE,true);
        if(Build.VERSION.SDK_INT>=28)headline.setAccessibilityHeading(true);
        header.addView(headline,h.space(5));
        if(sub!=null&&!sub.trim().isEmpty()){
            TextView description=h.text(sub,13,0xffa5cedd,false);
            description.setLineSpacing(h.dp(2),1f);header.addView(description,h.space(7));
        }
        page.addView(header);
        body=h.stack();page.addView(body,h.space(10));
        layer.setOnApplyWindowInsetsListener((v,in)->{
            int left=in.getSystemWindowInsetLeft(),top=in.getSystemWindowInsetTop(),
                right=in.getSystemWindowInsetRight(),bottom=in.getSystemWindowInsetBottom();
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets safe=in.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                android.graphics.Insets keyboard=in.getInsets(WindowInsets.Type.ime());
                left=safe.left;top=safe.top;right=safe.right;bottom=Math.max(safe.bottom,keyboard.bottom);
            }
            v.setPadding(left,top,right,bottom);
            return in;
        });
    }
    static void list(MainActivity app,String title,String sub,String[] labels,IntConsumer chosen){
        content(app,title,sub,p->{
            for(int i=0;i<labels.length;i++){
                final int index=i;
                p.action(labels[i],()->{p.close();chosen.accept(index);});
            }
        });
    }
    static void content(MainActivity app,String title,String sub,Consumer<FullPanel> build){
        if(app.isFinishing()||app.isDestroyed())return;
        View root=app.findViewById(android.R.id.content);
        if(!(root instanceof FrameLayout))return;
        FullPanel page=new FullPanel(app,(FrameLayout)root,title,sub);
        build.accept(page);
        page.attach();
    }
    TextView action(String label,Runnable selected){
        TextView v=h.action(label,false,selected);
        v.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        v.setPadding(h.dp(13),h.dp(9),h.dp(13),h.dp(9));
        v.setMinHeight(h.dp(57));v.setCompoundDrawablePadding(h.dp(10));
        v.setCompoundDrawables(new Glyph(16,h.dp(20),Hud.CYAN),null,null,null);
        body.addView(v,h.space(7));return v;
    }
    void section(String title){
        TextView section=h.text(title,12,Hud.CYAN,true);section.setLetterSpacing(.12f);
        if(Build.VERSION.SDK_INT>=28)section.setAccessibilityHeading(true);
        body.addView(section,h.space(13));
    }
    void note(String text){
        TextView view=h.text(text,13,Hud.SOFT,false);
        view.setLineSpacing(h.dp(2),1f);body.addView(view,h.space(7));
    }
    private void attach(){
        for(int i=0;i<host.getChildCount();i++){
            View under=host.getChildAt(i);
            oldAccessibility.put(under,under.getImportantForAccessibility());
            oldVisibility.put(under,under.getVisibility());
            under.setVisibility(View.INVISIBLE);
            under.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        attached=true;
        host.addView(layer,new FrameLayout.LayoutParams(-1,-1));
        layer.requestApplyInsets();
        if(!app.getSharedPreferences("appearance",0).getBoolean("reduced",false)&&android.animation.ValueAnimator.areAnimatorsEnabled()){
            body.setAlpha(.27f);body.setTranslationY(h.dp(7));
            body.animate().alpha(1f).translationY(0f).setDuration(170).start();
        }
    }
    void close(){
        if(!attached)return;
        attached=false;
        body.animate().cancel();
        View focus=layer.findFocus();
        if(focus instanceof android.widget.EditText){
            android.view.inputmethod.InputMethodManager keyboard=app.getSystemService(android.view.inputmethod.InputMethodManager.class);
            if(keyboard!=null)keyboard.hideSoftInputFromWindow(focus.getWindowToken(),0);
        }
        host.removeView(layer);
        for(Map.Entry<View,Integer> e:oldAccessibility.entrySet()){
            if(e.getKey().getParent()==host)e.getKey().setImportantForAccessibility(e.getValue());
        }
        for(Map.Entry<View,Integer> e:oldVisibility.entrySet()){
            if(e.getKey().getParent()==host)e.getKey().setVisibility(e.getValue());
        }
        oldVisibility.clear();oldAccessibility.clear();
    }
    static boolean back(MainActivity app){
        View view=app.findViewById(android.R.id.content);
        if(!(view instanceof FrameLayout))return false;
        FrameLayout host=(FrameLayout)view;
        for(int i=host.getChildCount()-1;i>=0;i--){
            Object tag=host.getChildAt(i).getTag();
            if(tag instanceof FullPanel){((FullPanel)tag).close();return true;}
        }
        return false;
    }
}

