package com.jarvis.ultra;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

/** Optional, limited display-only companion. No microphone, capture or accessibility access. */
final class CompanionOrb {
    private static CompanionOrb shown;
    private final Context app;
    private final WindowManager windows;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final WindowManager.LayoutParams placement;
    private final LinearLayout shell;
    private final CoreView orb;
    private final LinearLayout detail;
    private boolean attached,registered;
    private final BroadcastReceiver screenOff=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){close();}
    };
    static void toggle(Activity activity){
        if(shown!=null){shown.close();return;}
        if(!Settings.canDrawOverlays(activity)){
            new AlertDialog.Builder(activity).setTitle("Yüzen JARVIS küresi")
                .setMessage("Küreyi diğer uygulamaların üzerinde göstermek için Android izni gerekir. Küre ekranı okumaz ve mikrofonu açmaz. İzin verdikten sonra bu düğmeye tekrar dokun.")
                .setNegativeButton("Vazgeç",null).setPositiveButton("Android ayarları",(d,w)->{
                    try{activity.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+activity.getPackageName())));}
                    catch(Exception ignored){Toast.makeText(activity,"Üstte gösterim ayarı açılamadı.",Toast.LENGTH_SHORT).show();}
                }).show();
            return;
        }
        KeyguardManager lock=activity.getSystemService(KeyguardManager.class);
        if(lock!=null&&lock.isKeyguardLocked())return;
        try{CompanionOrb panel=new CompanionOrb(activity.getApplicationContext());panel.open();shown=panel;}
        catch(Exception e){Toast.makeText(activity,"Yüzen küre açılamadı.",Toast.LENGTH_SHORT).show();}
    }
    static boolean visible(){return shown!=null;}
    static void stop(){if(shown!=null)shown.close();}
    private CompanionOrb(Context c){
        app=c;windows=c.getSystemService(WindowManager.class);
        Hud h=new Hud(app);
        shell=h.row();shell.setGravity(Gravity.CENTER_VERTICAL);
        shell.setPadding(h.dp(4),0,h.dp(4),0);
        shell.setBackground(h.shape(0xf2071827,Hud.CYAN,28));
        orb=new CoreView(app);orb.preview(false);
        orb.motion(app.getSharedPreferences("appearance",0).getBoolean("reduced",false));
        orb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        orb.setContentDescription("JARVIS yüzen küre. Dokun: aç veya küçült. Basılı tut: kapat.");
        shell.addView(orb,new LinearLayout.LayoutParams(h.dp(48),h.dp(48)));
        detail=h.row();
        detail.addView(h.action("JARVIS’i aç",false,()->{
            close();
            try{app.startActivity(new Intent(app,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP));}
            catch(Exception ignored){}
        }));
        detail.addView(h.action("Kapat",false,this::close));
        detail.setVisibility(View.GONE);shell.addView(detail);
        placement=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT);
        placement.gravity=Gravity.TOP|Gravity.LEFT;
        placement.x=Math.max(0,app.getResources().getDisplayMetrics().widthPixels-h.dp(64));
        placement.y=h.dp(145);
        orb.setOnClickListener(v->{
            boolean expand=detail.getVisibility()!=View.VISIBLE;
            detail.setVisibility(expand?View.VISIBLE:View.GONE);
            if(expand){placement.x=Math.max(0,Math.min(placement.x,
                app.getResources().getDisplayMetrics().widthPixels-h.dp(238)));windows.updateViewLayout(shell,placement);}
        });
        orb.setOnLongClickListener(v->{close();return true;});
        orb.setOnTouchListener(new View.OnTouchListener(){
            float startX,startY;int x,y;boolean dragging;
            @Override public boolean onTouch(View v,android.view.MotionEvent event){
                switch(event.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:startX=event.getRawX();startY=event.getRawY();x=placement.x;y=placement.y;dragging=false;return false;
                    case MotionEvent.ACTION_MOVE:
                        int dx=(int)(event.getRawX()-startX),dy=(int)(event.getRawY()-startY);
                        if(Math.abs(dx)+Math.abs(dy)<h.dp(9)&&!dragging)return false;
                        dragging=true;v.setPressed(false);v.cancelLongPress();
                        placement.x=Math.max(0,Math.min(x+dx,app.getResources().getDisplayMetrics().widthPixels-shell.getWidth()));
                        placement.y=Math.max(0,Math.min(y+dy,app.getResources().getDisplayMetrics().heightPixels-shell.getHeight()-h.dp(38)));
                        if(attached)windows.updateViewLayout(shell,placement);
                        return true;
                    case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:return dragging;
                    default:return false;
                }
            }
        });
    }
    private void open(){
        try{
            windows.addView(shell,placement);attached=true;
            IntentFilter f=new IntentFilter(Intent.ACTION_SCREEN_OFF);
            if(Build.VERSION.SDK_INT>=33)app.registerReceiver(screenOff,f,Context.RECEIVER_NOT_EXPORTED);
            else app.registerReceiver(screenOff,f);
            registered=true;timer.postDelayed(this::close,15*60*1000L);
        }catch(RuntimeException e){close();throw e;}
    }
    private void close(){
        timer.removeCallbacksAndMessages(null);
        if(attached){attached=false;try{windows.removeView(shell);}catch(Exception ignored){}}
        if(registered){registered=false;try{app.unregisterReceiver(screenOff);}catch(Exception ignored){}}
        if(shown==this)shown=null;
    }
}
