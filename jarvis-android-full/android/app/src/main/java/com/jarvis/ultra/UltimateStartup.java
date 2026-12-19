package com.jarvis.ultra;

import android.app.Activity;
import android.app.Dialog;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** A visual startup sequence, showing only checks we can actually verify. */
final class UltimateStartup {
    static void show(Activity app, java.util.function.BooleanSupplier speechReady, java.util.function.Consumer<String> greet) {
        if (app.isFinishing() || app.isDestroyed()) return;
        Dialog overlay = new Dialog(app, android.R.style.Theme_Material_NoActionBar);
        Hud h = new Hud(app);
        LinearLayout screen = h.stack();
        screen.setGravity(Gravity.CENTER);
        screen.setBackgroundColor(0xff02070d);
        screen.setPadding(h.dp(24), h.dp(26), h.dp(24), h.dp(20));
        TextView title = h.text("J.A.R.V.I.S.", 30, 0xffe6f7ff, true);
        title.setLetterSpacing(.10f); title.setGravity(Gravity.CENTER);
        screen.addView(title);
        TextView sub = h.text("GELİŞMİŞ YAPAY ZEKÂ SİSTEMİ", 11, 0xff9bdff2, true);
        sub.setGravity(Gravity.CENTER); sub.setLetterSpacing(.09f);
        screen.addView(sub, h.space(8));
        CoreView core = new CoreView(app);
        core.preview(false);
        core.setAlpha(0f); core.setScaleX(.1f); core.setScaleY(.1f);
        screen.addView(core, new LinearLayout.LayoutParams(-1,h.dp(180)));
        TextView[] rows = new TextView[6];
        for (int i=0; i<rows.length; i++) {
            rows[i]=h.text("",14,0xffe6f7ff,false);
            rows[i].setGravity(Gravity.CENTER);
            rows[i].setMinHeight(h.dp(23));
            screen.addView(rows[i],h.space(5));
        }
        ProgressBar progress = new ProgressBar(app,null,android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff00d9ff));
        screen.addView(progress,h.space(15));
        TextView status=h.text("BAŞLATILIYOR",17,0xff00d9ff,true);
        status.setGravity(Gravity.CENTER);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        screen.addView(status,h.space(12));
        screen.addView(h.action("Geç",false,overlay::dismiss),h.space(16));
        overlay.setContentView(screen);
        overlay.show();
        overlay.getWindow().setStatusBarColor(0xff02070d);
        overlay.getWindow().setNavigationBarColor(0xff02070d);
        core.animate().alpha(1).scaleX(1).scaleY(1).setDuration(580).start();
        Handler handler=new Handler(Looper.getMainLooper());
        Runnable first=()->{ if(!overlay.isShowing())return;
            rows[0].setText(Embedded.installed(app)?"Yapay zekâ çekirdeği · Model hazır":"Yapay zekâ çekirdeği · Yerel model isteğe bağlı"); progress.setProgress(20);
        };
        Runnable second=()->{ if(!overlay.isShowing())return;
            boolean mic=app.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
            rows[1].setText(mic?"Mikrofon · İzin verildi":"Mikrofon · İzin gerekli");
            progress.setProgress(40);
            rows[2].setText(app.getNoBackupFilesDir().canWrite()?"Hafıza bağlantısı · Yerel alan hazır":"Hafıza bağlantısı · Erişim yok");
        };
        Runnable last=()->{ if(!overlay.isShowing())return;
            rows[3].setText(speechReady.getAsBoolean()?"Türkçe ses motoru · Hazır":"Türkçe ses motoru · Henüz hazır değil");
            rows[4].setText(ScreenControlService.available()?"Telefon kontrolü · Ekran izni etkin":"Telefon kontrolü · Bazı işlemler izin gerektirir");
            rows[5].setText("Bağlantı · "+DeviceDashboard.link(app)[1]);
            progress.setProgress(100);
            status.setText("JARVIS HAZIR  ·  %100");
        };
        Runnable finish=()->{if(overlay.isShowing()){overlay.dismiss();if(speechReady.getAsBoolean())greet.accept("JARVIS hazır. Emrinizdeyim, efendim.");}};
        overlay.setOnDismissListener(d->{
            handler.removeCallbacks(first);handler.removeCallbacks(second);
            handler.removeCallbacks(last);handler.removeCallbacks(finish);
        });
        handler.postDelayed(first,310);handler.postDelayed(second,640);
        handler.postDelayed(last,1100);handler.postDelayed(finish,1950);
    }
}
