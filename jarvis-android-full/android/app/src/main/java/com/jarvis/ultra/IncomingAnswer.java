package com.jarvis.ultra;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;
import android.telecom.TelecomManager;
import android.telephony.TelephonyManager;
import android.widget.Toast;

/** Explicit opt-in, unlocked-device carrier call answering. Does not read caller identity. */
public final class IncomingAnswer extends BroadcastReceiver {
    private static final String PREFERENCES="phone_options", ENABLED="answer_carrier_unlocked";
    public static final int PERMISSION_REQUEST=714;
    private static final String[] PERMISSIONS={Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.ANSWER_PHONE_CALLS};

    private static boolean permitted(Context app){
        return Build.VERSION.SDK_INT>=26 &&
            app.checkSelfPermission(PERMISSIONS[0])==PackageManager.PERMISSION_GRANTED &&
            app.checkSelfPermission(PERMISSIONS[1])==PackageManager.PERMISSION_GRANTED;
    }
    static boolean enabled(Context context){
        return context.getSharedPreferences(PREFERENCES,Context.MODE_PRIVATE).getBoolean(ENABLED,false);
    }
    private static void save(Context context,boolean enabled){
        context.getSharedPreferences(PREFERENCES,Context.MODE_PRIVATE).edit().putBoolean(ENABLED,enabled).apply();
    }
    static void disable(Context c){save(c,false);}
    static void configure(Activity a){
        boolean on=enabled(a)&&permitted(a);
        if(!on)save(a,false);
        new AlertDialog.Builder(a).setTitle("Gelen aramayı otomatik yanıtla")
          .setMessage((on?"Açık":"Kapalı")+". Ekran açık ve kilit çözülmüşken normal telefon aramaları otomatik yanıtlanır. Bu sırada karşı taraf ortam sesini duyabilir. WhatsApp ve diğer uygulama aramaları desteklenmez. Arayan bilgisi okunmaz veya kaydedilmez. Cihaz bu işlemi desteklemeyebilir.")
          .setNegativeButton("Vazgeç",null).setPositiveButton(on?"Kapat":"Aç",(dialog,which)->{
              if(on){save(a,false);return;}
              if(Build.VERSION.SDK_INT<26){Toast.makeText(a,"Bu Android sürümü desteklemiyor.",Toast.LENGTH_SHORT).show();return;}
              if(!permitted(a)){a.requestPermissions(PERMISSIONS,PERMISSION_REQUEST);
                  Toast.makeText(a,"İzinlerden sonra bu menüden tekrar aç.",Toast.LENGTH_LONG).show();return;}
              save(a,true);
          }).show();
    }
    @Override public void onReceive(Context context,Intent intent){
        if(intent==null||!TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())
            ||!TelephonyManager.EXTRA_STATE_RINGING.equals(intent.getStringExtra(TelephonyManager.EXTRA_STATE))
            ||!enabled(context)||!permitted(context))return;
        try {
            PowerManager power=context.getSystemService(PowerManager.class);
            KeyguardManager keyguard=context.getSystemService(KeyguardManager.class);
            TelecomManager telecom=context.getSystemService(TelecomManager.class);
            TelephonyManager telephony=context.getSystemService(TelephonyManager.class);
            if(power==null||!power.isInteractive()||keyguard==null||keyguard.isDeviceLocked()
                ||keyguard.isKeyguardLocked()||telecom==null||telephony==null||
                telephony.getCallState()!=TelephonyManager.CALL_STATE_RINGING)return;
            telecom.acceptRingingCall();
        } catch(RuntimeException ignored) {
            // No callers, phone numbers, or call states are logged.
        }
    }
}
