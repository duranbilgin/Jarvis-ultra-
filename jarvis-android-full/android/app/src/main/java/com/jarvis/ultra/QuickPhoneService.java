package com.jarvis.ultra;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothAdapter;
import android.content.*;
import android.content.pm.ApplicationInfo;
import android.location.LocationManager;
import android.net.wifi.WifiManager;
import android.os.*;
import android.telephony.*;
import android.view.accessibility.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Explicit one-shot interaction with an unlocked device's own Android Quick Settings. */
public final class QuickPhoneService extends AccessibilityService {
    private static QuickPhoneService active;
    private static final int UNKNOWN=0, OFF=1, ON=2, CHANGING=3;
    private final Handler main=new Handler(Looper.getMainLooper());
    private QuickRequest waiting;
    private Consumer<String> response;
    private boolean openedInternet,clicked,sawSystem;
    private long endAt, allowAfter;
    private final Runnable pulse=this::step;

    static boolean available(){return active!=null;}
    static void abort(){if(active!=null)active.finish(null,false);}
    static void perform(Context context,QuickRequest request,Consumer<String> callback){
        int state=state(context,request.kind);
        if(request.goal==QuickRequest.Goal.STATE){
            callback.accept(label(request.kind,state));return;
        }
        if(state==wanted(request)){callback.accept(label(request.kind,state));return;}
        if(state==UNKNOWN){
            callback.accept(request.kind.title+" durumu okunamadı. "+(request.kind==QuickRequest.Kind.BT?
                "Yakındaki cihaz izni gerekebilir. ":"")+"Ayarlar açılmadı.");return;
        }
        QuickPhoneService service=active;
        if(service==null){callback.accept("JARVIS Hızlı Kontroller erişimi kapalı. Tek seferlik izni İzin Rehberi’nden açabilirsin. Ayarlar açılmadı.");return;}
        service.begin(request,callback);
    }
    private static int wanted(QuickRequest request){return request.goal==QuickRequest.Goal.ON?ON:OFF;}
    static String statusTag(Context c,QuickRequest.Kind k){
        int status=state(c,k);
        return status==ON?"Açık":status==OFF?"Kapalı":status==CHANGING?"Değişiyor":"Durum yok";
    }
    private static String label(QuickRequest.Kind k,int state){
        return k.title+(state==ON?" açık.":state==OFF?" kapalı.":state==CHANGING?" değişiyor.":" durumu okunamadı.");
    }
    @SuppressWarnings("deprecation") private static int state(Context c,QuickRequest.Kind kind){
        try{
            switch(kind){
                case WIFI:
                    WifiManager wifi=c.getApplicationContext().getSystemService(WifiManager.class);
                    if(wifi==null)return UNKNOWN;
                    int ws=wifi.getWifiState();
                    return ws==WifiManager.WIFI_STATE_ENABLED?ON:ws==WifiManager.WIFI_STATE_DISABLED?OFF:
                        ws==WifiManager.WIFI_STATE_ENABLING||ws==WifiManager.WIFI_STATE_DISABLING?CHANGING:UNKNOWN;
                case BT:
                    BluetoothManager m=c.getSystemService(BluetoothManager.class);
                    BluetoothAdapter a=m==null?null:m.getAdapter();
                    if(a==null)return UNKNOWN;
                    int bs=a.getState();
                    return bs==BluetoothAdapter.STATE_ON?ON:bs==BluetoothAdapter.STATE_OFF?OFF:
                        bs==BluetoothAdapter.STATE_TURNING_ON||bs==BluetoothAdapter.STATE_TURNING_OFF?CHANGING:UNKNOWN;
                case DATA:
                    int sub=SubscriptionManager.getDefaultDataSubscriptionId();
                    if(!SubscriptionManager.isValidSubscriptionId(sub))return UNKNOWN;
                    TelephonyManager tel=c.getSystemService(TelephonyManager.class);
                    return tel==null?UNKNOWN:tel.createForSubscriptionId(sub).isDataEnabled()?ON:OFF;
                default:
                    LocationManager l=c.getSystemService(LocationManager.class);
                    if(l==null)return UNKNOWN;
                    if(Build.VERSION.SDK_INT>=28)return l.isLocationEnabled()?ON:OFF;
                    return l.isProviderEnabled(LocationManager.GPS_PROVIDER)||l.isProviderEnabled(LocationManager.NETWORK_PROVIDER)?ON:OFF;
            }
        }catch(RuntimeException e){return UNKNOWN;}
    }
    @Override protected void onServiceConnected(){super.onServiceConnected();active=this;}
    @Override public void onAccessibilityEvent(AccessibilityEvent event){}
    @Override public void onInterrupt(){finish(null,false);}
    @Override public void onDestroy(){finish(null,false);if(active==this)active=null;super.onDestroy();}
    private boolean unlocked(){
        KeyguardManager lock=getSystemService(KeyguardManager.class);
        PowerManager power=getSystemService(PowerManager.class);
        return lock!=null&&!lock.isKeyguardLocked()&&power!=null&&power.isInteractive();
    }
    private void begin(QuickRequest request,Consumer<String> callback){
        if(waiting!=null){callback.accept("Önce devam eden telefon işleminin bitmesini bekle.");return;}
        if(!unlocked()){callback.accept("Bu kontrol için ekranı açıp kilidi çöz.");return;}
        waiting=request;response=callback;
        openedInternet=clicked=sawSystem=false;
        long now=SystemClock.uptimeMillis();endAt=now+6500;allowAfter=now+500;
        if(!performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)){
            finish("Kontrol Merkezi açılamadı. Ayarlar açılmadı.",false);return;
        }
        main.postDelayed(pulse,400);
    }
    private static boolean isSystemUi(CharSequence name){
        if(name==null)return false;
        return java.util.Arrays.asList("com.android.systemui","miui.systemui.plugin","com.miui.systemui","com.miui.systemui.plugin")
             .contains(name.toString());
    }
    private boolean trustedUi(AccessibilityNodeInfo root){
        if(root==null||!isSystemUi(root.getPackageName()))return false;
        try{
            int flags=getPackageManager().getApplicationInfo(root.getPackageName().toString(),0).flags;
            return (flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;
        }catch(Exception ignored){return false;}
    }
    private static String id(AccessibilityNodeInfo node){
        String value=node.getViewIdResourceName();
        return value==null?"":value.toLowerCase(java.util.Locale.ROOT);
    }
    private static boolean quickAnchor(AccessibilityNodeInfo node){
        String id=id(node);
        return id.matches(".*(?:qs_tile|qstile|tile_(?:label|icon|view)|quick_qs|qs_panel|quick_settings|expanded_qs|control_center|internet_dialog|wifi_(?:switch|toggle)|bluetooth_(?:switch|toggle)|mobile_data_(?:switch|toggle)|location_(?:switch|toggle)).*");
    }
    private static boolean strong(AccessibilityNodeInfo node){
        return quickAnchor(node)||(node.isCheckable()&&"android.widget.Switch".contentEquals(
            node.getClassName()==null?"":node.getClassName()));
    }
    private static AccessibilityNodeInfo target(AccessibilityNodeInfo label, boolean panel){
        AccessibilityNodeInfo n=label;
        boolean trusted=strong(label);
        for(int depth=0;n!=null&&depth<=3;depth++,n=n.getParent()){
            trusted|=strong(n);
            if(trusted&&panel&&n.isClickable()&&n.isEnabled()&&n.isVisibleToUser()&&isSystemUi(n.getPackageName())&&
                !id(n).matches(".*(?:settings_button|edit_button|gear|settings_icon).*"))return n;
        }
        return null;
    }
    private static List<AccessibilityNodeInfo> scan(AccessibilityNodeInfo root){
        List<AccessibilityNodeInfo> nodes=new ArrayList<>();nodes.add(root);
        for(int n=0;n<nodes.size()&&nodes.size()<280;n++){
            AccessibilityNodeInfo node=nodes.get(n);
            for(int i=0;i<node.getChildCount()&&nodes.size()<280;i++){
                AccessibilityNodeInfo child=node.getChild(i);if(child!=null)nodes.add(child);
            }
        }
        return nodes;
    }
    private AccessibilityNodeInfo candidate(List<AccessibilityNodeInfo> nodes,boolean internet){
        boolean panel=false;
        for(AccessibilityNodeInfo node:nodes)if(quickAnchor(node)){panel=true;break;}
        if(!panel)return null;
        AccessibilityNodeInfo chosen=null;
        for(AccessibilityNodeInfo n:nodes){
            if(!isSystemUi(n.getPackageName())||!n.isVisibleToUser())continue;
            boolean label=internet?QuickRequest.internet(n.getText())||QuickRequest.internet(n.getContentDescription()):
                QuickRequest.matches(waiting.kind,n.getText())||QuickRequest.matches(waiting.kind,n.getContentDescription());
            String rid=id(n);
            // Some Android Internet panels put the accessible label beside, rather than on, its switch.
            boolean dedicated=!internet&&openedInternet&&n.isCheckable()&&(
                waiting.kind==QuickRequest.Kind.WIFI&&rid.matches(".*/wifi_(?:toggle|switch)")||
                waiting.kind==QuickRequest.Kind.DATA&&rid.matches(".*/mobile_data_(?:toggle|switch)"));
            if(!label&&!dedicated)continue;
            AccessibilityNodeInfo possible=target(n,true);
            if(possible==null)continue;
            if(chosen!=null&&!chosen.equals(possible))return null;
            chosen=possible;
        }
        return chosen;
    }
    private void step(){
        if(waiting==null)return;
        if(!unlocked()){finish("Telefon kilitlendi; işlem durduruldu.",false);return;}
        long now=SystemClock.uptimeMillis();int s=state(this,waiting.kind);
        if(s==wanted(waiting)){finish(label(waiting.kind,s),true);return;}
        if(now>=endAt||s==UNKNOWN){finish(waiting.kind.title+" değişikliği doğrulanamadı. Ayarlar açılmadı.",true);return;}
        try{
            AccessibilityNodeInfo root=getRootInActiveWindow();
            if(trustedUi(root)){
                sawSystem=true;
                if(!clicked&&s!=CHANGING&&now>=allowAfter){
                    List<AccessibilityNodeInfo> nodes=scan(root);
                    AccessibilityNodeInfo toggle=candidate(nodes,false);
                    if(toggle!=null){
                        clicked=toggle.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                        if(!clicked){finish(waiting.kind.title+" düğmesi işlemi kabul etmedi.",true);return;}
                    }else if((waiting.kind==QuickRequest.Kind.WIFI||waiting.kind==QuickRequest.Kind.DATA)&&!openedInternet){
                        AccessibilityNodeInfo internet=candidate(nodes,true);
                        if(internet!=null){
                            openedInternet=internet.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                            if(openedInternet)allowAfter=now+600;
                        }
                    }
                }
            }else if(sawSystem){finish("Kontrol Merkezi kapandı; işlem doğrulanmadı.",false);return;}
        }catch(RuntimeException e){finish(waiting.kind.title+" doğrulanamadı. Ayarlar açılmadı.",false);return;}
        main.postDelayed(pulse,220);
    }
    private void finish(String detail,boolean close){
        if(waiting==null)return;
        waiting=null;main.removeCallbacks(pulse);
        Consumer<String> callback=response;response=null;
        if(close&&sawSystem&&unlocked()&&trustedUi(getRootInActiveWindow()))performGlobalAction(GLOBAL_ACTION_BACK);
        if(callback!=null&&detail!=null)callback.accept(detail);
    }
}
