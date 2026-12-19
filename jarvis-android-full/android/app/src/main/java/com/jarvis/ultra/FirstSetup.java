package com.jarvis.ultra;

import android.Manifest;
import android.app.*;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.accessibility.AccessibilityManager;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;

/** All permission entry points start here. Only the person can grant an Android permission. */
final class FirstSetup {
    private static final String SEEN="permission_welcome_072";
    private static final String ASKED="onboarding_permission_asked_";
    private static final int REQUEST=2267;
    private static final Map<Activity,Session> open=new WeakHashMap<>();
    private FirstSetup(){}

    static boolean needed(Activity app){return !app.getPreferences(0).getBoolean(SEEN,false);}
    static void initial(Activity app,Runnable whenFinished){launch(app,whenFinished);}
    static void show(Activity app){launch(app,null);}
    private static void launch(Activity app,Runnable done){
        if(app.isFinishing()||app.isDestroyed()||open.containsKey(app))return;
        Session session=new Session(app,done);
        open.put(app,session);
        session.show();
    }
    static void refresh(Activity app){Session s=open.get(app);if(s!=null)s.refresh();}
    static boolean permissionResult(Activity app,int request){
        if(request!=REQUEST)return false;
        Session s=open.get(app);if(s!=null)s.afterPermission();
        return true;
    }
    static void dispose(Activity app){
        Session s=open.remove(app);if(s!=null){s.destroyed=true;if(s.dialog!=null)s.dialog.dismiss();}
    }
    private static final class Basic {
        final String name,hint;
        final String[] permissions;
        TextView status;
        Basic(String name,String hint,String... permissions){this.name=name;this.hint=hint;this.permissions=permissions;}
    }
    private static final class Special {
        final String name,hint;
        final BooleanSupplier enabled;
        final Intent settings;
        TextView status;
        Special(String name,String hint,BooleanSupplier enabled,Intent settings){
            this.name=name;this.hint=hint;this.enabled=enabled;this.settings=settings;
        }
    }
    private static final class Session {
        final Activity app;
        final Runnable whenFinished;
        final Hud h;
        final Handler ui=new Handler(Looper.getMainLooper());
        final List<Basic> basic=new ArrayList<>();
        final List<Special> special=new ArrayList<>();
        Dialog dialog;
        PermissionQueue pending;
        boolean requesting,destroyed;
        TextView tally,begin;

