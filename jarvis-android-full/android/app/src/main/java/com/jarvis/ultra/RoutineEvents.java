package com.jarvis.ultra;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

/** Opt-in, foreground-only trigger observer. Event steps are read-only allowlisted. */
final class RoutineEvents {
    static final String MANUAL="manual",DAILY="daily",BATTERY="battery",WIFI="wifi",OPEN="open",BLUETOOTH="bt",LOCATION="place";
    private static final String PREF="routine_events";
    private static final Handler UI=new Handler(Looper.getMainLooper());
    private static final Map<String,Boolean> previous=new HashMap<>();
    private static Context context;
    private static long lastOpen;
    private static boolean firstFrame;
    private static final Runnable TICK=new Runnable(){public void run(){
        if(context==null)return;
        scan(context,firstFrame);firstFrame=false;
        UI.postDelayed(this,5000L);
    }};
    static void resume(Context c){
        if(context!=null)return;
        context=c.getApplicationContext();
        firstFrame=android.os.SystemClock.elapsedRealtime()-lastOpen>90000L||lastOpen==0;
        previous.clear();UI.post(TICK);
    }
    static void pause(Context ignored){context=null;previous.clear();UI.removeCallbacks(TICK);}
    static void stop(Context c){
        prefs(c).edit().putBoolean("paused",true).apply();pause(c);
    }
    static void enable(Context c){prefs(c).edit().putBoolean("paused",false).apply();resume(c);}
    static boolean paused(Context c){return prefs(c).getBoolean("paused",false);}
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREF,0);}
    static String trigger(Context c,String name){return prefs(c).getString("trigger:"+name,MANUAL);}
    static boolean save(Context c,String name,String trigger){
        try{
            if(trigger.startsWith(LOCATION+":")){
                Notes.store(c,placeSlot(name),trigger.substring(LOCATION.length()+1));
                trigger=LOCATION;
            }else if(trigger.equals(LOCATION)&&Notes.store(c,placeSlot(name),null).isEmpty())return false;
            else if(!trigger.equals(LOCATION)&&trigger(c,name).equals(LOCATION))Notes.store(c,placeSlot(name),"");
            prefs(c).edit().putString("trigger:"+name,trigger).remove("day:"+name).apply();
            previous.remove(name);return true;
        }catch(Exception e){return false;}
    }
    static void remove(Context c,String name){
        if(trigger(c,name).equals(LOCATION))try{Notes.store(c,placeSlot(name),"");}catch(Exception ignored){}
        prefs(c).edit().remove("trigger:"+name).remove("day:"+name).apply();previous.remove(name);
    }
    static boolean readOnly(String steps){
        for(String s:steps.split(";",-1))if(!s.trim().matches("saat kaç|pil durumunu söyle|depolama alanını söyle|ram durumunu söyle|bugünün tarihi"))return false;
        return true;
    }
    static String describe(String rule){
        if(rule.startsWith(DAILY+":"))return "Her gün "+rule.substring(6)+" (JARVIS açıkken)";
        if(rule.startsWith(BATTERY+":"))return "Pil %"+rule.substring(8)+" altına inince";
        if(rule.equals(WIFI))return "Wi‑Fi bağlanınca";
        if(rule.equals(OPEN))return "JARVIS öne gelince";
        if(rule.equals(BLUETOOTH))return "Bluetooth açılınca";
        if(rule.equals(LOCATION)||rule.startsWith(LOCATION+":"))return "Yaklaşık bölgeye girince";
        return "Elle başlat";
    }
    private static void scan(Context c,boolean opening){
        if(paused(c))return;
        if(opening)lastOpen=android.os.SystemClock.elapsedRealtime();
        Map<String,?> all=c.getSharedPreferences("routines",0).getAll();
        for(Map.Entry<String,?> item:all.entrySet()){
            String name=item.getKey();Object body=item.getValue();
            if(!(body instanceof String)||!readOnly((String)body))continue;
            String rule=trigger(c,name);
            boolean fire=false;
            if(rule.equals(OPEN))fire=opening;
            else if(rule.startsWith(DAILY+":")){
                String day=LocalDate.now().toString();
                if(rule.substring(6).equals(LocalTime.now().toString().substring(0,5))
                    &&!day.equals(prefs(c).getString("day:"+name,""))){
                    fire=true;prefs(c).edit().putString("day:"+name,day).apply();
                }
            }else if(rule.startsWith(BATTERY+":")||rule.equals(WIFI)||rule.equals(BLUETOOTH)||rule.equals(LOCATION)){
                Boolean now=rule.equals(WIFI)?wifi(c):rule.equals(BLUETOOTH)?bluetooth(c):rule.equals(LOCATION)?
                    inPlace(c,name):battery(c,rule.substring(8));
                if(now!=null){
                    Boolean old=previous.put(name,now);
                    fire=Boolean.FALSE.equals(old)&&now;
                }
            }
            if(fire){
                long start=android.os.SystemClock.elapsedRealtime();
                String result=Routines.run(c,"rutin "+name);
                CentersAudit.append(c,"Tetiklenen rutin",android.os.SystemClock.elapsedRealtime()-start,Routines.failed(result));
                Toast.makeText(c,result.trim(),Toast.LENGTH_LONG).show();
            }
        }
    }
    private static String placeSlot(String label)throws Exception{
        byte[] key=java.security.MessageDigest.getInstance("SHA-256").digest(label.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        StringBuilder suffix=new StringBuilder();
        for(int i=0;i<12;i++)suffix.append(String.format(java.util.Locale.ROOT,"%02x",key[i]&255));
        return "routine_place_"+suffix;
    }
    static android.location.Location currentPlace(Context c){
        if(c.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=
            android.content.pm.PackageManager.PERMISSION_GRANTED)return null;
        try{
            android.location.LocationManager manager=c.getSystemService(android.location.LocationManager.class);
            android.location.Location latest=null;
            for(String provider:new String[]{android.location.LocationManager.NETWORK_PROVIDER,"passive"}){
                android.location.Location item=manager.getLastKnownLocation(provider);
                if(item!=null&&(latest==null||latest.getElapsedRealtimeNanos()<item.getElapsedRealtimeNanos()))latest=item;
            }
            return latest!=null&&android.os.SystemClock.elapsedRealtimeNanos()-latest.getElapsedRealtimeNanos()<=120_000_000_000L?latest:null;
        }catch(Exception e){return null;}
    }
    private static Boolean inPlace(Context c,String name){
        android.location.Location now=currentPlace(c);
        if(now==null)return null;
        try{
            String[] center=Notes.store(c,placeSlot(name),null).split(",",2);
            if(center.length!=2)return null;
            float[] distance=new float[1];
            android.location.Location.distanceBetween(now.getLatitude(),now.getLongitude(),
                Double.parseDouble(center[0]),Double.parseDouble(center[1]),distance);
            return distance[0]<=3000;
        }catch(Exception e){return null;}
    }
    private static Boolean bluetooth(Context c){
        if(android.os.Build.VERSION.SDK_INT>=31&&c.checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=
            android.content.pm.PackageManager.PERMISSION_GRANTED)return null;
        try{
            android.bluetooth.BluetoothManager manager=c.getSystemService(android.bluetooth.BluetoothManager.class);
            android.bluetooth.BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
            return adapter==null?null:adapter.isEnabled();
        }catch(Exception e){return null;}
    }
    private static Boolean battery(Context c,String raw){
        try{
            int v=c.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
            return v>=0&&v<=100?v<Integer.parseInt(raw):null;
        }catch(Exception e){return null;}
    }
    private static Boolean wifi(Context c){
        try{
            ConnectivityManager net=c.getSystemService(ConnectivityManager.class);
            android.net.Network active=net.getActiveNetwork();
            NetworkCapabilities caps=active==null?null:net.getNetworkCapabilities(active);
            return caps!=null&&caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        }catch(SecurityException e){return null;}
    }
}
