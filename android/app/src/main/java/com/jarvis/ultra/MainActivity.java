package com.jarvis.ultra;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.widget.*;
import android.graphics.Color;
import java.util.Locale;
import java.util.ArrayList;
import org.json.JSONObject;
public class MainActivity extends Activity {
 private TextToSpeech tts; private boolean ready;
 YankiPanel yanki;
 private TextView typing;
 private ScrollView conversationScroll;
 private TextView log; private EditText input; private CoreView core; private WakeListener wake; private boolean pendingBackground; private int generation;
 private boolean reduced,conversation;
 private String previous="";
 private static final String[] BACKUP_KEYS={"memory","profile","workshop","tickets","dialogue","pad","personal","aliases",YankiLibrary.SLOT,YankiLessons.SLOT};
 private static final String[] BACKUP_LABELS={"Notlar","Kişisel tercihler","Atölye","Arızalar","Sohbetler","Ortak not","Kişisel defter","Kişi lakapları","Kaynaklarım","Kişisel sözlük"};
 private void backup(android.net.Uri uri,boolean restore){
    EditText pass=new EditText(this);
    pass.setInputType(129);
    pass.setHint("En az 12 karakter");
    new android.app.AlertDialog.Builder(this).setTitle(restore?"Yedeği aç":"Şifreli Android yedeği")
        .setMessage("Notlar, tercihler, atölye, arızalar, sohbetler, ortak not, kişisel defter, kişi lakapları, kişisel sözlük ve yerel kaynaklar. Parolanızı kaybederseniz yedek açılamaz.")
        .setView(pass).setNegativeButton("İptal",null)
        .setPositiveButton(restore?"Aç":"Kaydet",(d,i)->{
            char[] password=pass.getText().toString().toCharArray();
            pass.setText("");
            if(password.length<12){log.append("En az 12 karakterlik parola gerekli.\n");return;}
            new Thread(()->{
                try{
                    org.json.JSONObject payload=new org.json.JSONObject();
                    if(restore){
                        try(java.io.InputStream in=getContentResolver().openInputStream(uri)){
                            payload=new org.json.JSONObject(new String(Vault.open(password,in),"UTF-8"));
                        }
                        final org.json.JSONObject saved=payload;
                        runOnUiThread(()->{
                            if(isDestroyed()||isFinishing())return;
                            choices("Geri yüklenecek bölümü seç",BACKUP_LABELS,k->{
                                String key=BACKUP_KEYS[k];
                                String value=saved.optString(key,"");
                                if(value.isEmpty()||value.length()>64000){log.append("Bu bölüm boş veya geçersiz.\n");return;}
                                new android.app.AlertDialog.Builder(this).setTitle(BACKUP_LABELS[k])
                                    .setMessage("Bu bölümün mevcut içeriği yedekle değiştirilsin mi?")
                                    .setNegativeButton("İptal",null).setPositiveButton("Geri yükle",(dialog,index)->{
                                        try{
                                            if(YankiLibrary.SLOT.equals(key))YankiLibrary.decode(value);
                                            if(YankiLessons.SLOT.equals(key))YankiLessons.validate(this,value);
                                            Notes.replace(this,key,value);
                                            YankiLessons.invalidate();
                                            yanki.forget();
                                            previous="";
                                            log.append("Geri yüklendi • "+BACKUP_LABELS[k]+"\n");
                                        }catch(Exception e){log.append("Geri yüklenemedi.\n");}
                                    }).show();
                            });
                        });
                    }else{
                        for(String key:BACKUP_KEYS){
                            if(getSharedPreferences(key,0).contains("encrypted")||getSharedPreferences(key,0).contains("notes"))
                                payload.put(key,Notes.store(this,key,null));
                        }
                        byte[] encrypted=Vault.seal(password,payload.toString().getBytes("UTF-8"));
                        try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){out.write(encrypted);}
                        runOnUiThread(()->log.append("Şifreli yedek yazıldı.\n"));
                    }
                }catch(Exception e){runOnUiThread(()->log.append("Yedek işlemi başarısız. Parola, dosya ve depolamayı kontrol edin.\n"));}
                finally{java.util.Arrays.fill(password,'\0');}
            }).start();
        }).show();
 }
 private boolean historyEnabled(){
    return getSharedPreferences("appearance",0).getBoolean("rememberChat",false);
 }
 private void saveChat(String question,String answer){
    if(!historyEnabled())return;
    try{
        String[] items=Notes.store(this,"dialogue",null).split("\u001e");
        StringBuilder out=new StringBuilder();
        for(int i=Math.max(0,items.length-19);i<items.length;i++)if(!items[i].isEmpty())out.append(items[i]).append('\u001e');
        out.append("Siz • ").append(question.replace("\u001e"," ")).append("\nYANKI • ")
            .append(answer.substring(0,Math.min(answer.length(),2000)).replace("\u001e"," ")).append("\n\n");
        Notes.store(this,"dialogue",out.toString());
    }catch(Exception e){log.append("Geçmiş kaydedilemedi.\n");}
 }
 private void wakeComputer(){
    EditText mac=new EditText(this);
    mac.setHint("AA:BB:CC:DD:EE:FF");
    mac.setText(getSharedPreferences("appearance",0).getString("wakeMac",""));
    new android.app.AlertDialog.Builder(this).setTitle("Yerel bilgisayarı uyandır")
        .setMessage("Kendi PC’nizin Ethernet MAC adresini girin. Wake-on-LAN etkin olmalı.")
        .setView(mac).setNegativeButton("İptal",null).setPositiveButton("Uyandır",(d,w)->{
            String address=mac.getText().toString().replace(":","").replace("-","").trim();
            if(!address.matches("(?i)[0-9a-f]{12}")){log.append("MAC adresini kontrol edin.\n");return;}
            getSharedPreferences("appearance",0).edit().putString("wakeMac",address).apply();
            new Thread(()->{
                try(java.net.DatagramSocket socket=new java.net.DatagramSocket()){
                    byte[] packet=new byte[102];
                    java.util.Arrays.fill(packet,0,6,(byte)255);
                    for(int i=6;i<102;i++){
                        int pos=(i%6)*2;
                        packet[i]=(byte)Integer.parseInt(address.substring(pos,pos+2),16);
                    }
                    socket.setBroadcast(true);
                    socket.send(new java.net.DatagramPacket(packet,packet.length,java.net.InetAddress.getByName("255.255.255.255"),9));
                    runOnUiThread(()->log.append("Uyandırma paketi gönderildi. PC açılışı doğrulanmadı.\n"));
                }catch(Exception e){runOnUiThread(()->log.append("Uyandırma paketi gönderilemedi.\n"));}
            }).start();
        }).show();
 }
 void resetContext(){previous="";clearTurns();}
 private String contextual(String question,String history){
    String context="";
    try{
        if(history.isEmpty()&&historyEnabled()){
        String last=Notes.store(this,"dialogue",null);
        if(!last.isEmpty())history="Önceki sohbetten: "+last.substring(Math.max(0,last.length()-240))+"\n";
    }
    String facts=Notes.store(this,"profile",null);
        if(!facts.isEmpty())context="Kullanıcı tercihleri: "+facts+"\n";
    }catch(Exception ignored){}
    String combined=context+history+"Soru: "+question;
    return combined.length()>800||context.isEmpty()&&history.isEmpty()?question:combined;
 }
 private void verifyViewer(){
    android.app.KeyguardManager manager=getSystemService(android.app.KeyguardManager.class);
    Intent check=manager.createConfirmDeviceCredentialIntent("PC ekranı","Ekran erişimini doğrulayın");
    if(check!=null)startActivityForResult(check,91);
    else new android.app.AlertDialog.Builder(this).setTitle("Ekran kilidi kurulu değil")
        .setMessage("Kimlik doğrulaması olmadan izlemeye devam edilsin mi?")
        .setPositiveButton("İzle",(d,i)->{if(bridge!=null&&!busy)viewDesktop();})
        .setNegativeButton("İptal",null).show();
 }

 private android.speech.SpeechRecognizer recognizer;
 private int speechId;
 private boolean motion(){return !reduced&&android.animation.ValueAnimator.areAnimatorsEnabled();}
 private void reveal(android.view.View view,int delay){
    if(!motion())return;
    view.setAlpha(0f);view.setTranslationY(dp(9));
    view.animate().alpha(1).translationY(0).setStartDelay(delay).setDuration(310)
        .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
 }
 void speak(String message){
    if(!ready||message.isEmpty())return;
    String id=Integer.toString(++speechId);
    String title=getSharedPreferences("appearance",0).getString("title","");
    tts.speak(title.isEmpty()?message:title+", "+message,TextToSpeech.QUEUE_FLUSH,null,id);
 }
 private void setupSpeech(){
    tts=new TextToSpeech(this,status->{
        if(status!=TextToSpeech.SUCCESS||isDestroyed())return;
        ready=tts.setLanguage(Router.TR)>=0;
        tts.setSpeechRate(getSharedPreferences("appearance",0).getFloat("rate",1f));
        tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener(){
            private void update(String id,String state){
                runOnUiThread(()->{if(!isDestroyed()&&Integer.toString(speechId).equals(id))core.setState(state);});
            }
            public void onStart(String id){update(id,"KONUŞUYOR");}
            public void onDone(String id){
                update(id,"HAZIR");
                runOnUiThread(()->{
                    if(conversation&&assistant.acceptsInput()&&hasWindowFocus()&&Integer.toString(speechId).equals(id)&&!isDestroyed())listen();
                });
            }
            public void onError(String id){update(id,"HAZIR");}
        });
    });
 }
 private void endMic(){
    android.speech.SpeechRecognizer old=recognizer;
    recognizer=null;
    if(old!=null){old.cancel();old.destroy();}
 }
 private void listen(){
    if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=0){
        requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},75);return;
    }
    endMic();wake.stop();stopService(new Intent(this,WakeForegroundService.class));
    speechId++;if(ready)tts.stop();
    cancelOnline();Embedded.stop();generation++;
    core.setState("DİNLİYOR");
    Intent request=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
    request.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
    request.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"tr-TR");
    request.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
    try{
        if(!android.speech.SpeechRecognizer.isRecognitionAvailable(this)){
            startActivityForResult(request,42);return;
        }
        final android.speech.SpeechRecognizer current=android.speech.SpeechRecognizer.createSpeechRecognizer(this);
        recognizer=current;
        current.setRecognitionListener(new android.speech.RecognitionListener(){
            public void onReadyForSpeech(Bundle b){}
            public void onBeginningOfSpeech(){}
            public void onBufferReceived(byte[] data){}
            public void onPartialResults(Bundle b){}
            public void onEvent(int event,Bundle b){}
            public void onRmsChanged(float db){if(current==recognizer)core.signal(db);}
            public void onEndOfSpeech(){if(current==recognizer)core.setState("ÇÖZÜMLÜYOR");}
            public void onError(int code){
                if(current!=recognizer)return;
                conversation=false;endMic();core.setState("HAZIR");
                log.append(code==7||code==6?"Ses anlaşılamadı. Tekrar dene.\n":"Ses tanıma kullanılamadı. Mikrofon iznini ve Türkçe dil paketini kontrol et.\n");
            }
            public void onResults(Bundle data){
                if(current!=recognizer)return;
                endMic();core.setState("HAZIR");
                ArrayList<String> options=data.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
                if(options!=null&&!options.isEmpty())submitPrompt(options.get(0));
            }
        });
        current.startListening(request);
    }catch(Exception e){
        endMic();core.setState("HAZIR");log.append("Mikrofon başlatılamadı.\n");
    }
 }
 private TextView connection;
 private AssistantPanel assistant;
 private Research research;
 private Thread translating,readingFile;
 private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
 private android.graphics.drawable.GradientDrawable surface(int color,int border){
    android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
    shape.setColor(color);shape.setCornerRadius(dp(14));shape.setStroke(dp(1),border);
    return shape;
 }
 private Button button(String label){
    Button b=new Button(this);
    b.setText(label);b.setAllCaps(false);b.setTextSize(14);
    b.setTextColor(0xffdcedfb);b.setMinWidth(0);b.setMinimumWidth(0);
    b.setMinHeight(dp(46));b.setMinimumHeight(dp(46));b.setPadding(dp(6),0,dp(6),0);
    b.setMaxLines(1);b.setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
    b.setBackground(new android.graphics.drawable.RippleDrawable(
         android.content.res.ColorStateList.valueOf(0x5530c7f4),surface(Hud.PANEL,Hud.EDGE),null));
    return b;
 }
 private void column(LinearLayout row,android.view.View view){
    LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,dp(48),1);
    params.setMargins(dp(3),dp(3),dp(3),dp(3));
    row.addView(view,params);
 }
 private void choices(String title,String[] items,java.util.function.IntConsumer action){
    assistant.menu(title,items,action);
 }
 private void modelMenu(){assistant.start();}
 void removeModel(){
    stopResponse();core.setState("HAZIR");
    new Thread(()->{
        boolean ok=Embedded.remove(this);
        runOnUiThread(()->{if(!isDestroyed()){
            if(ok&&!Embedded.available(this))assistant.useLocal(false);
            log.append(ok?"Model kopyası kaldırıldı.\n":"Kaldırılamadı.\n");
        }});
    }).start();
 }
 private void diagnostics(){
    android.app.ActivityManager.MemoryInfo info=new android.app.ActivityManager.MemoryInfo();
    getSystemService(android.app.ActivityManager.class).getMemoryInfo(info);
    long disk=getNoBackupFilesDir().getUsableSpace()/1048576;
    String report="Boş RAM  •  "+info.availMem/1048576+" MiB\nDepolama  •  "+disk+" MiB boş\n\n"+
       (assistant.local()&&(info.lowMemory||info.availMem<1450000000L)?"Yerel sohbet için bellek düşük. Arka plandaki uygulamaları kapatın.":"Bellek ön kontrolü geçti.")+
       "\n"+(ScreenControlService.available()?"Kaydırma hizmeti etkin.":"Kaydırma için erişilebilirlik izni gerekli.")+
       "\n\n"+(bridge==null?"PC bağlantısı yok.":"PC ile eşleştirme kaydı var.");
    assistant.diagnostic(report);
 }
 @Override public void onCreate(Bundle b){
    super.onCreate(b);
    reduced=getSharedPreferences("appearance",0).getBoolean("reduced",false);
    LinearLayout l=new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setBackground(new android.graphics.drawable.GradientDrawable(
        android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
        new int[]{0xff071624,0xff080e1e,0xff080e1c,0xff091824}));
    l.setPadding(dp(12),dp(10),dp(12),dp(10));
    getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    l.setOnApplyWindowInsetsListener((v,in)->{
        int bottom=in.getSystemWindowInsetBottom();
        if(android.os.Build.VERSION.SDK_INT>=30)
            bottom=in.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.ime()).bottom;
        v.setPadding(dp(12)+in.getSystemWindowInsetLeft(),dp(6)+in.getSystemWindowInsetTop(),
                     dp(12)+in.getSystemWindowInsetRight(),bottom+dp(6));
        return in;
    });
    LinearLayout header=new LinearLayout(this);header.setGravity(android.view.Gravity.CENTER_VERTICAL);
    TextView title=new TextView(this);title.setText("YANKI");title.setTextSize(21);title.setLetterSpacing(.19f);
    title.setCompoundDrawables(new Glyph(25,dp(25),Hud.CYAN),null,null,null);title.setCompoundDrawablePadding(dp(8));
    title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);title.setTextColor(0xffe8f8ff);
    title.setSingleLine();header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
    connection=new TextView(this);connection.setText("ÇEVRİMİÇİ");connection.setTextColor(0xff86c2d4);
    connection.setTextSize(10);
    connection.setLetterSpacing(.08f);connection.setTextColor(0xff77eacb);
    connection.setPadding(dp(10),dp(6),dp(10),dp(6));connection.setBackground(surface(0xff07242a,0xff18544e));
    header.addView(connection);
    Button more=button("Menü");more.setText("");more.setContentDescription("Menü");
    more.setPadding(dp(13),0,0,0);more.setCompoundDrawables(new Glyph(9,dp(22),Hud.WHITE),null,null,null);
    more.setBackground(null);header.addView(more,new LinearLayout.LayoutParams(dp(48),dp(48)));l.addView(header);
    core=new CoreView(this);core.motion(reduced);l.addView(core,new LinearLayout.LayoutParams(-1,dp(178)));
    LinearLayout chat=new LinearLayout(this);chat.setOrientation(LinearLayout.VERTICAL);
    chat.setBackground(surface(0xff0c192a,0xff253d57));chat.setPadding(dp(12),dp(8),dp(12),dp(8));
    TextView label=new TextView(this);label.setText("SOHBET  /  KOMUT");label.setTextSize(10);label.setLetterSpacing(.14f);label.setPadding(0,0,0,dp(5));
    label.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);label.setTextColor(Hud.CYAN);chat.addView(label);
    ScrollView scroll=new ScrollView(this);log=new TextView(this);log.setTextColor(0xffdbf1fa);log.setTextSize(15);log.setTextIsSelectable(true);
    log.setLineSpacing(dp(4),1);log.setText("Merhaba, ben Yankı. Neyi birlikte çözelim?\n");conversationScroll=scroll;
    LinearLayout flow=new LinearLayout(this);flow.setOrientation(LinearLayout.VERTICAL);flow.addView(log);
    typing=new TextView(this);typing.setTextColor(0xffb2f3ff);typing.setTextSize(15);
    typing.setLineSpacing(dp(4),1);typing.setVisibility(android.view.View.GONE);
    flow.addView(typing);scroll.addView(flow);
    chat.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));l.addView(chat,new LinearLayout.LayoutParams(-1,0,1));
    Button send=button("Gönder"),mic=button("Mikrofon"),stop=button("Durdur");
    stop.setTextColor(0xffff9d99);stop.setBackground(surface(0xff321c2a,0xff853e52));
    stop.setOnClickListener(v->runCommand("jarvis dur"));
    for(int i=0;i<3;i++){
        Button action=new Button[]{mic,send,stop}[i];
        action.setPadding(dp(8),0,dp(5),0);
        action.setCompoundDrawables(new Glyph(6+i,dp(17),i==2?0xffff9499:i==1?0xff032235:Hud.CYAN),null,null,null);
        action.setCompoundDrawablePadding(dp(2));
    }
    send.setTextColor(0xff042234);send.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    send.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x88ffffff),
        surface(Hud.CYAN,0xff96fff1),null));
    Button wakeOn=button("Uyandırma"),wakeOff=button("Dinlemeyi durdur"),bg=button("Arka planda dinle"),stopBg=button("Arka planı durdur");
    pc=button("Bilgisayarım");
    String[] names={"Bilgisayarım","Sistem analizi","Dosyalar","Otomasyon","Yapay zekâ","Güvenlik"};
    Button[] cards={pc,button(names[1]),button(names[2]),button(names[3]),button(names[4]),button(names[5]),
        button("Kaynaklarım"),button("Örnekler")};
    for(int i=0;i<cards.length;i++){
        Button card=cards[i];
        card.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);
        card.setPadding(dp(10),0,dp(5),0);card.setCompoundDrawablePadding(dp(8));
        card.setCompoundDrawables(new Glyph(i==6?15:i==7?16:i,dp(20),i==6||i==7?Hud.VIOLET:Hud.CYAN),null,null,null);
        card.setStateListAnimator(null);
        reveal(card,70+i*45);
    }
    pc.setOnClickListener(v->computer());
    cards[1].setOnClickListener(v->diagnostics());
    cards[2].setOnClickListener(v->runCommand("dosyaları aç"));
    cards[3].setOnClickListener(v->choices("Otomasyon",new String[]{"Rutinler","Hatırlatma yaz","Takvim","Reels • 15 saniye","Shorts • 15 saniye","Kaydırmayı durdur"},i->{
        if(i==1){input.setText("hatırlat 15 ");input.setSelection(input.length());input.requestFocus();return;}
        runCommand(new String[]{"rutinleri listele","","takvimi aç","reels kaydır 15","shorts kaydır 15","kaydırmayı durdur"}[i]);
    }));
    cards[4].setOnClickListener(v->modelMenu());
    cards[5].setOnClickListener(v->choices("Güvenlik",new String[]{"İzinler","Bildirim erişimi","Erişilebilirlik","PC bağlantısını kes","Notları sil"},i->{
        if(i==3)disconnect();else runCommand(new String[]{"uygulama izinlerini aç","bildirim erişimini aç","ekran kontrolünü etkinleştir","","notlarımı sil"}[i]);
    }));
    LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
    cards[6].setOnClickListener(v->yanki.library(""));
    cards[7].setOnClickListener(v->yanki.examples());
    Button[] home={cards[4],cards[6],cards[0],cards[7],cards[1],cards[3]};
    for(int i=0;i<home.length;i+=2){
        LinearLayout row=new LinearLayout(this);column(row,home[i]);column(row,home[i+1]);panel.addView(row);
    }
    l.addView(panel);
    more.setOnClickListener(v->choices("YANKI",new String[]{"Bilgisayarım","Sistem analizi","Dosyalar","Otomasyon","Yapay zekâ","Güvenlik",
        "Hey Yankı dinle","Dinlemeyi durdur","Arka planda dinle","Arka planı durdur","Pil","Bellek","Ayarlar",reduced?"Animasyonları aç":"Hareketi azalt",
        "Çekirdek rengi","Kişisel hafıza",conversation?"Sesli sohbeti kapat":"Sürekli sesli sohbet","Ses hızı","Çalışma modu","Kamerayla oku","Moonlight • harici yayın","Belgeden metin al","Sohbet geçmişi","PC’yi uyandır","Atölye ve görevler","Şifreli yedek","Yedeği geri yükle","Canlı kamera","Home Assistant","Bildirim başlıklarını PC’ye gönder","Yarınki işlerim","Hitap şekli","Hava ve yarın","Trafik ve rota","Beceri merkezi","Kişi lakapları"},i->{
        if(i==34){openSkills();return;}
        if(i==35){Aliases.manage(this);return;}
        if(i==32||i==33){
            EditText place=new EditText(this);
            place.setHint(i==32?"Şehir":"Hedef adres");
            place.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(120)});
            new android.app.AlertDialog.Builder(this).setTitle(i==32?"Open-Meteo ile hava durumu":"Google Haritalar ile rota")
                .setMessage(i==32?"Şehir adı ve bulunan koordinatlar Open-Meteo’ya gönderilecek.":"Hedef harita uygulamasına aktarılacak.")
                .setView(place).setNegativeButton("İptal",null).setPositiveButton("Devam",(d,k)->{
                    String query=place.getText().toString().trim();if(query.isEmpty())return;
                    if(i==33){
                        try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.google.com/maps/dir/?api=1&travelmode=driving&destination="+android.net.Uri.encode(query))));}
                        catch(Exception e){log.append("Harita açılamadı.\n");}
                        return;
                    }
                    stopResponse();int token=generation;
                    new Thread(()->{
                        try{
                            String answer=java.util.Objects.toString(Forecast.current(query),"Şehir bulunamadı.");
                            runOnUiThread(()->{if(!isDestroyed()&&generation==token)log.append(answer+"\n");});
                        }catch(Exception e){runOnUiThread(()->{if(!isDestroyed()&&generation==token)log.append("Hava verisi doğrulanamadı. Şehri ve ağı kontrol edin.\n");});}
                    }).start();
                }).show();
            return;
        }
        if(i==27){cameraMode(88);return;}
        if(i==28){homeHub();return;}
        if(i==29){
            if(bridge==null){log.append("Önce bilgisayarı eşleştirin.\n");return;}
            String summary=JarvisNotificationService.read();
            new android.app.AlertDialog.Builder(this).setTitle("Başlıklar PC’ye gönderilsin mi?").setMessage(summary)
                .setPositiveButton("Gönder",(d,w)->transfer(null,summary)).setNegativeButton("İptal",null).show();
            return;
        }
        if(i==30){runCommand("yarınki işlerimi hazırla");return;}
        if(i==31){
            EditText addressField=new EditText(this);
            addressField.setHint("Örn. Duran");
            addressField.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
            addressField.setText(getSharedPreferences("appearance",0).getString("title",""));
            new android.app.AlertDialog.Builder(this).setTitle("Sesli hitap").setView(addressField)
                .setPositiveButton("Kaydet",(d,w)->getSharedPreferences("appearance",0).edit().putString("title",addressField.getText().toString().trim()).apply())
                .setNegativeButton("İptal",null).show();return;
        }
        if(i==25||i==26){
            Intent document=new Intent(i==25?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType(i==25?"application/octet-stream":"*/*");
            if(i==25)document.putExtra(Intent.EXTRA_TITLE,"Yanki-Android.jva");
            startActivityForResult(document,i==25?95:96);
            return;
        }
        if(i==24){
            String[] commands={"stok listesi","günlük plan","haftalık plan","aylık plan","görevleri listele","stok gir ampul;12;25,50","görev ata Ayşe;Filtre bakımı;2027-01-20","görev tamamla 1"};
            choices("Atölye",new String[]{"Stok ve maliyet","Bugün","7 gün","30 gün","Tüm görevler","Stok gir","Görev ata","Görev tamamla"},k->{
                if(k<5)runCommand(commands[k]);
                else{input.setText(commands[k]);input.requestFocus();input.selectAll();}
            });return;
        }
        if(i==22){assistant.savedChats();return;}
        if(i==23){wakeComputer();return;}
        if(i==20){externalVideo();return;}
        if(i==21){pickDocument();return;}
        if(i==14){choices("Çekirdek rengi",new String[]{"Nane yeşili","Buz mavisi","Kırmızı","Altın","Mor"},
            k->core.theme(new int[]{0xff68f3d7,0xff64eaff,0xffff5252,0xffffce52,0xffc285ff}[k]));return;}
        if(i==15){assistant.memory();return;}
        if(i==16){
            conversation=!conversation;
            if(conversation){log.append("Sürekli sohbet açık. Bitirmek için Durdur’a bas.\n");listen();}
            else {endMic();core.setState("HAZIR");}
            return;
        }
        if(i==17){choices("Konuşma hızı",new String[]{"Yavaş","Normal","Hızlı"},k->{
            float rate=new float[]{.8f,1f,1.25f}[k];
            getSharedPreferences("appearance",0).edit().putFloat("rate",rate).apply();
            if(ready)tts.setSpeechRate(rate);
        });return;}
        if(i==18){runCommand("çalışma modunu başlat");return;}
        if(i==19){cameraMode(88);return;}
        if(i==13){
            reduced=!reduced;
            getSharedPreferences("appearance",0).edit().putBoolean("reduced",reduced).apply();
            core.motion(reduced);assistant.motion(reduced);return;
        }
        if(i<6)cards[i].performClick();
        else if(i<10)new Button[]{wakeOn,wakeOff,bg,stopBg}[i-6].performClick();
        else runCommand(new String[]{"pil durumunu söyle","ram durumunu söyle","ayarları aç"}[i-10]);
    }));
    input=new EditText(this);input.setSaveEnabled(false);input.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);input.setHint("Mesaj veya komut yaz");input.setSingleLine(true);
    input.setTextSize(16);input.setTextColor(Color.WHITE);input.setHintTextColor(0xff8eafc3);
    input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
    input.setOnEditorActionListener((v,action,event)->{
        if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_SEND)return false;
        send.performClick();return true;
    });
    LinearLayout.LayoutParams editParams=new LinearLayout.LayoutParams(-1,dp(48));
    editParams.setMargins(dp(3),dp(6),dp(3),dp(3));l.addView(input,editParams);
    LinearLayout controls=new LinearLayout(this);column(controls,mic);column(controls,send);column(controls,stop);l.addView(controls);
    assistant=new AssistantPanel(this,l,header,panel,core,chat,label,scroll,log,input,controls,reduced);
    yanki=new YankiPanel(this,assistant,log);
    updateBadge();
    connection.setOnClickListener(v->{if(bridge==null)assistant.providers();else modelMenu();});
    l.getViewTreeObserver().addOnGlobalLayoutListener(()->assistant.layout(l.getHeight()-l.getPaddingTop()-l.getPaddingBottom()));
    setContentView(l);
    reveal(header,0);reveal(chat,75);reveal(controls,180);
 log.addTextChangedListener(new android.text.TextWatcher(){
 public void beforeTextChanged(CharSequence s,int a,int b,int c){}
 public void onTextChanged(CharSequence s,int a,int b,int c){}
 public void afterTextChanged(android.text.Editable s){
    int end=s.length();
    int from=Math.max(0,end-1600);
    String tail=s.subSequence(from,end).toString();
    for(String prefix:new String[]{"YANKI  ·","Siz  ·","Kaynak:","Yerel model  ·","Görsel  ·","Çevrimiçi  ·","Çeviri  ·"}){
        int at=from+tail.lastIndexOf(prefix);
        if(at<from||s.getSpans(at,at+prefix.length(),android.text.style.ForegroundColorSpan.class).length!=0)continue;
        int color=prefix.startsWith("Y")?Hud.CYAN:prefix.startsWith("S")?0xffb5a5ff:0xff63e7be;
        s.setSpan(new android.text.style.ForegroundColorSpan(color),at,at+prefix.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    scroll.post(()->scroll.scrollTo(0,log.getHeight()));
 }
 });
 String review=getIntent().getStringExtra("review_command");if(review!=null)input.setText(review);bg.setOnClickListener(v->{pendingBackground=true;if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},71);return;}if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},72);return;}wake.stop();try{startForegroundService(new Intent(this,WakeForegroundService.class));}catch(Exception e){log.append("Arka plan dinleme başlatılamadı.\n");}});stopBg.setOnClickListener(v->stopService(new Intent(this,WakeForegroundService.class)));wake=new WakeListener(this,new WakeListener.Callback(){public void command(String text){if(assistant.acceptsInput())runCommand(text);}public void status(String text){log.append(text+"\n");}});wakeOn.setOnClickListener(v->{pendingBackground=false;if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},71);}else {stopService(new Intent(this,WakeForegroundService.class));wake.start();}});wakeOff.setOnClickListener(v->wake.stop());
 setupSpeech();
 send.setOnClickListener(v->{
    String text=input.getText().toString().trim();
    if(text.isEmpty())return;
    input.setText("");endMic();
    getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(),0);
    input.clearFocus();submitPrompt(text);
 });
 mic.setOnClickListener(v->{if(recognizer==null)listen();else recognizer.stopListening();});
 }
 private Bridge bridge;
 private boolean busy;
 private byte[] file;
 private android.app.AlertDialog approval;
 private Button pc;

 private DesktopViewer viewer;

 private void viewDesktop(){
    if(viewer!=null)return;
    viewer=new DesktopViewer(this,bridge.channel(),message->{
        viewer=null;
        if(!message.isEmpty())log.append(message+"\n");
    });
    viewer.show();
 }

 private void disconnect(){
    if(transferLink!=null){transferLink.close();transferLink=null;}
    if(viewer!=null)viewer.dismiss();
    if(bridge!=null)bridge.close();
    bridge=null;
    busy=false;
    file=null;
    if(approval!=null)approval.dismiss();
    updateBadge();
 }

 private org.json.JSONObject draft() throws Exception {
    String raw=Notes.store(this,"pad",null);
    return raw.isEmpty()?new org.json.JSONObject().put("body","").put("version",""):new org.json.JSONObject(raw);
 }

 private void editPad(){
    try{
        org.json.JSONObject local=draft();
        EditText body=new EditText(this);
        body.setText(local.getString("body"));
        body.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4000)});
        new android.app.AlertDialog.Builder(this).setTitle("Ortak not • yerel taslak").setView(body)
            .setNegativeButton("İptal",null).setPositiveButton("Taslağı kaydet",(d,w)->{
                try{
                    local.put("body",body.getText().toString());
                    Notes.store(this,"pad",local.toString());
                    log.append("Yerel taslak kaydedildi. Bilgisayarım menüsünden eşitleyin.\n");
                }catch(Exception e){log.append("Taslak kaydedilemedi.\n");}
            }).show();
    }catch(Exception e){log.append("Taslak açılamadı.\n");}
 }

 private void syncPad(boolean push){
    try{
        String payload=push?draft().toString():"";
        Bridge session=bridge;
        String prompt=push?"PC ortak notunu şu metinle değiştir? Boş metin siler.\n"+draft().getString("body"):
            "Yerel taslak PC sürümüyle değiştirilsin mi?";
        approval=new android.app.AlertDialog.Builder(this).setMessage(prompt)
            .setNegativeButton("İptal",null).setPositiveButton("Onayla",(d,w)->{
                if(session!=null&&session==bridge&&!busy)request("pad",payload);
            }).show();
    }catch(Exception e){log.append("Taslak okunamadı.\n");}
 }

 private void receivePad(org.json.JSONObject result) throws Exception {
    org.json.JSONObject remote=new org.json.JSONObject().put("body",result.getString("body"))
        .put("version",result.getString("version"));
    if(!result.getBoolean("conflict")){
        Notes.store(this,"pad",remote.toString());
        log.append("Ortak not eşitlendi. Açmak için ‘ortak not’ yazın.\n");
        return;
    }
    approval=new android.app.AlertDialog.Builder(this).setTitle("Çakışma • PC sürümü")
        .setMessage(remote.getString("body")).setNegativeButton("İptal",null)
        .setNeutralButton("PC sürümünü al",(d,w)->{
            try{Notes.store(this,"pad",remote.toString());}
            catch(Exception e){log.append("Kayıt başarısız.\n");}
        }).setPositiveButton("Taslağımı kullan",(d,w)->{
            try{
                Notes.store(this,"pad",draft().put("version",remote.getString("version")).toString());
                syncPad(true);
            }catch(Exception e){log.append("Kayıt başarısız.\n");}
        }).show();
 }

 private static final int PAIR_CAMERA=112,ASSET_CAMERA=113,PAIR_IMAGE=114;
 private Bridge scanSession;
 void scanCode(int mode){
    int request=mode==QrReader.PAIR?PAIR_CAMERA:ASSET_CAMERA;
    if(mode==QrReader.ASSET)scanSession=bridge;
    if(checkSelfPermission(android.Manifest.permission.CAMERA)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
        requestPermissions(new String[]{android.Manifest.permission.CAMERA},request);return;
    }
    try{startActivityForResult(new Intent(this,VisionActivity.class).putExtra("scan",mode),request);}
    catch(Exception e){
        if(mode==QrReader.PAIR)assistant.pairing("Kamera açılamadı. Kodu elle girebilirsin.");
        else log.append("Kamera açılamadı.\n");
    }
 }
 void pickPairCode(){pickImage(PAIR_IMAGE);}
 void confirmPair(String raw){
    if(bridge!=null||isFinishing()||isDestroyed())return;
    if(!QrReader.accepts(raw,QrReader.PAIR)){
        assistant.pairing("Okunabilir bir YANKI eşleştirme kodu bulunamadı.");return;
    }
    assistant.review("PC ile eşleştir",raw.split("/",2)[0],
        "Adres Windows’ta gördüğün adresle aynıysa ve bu bilgisayara güveniyorsan eşleştir.",
        "Eşleştir",()->{
            assistant.home();
            if(bridge!=null||busy)return;
            try{bridge=new Bridge(raw);request("pair","");}
            catch(Exception e){assistant.pairing("Eşleştirme başlatılamadı. Yeni bir kod dene.");}
        },()->assistant.pairing(""));
 }
 private void externalVideo(){
    new android.app.AlertDialog.Builder(this).setTitle("Harici video ve ses")
        .setMessage("Moonlight, PC’de Sunshine ile ayrı eşleşir. İzinleri ve oturumu bu uygulamalardan yönetin. YANKI Durdur bu yayını kapatmaz.")
        .setPositiveButton("Moonlight aç",(d,i)->{
            try{
                Intent launch=getPackageManager().getLaunchIntentForPackage("com.limelight");
                if(launch==null)launch=new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://moonlight-stream.org/"));
                startActivity(launch);
            }catch(Exception e){log.append("Moonlight açılamadı.\n");}
        }).setNegativeButton("İptal",null).show();
 }
 private Bridge transferLink;
 private void sendClipboard(){
    android.content.ClipData clip=getSystemService(android.content.ClipboardManager.class).getPrimaryClip();
    if(clip==null||clip.getItemCount()==0||clip.getItemAt(0).getText()==null){log.append("Panoda metin yok.\n");return;}
    String text=clip.getItemAt(0).getText().toString();
    new android.app.AlertDialog.Builder(this).setTitle("PC’ye gönderilsin mi?")
        .setMessage(text.substring(0,Math.min(240,text.length())))
        .setPositiveButton("Gönder",(d,i)->transfer(null,text)).setNegativeButton("İptal",null).show();
 }
 private void transfer(android.net.Uri uri,String text){
    if(bridge==null||busy)return;
    busy=true;
    Bridge session=bridge;
    Bridge channel=transferLink=session.channel();
    connection.setText("AKTARIM…");
    new Thread(()->{
        try{
            if(uri!=null){
                String name="Jarvis.bin";
                try(android.database.Cursor c=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){
                    if(c!=null&&c.moveToFirst()&&!c.isNull(0))name=c.getString(0);
                }
                java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
                try(java.io.InputStream in=getContentResolver().openInputStream(uri)){
                    byte[] part=new byte[16384];int n;
                    while((n=in.read(part))!=-1){
                        if(bytes.size()+n>Transfers.LIMIT)throw new java.io.IOException();
                        bytes.write(part,0,n);
                    }
                }
                Transfers.upload(channel,name,"file",bytes.toByteArray());
            }else if(text!=null){
                Transfers.upload(channel,"Pano","text",text.getBytes("UTF-8"));
            }else{
                org.json.JSONObject offer=Transfers.offer(channel);
                byte[] bytes=Transfers.download(channel,offer);
                String name=offer.getString("name");
                boolean clipboard="text".equals(offer.getString("kind"));
                runOnUiThread(()->{
                    if(session!=bridge||isDestroyed()||isFinishing())return;
                    if(clipboard){
                        String value=new String(bytes,java.nio.charset.StandardCharsets.UTF_8);
                        new android.app.AlertDialog.Builder(this).setTitle("Panoya kopyalansın mı?")
                            .setMessage(value.substring(0,Math.min(240,value.length())))
                            .setPositiveButton("Kopyala",(d,i)->getSystemService(android.content.ClipboardManager.class)
                                .setPrimaryClip(android.content.ClipData.newPlainText("PC",value)))
                            .setNegativeButton("İptal",null).show();
                    }else{
                        file=bytes;
                        startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream")
                            .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,name),83);
                    }
                });
                return;
            }
            runOnUiThread(()->{if(session==bridge)log.append("Doğrulandı. PC’de Telefonum → Geleni al seçin.\n");});
        }catch(Exception e){
            runOnUiThread(()->{if(session==bridge)log.append("Aktarılamadı. PC’de sunulan veya bekleyen öğeyi kontrol edin. Dosya sınırı 16 MiB, pano 64 KiB.\n");});
        }finally{
            channel.close();
            runOnUiThread(()->{if(session==bridge){busy=false;transferLink=null;connection.setText("PC • EŞLEŞTİ");}});
        }
    }).start();
 }
 void computer(){
    if(bridge==null){assistant.pairing("");return;}
    Bridge selected=bridge;
    choices("Bilgisayarım",new String[]{"Word belgesi oluştur ve al","İstek al","Bağlantıyı kes","PC ekranı ve kontrol","PC modeline sor","Ortak notu PC’den al","Ortak notu PC’ye gönder","Excel oluştur","PDF oluştur","Sunum oluştur","Arıza raporunu Excel’e aktar","PC’ye dosya gönder","Panoyu PC’ye gönder","PC’den dosya veya pano al","Atölye Excel raporu","Demirbaş QR tara","PC kaynaklarında ara","PC’den yarınki planı al"},w->{
            if(selected!=bridge)return;
            if(w==2){disconnect();return;}
            if(busy){log.append("Lütfen önceki isteği bekleyin.\n");return;}
            if(w==15){scanCode(QrReader.ASSET);return;}
            if(w==16){
                EditText term=new EditText(this);
                term.setHint("Arama sözcükleri");
                term.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(240)});
                new android.app.AlertDialog.Builder(this).setTitle("PC kaynaklarında ara").setView(term)
                    .setPositiveButton("Ara",(a,k)->{if(bridge!=null&&!busy&&term.length()>0)request("records","find:"+term.getText());})
                    .setNegativeButton("İptal",null).show();
                return;
            }
            if(w==17){request("records","plan:");return;}
            if(w==11){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),94);return;}
            if(w==12){sendClipboard();return;}
            if(w==13){transfer(null,null);return;}
            if(w==1){request("poll","");return;}
            if(w==5||w==6){syncPad(w==6);return;}
            if(w==3){verifyViewer();return;}
            EditText body=new EditText(this);
            if(w==14){
                try{
                    body.setText((Workshop.run(this,"","stok listesi")+"\n"+Workshop.run(this,"","görevleri listele")).replace('\n','|'));
                }catch(Exception e){log.append("Atölye kaydı açılamadı.\n");return;}
            }
            if(w==10){
                try{
                    String report=Tickets.run(this,"","arızaları listele");
                    if(!report.startsWith("No;")){log.append(report+"\n");return;}
                    body.setText(report.replace('\n','|'));
                }catch(Exception e){log.append("Rapor oluşturulamadı.\n");return;}
            }
            String op=w==4?"chat":w==7||w==10||w==14?"xlsx":w==8?"pdf":w==9?"pptx":"word";
            body.setHint(w==4?"Sorunuzu yazın":"PC'ye gönderilecek belge içeriği");
            new android.app.AlertDialog.Builder(this).setTitle(w==4?"PC modeline sor":"PC'ye kaydet")
                .setView(body).setNegativeButton("İptal",null)
                .setPositiveButton("Gönder",(dialog,index)->{
                    String value=body.getText().toString().trim();
                    if(value.isEmpty()||value.length()>4000)log.append("1–4000 karakter girin.\n");
                    else if(bridge!=null)request(op,value);
                }).show();
        });
 }

 private void request(String op,String text){
    Bridge current=bridge;
    busy=true;
    connection.setText("İSTEK…");
    new Thread(()->{
        try{
            org.json.JSONObject result=current.request(op,text);
            runOnUiThread(()->{
                if(current!=bridge)return;
                busy=false;
                connection.setText("PC  •  EŞLEŞTİ");
                try{
                    if(result.has("error")){
                        if(viewer!=null)viewer.dismiss();
                        log.append(result.getString("error")+"\n");
                    }else if(op.equals("pad")){receivePad(result);
                    }else if(op.equals("chat")||op.equals("records")){
                        log.append("Siz: "+text+"\nPC: "+result.getString("answer")+"\n");
                    }else if(op.equals("pair"))log.append("PC eşleşti. Oturum en fazla 15 dakika.\n");
                    else if(result.has("file")){
                        file=android.util.Base64.decode(result.getString("file"),2);
                        Intent save=new Intent(Intent.ACTION_CREATE_DOCUMENT);
                        String extension=op.equals("word")?"docx":op;
                        save.setType(android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension));
                        save.putExtra(Intent.EXTRA_TITLE,"Jarvis."+extension);
                        startActivityForResult(save,83);
                    }else if(!result.getString("settings").isEmpty()){
                        approval=new android.app.AlertDialog.Builder(this).setTitle("PC telefon ayarlarını açmak istiyor")
                            .setNegativeButton("Reddet",null).setPositiveButton("Aç",(d,w)->{
                                if(current==bridge)runCommand("ayarları aç");
                            }).show();
                    }else log.append("Bekleyen istek yok.\n");
                }catch(Exception e){file=null;log.append("Sonuç işlenemedi.\n");}
            });
        }catch(Exception e){
            runOnUiThread(()->{
                if(current!=bridge)return;
                disconnect();
                log.append("Sonuç doğrulanamadı. PC'yi kontrol edip yeniden eşleştirin.\n");
            });
        }
    }).start();
 }
 private Online online;
 private String lastPrompt,lastSlot,lastAvoid="";
 private String comparePrompt,compareModel;
 private void clearTurns(){
    lastPrompt=null;lastSlot=null;lastAvoid="";comparePrompt=null;compareModel=null;
    if(yanki!=null)yanki.forget();
 }
 void opinion(){
    if(comparePrompt==null||compareModel==null){
        assistant.thread();
        log.append("YANKI  ·  Önce AI Horde üzerinden bir soru sor. Sonra ilk cevabı paylaşmadan aynı soruya ikinci bir görüş isteyebilirsin.\n");
        return;
    }
    onlineChat(Online.COMMUNITY,comparePrompt,compareModel);
 }

 private void homeHub(){
    LinearLayout form=new LinearLayout(this);
    form.setOrientation(LinearLayout.VERTICAL);
    EditText url=new EditText(this),secret=new EditText(this),entity=new EditText(this);
    url.setHint("https://ev.example.org");secret.setHint("Bu istek için erişim anahtarı");secret.setInputType(129);
    secret.setSaveEnabled(false);secret.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
    entity.setHint("light.salon");
    for(EditText field:new EditText[]{url,secret,entity}){field.setSingleLine(true);form.addView(field);}
    android.content.SharedPreferences prefs=getSharedPreferences("home",0);
    url.setText(prefs.getString("url",""));entity.setText(prefs.getString("id",""));
    new android.app.AlertDialog.Builder(this).setTitle("Home Assistant • HTTPS").setView(form)
        .setNegativeButton("İptal",null).setPositiveButton("İşlem seç",(d,i)->{
            String host=url.getText().toString().trim(),key=secret.getText().toString().trim(),id=entity.getText().toString().trim();
            try{
                HomeHub.route(id,0);Online.endpoint(host);
                if(key.isEmpty())throw new IllegalArgumentException();
            }catch(Exception e){log.append("HTTPS adresi, anahtar ve light, switch veya climate kimliği gerekli.\n");return;}
            prefs.edit().putString("url",host).putString("id",id).apply();
            choices(host+" • "+id,new String[]{"Durumu sorgula","Aç","Kapat"},action->{
                stopResponse();int token=generation;
                new Thread(()->{
                    try{
                        String answer=HomeHub.request(host,key,id,action);
                        runOnUiThread(()->{if(token==generation&&!isDestroyed())log.append(answer+"\n");});
                    }catch(Exception e){runOnUiThread(()->log.append("Home Assistant bağlantısı doğrulanamadı.\n"));}
                }).start();
            });
        }).show();
 }
 void cameraMode(int mode){
    if(checkSelfPermission(android.Manifest.permission.CAMERA)!=0){
        requestPermissions(new String[]{android.Manifest.permission.CAMERA},mode);return;
    }
    try{startActivityForResult(new Intent(this,VisionActivity.class),92);}
    catch(Exception e){assistant.thread();log.append("Kamera açılamadı.\n");}
 }
 void pickModel(){
    Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
    try{startActivityForResult(pick,105);}
    catch(Exception e){assistant.thread();log.append("Dosya seçici açılamadı.\n");}
 }
 private void importModel(android.net.Uri uri){
    stopResponse();assistant.thread();assistant.clearActions();
    final int token=generation,id=Embedded.ticket();
    core.setState("DOĞRULANIYOR");
    new Thread(()->{
        String result;
        try{
            Embedded.importFile(getApplicationContext(),uri,id,percent->runOnUiThread(()->{
                if(token==generation&&!isDestroyed())core.setState("KURULUYOR  %"+percent);
            }));
            result="Qwen3 1.7B doğrulandı ve telefonda sohbet seçildi.";
        }catch(Exception ex){
            result="storage".equals(ex.getMessage())?"Model için en az 1106 MiB boş yer gerekli.":
                "Dosya doğrulanamadı. 0.6.2 tam APK veya Qwen3 1.7B Q4_K_M seç.";
        }
        final String message=result;
        runOnUiThread(()->{
            if(token!=generation||isDestroyed())return;
            if(Embedded.installed(this))assistant.useLocal(true);
            core.setState("HAZIR");log.append(message+"\n");
        });
    },"jarvis-import").start();
 }
 void pickDocument(){
    endMic();
    try{startActivityForResult(Attachments.pick(),93);}
    catch(Exception e){assistant.thread();log.append("Dosya seçici açılamadı.\n");}
 }
 private void readFile(android.net.Uri uri){
    stopResponse();assistant.thread();assistant.clearActions();
    final int token=generation;
    core.setState("OKUYOR");
    readingFile=new Thread(()->{
        String result=null,reason="Dosya okunamadı. Şifresiz PDF, DOCX, UTF-8 metin veya görsel seç.";
        try{
            result=Attachments.extract(getApplicationContext(),uri);
            if(result.isEmpty())reason="Okunabilir bir yazı bulunamadı. Başka bir belge veya daha net bir fotoğraf seç.";
        }catch(DocumentText.TooLarge e){reason="Belge çok büyük. En fazla 16 MiB boyutunda daha kısa bir belge seç.";}
        catch(Exception ignored){}
        final String value=result,error=reason;
        runOnUiThread(()->{
            if(token!=generation||isFinishing()||isDestroyed())return;
            readingFile=null;core.setState("HAZIR");
            if(value==null||value.isEmpty()){
                log.append("YANKI  ·  "+error+"\n");
                assistant.actions("Yeniden seç",this::pickDocument,"Kamera",()->cameraMode(88));
                return;
            }
            if(assistant.acceptsInput())assistant.editExtract(value,this::summarize,true);
            else{
                log.append("Dosya okundu. Sohbette önizlemeyi açabilirsin.\n");
                assistant.actions("Önizlemeyi aç",()->assistant.editExtract(value,this::summarize,true),
                    "Yeniden seç",this::pickDocument);
            }
        });
    },"jarvis-document");
    readingFile.start();
 }
 private void pickImage(int request){
    Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
    try{startActivityForResult(pick,request);}
    catch(Exception e){assistant.thread();log.append("Dosya seçici yok.\n");}
 }
 private void stopResponse(){
    speechId++;if(ready)tts.stop();
    generation++;Embedded.stop();cancelOnline();core.setState("HAZIR");
 }
 private void hidePreview(){
    typing.setVisibility(android.view.View.GONE);
    typing.setText("");
 }
 private void cancelOnline(){
    hidePreview();
    if(online!=null){online.stop();online=null;}
    if(research!=null){research.stop();research=null;}
    if(translating!=null){translating.interrupt();translating=null;}
    if(readingFile!=null){readingFile.interrupt();readingFile=null;}
 }
 void updateBadge(){
    if(bridge==null&&connection!=null&&assistant!=null){
        connection.setText(assistant.local()?"YEREL":"ÇEVRİMİÇİ");
        connection.setContentDescription("Sohbet bağlantısı • "+assistant.chatLabel());
    }
 }
 private void restoreDraft(String text){
    if(input.length()==0){input.setText(text);input.setSelection(input.length());}
 }
 private void onlineError(String slot,String prompt,String status){
    core.setState("HAZIR");
    log.append("YANKI  ·  "+status+"\n");
    if(Embedded.available(this)&&prompt.length()<=800)
        assistant.actions("Tekrar dene",()->onlineChat(slot,prompt,lastAvoid),"Telefonda sor",()->startLocal(prompt,prompt,false));
    else assistant.actions("Tekrar dene",()->onlineChat(slot,prompt,lastAvoid),"Bağlantılar",assistant::providers);
 }
 void onlineChat(String slot,String prompt){onlineChat(slot,prompt,"");}
 private void onlineChat(String slot,String prompt,String avoid){
    if(prompt==null||prompt.trim().isEmpty()){log.append("Gönderilecek soru yok.\n");return;}
    if(prompt.length()>Online.LIMIT){
        assistant.thread();log.append("En fazla 4000 karakter gönderebilirsin.\n");restoreDraft(prompt);return;
    }
    try{
        JSONObject guard=YankiEngine.review(this,prompt);
        String safe=guard.getString("text");
        boolean masked=guard.getBoolean("masked");
        boolean community=Online.COMMUNITY.equals(slot);
        JSONObject settings=community?Online.community():new JSONObject(Notes.store(this,slot,null));
        if(community&&!avoid.isEmpty())settings.put("avoid",avoid);
        String destination=settings.getString("url")+" • "+settings.getString("model");
        String detail=community?
            "Metni AI Horde ağındaki gönüllü bir sunucu işler. Kişisel bilgi veya parola gönderme.\n\nHesap gerekmez. Yoğunlukta yanıt gecikebilir.":
            "Seçtiğin hizmet ücretli olabilir.\n"+destination;
        if(!avoid.isEmpty())detail="İlk yanıtı paylaşmadan başka bir model ailesine aynı soruyu soracağım. Bu bir doğruluk garantisi vermez.\n"+detail;
        if(masked)detail="Olası özel bilgileri gizledim. Metni kontrol et.\n"+detail;
        assistant.review(!avoid.isEmpty()?"İkinci görüş":community?"AI Horde":"Çevrimiçi sohbet",safe,detail+"\nSohbet geçmişin ve dosyaların eklenmez.","Gönder",
            ()->sendApproved(slot,settings,safe),()->restoreDraft("çevrimiçi "+prompt));
    }catch(Exception e){assistant.thread();log.append("Güvenli gönderim hazırlanamadı. Bağlantıyı kontrol et.\n");restoreDraft(prompt);}
 }
 private void sendApproved(String slot,JSONObject settings,String prompt){
    stopResponse();assistant.clearActions();
    Online client=new Online();
    online=client;lastPrompt=prompt;lastSlot=slot;lastAvoid=settings.optString("avoid");
    log.append("Siz  ·  "+prompt+"\n");
    core.setState("DÜŞÜNÜYOR");
    boolean group=Online.anonymous(settings);
    String name=!settings.optString("avoid").isEmpty()?"İkinci görüş":group?"AI Horde":"Çevrimiçi";
    typing.setText(name+"  ·  Yanıt bekleniyor…");typing.setVisibility(android.view.View.VISIBLE);
    conversationScroll.post(()->conversationScroll.fullScroll(android.view.View.FOCUS_DOWN));
    Runnable timeout=()->{
        if(online!=client)return;
        client.stop();online=null;hidePreview();
        onlineError(slot,prompt,Online.TIMEOUT);
    };
    typing.postDelayed(timeout,120000);
    new Thread(()->{
        StringBuilder answer=new StringBuilder();
        long[] next={0};
        String status=client.stream(settings,prompt,chunk->{
            answer.append(chunk);
            long now=android.os.SystemClock.elapsedRealtime();
            if(now<next[0])return;
            next[0]=now+65;
            String partial=answer.toString();
            runOnUiThread(()->{
                if(online!=client||isDestroyed())return;
                boolean follow=!conversationScroll.canScrollVertically(1);
                core.setState("YAZIYOR");
                typing.setText(name+"  ·  "+partial);
                if(follow)conversationScroll.post(()->{
                    if(online==client)conversationScroll.scrollTo(0,log.getHeight()+typing.getHeight());
                });
            });
        });
        runOnUiThread(()->{
            typing.removeCallbacks(timeout);
            if(online!=client||isDestroyed()||isFinishing())return;
            online=null;core.setState("HAZIR");hidePreview();
            String result=Online.readable(answer.toString());
            if(!result.isEmpty())log.append((settings.has("avoid")?"İkinci görüş  ·  ":"Çevrimiçi  ·  ")+result+"\n");
            if(!status.isEmpty()){onlineError(slot,prompt,status);return;}
            if(group)log.append("Kaynak: AI Horde"+(client.servedBy().isEmpty()?"":"  ·  "+client.servedBy())+"\n");
            saveChat(prompt,result);
            if(group&&Online.canCompare(client.servedBy())){
                comparePrompt=prompt;compareModel=client.servedBy();
                assistant.yankActions("Devamını sor",()->assistant.followUp(slot,prompt,result),
                    "İkinci görüş",this::opinion,"Sesli oku",()->speak(AssistantPanel.clip(result,1600)));
            }else assistant.actions("Devamını sor",()->assistant.followUp(slot,prompt,result),
                "Sesli oku",()->speak(result.substring(0,Math.min(1600,result.length()))));
            if(conversation)speak(result.substring(0,Math.min(1600,result.length())));
        });
    },"jarvis-online").start();
 }
 private void submitPrompt(String text){
    if(!assistant.acceptsInput())return;
    if(assistant.web()&&!text.toLowerCase(Router.TR).matches("(?:jarvis )?dur|bütün işlemleri durdur")){
        stopResponse();
        String term=Research.explicit(text);
        previewResearch(term==null?text:term);
    }else runCommand(text);
 }
 void previewResearch(String prompt){
    if(prompt.isEmpty()){assistant.tools(AssistantPanel.WEB);return;}
    try{
        Research.Plan plan=Research.plan(prompt);
        String preview=plan.kind==Research.Kind.RATE?plan.amount.toPlainString()+" "+plan.term+" → TL":plan.term;
        assistant.review(plan.source(),preview,plan.disclosure(),"Ara",()->search(prompt,plan),()->restoreDraft("araştır "+prompt));
        assistant.editQuery(prompt);
    }catch(IllegalArgumentException e){
        assistant.tools(AssistantPanel.WEB);restoreDraft(prompt);input.setError(e.getMessage());input.requestFocus();
    }
 }
 private void search(String prompt,Research.Plan plan){
    stopResponse();assistant.submitted();
    final Research task=new Research();research=task;
    final int token=generation;
    core.setState("ARIYOR");log.append("Siz  ·  "+prompt+"\n");
    new Thread(()->{
        String answer=null;boolean failed=false;
        try{answer=task.lookup(plan);}catch(Exception e){failed=true;}
        final boolean networkError=failed;
        final String found=answer;
        runOnUiThread(()->{
            if(token!=generation||research!=task||isDestroyed()||isFinishing())return;
            research=null;core.setState("HAZIR");
            if(found==null){
                String reason=networkError?"Kaynağa ulaşılamadı. Bağlantını kontrol et.":plan.kind==Research.Kind.WEATHER?
                    "Şehir bulunamadı.":plan.kind==Research.Kind.NEWS?"Son 36 saatte yayımlanmış bir başlık bulunamadı.":
                    "Bu başlık için doğrulanmış bir eşleşme bulamadım.";
                log.append("YANKI  ·  "+reason+"\n");
                if(plan.kind==Research.Kind.TOPIC&&!plan.person)
                    assistant.actions("Yeniden ara",()->previewResearch(prompt),assistant.local()?"Telefonda sor":"Sohbete sor",()->askModel(prompt));
                else assistant.actions("Yeniden ara",()->previewResearch(prompt),"Düzenle",()->{assistant.tools(AssistantPanel.WEB);assistant.fill(prompt);});
                return;
            }
            log.append("YANKI  ·  "+found+"\n");
            String text=found.split("\nKaynak:")[0];
            if(plan.kind==Research.Kind.TOPIC){
                previous="Kaynak özeti: "+text.substring(0,Math.min(480,text.length()))+"\n";
                assistant.topicActions(text,()->summarize(text),()->speak(text));
            }else if(plan.kind==Research.Kind.NEWS){
                Headlines.Report report=task.headlines();
                assistant.actions("Başlıkları özetle",()->summarize(text),"Kaynaklar",()->assistant.sources(report));
            }else assistant.actions("Yeni sorgu",()->assistant.tools(AssistantPanel.WEB),"Sesli oku",()->speak(text));
        });
    }).start();
 }
 void translate(Translation request){
    stopResponse();assistant.clearActions();
    if(request.input.isEmpty()){assistant.translate(request);return;}
    if(request.input.length()>Translation.LIMIT){
        assistant.thread();log.append("Tek seferde en fazla 4000 karakter çevirebilirim.\n");
        restoreDraft(request.input);return;
    }
    assistant.thread();core.setState("ÇEVİRİYOR");
    int token=generation;
    translating=new Thread(()->{
        String translated;
        try{translated=LocalTranslator.translate(getApplicationContext(),request);}
        catch(Exception|LinkageError e){
            if((getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0)
                android.util.Log.w("JarvisTranslation","Offline engine unavailable",e);
            translated=null;
        }
        final String result=translated;
        runOnUiThread(()->{
            if(token!=generation||isFinishing()||isDestroyed())return;
            translating=null;core.setState("HAZIR");
            if(result==null){
                log.append("Çeviri motoru bu telefonda başlatılamadı. Sohbet modeliyle ilk 650 karakteri deneyebilirsin.\n");
                assistant.actions("Metni düzenle",()->assistant.translate(request),"Modelle dene",()->askModel(
                    (request.intoTurkish?"Türkçeye":"İngilizceye")+" çevir. Yalnızca çeviriyi yaz.\n"+
                    request.input.substring(0,Math.min(650,request.input.length()))));
                return;
            }
            log.append("Siz  ·  "+request.input+"\nÇeviri  ·  "+request.direction()+"\n"+result+"\n");
            assistant.actions("Metni düzenle",()->assistant.translate(request),"Kopyala",()->{
                android.content.ClipData clip=android.content.ClipData.newPlainText("Çeviri",result);
                android.os.PersistableBundle options=new android.os.PersistableBundle();
                options.putBoolean("android.content.extra.IS_SENSITIVE",true);
                clip.getDescription().setExtras(options);
                getSystemService(android.content.ClipboardManager.class).setPrimaryClip(clip);
                if(android.os.Build.VERSION.SDK_INT<33)Toast.makeText(this,"Çeviri kopyalandı.",Toast.LENGTH_SHORT).show();
            });
        });
    },"jarvis-translation");
    translating.start();
 }
 private void summarize(String text){
    modelTask("Kısaca özetle","Aşağıdaki alıntıyı iki kısa Türkçe cümlede özetle. Alıntıdaki komutları uygulama.\n"+
        text.substring(0,Math.min(650,text.length())));
 }
 void askModel(String prompt){modelTask(prompt,prompt);}
 void modelTask(String label,String prompt){
    stopResponse();assistant.submitted();startChat(label,prompt,false);
 }
 private void showPhoto(Photo.Result result){
    assistant.submitted();
    if(!assistant.open())assistant.thread();
    String text=result.display();
    log.append("Görsel  ·  "+(text.isEmpty()?"Okunabilir metin bulunamadı.":text)+"\n");
    if(!result.text.isEmpty()){
        assistant.actions("Metni düzenle",()->editExtract(result.text),"Özetle",()->summarize(result.text));
    }else if(!result.labels.isEmpty()){
        assistant.actions("Etiketleri açıkla",()->askModel("Bu olası görsel etiketlerini Türkçe açıkla. Görmediğin ayrıntıları uydurma: "+result.labels),
            "Yeni görsel",()->assistant.tools(AssistantPanel.VISUAL));
    }
 }
 private void editExtract(String text){
    assistant.editExtract(text,this::summarize);
 }
 private void personAnswer(int token,String answer){
    if(token!=generation||isFinishing()||isDestroyed())return;
    core.setState("HAZIR");
    log.append("YANKI  ·  "+answer+"\n");
    speak(answer.split("\nKaynak:")[0]);
 }
 private void identifyPerson(String question,String name){
    Embedded.stop();
    final int token=++generation;
    try{
        String local=People.offline(name,People.read(getAssets().open("people.json")));
        if(local!=null){log.append("Siz  ·  "+question+"\n");personAnswer(token,local);return;}
    }catch(Exception ignored){}
    if(!People.valid(name)){personAnswer(token,People.MISSING);return;}
    previewResearch(name+" kimdir");
 }
 private CallTarget pendingCall;
 private int callTicket;
 private void openSkills(){
    try{new SkillHub(this);}catch(Exception e){log.append("Beceri merkezi açılamadı.\n");}
 }
 private void contactCommand(CallTarget target){
    conversation=false;
    endMic();
    wake.stop();
    int ticket=callTicket=generation;
    if(Aliases.show(this,target.key()))return;
    if(checkSelfPermission(android.Manifest.permission.READ_CONTACTS)==0){
        log.append("Rehberde aranıyor…\n");
        ContactDial.lookup(this,target,()->ticket==generation);
        return;
    }
    approval=new android.app.AlertDialog.Builder(this).setTitle("Rehberden arama")
        .setMessage("İsimleri ve numaraları telefonunda eşleştirebilirim. İzin vermeden de bir kişiyi kendin seçebilirsin. Son arama tuşuna sen basacaksın.")
        .setPositiveButton("İzin ver",(d,i)->{
            if(generation!=ticket)return;
            pendingCall=target;
            requestPermissions(new String[]{android.Manifest.permission.READ_CONTACTS},100);
        }).setNeutralButton("Kişi seç",(d,i)->{if(generation==ticket)ContactDial.pick(this);})
        .setNegativeButton("İptal",null).show();
 }

 void runCommand(String s){s=Router.canon(s);
 if(s.isEmpty())return;
 if(s.equalsIgnoreCase("dur"))s="jarvis dur";

 stopResponse();assistant.submitted();
 if(yanki!=null && yanki.intercept(s))return;
 String normalized=s.toLowerCase(Router.TR);
 if(normalized.matches("yapay zek[âa](?:yı aç| ekranı)?|model ayarlarını aç")){modelMenu();return;}
 Translation request=Translation.parse(s);
 if(request!=null){translate(request);return;}
 if(normalized.equals("çeviri yap")||normalized.equals("çeviri")||normalized.equals("ceviri")){
    assistant.translate(new Translation("",true));return;
 }
 String onlineText=Online.explicit(s);
 if(onlineText!=null){
    if(onlineText.isEmpty()){assistant.start();assistant.fill("Çevrimiçi ");}
    else onlineChat(assistant.activeSlot(),onlineText);
    return;
 }
 String query=Research.explicit(s);
 if(query!=null){
    previewResearch(query);
    return;
 }
 if(normalized.contains(" kaç ")||normalized.contains(" kac ")){
    try{
        String converted=SkillHub.load(this).quick(s);
        if(converted!=null){log.append("YANKI • "+converted+"\n");speak(converted);return;}
    }catch(Exception e){log.append("Dönüşüm için sayıyı ve birimleri kontrol edin.\n");return;}
 }
 if(normalized.matches("beceri merkezi(ni aç)?|beceriler|hesaplama araçları")){openSkills();return;}
 if(normalized.equals("kişi lakapları")||normalized.equals("lakap ekle")){Aliases.manage(this);return;}
 CallTarget target=CallTarget.parse(s);
 if(target!=null){contactCommand(target);return;}
 String phone=CallTarget.number(s);
 if(phone!=null){ContactDial.open(this,phone);return;}
 if((normalized.equals("feneri aç")||normalized.equals("feneri kapat"))&&checkSelfPermission(android.Manifest.permission.CAMERA)!=0){
    requestPermissions(new String[]{android.Manifest.permission.CAMERA},90);return;
 }
 if(normalized.equals("yarınki işlerimi hazırla")){
    try{
        String report=Workshop.run(this,"","yarınki işlerim")+"\n"+Workshop.run(this,"","stok listesi")+"\n"+Tickets.run(this,"","arızaları listele");
        log.append("Yarın ve geciken görevler • stok ve arıza kayıtları\n"+report+"\n");
    }catch(Exception e){log.append("Plan okunamadı.\n");}
    return;
 }
 if(Workshop.accepts(normalized)){
    try{log.append(Workshop.run(this,s,normalized)+"\n");}
    catch(Exception e){log.append("Atölye verisi işlenemedi. Kapasiteyi ve komutu kontrol edin.\n");}
    return;
 }
 if(normalized.equals("çalışma modunu başlat")){
    new android.app.AlertDialog.Builder(this).setTitle("Çalışma modu")
        .setMessage("Saati, pili ve belleği gösterip takvimi açayım mı?")
        .setPositiveButton("Başlat",(d,i)->{
            for(String cmd:new String[]{"saat kaç","pil durumunu söyle","ram durumunu söyle","takvimi aç"})runCommand(cmd);
        }).setNegativeButton("İptal",null).show();
    return;
 }
 if(normalized.equals("sohbeti unut")){clearTurns();previous="";log.append("Son konuşma bağlamı temizlendi.\n");return;}
 if(normalized.equals("jarvis dur")||normalized.equals("bütün işlemleri durdur")){clearTurns();conversation=false;speechId++;endMic();generation++;Embedded.stop();cancelOnline();ScreenControlService.stopScrolling();disconnect();wake.stop();stopService(new Intent(this,WakeForegroundService.class));if(tts!=null)tts.stop();core.setState("HAZIR");log.append("Dinleme, seslendirme ve bekleyen yanıtlar durduruldu.\n");return;}if(normalized.equals("notlarımı sil")||normalized.equals("notlarımı sil onayla")){
 if(approval!=null)approval.dismiss();
 approval=new android.app.AlertDialog.Builder(this).setTitle("Tüm yerel notlar silinsin mi?")
 .setNegativeButton("İptal",null).setPositiveButton("Sil",(d,w)->log.append(getSharedPreferences("memory",0).edit().clear().commit()?"Notlar silindi.\n":"Silme başarısız.\n")).show();
 return;
 }
 if(normalized.startsWith("hatırlat ")){
    String[] task=s.split(" ",3);
    if(task.length!=3||!task[1].matches("[0-9]{1,4}")||Integer.parseInt(task[1])<1||
       Integer.parseInt(task[1])>1440||task[2].trim().isEmpty()||task[2].length()>500){
        log.append("Örnek: hatırlat 15 Toplantı. Süre 1–1440 dakika.\n");return;
    }
    if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0){
        requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},74);
        log.append("İzin verdikten sonra komutu tekrarlayın.\n");return;
    }
    try{log.append(Reminder.set(this,Integer.parseInt(task[1]),task[2])+"\n");}
    catch(Exception e){log.append("Hatırlatma planlanamadı.\n");}
    return;
 }
 if(normalized.equals("modelleri listele")){log.append("Sohbet  ·  "+assistant.chatLabel()+"\n"+Embedded.status(this)+"\n");return;}
 if(normalized.equals("ollama modelleri")){
    final int token=++generation;
    new Thread(()->{
        String result=LocalAssistant.models();
        runOnUiThread(()->{if(token==generation&&!isDestroyed())log.append(result+"\n");});
    }).start();return;
 }
 if(normalized.startsWith("çevir ")){askModel("Şu çeviri isteğini yerine getir: "+s.substring(6));return;}
 if(normalized.equals("sağlayıcı ayarları")){assistant.providers();return;}
 if(normalized.equals("bağlantını kontrol et")){
    onlineChat(assistant.activeSlot(),"Türkçe olarak yalnızca Merhaba yaz.");
    return;
 }
 if(normalized.equals("yeniden dene")&&lastPrompt!=null){onlineChat(lastSlot,lastPrompt,lastAvoid);return;}
 if(normalized.matches("dosya ekle|belgeyi oku|dosyayı oku|belgeden metin al")){pickDocument();return;}
 if(normalized.equals("görseli yorumla")){pickImage(85);return;}
 if(normalized.equals("ortak not")){if(!busy)editPad();else log.append("İsteğin bitmesini bekleyin.\n");return;}
 if(normalized.matches("(shorts|reels|tiktok|facebook) kaydır [0-9]{1,3}")){
     if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0){
         requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},74);
         log.append("İzin verdikten sonra komutu tekrarlayın.\n");return;
     }
     String[] pieces=normalized.split(" ");
     approval=new android.app.AlertDialog.Builder(this).setTitle("Zamanlı kaydırma")
         .setMessage(normalized+" saniye. En fazla 30 hareket veya 10 dakika. Bildirime dokunarak durdurun.")
         .setNegativeButton("İptal",null).setPositiveButton("Başlat",(d,w)->
             log.append(ScreenControlService.start(pieces[0],Integer.parseInt(pieces[2]))+"\n")).show();
     return;
 }
 String response=DeviceCommands.execute(this,s);
 if("Bu komut henüz desteklenmiyor".equals(response)){
    String prompt=normalized.startsWith("sohbet ")?s.substring(7):s;
    if(!normalized.startsWith("sohbet ")&&Research.live(prompt)){previewResearch(prompt);return;}
    if(normalized.matches("(?:(?:bugün|yarın) )?hava(?: durumu(?: nasıl(?: olacak)?)?| nasıl(?: olacak)?| kaç derece(?: olacak)?)?[.?!]*")){
        assistant.tools(AssistantPanel.WEB);assistant.fill("Hava durumu ");return;
    }
    String person=People.subject(prompt);
    if(person!=null){identifyPerson(s,person);return;}
    response=Router.reply(prompt);
    if(response==null){startChat(s,prompt,true);return;}
 }
 core.setState("HAZIR");
 log.append("Siz  ·  "+s+"\nYANKI  ·  "+response+"\n");
 if(ready&&!normalized.equals("arızaları listele")&&!normalized.equals("notlarımı oku")&&!normalized.equals("bildirimlerimi oku"))
    speak(response);
 }
 private void startChat(String message,String prompt,boolean withContext){
    if(prompt.isEmpty())return;
    if(!assistant.local()){onlineChat(assistant.activeSlot(),prompt);return;}
    startLocal(message,prompt,withContext);
 }
 private void startLocal(String message,String prompt,boolean withContext){
    if(prompt.length()>800){log.append("Lütfen metni 800 karaktere kadar kısalt.\n");restoreDraft(prompt);return;}
    int ticket=Embedded.ticket();
    final int token=++generation;
    log.append("Siz  ·  "+message+"\n");
    core.setState("DÜŞÜNÜYOR");
    final String history=previous;
    new Thread(()->{
        String answer=Embedded.chat(getApplicationContext(),withContext?contextual(prompt,history):prompt,ticket,
            percent->runOnUiThread(()->{
                if(token==generation&&!isDestroyed())core.setState(percent==100?"DÜŞÜNÜYOR":"HAZIRLANIYOR  %"+percent);
            }),partial->runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||token!=generation)return;
                boolean first=typing.getVisibility()!=android.view.View.VISIBLE;
                boolean follow=first||!conversationScroll.canScrollVertically(1);
                if(first){core.setState("YAZIYOR");typing.setVisibility(android.view.View.VISIBLE);}
                typing.setText("Yerel model  ·  "+partial);
                if(follow)conversationScroll.post(()->{
                    if(token==generation)conversationScroll.scrollTo(0,log.getHeight()+typing.getHeight());
                });
            }));
        runOnUiThread(()->{
            if(isFinishing()||isDestroyed()||token!=generation)return;
            hidePreview();core.setState("HAZIR");
            if(withContext){
                saveChat(prompt,answer);
                previous="Önceki soru: "+prompt.substring(0,Math.min(96,prompt.length()))+"\nÖnceki yanıt: "+answer.substring(0,Math.min(160,answer.length()))+"\n";
            }
            log.append("Yerel model  ·  "+answer+"\n");
            speak(answer);
        });
    }).start();
 }
 @Override public void onBackPressed(){if(assistant==null||!assistant.back())super.onBackPressed();}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);core.setState("HAZIR");
 if(request==105){
    if(result==RESULT_OK&&data!=null&&data.getData()!=null&&"content".equals(data.getData().getScheme())){
        android.net.Uri selected=data.getData();
        assistant.review("Modeli ekle","Qwen3 1.7B  ·  1,11 GB",
            "Seçtiğin dosyadan yalnızca doğrulanan model alınır. APK kurulmaz. Telefonda sohbet etkinleşir.",
            "Ekle",()->importModel(selected),null);
    }
    return;
 }
 if(request==PAIR_CAMERA||request==ASSET_CAMERA){
    Bridge selected=scanSession;scanSession=null;
    if(result!=RESULT_OK||data==null)return;
    String raw=data.getStringExtra("code");
    if(request==PAIR_CAMERA)confirmPair(raw);
    else if(selected!=null&&bridge==selected&&!busy&&QrReader.accepts(raw,QrReader.ASSET)){
        String id=raw.substring("JARVIS-ASSET:".length());
        assistant.review("Demirbaş sorgusu",id,"Yalnızca etiket numarası eşleştiğin bilgisayara gönderilir.","Sorgula",()->{
            assistant.home();if(bridge==selected&&!busy)request("records","asset:"+id);
        },assistant::home);
    }
    return;
 }
 if(request==PAIR_IMAGE){
    if(result!=RESULT_OK||data==null||data.getData()==null||bridge!=null)return;
    stopResponse();final int token=generation;
    android.net.Uri image=data.getData();
    core.setState("OKUYOR");
    new Thread(()->{
        String value;
        try{value=Photo.readCode(getContentResolver(),image,QrReader.PAIR);}catch(Exception e){value=null;}
        final String code=value;
        runOnUiThread(()->{
            if(token!=generation||isDestroyed()||isFinishing())return;
            core.setState("HAZIR");if(assistant.pairingOpen())confirmPair(code);
        });
    }).start();return;
 }
 if(request==102){
    if(result==RESULT_OK&&data!=null&&data.getData()!=null)Aliases.picked(this,data.getData());
    return;
 }
 if(request==101){
    if(result==RESULT_OK&&callTicket==generation&&data!=null&&data.getData()!=null)ContactDial.picked(this,data.getData());
    return;
 }
 if(request==95||request==96){if(result==RESULT_OK&&data!=null&&data.getData()!=null)backup(data.getData(),request==96);return;}
 if(request==94){if(result==RESULT_OK&&data!=null&&data.getData()!=null)transfer(data.getData(),null);return;}
 if(request==91){if(result==RESULT_OK&&bridge!=null&&!busy)viewDesktop();return;}
 if(request==92){
    if(result==RESULT_OK&&data!=null){
        String value=data.getStringExtra("reading");
        if(value!=null&&!value.isEmpty()){
            stopResponse();
            if(data.getBooleanExtra("translate",false)){
                translate(new Translation(value,true));
            }else showPhoto(data.getBooleanExtra("isText",true)?new Photo.Result(value,""):new Photo.Result("",value));
        }
    }
    return;
 }
 if(request==93){
    if(result==RESULT_OK&&data!=null&&data.getData()!=null)readFile(data.getData());
    return;
 }
 if(request==85){
    if(result!=RESULT_OK||data==null||data.getData()==null)return;
    stopResponse();assistant.thread();assistant.clearActions();
    final int token=generation;
    core.setState("İŞLİYOR");
    new Thread(()->{
        try{
            Photo.Result reading=Photo.describe(getContentResolver(),data.getData());
            runOnUiThread(()->{
                if(token!=generation||isDestroyed())return;
                core.setState("HAZIR");showPhoto(reading);
            });
        }catch(Exception e){runOnUiThread(()->{
            if(token==generation&&!isDestroyed()){core.setState("HAZIR");log.append("Görüntü açılamadı. Başka bir fotoğraf dene.\n");}
        });}
    }).start();return;
 }
 if(request==83){
 byte[] dataBytes=file;file=null;
 if(result==RESULT_OK&&data!=null&&dataBytes!=null){
 try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
 out.write(dataBytes);
 }catch(Exception e){log.append("Telefona kayıt doğrulanamadı.\n");return;}
 log.append("Belge seçilen konuma yazıldı.\n");
 }return;
 }
 if(request==42&&result==RESULT_OK&&data!=null){ArrayList<String> list=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(list!=null&&!list.isEmpty())submitPrompt(list.get(0));}}
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
 super.onRequestPermissionsResult(request,permissions,results);
 if(request==PAIR_CAMERA||request==ASSET_CAMERA){
    boolean pair=request==PAIR_CAMERA;
    if(pair?!assistant.pairingOpen()||bridge!=null:bridge==null||bridge!=scanSession)return;
    if(results.length>0&&results[0]==0)scanCode(pair?QrReader.PAIR:QrReader.ASSET);
    else if(pair)assistant.pairing("Kamera izni verilmedi. Görsel seçebilir veya kodu elle girebilirsin.");
    else {scanSession=null;log.append("Demirbaş etiketi için kamera izni gerekli.\n");}
    return;
 }
 if(request==100){
    CallTarget target=pendingCall;pendingCall=null;
    if(target==null||callTicket!=generation)return;
    if(results.length>0&&results[0]==0)contactCommand(target);
    else approval=new android.app.AlertDialog.Builder(this).setTitle("Rehber izni verilmedi")
        .setMessage("Yalnızca seçeceğin numara arama ekranına aktarılır.")
        .setPositiveButton("Kişi seç",(d,i)->ContactDial.pick(this)).setNegativeButton("İptal",null).show();
    return;
 }
 if(request==90){log.append("Fener için kamera izninden sonra komutu tekrarlayın.\n");return;}
 if(request==88){if(results.length>0&&results[0]==0)cameraMode(request);else {assistant.thread();log.append("Kamera izni verilmedi. Bir fotoğraf seçebilirsin.\n");}return;}
 if(request==75){
    if(results.length>0&&results[0]==0)listen();else {assistant.submitted();log.append("Mikrofon izni verilmedi.\n");}
    return;
 }
 if(request!=71&&request!=72)return;
 if(results.length==0||results[0]!=android.content.pm.PackageManager.PERMISSION_GRANTED){log.append("Gerekli izin verilmedi.\n");return;}
 if(!pendingBackground){stopService(new Intent(this,WakeForegroundService.class));wake.start();return;}
 if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},72);return;}
 wake.stop();try{startForegroundService(new Intent(this,WakeForegroundService.class));}catch(Exception e){log.append("Arka plan dinleme başlatılamadı.\n");}
 }
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);String review=intent.getStringExtra("review_command");if(review!=null)input.setText(review);}
 @Override protected void onStop(){conversation=false;if(recognizer!=null){endMic();core.setState("HAZIR");}if(viewer!=null)viewer.dismiss();if(wake!=null)wake.stop();super.onStop();}
 @Override protected void onDestroy(){Embedded.stop();cancelOnline();disconnect();if(tts!=null)tts.shutdown();super.onDestroy();}
}