        Session(Activity a,Runnable done){
            app=a;whenFinished=done;h=new Hud(a);
            basic.add(new Basic("Mikrofon","Sesli komut ve uyandırma.",Manifest.permission.RECORD_AUDIO));
            basic.add(new Basic("Kamera","Kamera, tarama ve fener.",Manifest.permission.CAMERA));
            basic.add(new Basic("Kişiler","Rehberde isme veya numaraya göre arama.",Manifest.permission.READ_CONTACTS));
            basic.add(new Basic("Doğrudan arama","Komutla normal telefon araması başlatır.",Manifest.permission.CALL_PHONE));
            basic.add(new Basic("Gelen aramayı yanıtlama","İzin vermek otomatik yanıtlama özelliğini açmaz.",
                Manifest.permission.READ_PHONE_STATE,Manifest.permission.ANSWER_PHONE_CALLS));
            if(Build.VERSION.SDK_INT>=33)basic.add(new Basic("Bildirim gönderme","Hatırlatma ve dinlemeyi durdurma bildirimi.",Manifest.permission.POST_NOTIFICATIONS));
            basic.add(new Basic("Yaklaşık konum","İstersen yerel bölge rutinleri için.",Manifest.permission.ACCESS_COARSE_LOCATION));
            if(Build.VERSION.SDK_INT>=31)basic.add(new Basic("Bluetooth","Yakındaki Bluetooth cihazları ve bağlantı kontrolleri.",Manifest.permission.BLUETOOTH_CONNECT));
            special.add(new Special("JARVIS Hızlı Kontroller","Wi‑Fi, Bluetooth, mobil veri ve konum için Kontrol Merkezi düğmeleri.",
                ()->accessibility(QuickPhoneService.class),new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
            special.add(new Special("JARVIS ekran kontrolü","Reels kaydırma ve sistem gezinmesi için ayrı erişim.",
                ()->accessibility(ScreenControlService.class),new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
            special.add(new Special("Bildirim okuma ve yanıtlama","Bildirim metni ve desteklenen hızlı yanıtlar.",
                this::notificationReader,new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
            if(Build.VERSION.SDK_INT<33)special.add(new Special("Bildirim gönderme","Hatırlatma ve dinlemeyi durdurma bildirimi.",
                ()->app.getSystemService(NotificationManager.class).areNotificationsEnabled(),
                new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,app.getPackageName())));
            special.add(new Special("Diğer uygulamaların üzerinde","Yalnızca yüzen JARVIS göstergesini kullanmak istersen.",
                ()->Settings.canDrawOverlays(app),new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,packageUri())));
            special.add(new Special("Telefon parlaklığı","Telefon genelinde parlaklık. JARVIS ekranına özel ayar bu izni istemez.",
                ()->Settings.System.canWrite(app),new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,packageUri())));
            special.add(new Special("Sessiz mod ve zil","Gerekiyorsa Rahatsız Etmeyin erişimini aç.",
                ()->app.getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted(),new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)));
            special.add(new Special("Pil kısıtlaması","Yalnızca arka plan dinlemesi kesiliyorsa. Pil tüketimini artırabilir.",
                ()->app.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(app.getPackageName()),
                new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));
        }

        void show(){
            dialog=new Dialog(app,android.R.style.Theme_Material_NoActionBar);
            dialog.setTitle("JARVIS • İzin merkezi");
            LinearLayout root=h.stack();root.setBackgroundColor(Hud.INK);
            root.setOnApplyWindowInsetsListener((v,in)->{
                int top=in.getSystemWindowInsetTop(),bottom=in.getSystemWindowInsetBottom();
                v.setPadding(in.getSystemWindowInsetLeft(),top,in.getSystemWindowInsetRight(),bottom);return in;
            });
            LinearLayout banner=h.stack();banner.setPadding(h.dp(18),h.dp(8),h.dp(18),h.dp(12));
            banner.addView(h.text("J.A.R.V.I.S.  /  İLK KURULUM",11,Hud.CYAN,true),h.space(8));
            banner.addView(h.text("İzin merkezi",26,Hud.WHITE,true));
            tally=h.text("",13,Hud.SOFT,false);banner.addView(tally,h.space(6));root.addView(banner);
            ScrollView scrolling=new ScrollView(app);scrolling.setFillViewport(true);
            LinearLayout rows=h.stack();rows.setPadding(h.dp(15),0,h.dp(15),h.dp(12));scrolling.addView(rows);
            root.addView(scrolling,new LinearLayout.LayoutParams(-1,0,1));
            begin=h.action("Temel izinleri sırayla ver",true,this::start);
            begin.setMinimumHeight(h.dp(48));rows.addView(begin,h.space(6));
            TextView support=h.text("Her Android penceresinde seçimi sen yaparsın. İstemediğin izni atlayabilirsin.",12,Hud.SOFT,false);
            rows.addView(support,h.space(5));
            section(rows,"01  /  TEMEL İZİNLER");
            for(Basic b:basic)b.status=row(rows,b.name,b.hint,()->one(b));
            section(rows,"02  /  ÖZEL ERİŞİMLER");
            for(Special s:special)s.status=row(rows,s.name,s.hint,()->openSpecial(s));
            section(rows,"03  /  İŞLEM SIRASINDA");
            TextView notices=h.text("Ekran yakalama: Android her yakalamadan önce onay ister.\n\nDosya, takvim ve alarm: İlk kurulumda genel erişim verilmez; işlem sırasında Android seçicisi veya ilgili uygulama açılır.\n\nHyperOS: Dinleme kesilirse telefonun otomatik başlatma ve pil ayarlarını kontrol edebilirsin.",12,Hud.SOFT,false);
            rows.addView(notices,h.space(7));
            LinearLayout footer=h.row();footer.setPadding(h.dp(15),h.dp(5),h.dp(15),h.dp(10));
            h.split(footer,h.action("Şimdilik geç",false,()->dialog.dismiss()),h.action("JARVIS’e devam et",true,()->dialog.dismiss()));
            root.addView(footer);
            dialog.setContentView(root);
            dialog.setOnDismissListener(ignored->finish());
            dialog.show();
            Window w=dialog.getWindow();
            if(w!=null){
                w.setLayout(-1,-1);w.setStatusBarColor(Hud.INK);w.setNavigationBarColor(Hud.INK);
                w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
            }
            refresh();
        }
        private void section(LinearLayout to,String title){to.addView(h.text(title,11,Hud.CYAN,true),h.space(15));}
        private TextView row(LinearLayout to,String title,String hint,Runnable run){
            LinearLayout stack=h.stack();
            stack.setPadding(h.dp(11),h.dp(10),h.dp(11),h.dp(10));
            stack.setClickable(true);stack.setFocusable(true);
            stack.setBackground(h.tap(Hud.PANEL,Hud.EDGE,13));
            LinearLayout head=h.row();head.setGravity(Gravity.CENTER_VERTICAL);
            TextView name=h.text(title,14,Hud.WHITE,true);
            head.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            TextView state=h.text("",11,Hud.MINT,true);head.addView(state);
            stack.addView(head);
            stack.addView(h.text(hint,12,Hud.SOFT,false),h.space(4));
            stack.setOnClickListener(v->{if(!requesting&&pending==null)run.run();});
            to.addView(stack,h.space(7));
            return state;
        }
        private boolean granted(String p){return app.checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED;}
        private boolean blocked(String p){return !granted(p)&&app.getPreferences(0).getBoolean(ASKED+p,false)
            &&!app.shouldShowRequestPermissionRationale(p);}
        private boolean all(String[] p){for(String s:p)if(!granted(s))return false;return true;}
        private void start(){
            if(requesting||pending!=null)return;
            List<String[]> sequence=new ArrayList<>();
            for(Basic b:basic)sequence.add(b.permissions);
            pending=new PermissionQueue(sequence);advance();
        }
        private void advance(){
            if(!alive()||pending==null||requesting)return;
            String[] permissions=pending.next(this::granted,this::blocked);
            if(permissions==null){pending=null;refresh();return;}
            ask(permissions);
        }
        private void one(Basic b){
            if(all(b.permissions)){Toast.makeText(app,"Bu izin zaten açık.",0).show();return;}
            List<String> request=new ArrayList<>();
            for(String p:b.permissions)if(!granted(p)&&!blocked(p))request.add(p);
            if(request.isEmpty()){
                specialConfirm("Uygulama izinleri","Android izin penceresini yeniden göstermiyor. İstersen JARVIS’in izinlerini sistem ayarından değiştir.",
                    new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,packageUri()));
            }else ask(request.toArray(new String[0]));
        }
        private void ask(String[] permissions){
            requesting=true;refresh();
            android.content.SharedPreferences.Editor remembered=app.getPreferences(0).edit();
            for(String p:permissions)remembered.putBoolean(ASKED+p,true);
            remembered.apply();
            try{app.requestPermissions(permissions,REQUEST);}
            catch(RuntimeException failure){
                requesting=false;pending=null;refresh();
                Toast.makeText(app,"Android izin penceresi açılamadı.",0).show();
            }
        }
        void afterPermission(){requesting=false;refresh();if(pending!=null)ui.postDelayed(this::advance,240);}
        private boolean alive(){return !destroyed&&!app.isFinishing()&&!app.isDestroyed()&&dialog!=null&&dialog.isShowing();}
        private void openSpecial(Special s){
            if(safe(s.enabled)){Toast.makeText(app,"Bu erişim zaten açık.",0).show();return;}
            specialConfirm(s.name,s.hint+" Bu erişim Android’de ayrı onayla açılır.",s.settings);
        }
        private void specialConfirm(String title,String text,Intent target){
            new AlertDialog.Builder(app).setTitle(title).setMessage(text).setNegativeButton("Vazgeç",null)
                .setPositiveButton("Android ekranını aç",(d,i)->{
                    if(!alive())return;
                    try{app.startActivity(target);}
                    catch(RuntimeException e){Toast.makeText(app,"Bu Android ekranı açılamadı.",0).show();}
                }).show();
        }
        void refresh(){
            if(tally==null||destroyed)return;
            int done=0,extra=0;
            for(Basic b:basic){
                boolean yes=all(b.permissions),manual=false;
                for(String p:b.permissions)manual|=blocked(p);
                if(yes)done++;
                b.status.setText(yes?"Açık":manual?"Ayarlardan":"Kapalı");b.status.setTextColor(yes?Hud.MINT:0xffffcc79);
            }
            for(Special s:special){
                boolean yes=safe(s.enabled);if(yes)extra++;
                s.status.setText(yes?"Açık":"Ayrı onay");s.status.setTextColor(yes?Hud.MINT:Hud.SOFT);
            }
            tally.setText(done+"/"+basic.size()+" temel  •  "+extra+"/"+special.size()+" özel erişim açık");
            begin.setEnabled(done<basic.size()&&!requesting&&pending==null);
            begin.setAlpha(begin.isEnabled()?1f:.53f);
            begin.setText(requesting||pending!=null?"Android onayı bekleniyor…":done==basic.size()?"Temel izinler açık":"Temel izinleri sırayla ver");
        }
        private boolean safe(BooleanSupplier b){try{return b.getAsBoolean();}catch(RuntimeException ignored){return false;}}
        private Uri packageUri(){return Uri.fromParts("package",app.getPackageName(),null);}
        private boolean accessibility(Class<?> service){
            AccessibilityManager manager=app.getSystemService(AccessibilityManager.class);
            if(manager==null)return false;
            for(AccessibilityServiceInfo info:manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){
                android.content.pm.ServiceInfo serviceInfo=info.getResolveInfo().serviceInfo;
                if(serviceInfo!=null&&app.getPackageName().equals(serviceInfo.packageName)&&service.getName().equals(serviceInfo.name))return true;
            }
            return false;
        }
        private boolean notificationReader(){
            ComponentName component=new ComponentName(app,JarvisNotificationService.class);
            if(Build.VERSION.SDK_INT>=27)return app.getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(component);
            String list=Settings.Secure.getString(app.getContentResolver(),"enabled_notification_listeners");
            if(list==null)return false;
            for(String s:list.split(":"))if(component.equals(ComponentName.unflattenFromString(s)))return true;
            return false;
        }
        private void finish(){
            ui.removeCallbacksAndMessages(null);pending=null;open.remove(app);
            if(destroyed||app.isDestroyed()||app.isFinishing())return;
            app.getPreferences(0).edit().putBoolean(SEEN,true).apply();
            if(whenFinished!=null)whenFinished.run();
        }
    }
}
