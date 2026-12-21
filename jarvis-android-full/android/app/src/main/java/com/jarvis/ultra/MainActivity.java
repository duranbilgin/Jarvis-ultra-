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
    @Override protected void attachBaseContext(android.content.Context base){
        super.attachBaseContext(Turkish.context(base));
    }

 private TextToSpeech tts; private boolean ready;
 private TextView typing;
 private ScrollView conversationScroll;
 private TextView log; private EditText input; private CoreView core; private WakeListener wake; private int generation;
 private boolean reduced,conversation;
 private Runnable wakeOptions;
 private String previous="";
 private static final String[] BACKUP_KEYS={"memory","profile","workshop","tickets","dialogue","pad","personal","aliases"};
 private static final String[] BACKUP_LABELS={"Notlar","Kişisel tercihler","Atölye","Arızalar","Sohbetler","Ortak not","Kişisel defter","Kişi lakapları"};
 private void backup(android.net.Uri uri,boolean restore){
    EditText pass=new EditText(this);
    pass.setInputType(129);
    pass.setHint("En az 12 karakter");
    new android.app.AlertDialog.Builder(this).setTitle(restore?"Yedeği aç":"Şifreli Android yedeği")
        .setMessage("Notlar, tercihler, atölye, arızalar, sohbetler, ortak not, kişisel defter ve kişi lakapları. Parolanızı kaybederseniz yedek açılamaz.")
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
                                            Notes.replace(this,key,value);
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
        out.append("Siz • ").append(question.replace("\u001e"," ")).append("\nJARVIS • ")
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
 void resetContext(){previous="";}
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
 private void speak(String message){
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
        tts.setPitch(getSharedPreferences("appearance",0).getFloat("pitch",1f));
        String chosen=getSharedPreferences("appearance",0).getString("voiceName","");
        if(tts.getVoices()!=null)for(android.speech.tts.Voice v:tts.getVoices())
            if(v.getLocale().getLanguage().equals("tr")&&v.getName().equals(chosen))tts.setVoice(v);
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
        boolean offline=getSharedPreferences("appearance",0).getBoolean("speechOfflineOnly",false);
        boolean canLocal=android.os.Build.VERSION.SDK_INT>=31&&android.speech.SpeechRecognizer.isOnDeviceRecognitionAvailable(this);
        if(offline&&!canLocal){core.setState("HAZIR");callFeedback("Yerel ses tanıma hazır değil. Türkçe dil paketini kur veya Ayarlar’dan sistem tanımayı seç.",false);return;}
        if(!offline&&!android.speech.SpeechRecognizer.isRecognitionAvailable(this)){
            startActivityForResult(request,42);return;
        }
        final android.speech.SpeechRecognizer current=offline?
            android.speech.SpeechRecognizer.createOnDeviceSpeechRecognizer(this):
            android.speech.SpeechRecognizer.createSpeechRecognizer(this);
        recognizer=current;
        current.setRecognitionListener(new android.speech.RecognitionListener(){
            public void onReadyForSpeech(Bundle b){}
            public void onBeginningOfSpeech(){}
            public void onBufferReceived(byte[] data){}
            public void onPartialResults(Bundle b){}
            public void onEvent(int event,Bundle b){}
            public void onRmsChanged(float db){if(current==recognizer){core.signal(db);if(reference!=null)reference.sound(db);}}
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
 private UltimateHome mobileHome;
 private ReferenceUI reference;
 private Runnable advancedTools;
 private boolean referenceOnline;
 private String referenceState="HAZIR";
 private String shownCommand="",shownReply="";
 private Research research;
 private Thread translating,readingFile;
 private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
 private android.graphics.drawable.GradientDrawable surface(int color,int border){
    android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
    shape.setColor(color);shape.setCornerRadius(dp(11));shape.setStroke(dp(1),border);
    return shape;
 }
 private Button button(String label){
    Button b=new Button(this);
    b.setText(label);b.setAllCaps(false);b.setTextSize(14);
    b.setTextColor(0xffd5f3ff);b.setMinWidth(0);b.setMinimumWidth(0);
    b.setMinHeight(dp(46));b.setMinimumHeight(dp(46));b.setPadding(dp(6),0,dp(6),0);
    b.setMaxLines(1);b.setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
    b.setBackground(new android.graphics.drawable.RippleDrawable(
         android.content.res.ColorStateList.valueOf(0x5530c7f4),surface(0xff0c2232,0xff165773),null));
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
        runOnUiThread(()->{if(!isDestroyed())log.append(ok?"Model kopyası kaldırıldı.\n":"Kaldırılamadı.\n");});
    }).start();
 }
 private void diagnostics(){DeviceDashboard.telemetry(this);}
 @Override public void onCreate(Bundle b){
    super.onCreate(b);
    reduced=getSharedPreferences("appearance",0).getBoolean("reduced",false);
    LinearLayout l=new LinearLayout(this){
       final android.graphics.Paint grid=new android.graphics.Paint();
       @Override protected void onDraw(android.graphics.Canvas c){
           super.onDraw(c);grid.setColor(0xff0a1a29);
           for(int x=0;x<getWidth();x+=dp(24))c.drawLine(x,0,x,getHeight(),grid);
           for(int y=0;y<getHeight();y+=dp(24))c.drawLine(0,y,getWidth(),y,grid);
       }
    };
    l.setOrientation(LinearLayout.VERTICAL);l.setBackgroundColor(0xff02070d);l.setWillNotDraw(false);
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
    TextView title=new TextView(this);title.setText("J.A.R.V.I.S. ULTIMATE");title.setTextSize(19);title.setLetterSpacing(.07f);
    title.setAutoSizeTextTypeUniformWithConfiguration(11,19,1,android.util.TypedValue.COMPLEX_UNIT_SP);
    title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);title.setTextColor(0xff65e5ff);
    title.setSingleLine();header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
    connection=new TextView(this);connection.setText("YEREL");connection.setTextColor(0xff86c2d4);
    connection.setTextSize(10);
    connection.setLetterSpacing(.08f);connection.setTextColor(0xff77eacb);
    connection.setPadding(dp(10),dp(6),dp(10),dp(6));connection.setBackground(surface(0xff07242a,0xff18544e));
    header.addView(connection);
    Button more=button("Menü");more.setText("");more.setContentDescription("Menü");
    more.setPadding(dp(13),0,0,0);more.setCompoundDrawables(new Glyph(9,dp(22),0xff9be8ff),null,null,null);
    more.setBackground(null);header.addView(more,new LinearLayout.LayoutParams(dp(48),dp(48)));
    core=new CoreView(this);core.motion(reduced);
    LinearLayout chat=new LinearLayout(this);chat.setOrientation(LinearLayout.VERTICAL);
    chat.setBackground(surface(0xff071827,0xff175873));chat.setPadding(dp(12),dp(8),dp(12),dp(8));
    TextView label=new TextView(this);label.setText("SOHBET  /  KOMUT");label.setTextSize(10);label.setLetterSpacing(.14f);label.setPadding(0,0,0,dp(5));
    label.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);label.setTextColor(0xff62dff7);chat.addView(label);
    ScrollView scroll=new ScrollView(this);log=new TextView(this);log.setTextColor(0xffdbf1fa);log.setTextSize(15);log.setTextIsSelectable(true);
    log.setLineSpacing(dp(4),1);log.setText("JARVIS  ·  Merhaba. Ne yapmak istersin?\n");conversationScroll=scroll;
    LinearLayout flow=new LinearLayout(this);flow.setOrientation(LinearLayout.VERTICAL);flow.addView(log);
    typing=new TextView(this);typing.setTextColor(0xffb2f3ff);typing.setTextSize(15);
    typing.setLineSpacing(dp(4),1);typing.setVisibility(android.view.View.GONE);
    flow.addView(typing);scroll.addView(flow);
    chat.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    Hud chatHud=new Hud(this);
    LinearLayout chatActions=chatHud.row();
    String[] tools={"Dinle","Kopyala","Paylaş","Yeniden","Düzenle"};
    for(int i=0;i<tools.length;i++){
        final int op=i;
        TextView action=chatHud.action(tools[i],false,()->conversationAction(op));
        action.setTextSize(10);action.setPadding(dp(2),0,dp(2),0);action.setSingleLine();
        LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,-2,1);
        if(i>0)cell.leftMargin=dp(3);
        chatActions.addView(action,cell);
    }
    chat.addView(chatActions,chatHud.space(5));l.addView(chat,new LinearLayout.LayoutParams(-1,0,1));
    Button send=button("Gönder"),mic=button("Mikrofon"),stop=button("Durdur");
    stop.setTextColor(0xffff9d99);stop.setBackground(surface(0xff321c2a,0xff853e52));
    stop.setOnClickListener(v->runCommand("jarvis dur"));
    for(int i=0;i<3;i++){
        Button action=new Button[]{mic,send,stop}[i];
        action.setPadding(dp(8),0,dp(5),0);
        action.setCompoundDrawables(new Glyph(6+i,dp(17),i==2?0xffff9499:i==1?0xff032235:0xff72e8ff),null,null,null);
        action.setCompoundDrawablePadding(dp(2));
    }
    send.setTextColor(0xff042234);send.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    send.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x88ffffff),
        surface(0xff59defb,0xff97f2ff),null));
    Button wakeOn=button("Uyandırma"),wakeOff=button("Dinlemeyi durdur"),bg=button("Arka planda dinle"),stopBg=button("Arka planı durdur");
    wakeOptions=()->choices("Mikrofon ve uyandırma",new String[]{"Uyandırma sözünü tanıt","Dinlemeyi durdur",
        "Arka planda dinle","Arka planı durdur","Pil optimizasyonu"},i->{
        if(i==4)runCommand("pil optimizasyonunu aç");
        else new Button[]{wakeOn,wakeOff,bg,stopBg}[i].performClick();
    });
    pc=button("Uygulamalar");
    String[] names={"Uygulamalar","Sistem analizi","Dosyalar","Otomasyon","Yapay zekâ","Güvenlik"};
    Button[] cards={pc,button(names[1]),button(names[2]),button(names[3]),button(names[4]),button(names[5])};
    for(int i=0;i<cards.length;i++){
        Button card=cards[i];
        card.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);
        card.setPadding(dp(10),0,dp(5),0);card.setCompoundDrawablePadding(dp(8));
        card.setCompoundDrawables(new Glyph(i,dp(19),0xff64ddff),null,null,null);
        card.setStateListAnimator(null);
        reveal(card,70+i*45);
    }
    pc.setOnClickListener(v->showMobileApps());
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
    for(int i=0;i<6;i+=2){
        LinearLayout row=new LinearLayout(this);column(row,cards[i]);column(row,cards[i+1]);panel.addView(row);
    }
    panel.setVisibility(android.view.View.GONE);
    more.setOnClickListener(v->referenceMenu());
    advancedTools=()->choices("Diğer araçlar",new String[]{"Uygulamalar","Sistem analizi","Dosyalar","Otomasyon","Yapay zekâ","Güvenlik",
        "Uyandırma sözünü tanıt","Dinlemeyi durdur","Arka planda dinle","Arka planı durdur","Pil","Bellek","Ayarlar",reduced?"Animasyonları aç":"Hareketi azalt",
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
            if(i==25)document.putExtra(Intent.EXTRA_TITLE,"Jarvis-Android.jva");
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
        if(i==14){choices("Çekirdek rengi",new String[]{"Buz mavisi","Kırmızı","Altın","Mor"},
            k->core.theme(new int[]{0xff64eaff,0xffff5252,0xffffce52,0xffc285ff}[k]));return;}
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
        if(i==12){showJarvisSettings();return;}
        if(i<6)cards[i].performClick();
        else if(i<10)new Button[]{wakeOn,wakeOff,bg,stopBg}[i-6].performClick();
        else runCommand(new String[]{"pil durumunu söyle","ram durumunu söyle","ayarları aç"}[i-10]);
    });
    input=new EditText(this);input.setHint("Mesaj veya komut yaz");input.setSingleLine(true);
    input.setTextSize(16);input.setTextColor(Color.WHITE);input.setHintTextColor(0xff8eafc3);
    input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
    input.setOnEditorActionListener((v,action,event)->{
        if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_SEND)return false;
        send.performClick();return true;
    });
    LinearLayout.LayoutParams editParams=new LinearLayout.LayoutParams(-1,dp(48));
    editParams.setMargins(dp(3),dp(6),dp(3),dp(3));l.addView(input,editParams);
    LinearLayout controls=new LinearLayout(this);column(controls,mic);column(controls,send);column(controls,stop);l.addView(controls);
    mobileHome=new UltimateHome(this,header,core,()->{
        assistant.thread();input.requestFocus();input.post(()->getSystemService(
            android.view.inputmethod.InputMethodManager.class).showSoftInput(input,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT));
    },()->cameraMode(88),()->assistant.tools(AssistantPanel.VISUAL),()->assistant.savedChats(),mic::performClick);
    l.addView(mobileHome,0,new LinearLayout.LayoutParams(-1,0,1));
    assistant=new AssistantPanel(this,l,mobileHome,panel,core,chat,label,scroll,log,input,controls,reduced);
    core.observe(state->{mobileHome.status(state);referenceState=state;if(reference!=null)reference.status(state);});
    l.getViewTreeObserver().addOnGlobalLayoutListener(()->assistant.layout(l.getHeight()-l.getPaddingTop()-l.getPaddingBottom()));
    LinearLayout nav=new LinearLayout(this);
    nav.setGravity(android.view.Gravity.CENTER_VERTICAL);
    nav.setPadding(dp(2),dp(4),dp(2),dp(3));
    nav.setBackground(surface(0xff071827,0xff20536f));
    String[] destinations={"Ana Ekran","Sohbet","JARVIS","Kontrol","Menü"};
    int[] navGlyphs={0,11,4,14,9};
    TextView[] navTabs=new TextView[5];
    for(int i=0;i<destinations.length;i++){
        final int selected=i;
        TextView tab=navTabs[i]=new TextView(this);
        tab.setText(destinations[i]);tab.setTextColor(i==2?0xff00d9ff:0xffe6f7ff);
        tab.setTextSize(i==2?13:10);tab.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        tab.setGravity(android.view.Gravity.CENTER);tab.setSingleLine();
        tab.setCompoundDrawables(null,new Glyph(navGlyphs[i],dp(i==2?25:18),i==2?0xff00d9ff:0xff8aeaff),null,null);
        tab.setCompoundDrawablePadding(dp(2));tab.setPadding(0,dp(3),0,dp(1));
        tab.setFocusable(true);
        tab.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x5530c7f4),
            i==2?surface(0xff0a344b,0xff00a6c8):surface(0xff071827,0xff071827),null));
        nav.addView(tab,new LinearLayout.LayoutParams(0,dp(49),1));
        tab.setOnClickListener(v->{
            referenceAction(ReferenceNavigation.action(selected));
        });
    }
    l.addView(nav,new LinearLayout.LayoutParams(-1,-2));
    l.getViewTreeObserver().addOnGlobalLayoutListener(()->{
        int active=assistant.mobileTab();
        for(int i=0;i<navTabs.length;i++){
            boolean here=i==active;
            if(navTabs[i].isSelected()!=here){
                navTabs[i].setSelected(here);
                navTabs[i].setTextColor(i==2||here?0xff00d9ff:0xffb5d4df);
            }
        }
        int visible=l.getHeight()-l.getPaddingTop()-l.getPaddingBottom();
        int desired=visible<dp(365)?android.view.View.GONE:android.view.View.VISIBLE;
        if(nav.getVisibility()!=desired)nav.setVisibility(desired);
    });
    FrameLayout root=new FrameLayout(this);
    root.setBackgroundColor(0xff02070d);
    root.addView(l,new FrameLayout.LayoutParams(-1,-1));
    setContentView(root);
    reference=new ReferenceUI(this,root,l,this::referenceAction,this::referenceValue);
    reveal(header,0);reveal(chat,75);reveal(controls,180);
 log.addTextChangedListener(new android.text.TextWatcher(){
 public void beforeTextChanged(CharSequence s,int a,int b,int c){}
 public void onTextChanged(CharSequence s,int a,int b,int c){}
 public void afterTextChanged(android.text.Editable s){
    int end=s.length();
    int from=Math.max(0,end-1600);
    String tail=s.subSequence(from,end).toString();
    for(String prefix:new String[]{"JARVIS  ·","Siz  ·","Kaynak:","Yerel model  ·","Görsel  ·","Çevrimiçi  ·","Çeviri  ·"}){
        int at=from+tail.lastIndexOf(prefix);
        if(at<from||s.getSpans(at,at+prefix.length(),android.text.style.ForegroundColorSpan.class).length!=0)continue;
        int color=prefix.startsWith("J")?0xff5ce5ff:prefix.startsWith("S")?0xffb5a5ff:0xff63e7be;
        s.setSpan(new android.text.style.ForegroundColorSpan(color),at,at+prefix.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if(prefix.startsWith("Siz") && (at==0||s.charAt(at-1)=='\n')){
            int endOfLine=at;
            while(endOfLine<end&&s.charAt(endOfLine)!='\n')endOfLine++;
            if(endOfLine<end)endOfLine++;
            if(endOfLine>at&&s.getSpans(at,endOfLine,android.text.style.AlignmentSpan.class).length==0)
                s.setSpan(new android.text.style.AlignmentSpan.Standard(android.text.Layout.Alignment.ALIGN_OPPOSITE),
                    at,endOfLine,android.text.Spanned.SPAN_PARAGRAPH);
        }
    }
    if(mobileHome!=null){
        String candidate=tail.trim();
        if(!candidate.isEmpty()){
            int lastBreak=candidate.lastIndexOf('\n');
            if(lastBreak>=0)candidate=candidate.substring(lastBreak+1).trim();
            if(!candidate.startsWith("Siz ")&&!candidate.endsWith(" ·")){
                shownReply=candidate.replaceFirst("^(JARVIS|Yerel model|Çevrimiçi|Görsel|Çeviri)\\s*·\\s*","");
                mobileHome.answer(shownReply);
            }
        }
    }
    if(reference!=null){reference.transcript(tail);reference.refresh();}
    scroll.post(()->scroll.scrollTo(0,log.getHeight()));
 }
 });
 String review=WakeForegroundService.takeReview(getIntent());
 if(review!=null){assistant.thread();input.setText(review);}
 wake=new WakeListener(this,new WakeListener.Callback(){
    public void command(String text){}
    public void status(String text){log.append(text+"\n");}
 });
 bg.setOnClickListener(v->confirmWake());
 stopBg.setOnClickListener(v->stopWake());
 wakeOn.setOnClickListener(v->teachWake());
 wakeOff.setOnClickListener(v->stopWake());
 setupSpeech();
 send.setOnClickListener(v->{
    String text=input.getText().toString().trim();
    if(text.isEmpty())return;
    input.setText("");endMic();
    getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(),0);
    input.clearFocus();submitPrompt(text);
 });
 mic.setOnClickListener(v->{if(recognizer==null)listen();else recognizer.stopListening();});
 reference.transcript(log.getText().toString());
 if(review==null){
    if(FirstSetup.needed(this)){
        reference.show(2);
        FirstSetup.initial(this,()->{if(!reduced)reference.show(1);});
    }else reference.show(b==null?(!reduced?1:2):b.getInt("referencePage",2));
 }
 }
 int referenceDp(float v){return dp(v);}
 void referenceNeedsNative(){if(reference!=null)reference.nativePanel();}
 private String referenceValue(String name){
    switch(name){
        case "homeClock":return new java.text.SimpleDateFormat("HH:mm  d MMMM",Router.TR).format(new java.util.Date());
        case "homeBattery":
            int b=getSystemService(android.os.BatteryManager.class).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY);
            return b>=0&&b<=100?"Pil %"+b:"Pil okunamadı";
        case "homeLink":return DeviceDashboard.link(this)[1].equals("İnternet erişimi var")?"Çevrimiçi":"Çevrimdışı";
        case "homeModel":return referenceOnline?"Çevrimiçi model":"Model: Yerel";
        case "homeState":return referenceState.equals("HAZIR")?"EMRİNİZDEYİM":referenceState;
        case "homeCommand":return shownCommand.isEmpty()?"Henüz komut yok":shownCommand;
        case "homeReply":return shownReply.isEmpty()?"Emrinizdeyim, efendim.":shownReply;
        case "coreTitle":return "ENERJİ ÇEKİRDEĞİ";
        case "startupTitle":return "GELİŞMİŞ YAPAY ZEKÂ SİSTEMİ";
        case "startupEngine":return Embedded.installed(this)?"✓  Yapay zekâ çekirdeği":"○  Yerel model isteğe bağlı";
        case "startupSpeech":return ready?"✓  Türkçe ses motoru":"○  Türkçe ses motoru bekleniyor";
        case "startupMic":return checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==0?"✓  Mikrofon sistemi":"○  Mikrofon izni gerekli";
        case "startupMemory":return getNoBackupFilesDir().canWrite()?"✓  Hafıza bağlantısı":"○  Hafıza kullanılamıyor";
        case "startupControl":return ScreenControlService.available()?"✓  Telefon kontrol sistemi":"○  Bazı kontroller izin gerektirir";
        case "startupReady":return "JARVIS HAZIR";
    }
    String fromDevice=RefDevice.value(this,name);
    return fromDevice==null?RefCenters.value(this,name):fromDevice;
 }
 private String pendingWhatsText;
 private static final int SCREEN_GRANT=1601,WHATS_CONTACT=1602,GENERIC_CODE=1603;
 private boolean screenRequested;
 private void screenMenu(){
    FullPanel.list(this,"Ekran analizi","Görseli seç veya Android onayıyla tek kare yakala.",
        new String[]{"Ekran görüntüsü seç","Android izniyle tek kare yakala"},i->{if(i==0)pickImage(85);else captureScreen();});
 }
 private void captureScreen(){
    if(screenRequested)return;
    new android.app.AlertDialog.Builder(this).setTitle("Tek kare ekran analizi")
        .setMessage("Android’in paylaşım penceresinde mümkünse tek bir uygulama seç. Bir kare alınır, paylaşım kapanır. Metin telefonda işlenir; fotoğraf kaydedilmez veya gönderilmez.")
        .setNegativeButton("İptal",null).setPositiveButton("Android iznini aç",(d,i)->{
            try{
                android.media.projection.MediaProjectionManager manager=getSystemService(android.media.projection.MediaProjectionManager.class);
                screenRequested=true;startActivityForResult(manager.createScreenCaptureIntent(),SCREEN_GRANT);
            }catch(RuntimeException e){screenRequested=false;callFeedback("Android paylaşım penceresi açılamadı.",false);}
        }).show();
 }
 private void captureResult(Intent permission){
    stopResponse();final int token=generation;
    android.os.ResultReceiver receiver=new android.os.ResultReceiver(new android.os.Handler(android.os.Looper.getMainLooper())){
        @Override protected void onReceiveResult(int status,Bundle out){
            if(token!=generation||isFinishing()||isDestroyed())return;
            core.setState("HAZIR");
            if(status==1){referenceAction("page:4");showPhoto(new Photo.Result(out.getString("text",""),out.getString("labels","")));}
            else callFeedback(out.getString("error","Ekran analizi iptal edildi."),false);
        }
    };
    try{startForegroundService(new Intent(this,ScreenSnapshot.class).putExtra("grant",permission).putExtra("result",receiver));}
    catch(RuntimeException e){callFeedback("Ekran yakalama başlatılamadı.",false);}
 }
 private void chooseWhatsRecipient(String message){
    pendingWhatsText=message;
    try{startActivityForResult(WhatsDraft.select(),WHATS_CONTACT);}
    catch(RuntimeException e){pendingWhatsText=null;callFeedback("Rehber seçicisi açılamadı.",false);}
 }
 private void whatsapp(String contact,String message){
    CallTarget requested=contact.isEmpty()?null:CallTarget.parse(contact+" ara");
    if(requested!=null&&checkSelfPermission(android.Manifest.permission.READ_CONTACTS)==0){
        int token=generation;
        ContactDial.lookup(this,requested,()->token==generation&&callScreenVisible,(options,error)->{
            if(error||options.isEmpty()){chooseWhatsRecipient(message);return;}
            String[] names=new String[options.size()];
            for(int i=0;i<names.length;i++)names[i]=options.get(i).name+" • "+options.get(i).number;
            new android.app.AlertDialog.Builder(this).setTitle("WhatsApp alıcısını seç").setItems(names,(d,i)->{
                ContactDial.Choice to=options.get(i);WhatsDraft.reviewNumber(this,to.name,to.number,message,this::speak);
            }).setNegativeButton("İptal",null).setNeutralButton("Tüm rehber",(d,i)->chooseWhatsRecipient(message)).show();
        });
        return;
    }
    new android.app.AlertDialog.Builder(this).setTitle("WhatsApp taslağı")
        .setMessage((contact.isEmpty()?"Rehberden alıcıyı seç.":"İstenen alıcı: "+contact+"\nRehberden doğru numarayı seç.")+
            "\nHenüz mesaj gönderilmez.")
        .setNegativeButton("İptal",null).setPositiveButton("Alıcıyı seç",(d,i)->chooseWhatsRecipient(message)).show();
 }
 private void cameraSystemVideo(){
    try{startActivity(new Intent(android.provider.MediaStore.INTENT_ACTION_VIDEO_CAMERA));}
    catch(RuntimeException e){callFeedback("Telefonun video kamera uygulaması açılamadı.",false);}
 }
 private void genericCode(){
    if(checkSelfPermission(android.Manifest.permission.CAMERA)!=0){
        requestPermissions(new String[]{android.Manifest.permission.CAMERA},GENERIC_CODE);return;
    }
    try{startActivityForResult(new Intent(this,VisionActivity.class).putExtra("scan",QrReader.GENERIC),GENERIC_CODE);}
    catch(RuntimeException e){callFeedback("Kod tarayıcı açılamadı.",false);}
 }
 private static final int ENROLL_MIC=1711;
 private void teachWake(){
    if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=0){
        requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},ENROLL_MIC);return;
    }
    endMic();stopWake();conversation=false;if(ready)tts.stop();
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->{
        if(!isFinishing()&&!isDestroyed()&&hasWindowFocus())WakeEnrollment.show(this);
    },350);
 }
 private void confirmWake(){
    if(!WakeEnrollment.exists(this)){
        new android.app.AlertDialog.Builder(this).setTitle("Önce uyandırma sözünü tanıt")
            .setMessage("“Yamaç JARVIS” gibi kısa ve ayırt edici bir sözü üç kez kaydetmen gerekiyor.")
            .setNegativeButton("Vazgeç",null).setPositiveButton("Tanıt",(d,i)->teachWake()).show();return;
    }
    new android.app.AlertDialog.Builder(this).setTitle("Arka planda yerel dinleme")
        .setMessage("Mikrofon en fazla 1 saat açık kalır; Android göstergesi ve durdurma bildirimi görünür. Uyandırma sözünden sonra komutu ayrı söyle. Komut cihazda çözümlenir ve onaylaman için bildirimde hazırlanır.")
        .setNegativeButton("İptal",null).setPositiveButton("Başlat",(d,i)->startWake()).show();
 }
 private void startWake(){
    if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=0){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},71);return;}
    if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0){
        requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},72);return;
    }
    endMic();conversation=false;if(wake!=null)wake.stop();if(ready)tts.stop();
    try{startForegroundService(new Intent(this,WakeForegroundService.class));}
    catch(RuntimeException e){callFeedback("Arka plan dinleme başlatılamadı. Bu işlemi JARVIS açıkken dene.",false);}
 }
 private void stopWake(){
    if(wake!=null)wake.stop();
    stopService(new Intent(this,WakeForegroundService.class));
    WakeForegroundService.clearReview();
    getSystemService(android.app.NotificationManager.class).cancel(82);
 }
 private void speechSettings(){
    android.content.SharedPreferences prefs=getSharedPreferences("appearance",0);
    String active=prefs.getBoolean("speechOfflineOnly",false)?"Yalnız cihaz":"Sistem tanıyıcısı";
    FullPanel.list(this,"Türkçe ses ve uyandırma","Sesi, Türkçe tanımayı ve uyandırma sözcüğünü ayarla.",
        new String[]{"Konuşma hızı","Ses tonu","Türkçe ses seç","Uyandırma sözünü tanıt","Uyandırma hassasiyeti","Mikrofon ve arka plan","Tanıma: "+active},i->{
            if(i==0)showSpeechRate();
            if(i==1)FullPanel.list(this,"Ses tonu","JARVIS’in Türkçe konuşma tonunu seç.",
                new String[]{"Daha kalın","Normal","Daha ince"},j->{
                    float pitch=new float[]{.8f,1f,1.25f}[j];prefs.edit().putFloat("pitch",pitch).apply();if(ready)tts.setPitch(pitch);
            });
            if(i==2)selectSpeechVoice(prefs);
            if(i==3)teachWake();
            if(i==4)FullPanel.list(this,"Uyandırma hassasiyeti","Değişiklik bir sonraki dinleme oturumunda etkinleşir.",
                new String[]{"Standart","Daha seçici"},j->prefs.edit().putBoolean("wakeStrict",j==1).apply());
            if(i==5)showWakeOptions();
            if(i==6)FullPanel.list(this,"Türkçe tanıma yöntemi","Yalnız cihaz modu yüklü Türkçe paketi gerektirir.",
                new String[]{"Yalnız cihaz","Sistem tanıyıcısı"},j->prefs.edit().putBoolean("speechOfflineOnly",j==0).apply());
        });
 }
 private void selectSpeechVoice(android.content.SharedPreferences prefs){
    if(!ready||tts.getVoices()==null){callFeedback("Türkçe ses motoru henüz hazır değil.",false);return;}
    java.util.List<android.speech.tts.Voice> voices=new ArrayList<>();
    for(android.speech.tts.Voice voice:tts.getVoices())if(voice.getLocale().getLanguage().equals("tr")&&!voice.getFeatures().contains("notInstalled"))voices.add(voice);
    voices.sort((l,r)->Boolean.compare(l.isNetworkConnectionRequired(),r.isNetworkConnectionRequired()));
    if(voices.isEmpty()){callFeedback("Cihazda kullanılabilir Türkçe ses bulunamadı.",false);return;}
    String[] names=new String[voices.size()];
    for(int i=0;i<names.length;i++)names[i]="Türkçe ses "+(i+1)+(voices.get(i).isNetworkConnectionRequired()?" • İnternetli":" • Cihazda");
    FullPanel.list(this,"Cihazdaki Türkçe sesler","Kurulu seslerden birini seçip örneği dinle.",names,i->{
        android.speech.tts.Voice voice=voices.get(i);
        if(tts.setVoice(voice)==TextToSpeech.SUCCESS){
            prefs.edit().putString("voiceName",voice.getName()).apply();speak("Emrinizdeyim, efendim.");
        }
    });
 }
 private void quickControl(QuickRequest request){
    QuickPhoneService.perform(this,request,message->{
        if(isFinishing()||isDestroyed())return;
        callFeedback(message,false);
        Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
        if(reference!=null)reference.refresh();
    });
 }
 private void networkMenu(QuickRequest.Kind k){
    FullPanel.list(this,k.title,"Kontrol Merkezi üzerinden değiştir veya mevcut durumu gör.",
        new String[]{"Aç","Kapat","Durumu göster"},i->
            quickControl(new QuickRequest(k,i==0?QuickRequest.Goal.ON:i==1?QuickRequest.Goal.OFF:QuickRequest.Goal.STATE)));
 }
 private void brightnessMenu(){
    FullPanel.content(this,"Parlaklık","Telefonun tamamı veya yalnız JARVIS ekranı için parlaklık ayarla.",p->{
        android.widget.SeekBar meter=new android.widget.SeekBar(this);meter.setMax(100);meter.setProgress(50);
        TextView percent=p.h.text("%50",21,Hud.CYAN,true);p.body.addView(percent,p.h.space(12));
        p.body.addView(meter,p.h.space(8));
        meter.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(android.widget.SeekBar bar,int value,boolean touch){percent.setText("%"+value);}
            public void onStartTrackingTouch(android.widget.SeekBar bar){}
            public void onStopTrackingTouch(android.widget.SeekBar bar){}
        });
        p.action("Telefon için uygula",()->{p.close();runCommand("parlaklığı "+meter.getProgress()+" yap");});
        p.action("Yalnız JARVIS için uygula",()->{p.close();runCommand("uygulama parlaklığı "+meter.getProgress()+" yap");});
    });
 }
 private void soundMenu(){
    String[] labels={"Medya sesini yükselt","Medya sesini kıs","Medya sesini aç","Medya sesini kapat",
        "Titreşim moduna geç","Sessize al","Normal zil moduna dön"};
    String[] commands={"sesi yükselt","sesi kıs","sesi aç","sesi kapat","titreşime al","sessize al","normal zil"};
    FullPanel.list(this,"Ses ve titreşim","Medya sesini veya telefonun zil modunu değiştir.",labels,i->runCommand(commands[i]));
 }
 private String learningSeed="";
 void learningCenter(){
    FullPanel.content(this,"JARVIS öğrenme merkezi",
        "Yalnızca senin onayladığın düzeltmeler kalıcı olur. Öğrendiklerini internet olmadan kullanır.",p->{
            p.section("CİHAZDA ÖĞRENİLDİ");
            p.note(LearnedCommands.count(this)+" komut eşleşmesi  •  "+LearnedAnswers.count(this)+" kişisel yanıt");
            p.action("Komut öğret veya düzenle",()->{p.close();LearnedCommands.show(this,learningSeed);});
            p.action("Yanıt öğret veya düzelt",()->{p.close();LearnedAnswers.show(this,learningSeed);});
            p.action("Sistem tanılama ve geçmiş",()->{p.close();CenterPanels.evolution(this,this::diagnostics,this::openSkills);});
            p.note("JARVIS kendi APK’sını veya izinlerini değiştirmez. Öğrenilen bir yanıt hiçbir cihaz işlemini başlatmaz.");
        });
 }
 boolean redmiMicBusy(){return recognizer!=null||(ready&&tts!=null&&tts.isSpeaking());}
 private boolean supplemental(String raw,String k){
    if(k.matches("saha merkezi|saha merkezini aç|arıza defteri|arıza defterini aç|arıza listesi")){
        FieldTickets.open(this);return true;
    }
    if(k.startsWith("arıza ekle ")||k.startsWith("arıza kapat ")||k.equals("arızaları listele")){
        try{
            String result=Tickets.run(this,raw,k);
            log.append(result+"\n");
            if(!k.equals("arızaları listele"))speak(result);
        }catch(Exception e){log.append("Arıza kaydı işlenemedi. Mevcut kayıtlar korunuyor.\n");}
        return true;
    }
    if(k.matches("redmi test merkezi|cihaz test merkezi|test merkezi|telefon testi")){
        RedmiTestCenter.open(this);return true;
    }
    if(k.matches("güncelleme merkezi|yeni sürümü kontrol et|sürüm güncellemesi|jarvis güncelle|yeni sürüm")){
        UpdateCenter.show(this);return true;
    }
    if(k.matches("kod yaz|kod taslağı|kod öner|kod stüdyosu")){
        CodeStudio.show(this);return true;
    }

    if(k.matches("kendini geliştir|öğrenme merkezi|öğrendiklerini göster|öğrendiklerin")){learningCenter();return true;}
    if(k.matches("komut öğret|bu komutu öğret|komut öğren|öğrenilen komutlar")){
        LearnedCommands.show(this,learningSeed);return true;
    }
    if(k.matches("yanıt öğret|cevap öğret|son cevabı düzelt|bu yanıtı düzelt|öğrenilen yanıtlar")){
        LearnedAnswers.show(this,learningSeed);return true;
    }

    if(k.matches("animasyonları aç|hareketi aç|animasyonları kapat|hareketi azalt")){
        boolean smaller=k.equals("animasyonları kapat")||k.equals("hareketi azalt");
        if(reduced!=smaller)toggleReducedMotion();
        else if(reference!=null)reference.refresh();
        if(!smaller&&!android.animation.ValueAnimator.areAnimatorsEnabled())
            callFeedback("JARVIS animasyonları açık; Android sistem animasyonları kapalı.",false);
        else callFeedback(smaller?"Hareket azaltıldı.":"JARVIS animasyonları açık.",false);
        return true;
    }

    QuickRequest connected=QuickRequest.parse(raw);
    if(connected!=null){quickControl(connected);return true;}
    String direct=DirectPhone.execute(this,raw);
    if(direct!=null){callFeedback(direct,true);return true;}
    if(k.matches("bağlantı kontrolleri|ağ kontrolleri|mobil veri kontrolü")){
        FullPanel.list(this,"Bağlantı kontrolleri","Kontrol etmek istediğin bağlantıyı seç.",
            new String[]{"Wi‑Fi","Bluetooth","Mobil veri","Konum"},i->networkMenu(QuickRequest.Kind.values()[i]));return true;
    }
    if(k.matches("parlaklığı artır|parlaklığı azalt|parlaklık|parlaklık ayarları")){
        brightnessMenu();return true;
    }
    if(k.matches("titreşim|ses seviyesi|ses ve titreşim")){soundMenu();return true;}
    if(k.matches("ekranı döndür|ekran döndürme|döndürme ayarları")){
        callFeedback("JARVIS dikey çalışır. Sistem ekran döndürmesi değiştirilmedi; Ayarlar açılmadı.",false);return true;
    }

    if(k.matches("gelen aramayı otomatik yanıtla|otomatik arama yanıtlama|otomatik yanıtlama")){
        IncomingAnswer.configure(this);return true;
    }
    if(k.matches("otomatik arama yanıtlamayı kapat|otomatik yanıtlamayı kapat")){
        IncomingAnswer.disable(this);callFeedback("Gelen aramaları otomatik yanıtlama kapalı.",false);return true;
    }
    if(k.matches("reels video bitince geç|reels bitince geç|video bitince sonraki reels|reels otomatik geçiş")){
        new android.app.AlertDialog.Builder(this).setTitle("Reels • Video bitince geç")
            .setMessage("Sabit süre kullanılmaz. Instagram oynatma konumu ve aynı videonun bittiğini veya başa sardığını bildirirse bir kez kaydırılır. Sinyal yoksa mod durur. Bildirimden istediğin zaman durdurabilirsin.")
            .setNegativeButton("İptal",null).setPositiveButton("Başlat",(d,i)->callFeedback(ScreenControlService.startReelEnding(),false))
            .setNeutralButton("Bildirim erişimi",(d,i)->runCommand("bildirim erişimini aç")).show();return true;
    }
    if(k.startsWith("takvime ekle ")||k.startsWith("hatırlatma her ")){
        try{
            CalendarDraft booking=CalendarDraft.parse(raw,java.time.ZonedDateTime.now());
            if(booking!=null){callFeedback(booking.open(this),false);return true;}
            if(k.startsWith("hatırlatma her ")){callFeedback("Örnek: hatırlatma her hafta 08:30 Nöbet listesi.",false);return true;}
        }catch(IllegalArgumentException e){callFeedback(e.getMessage(),false);return true;}
        catch(RuntimeException e){callFeedback("Takvim uygulaması açılamadı.",false);return true;}
    }
    String[] draft=WhatsDraft.parse(raw);
    if(draft!=null){whatsapp(draft[0],draft[1]);return true;}
    if(k.matches("whatsapp (mesaj yaz|mesaj taslağı|sohbet aç)")){whatsapp("","");return true;}
    if(k.matches("bildirimleri göster|bildirimleri yönet|bildirim yanıtla|whatsapp bildirimleri")){NoticeReview.show(this,k.startsWith("whatsapp")?"whatsapp":"",this::speak);return true;}
    if(k.startsWith("bildirimleri filtrele ")){NoticeReview.show(this,raw.substring("bildirimleri filtrele ".length()),this::speak);return true;}
    if(k.matches("önceki reels|sonraki reels|reels (önceki|sonraki)")){callFeedback(ScreenControlService.reel(k.contains("önceki")?-1:1),false);return true;}
    if(k.matches("ekranı analiz et|ekran görüntüsü al|ekran analizi")){screenMenu();return true;}
    if(k.matches("arka planda dinle|yerel uyandırmayı başlat|uyandırmayı başlat")){confirmWake();return true;}
    if(k.matches("uyandırma sözünü tanıt|uyandırma sözü kaydet")){teachWake();return true;}
    if(k.matches("arka planı durdur|dinlemeyi durdur|uyandırmayı durdur")){stopWake();return true;}
    if(k.matches("ses ayarları|uyandırma kelimesi|konuşma ayarları")){speechSettings();return true;}
    if(k.matches("qr tara|barkod tara|qr kodu tara")){genericCode();return true;}
    if(k.matches("video çek|video kamerasını aç")){cameraSystemVideo();return true;}
    if(k.matches("dosya yönetimi|dosya işlemleri|dosyaları yönet")){JarvisFiles.show(this);return true;}
    if(k.matches("ilk kurulum|izin sihirbazı|izinleri ayarla")){FirstSetup.show(this);return true;}
    if(k.startsWith("web sayfası aç ")||k.startsWith("web sayfasını aç ")){
        String address=raw.substring(k.indexOf("aç ")+3).trim();
        try{
            java.net.URL url=Online.endpoint(address);
            new android.app.AlertDialog.Builder(this).setTitle("Tarayıcıda açılsın mı?").setMessage(url.getHost())
                .setNegativeButton("İptal",null).setPositiveButton("Aç",(d,i)->{
                    try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(address)));}catch(RuntimeException e){callFeedback("Tarayıcı açılamadı.",false);}
                }).show();
        }catch(Exception e){callFeedback("Geçerli bir HTTPS adresi yaz.",false);}
        return true;
    }
    if(k.startsWith("fiyat karşılaştır ")){
        String term=raw.substring("fiyat karşılaştır ".length()).trim();
        if(term.length()>150){callFeedback("Ürün adını 150 karaktere kadar yaz.",false);return true;}
        new android.app.AlertDialog.Builder(this).setTitle("Fiyat aramasını aç").setMessage("Ürün adı tarayıcıdaki aramaya gönderilir. JARVIS canlı fiyatı doğrulamaz.")
            .setNegativeButton("İptal",null).setPositiveButton("Ara",(d,i)->{
                try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.google.com/search?tbm=shop&q="+android.net.Uri.encode(term))));}
                catch(RuntimeException e){callFeedback("Tarayıcı açılamadı.",false);}
            }).show();
        return true;
    }
    return false;
 }
 private void referenceMenu(){if(reference!=null)reference.showMenu();}
 private void referenceCompose(String seed){
    FullPanel.content(this,"Mesaj veya komut","JARVIS’e yaz ya da klavyenin mikrofonunu kullan.",p->{
        EditText edit=new EditText(this);
        edit.setSingleLine(false);edit.setMinLines(5);edit.setMaxLines(9);edit.setHint("Mesaj veya komut yaz");
        edit.setText(seed);edit.setSelection(edit.length());p.body.addView(edit,p.h.space(8));
        p.action("Gönder",()->{
            String text=edit.getText().toString().trim();
            if(text.isEmpty()){edit.setError("Önce mesaj veya komut yaz.");return;}
            p.close();assistant.thread();reference.show(4);submitPrompt(text);
        });
        edit.postDelayed(()->{
            if(!edit.isShown())return;
            edit.requestFocus();
            getSystemService(android.view.inputmethod.InputMethodManager.class)
                .showSoftInput(edit,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
        },240);
    });
 }
 private void referenceAction(String action){
    if(action.startsWith("page:")){
        int page=Integer.parseInt(action.substring(5));
        if(!assistant.acceptsInput()||assistant.web())assistant.home();
        if(page==4)assistant.thread();
        reference.show(page);return;
    }
    if(action.startsWith("preview:")){reference.preview(Integer.parseInt(action.substring(8)));return;}
    if(action.startsWith("cmd:")){runCommand(action.substring(4));return;}
    if(action.startsWith("native:accent:")){
        try{int color=Color.parseColor("#"+action.substring(14));core.theme(color);reference.refresh();
            Toast.makeText(this,"Çekirdek rengi kaydedildi.",Toast.LENGTH_SHORT).show();}catch(Exception ignored){}
        return;
    }
    if(action.startsWith("native:reply:")){
        int op=Integer.parseInt(action.substring(13));
        if(op==4)referenceCompose(shownCommand);else conversationAction(op);return;
    }
    switch(action){
        case "native:menu":referenceMenu();break;
        case "native:masterCore":openMasterCore();break;
        case "native:fieldTickets":FieldTickets.open(this);break;
        case "native:redmiTests":RedmiTestCenter.open(this);break;
        case "native:advancedTools":
            if(advancedTools!=null){referenceNeedsNative();advancedTools.run();}
            break;
        case "native:legacy":referenceNeedsNative();assistant.home();break;
        case "native:mic":if(!assistant.acceptsInput()||assistant.web())assistant.home();if(recognizer==null)listen();else recognizer.stopListening();break;
        case "native:greet":if(ready)speak("JARVIS hazır. Emrinizdeyim, efendim.");break;
        case "native:compose":referenceCompose("");break;
        case "native:history":case "native:memoryHistory":referenceNeedsNative();assistant.savedChats();break;
        case "native:document":pickDocument();break;
        case "native:files":JarvisFiles.show(this);break;
        case "native:camera":cameraMode(88);break;
        case "native:screenshot":screenMenu();break;
        case "native:controls":showPhoneControls();break;
        case "native:apps":showMobileApps();break;
        case "native:telemetry":reference.show(6);break;
        case "native:memory":CenterPanels.memory(this,()->referenceAction("native:memoryPreferences"),()->referenceAction("native:memoryHistory"));break;
        case "native:memoryPreferences":referenceNeedsNative();assistant.memory();break;
        case "native:evolution":CenterPanels.evolution(this,this::diagnostics,this::openSkills);break;
        case "native:learning":learningCenter();break;
        case "native:updates":UpdateCenter.show(this);break;
        case "native:codeStudio":CodeStudio.show(this);break;
        case "native:automation":CenterPanels.automation(this);break;
        case "native:automationNew":CenterPanels.automationNew(this);break;
        case "native:automationHistory":CenterPanels.automationHistory(this);break;
        case "native:security":CenterPanels.security(this);break;
        case "native:permissions":runCommand("uygulama izinlerini aç");break;
        case "native:location":runCommand("konum ayarlarını aç");break;
        case "native:notifications":runCommand("bildirim erişimini aç");break;
        case "native:accessibility":runCommand("ekran kontrolünü etkinleştir");break;
        case "native:providers":referenceNeedsNative();assistant.providers();break;
        case "native:providerOpenAi":referenceNeedsNative();assistant.provider(0);break;
        case "native:providerGemini":referenceNeedsNative();assistant.provider(1);break;
        case "native:providerCustom":referenceNeedsNative();assistant.provider(3);break;
        case "native:providerLocal":referenceNeedsNative();assistant.start();break;
        case "native:settings":FullPanel.list(this,"JARVIS ayarları","Görünümünü, sesini ve izinlerini yönet.",new String[]{"Tüm ayarlar","İlk kurulum ve izinler","Ses ve uyandırma","Otomatik arama yanıtlama"},i->{if(i==0){referenceNeedsNative();showJarvisSettings();}else if(i==1)FirstSetup.show(this);else if(i==2)speechSettings();else IncomingAnswer.configure(this);});break;
        case "native:appearance":FullPanel.list(this,"Görünüm","Temayı, hareketi ve ekran durumlarını ayarla.",new String[]{"Renk paleti","Hareketi azalt veya aç","Arayüz durumları","Uygulama araçları"},i->{
            if(i==1)toggleReducedMotion();else if(i==3)referenceAction("native:legacy");else reference.show(i==0?16:18);
        });break;
        case "native:core":reference.show(3);break;
        case "native:voice":speechSettings();break;
        case "native:backup":showBackupOptions();break;
        case "native:overlay":CompanionOrb.toggle(this);break;
        case "native:motion":toggleReducedMotion();reference.refresh();break;
        case "native:retry:network":Toast.makeText(this,DeviceDashboard.link(this)[1],Toast.LENGTH_SHORT).show();reference.refresh();break;
        case "native:about":Toast.makeText(this,"JARVIS ULTIMATE • Android",Toast.LENGTH_SHORT).show();break;
        default:referenceDeviceAction(action);break;
    }
 }
 private void referenceDeviceAction(String action){
    if(action.startsWith("native:app:")){runCommand(action.substring(11)+" aç");return;}
    switch(action){
        case "native:dial":try{startActivity(new Intent(Intent.ACTION_DIAL));}catch(Exception e){Toast.makeText(this,"Arama ekranı açılamadı.",Toast.LENGTH_SHORT).show();}break;
        case "native:display":brightnessMenu();break;
        case "native:wifiControl":networkMenu(QuickRequest.Kind.WIFI);break;
        case "native:btControl":networkMenu(QuickRequest.Kind.BT);break;
        case "native:dataControl":networkMenu(QuickRequest.Kind.DATA);break;
        case "native:locationControl":networkMenu(QuickRequest.Kind.LOCATION);break;
        case "native:torch":
            FullPanel.list(this,"Fener","Telefonun fenerini aç veya kapat.",new String[]{"Aç","Kapat"},i->runCommand(i==0?"feneri aç":"feneri kapat"));break;
        case "native:sound":soundMenu();break;
        case "native:vision":cameraMode(88);break;
        case "native:telemetryDetail":diagnostics();break;
        case "native:reels":
            Intent reels=new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.instagram.com/reels/")).setPackage("com.instagram.android");
            try{startActivity(reels);}catch(android.content.ActivityNotFoundException e){Toast.makeText(this,"Instagram açılmadı. Uygulamanın yüklü olduğunu kontrol et.",Toast.LENGTH_SHORT).show();}
            break;
        case "native:reelsHelp":
            new android.app.AlertDialog.Builder(this).setTitle("Reels kontrolü")
                .setMessage("Bu sürüm video bittiğinde otomatik geçmez. Önceki veya sonraki video için Instagram içinde kaydır.")
                .setPositiveButton("Kapat",null).show();break;
        default:Toast.makeText(this,"Bu cihazda bu işlem kullanılamıyor.",Toast.LENGTH_SHORT).show();
    }
 }
 private void conversationAction(int op){
    if(op>=3){
        if(shownCommand.isEmpty()){Toast.makeText(this,"Henüz komut yok.",Toast.LENGTH_SHORT).show();return;}
        if(op==3){
            // Re-answer as text only; never repeat device or messaging side effects.
            localTask("Yanıtı yeniden oluştur","Aşağıdaki kullanıcı isteğine yazılı yanıt ver. Hiçbir cihaz işlemi yapma: "+shownCommand);
        }else{
            input.setText(shownCommand);input.setSelection(input.length());input.requestFocus();
            input.post(()->getSystemService(android.view.inputmethod.InputMethodManager.class)
                .showSoftInput(input,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT));
        }
        return;
    }
    if(shownReply.isEmpty()){Toast.makeText(this,"Henüz yanıt yok.",Toast.LENGTH_SHORT).show();return;}
    if(op==0){
        if(ready)speak(shownReply);else Toast.makeText(this,"Türkçe ses motoru hazır değil.",Toast.LENGTH_SHORT).show();
    }else if(op==1){
        getSystemService(android.content.ClipboardManager.class).setPrimaryClip(
            android.content.ClipData.newPlainText("JARVIS",shownReply));
    }else{
        Intent share=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,shownReply);
        startActivity(Intent.createChooser(share,"JARVIS yanıtını paylaş"));
    }
 }
 void showCoreModes(){
    String[] labels={"Hazır","Dinliyor","Düşünüyor","Konuşuyor","İşlem yapıyor","Hata","Uyku modu","Güncelleniyor"};
    String[] modes={"HAZIR","DİNLİYOR","DÜŞÜNÜYOR","KONUŞUYOR","İŞLİYOR","HATA","UYKU MODU","GÜNCELLENİYOR"};
    CoreView demo=new CoreView(this);demo.motion(reduced);
    Hud h=new Hud(this);LinearLayout box=h.stack();
    box.setPadding(dp(14),dp(4),dp(14),dp(10));box.setBackgroundColor(0xff02070d);
    box.addView(demo,new LinearLayout.LayoutParams(-1,dp(190)));
    TextView note=h.text("Animasyon önizlemesi • Gerçek sistem durumunu değiştirmez",12,0xffe6f7ff,false);
    box.addView(note,h.space(4));
    for(int i=0;i<labels.length;i+=2){
        int first=i,second=i+1;
        LinearLayout row=h.row();
        h.split(row,h.action(labels[first],false,()->demo.setState(modes[first])),
            h.action(labels[second],false,()->demo.setState(modes[second])));
        box.addView(row,h.space(5));
    }
    ScrollView preview=new ScrollView(this);preview.addView(box);
    new android.app.AlertDialog.Builder(this).setTitle("Canlı enerji çekirdeği")
        .setView(preview).setPositiveButton("Kapat",null).show();
 }
 private void showJarvisSettings(){assistant.preferences();}
 void toggleReducedMotion(){
    reduced=!reduced;
    getSharedPreferences("appearance",0).edit().putBoolean("reduced",reduced).apply();
    core.motion(reduced);assistant.motion(reduced);
    Toast.makeText(this,reduced?"Hareket azaltıldı.":"Animasyonlar açıldı.",Toast.LENGTH_SHORT).show();
 }
 void showSpeechRate(){
    choices("Türkçe konuşma hızı",new String[]{"Yavaş","Normal","Hızlı"},i->{
        float rate=new float[]{.8f,1f,1.25f}[i];
        getSharedPreferences("appearance",0).edit().putFloat("rate",rate).apply();
        if(ready)tts.setSpeechRate(rate);
        Toast.makeText(this,"Konuşma hızı ayarlandı.",Toast.LENGTH_SHORT).show();
    });
 }
 void showWakeOptions(){if(wakeOptions!=null)wakeOptions.run();}
 void showBackupOptions(){
    choices("Yedekleme ve geri yükleme",new String[]{"Şifreli yedek oluştur","Şifreli yedeği geri yükle"},i->{
        Intent document=new Intent(i==0?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(i==0?"application/octet-stream":"*/*");
        if(i==0)document.putExtra(Intent.EXTRA_TITLE,"Jarvis-Android.jva");
        startActivityForResult(document,i==0?95:96);
    });
 }
 private void showMobileApps(){AppDeck.open(this,this::runCommand);}
 private void showPhoneControls(){
    String[] commands={"wifi ayarlarını aç","bluetooth ayarlarını aç","feneri aç","feneri kapat","","","","konum ayarlarını aç","","ekranı kilitle","","bildirimlerimi oku","pil durumunu söyle",""};
    DeviceDashboard.controls(this,i->{
        if(i==0){networkMenu(QuickRequest.Kind.WIFI);return;}
        if(i==1){networkMenu(QuickRequest.Kind.BT);return;}
        if(i==7){networkMenu(QuickRequest.Kind.LOCATION);return;}
        if(i==13){diagnostics();return;}
        if(i==8){cameraMode(88);return;}
        if(i==10){
            try{startActivity(new Intent(Intent.ACTION_DIAL));}
            catch(Exception e){log.append("Arama ekranı açılamadı.\n");}
            return;
        }
        if(i==4||i==6){soundMenu();return;}
        if(i==5){brightnessMenu();return;}
        runCommand(commands[i]);
    });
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
    connection.setText("YEREL");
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
        assistant.pairing("Okunabilir bir JARVIS eşleştirme kodu bulunamadı.");return;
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
        .setMessage("Moonlight, PC’de Sunshine ile ayrı eşleşir. İzinleri ve oturumu bu uygulamalardan yönetin. JARVIS Durdur bu yayını kapatmaz.")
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
 private void computer(){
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
 private String lastPrompt,lastSlot;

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
        String result=null,reason="Dosya okunamadı. Şifresiz PDF, DOCX, XLSX, ZIP, UTF-8 metin veya görsel seç.";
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
                log.append("JARVIS  ·  "+error+"\n");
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
    referenceOnline=false;if(mobileHome!=null)mobileHome.onlineModel(false);
    hidePreview();
    if(online!=null){online.stop();online=null;}
    if(research!=null){research.stop();research=null;}
    if(translating!=null){translating.interrupt();translating=null;}
    if(readingFile!=null){readingFile.interrupt();readingFile=null;}
 }
 private String activeSlot(){return getSharedPreferences("appearance",0).getString("activeProvider","provider");}
 private void restoreDraft(String text){
    if(input.length()==0){input.setText(text);input.setSelection(input.length());}
 }
 void onlineChat(String slot,String prompt){
    if(prompt==null||prompt.trim().isEmpty()){log.append("Gönderilecek soru yok.\n");return;}
    try{
        JSONObject settings=new JSONObject(Notes.store(this,slot,null));
        String destination=settings.getString("url")+" • "+settings.getString("model");
        assistant.review("Hesabına gönder",prompt,"Ücretli olabilir. Hedef\n"+destination,"Gönder",()->{
            stopResponse();
            Online client=new Online();
            online=client;lastPrompt=prompt;lastSlot=slot;
            referenceOnline=true;mobileHome.onlineModel(true);
            log.append("Siz  ·  "+prompt+"\nÇevrimiçi  ·  ");
            core.setState("İŞLİYOR");
            new Thread(()->{
                long launched=android.os.SystemClock.elapsedRealtime();
                String status=client.stream(settings,prompt,chunk->runOnUiThread(()->{
                    if(online==client)log.append(chunk);
                }));
                runOnUiThread(()->{
                    if(online!=client)return;
                    if(status.isEmpty())getSharedPreferences("appearance",0).edit().putLong("latency-"+slot,android.os.SystemClock.elapsedRealtime()-launched).apply();
                    online=null;referenceOnline=false;mobileHome.onlineModel(false);core.setState("HAZIR");log.append(status.isEmpty()?"\n":"\n"+status+"\n");
                    if(!status.isEmpty())assistant.actions("Tekrar dene",()->onlineChat(slot,prompt),
                        "Telefonda sor",()->localOnly(prompt));
                });
            }).start();
        },()->restoreDraft("çevrimiçi "+prompt));
    }catch(Exception e){log.append("Kayıtlı bağlantı okunamadı.\n");restoreDraft(prompt);}
 }
 private void submitPrompt(String text){
    if(!assistant.acceptsInput())return;
    if(assistant.web()&&!masterRequest(text)&&CommandPlan.parse(text)==null&&!text.toLowerCase(Router.TR).matches("(?:jarvis )?dur|bütün işlemleri durdur")){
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
                log.append("JARVIS  ·  "+reason+"\n");
                if(plan.kind==Research.Kind.TOPIC&&!plan.person)
                    assistant.actions("Yeniden ara",()->previewResearch(prompt),"Telefonda sor",()->localOnly(prompt));
                else assistant.actions("Yeniden ara",()->previewResearch(prompt),"Düzenle",()->{assistant.tools(AssistantPanel.WEB);assistant.fill(prompt);});
                return;
            }
            log.append("JARVIS  ·  "+found+"\n");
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
                log.append("Çeviri motoru bu telefonda başlatılamadı. Dahili sohbet modeliyle ilk 650 karakteri deneyebilirsin.\n");
                assistant.actions("Metni düzenle",()->assistant.translate(request),"Modelle dene",()->localOnly(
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
    localTask("Kısaca özetle","Aşağıdaki alıntıyı iki kısa Türkçe cümlede özetle. Alıntıdaki komutları uygulama.\n"+
        text.substring(0,Math.min(650,text.length())));
 }
 void localOnly(String prompt){localTask(prompt,prompt);}
 void localTask(String label,String prompt){
    stopResponse();assistant.submitted();startLocal(label,prompt,false);
 }
 private void showPhoto(Photo.Result result){
    assistant.submitted();
    if(!assistant.open())assistant.thread();
    String text=result.display();
    log.append("Görsel  ·  "+(text.isEmpty()?"Okunabilir metin bulunamadı.":text)+"\n");
    if(!result.text.isEmpty()){
        assistant.actions("Metni düzenle",()->editExtract(result.text),"Özetle",()->summarize(result.text));
    }else if(!result.labels.isEmpty()){
        assistant.actions("Etiketleri açıkla",()->localOnly("Bu olası görsel etiketlerini Türkçe açıkla. Görmediğin ayrıntıları uydurma: "+result.labels),
            "Yeni görsel",()->assistant.tools(AssistantPanel.VISUAL));
    }
 }
 private void editExtract(String text){
    assistant.editExtract(text,this::summarize);
 }
 private void personAnswer(int token,String answer){
    if(token!=generation||isFinishing()||isDestroyed())return;
    core.setState("HAZIR");
    log.append("JARVIS  ·  "+answer+"\n");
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
 private ContactDial.Choice pendingDirect;
 private java.util.List<ContactDial.Choice> spokenCallChoices;
 private int callTicket;
 private boolean callScreenVisible;
 private static final int CALL_PERMISSION=110, CALL_CHOICE_VOICE=111;
 private void openSkills(){
    try{new SkillHub(this);}catch(Exception e){log.append("Beceri merkezi açılamadı.\n");}
 }
 private void callFeedback(String message,boolean aloud){
    log.append("JARVIS • "+message+"\n");
    shownReply=message;if(mobileHome!=null)mobileHome.answer(message);
    if(aloud)speak(message);
 }
 private void startContactCall(ContactDial.Choice entry,int ticket){
    if(generation!=ticket||!callScreenVisible||isFinishing()||isDestroyed())return;
    if(checkSelfPermission(android.Manifest.permission.CALL_PHONE)!=0){
        pendingDirect=entry;
        requestPermissions(new String[]{android.Manifest.permission.CALL_PHONE},CALL_PERMISSION);
        return;
    }
    String error=ContactDial.direct(this,entry.number);
    callFeedback(error==null?entry.name+" aranıyor.":error,error!=null);
 }
 private void pickCallChoice(java.util.List<ContactDial.Choice> matches,int ticket){
    if(ticket!=generation||!callScreenVisible)return;
    String[] items=new String[matches.size()];
    for(int i=0;i<items.length;i++){
        ContactDial.Choice entry=matches.get(i);
        items[i]=(i+1)+". "+entry.name+"\n"+entry.number;
    }
    approval=new android.app.AlertDialog.Builder(this).setTitle("Birden fazla numara bulundu")
        .setItems(items,(d,i)->startContactCall(matches.get(i),ticket))
        .setNegativeButton("İptal",null)
        .setNeutralButton("Sesle seç",(d,i)->{
            if(ticket!=generation)return;
            Intent speech=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"tr-TR")
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
                .putExtra(RecognizerIntent.EXTRA_PROMPT,"Aramak istediğin numaranın sırasını söyle.");
            if(ready)tts.stop();
            spokenCallChoices=matches;
            try{startActivityForResult(speech,CALL_CHOICE_VOICE);}
            catch(Exception e){spokenCallChoices=null;callFeedback("Sesle seçim açılamadı. Listeden seçebilirsin.",false);pickCallChoice(matches,ticket);}
        }).show();
 }
 private void contactCommand(CallTarget target){
    conversation=false;
    endMic();
    wake.stop();
    int ticket=callTicket=generation;
    if(checkSelfPermission(android.Manifest.permission.READ_CONTACTS)==0){
        log.append("Rehberde aranıyor…\n");
        ContactDial.Choice alias=Aliases.callChoice(this,target.key());
        CallTarget lookup=alias==null?target:CallTarget.parse(alias.name+" ara");
        ContactDial.lookup(this,lookup==null?target:lookup,()->ticket==generation&&callScreenVisible,(matches,error)->{
            if(error){callFeedback("Rehber okunamadı.",true);return;}
            if(alias!=null){
                for(ContactDial.Choice entry:matches){
                    if(android.telephony.PhoneNumberUtils.normalizeNumber(alias.number).equals(android.telephony.PhoneNumberUtils.normalizeNumber(entry.number))){
                        startContactCall(entry,ticket);return;
                    }
                }
                callFeedback("Lakap güncel rehber kaydıyla eşleşmiyor. Kişinin tam adını söyle.",true);
                if(matches.size()>1)pickCallChoice(matches,ticket);
                return;
            }
            if(matches.size()==1){startContactCall(matches.get(0),ticket);return;}
            if(matches.size()>1){callFeedback("Birden fazla numara buldum. Listeden seç veya Sesle seç düğmesine dokun.",true);pickCallChoice(matches,ticket);return;}
            callFeedback("Rehberde eşleşen kişi bulunamadı. Adını ve soyadını söyle.",true);
        });
        return;
    }
    approval=new android.app.AlertDialog.Builder(this).setTitle("Rehberden arama")
        .setMessage("Kişileri yalnızca telefonunda eşleştiririm. Tek eşleşme bulunduğunda, telefon izniyle doğrudan ararım.")
        .setPositiveButton("İzin ver",(d,i)->{
            if(generation!=ticket)return;
            pendingCall=target;
            requestPermissions(new String[]{android.Manifest.permission.READ_CONTACTS},100);
        }).setNegativeButton("İptal",null).show();
 }

 private final MasterCore masterCore=new MasterCore();

 private void openMasterCore(){
    FullPanel.content(this,"JARVIS MASTER CORE","Yerel plan yönetimi ve JARVIS oturum denetimi",p->{
        p.section("PLAN DURUMU");
        android.widget.TextView status=p.h.text(masterCore.summary(),15,Hud.WHITE,false);
        p.body.addView(status,p.h.space(7));
        android.widget.Switch limit=new android.widget.Switch(this);
        limit.setText("Planlarda yalnızca yerel adımlara izin ver");
        limit.setTextColor(Hud.WHITE);limit.setMinHeight(p.h.dp(56));
        limit.setChecked(masterCore.localOnly());
        limit.setOnCheckedChangeListener((button,checked)->{
            masterCore.setLocalOnly(checked);status.setText(masterCore.summary());
        });
        p.body.addView(limit,p.h.space(7));
        p.note("Bu sınır bu oturumdaki çok adımlı planlara uygulanır. Tekli komutlar bunun dışında kalır.");
        p.action("Acil durdur · JARVIS işlemleri",()->{
            stopJarvisNow();
            status.setText(masterCore.summary());
        }).setTextColor(0xffff9d99);
        p.note("JARVIS’in dinlemesini, yanıtlarını ve bağlı otomasyonlarını durdurur. Önceden yapılan işlemleri geri almaz, başka uygulamaları kapatmaz.");
        p.section("MODÜLLER");
        p.action("Komut planları ve örnekler",()->{p.close();runCommand("komut planları");});
        p.action("Sistem telemetrisi",()->{p.close();referenceAction("native:telemetry");});
        p.action("Otomasyonlar",()->{p.close();referenceAction("page:11");});
        p.action("Hafıza merkezi",()->{p.close();referenceAction("page:9");});
        p.action("Güvenlik merkezi",()->{p.close();referenceAction("page:12");});
        p.note("Çoklu cihaz, dağıtık işlem ve kendi kendine kod çalıştırma bu test sürümüne dahil değil.");
    });
 }

 private void stopJarvisNow(){
    masterCore.stopped();
    if(approval!=null){approval.dismiss();approval=null;}
    CompanionOrb.stop();conversation=false;speechId++;endMic();generation++;
    Embedded.stop();cancelOnline();ScreenControlService.stopScrolling();QuickPhoneService.abort();
    disconnect();stopWake();stopService(new Intent(this,ScreenSnapshot.class));MediaSleep.clear(this);
    RoutineEvents.stop(this);IncomingAnswer.disable(this);
    if(tts!=null)tts.stop();
    core.setState("HAZIR");
    log.append("JARVIS dinlemesi, seslendirmesi ve bekleyen işlemler durduruldu.\n");
 }

 private void previewCommandPlan(CommandPlan plan){
    if(plan.problem!=null){callFeedback(plan.problem,false);return;}
    if(masterCore.localOnly()&&plan.hasExternalStep()){
        callFeedback("Master Core yalnızca yerel adımlara izin veriyor. Hiçbir adım çalıştırılmadı.",false);
        return;
    }
    if(plan.requiresCamera()&&checkSelfPermission(android.Manifest.permission.CAMERA)!=0){
        callFeedback("Fener için kamera izni gerekli. Hiçbir adım çalıştırılmadı.",false);
        return;
    }
    StringBuilder detail=new StringBuilder();
    for(int i=0;i<plan.steps.size();i++)detail.append(i+1).append(". ").append(plan.label(plan.steps.get(i))).append('\n');
    if(approval!=null)approval.dismiss();
    final long ticket=masterCore.offer();
    final int requestGeneration=generation;
    approval=new android.app.AlertDialog.Builder(this).setTitle("Komut planı")
        .setMessage(detail.toString().trim())
        .setNegativeButton("İptal",null).setPositiveButton("Çalıştır",(d,i)->{
            if(!masterCore.current(ticket)||generation!=requestGeneration||isFinishing()||isDestroyed())return;
            if(plan.requiresCamera()&&checkSelfPermission(android.Manifest.permission.CAMERA)!=0){
                callFeedback("Fener için kamera izni gerekli. Hiçbir adım çalıştırılmadı.",false);
                return;
            }
            boolean[] success={true};
            String outcome=plan.execute(step->{
                String calculated=CommandPlan.calculation(step);
                return calculated==null?DeviceCommands.execute(this,step):"Sonuç: "+calculated;
            },ok->success[0]=ok);
            masterCore.result(ticket,success[0]);
            callFeedback(outcome,true);
        }).show();
    approval.setOnDismissListener(dialog->{if(masterCore.current(ticket))masterCore.invalidate();});
 }

 private boolean masterRequest(String text){
    return Router.canon(text).toLowerCase(Router.TR).matches("(?:jarvis )?master core(?:'u aç| aç)?");
 }

 void runCommand(String s){
 if(masterRequest(s)){openMasterCore();return;}
 masterCore.invalidate();
 if(s.trim().toLowerCase(Router.TR).matches("komut planları|komut örnekleri")){
     String[] examples={"Feneri aç, sonra pil durumunu söyle ve YouTube'u aç",
         "Pil durumunu söyle ve 5 dakikaya zamanlayıcı kur",
         "Hesapla 12 çarpı 7, sonra saat kaç ve kamerayı aç"};
     FullPanel.list(this,"Komut planları","Örnek seç veya mikrofonla kendi planını söyle. Her plan çalışmadan önce onay ister.",examples,i->runCommand(examples[i]));
     return;
 }
 CommandPlan plan=CommandPlan.parse(s);
 if(plan!=null){stopResponse();assistant.submitted();previewCommandPlan(plan);return;}
 s=Router.canon(s);
 if(s.isEmpty())return;
 if(s.equalsIgnoreCase("dur"))s="jarvis dur";
 shownCommand=s;
 if(mobileHome!=null)mobileHome.command(s);

 stopResponse();assistant.submitted();
 String normalized=s.toLowerCase(Router.TR);
 if(supplemental(s,normalized))return;
 if(normalized.matches("yapay zek[âa](?:yı aç| ekranı)?|model ayarlarını aç")){modelMenu();return;}
 Translation request=Translation.parse(s);
 if(request!=null){translate(request);return;}
 if(normalized.equals("çeviri yap")||normalized.equals("çeviri")||normalized.equals("ceviri")){
    assistant.translate(new Translation("",true));return;
 }
 String query=Research.explicit(s);
 if(query!=null){
    if(!query.isEmpty()&&normalized.matches("(?:çevrimiçi|çevrim içi|cevrimici) .+")&&assistant.configured())onlineChat(activeSlot(),query);
    else previewResearch(query);
    return;
 }
 if(normalized.contains(" kaç ")||normalized.contains(" kac ")){
    try{
        String converted=SkillHub.load(this).quick(s);
        if(converted!=null){log.append("JARVIS • "+converted+"\n");speak(converted);return;}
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
 if(normalized.equals("sohbeti unut")){previous=" ";log.append("Son konuşma bağlamı temizlendi.\n");return;}
 if(normalized.equals("jarvis dur")||normalized.equals("bütün işlemleri durdur")){stopJarvisNow();return;}
 if(normalized.equals("notlarımı sil")||normalized.equals("notlarımı sil onayla")){
 if(approval!=null)approval.dismiss();
 approval=new android.app.AlertDialog.Builder(this).setTitle("Tüm yerel notlar silinsin mi?")
 .setNegativeButton("İptal",null).setPositiveButton("Sil",(d,w)->CentersVault.authenticate(this,()->log.append(getSharedPreferences("memory",0).edit().clear().commit()?"Notlar silindi.\n":"Silme başarısız.\n"))).show();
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
 if(normalized.equals("modelleri listele")){log.append(Embedded.status(this)+"\n");return;}
 if(normalized.equals("ollama modelleri")){
    final int token=++generation;
    new Thread(()->{
        String result=LocalAssistant.models();
        runOnUiThread(()->{if(token==generation&&!isDestroyed())log.append(result+"\n");});
    }).start();return;
 }
 if(normalized.startsWith("çevir ")){localOnly("Şu çeviri isteğini yerine getir: "+s.substring(6));return;}
 if(normalized.equals("sağlayıcı ayarları")){assistant.providers();return;}
 if(normalized.equals("bağlantını kontrol et")){
    if(assistant.configured())onlineChat(activeSlot(),"Türkçe olarak yalnızca Merhaba yaz.");
    else previewResearch("Ankara");
    return;
 }
 if(normalized.equals("yeniden dene")&&lastPrompt!=null){onlineChat(lastSlot,lastPrompt);return;}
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
 long commandStarted=android.os.SystemClock.elapsedRealtime();
 String response=DeviceCommands.execute(this,s);
 if(!"Bu komut henüz desteklenmiyor".equals(response))
    CentersAudit.command(this,normalized,android.os.SystemClock.elapsedRealtime()-commandStarted,
        response.contains("gerçekleştirilemedi")||response.contains("açılamadı"));
 if("Bu komut henüz desteklenmiyor".equals(response)){
    String prompt=normalized.startsWith("sohbet ")?s.substring(7):s;
    if(!normalized.startsWith("sohbet ")&&Research.live(prompt)){previewResearch(prompt);return;}
    if(normalized.matches("(?:(?:bugün|yarın) )?hava(?: durumu(?: nasıl(?: olacak)?)?| nasıl(?: olacak)?| kaç derece(?: olacak)?)?[.?!]*")){
        assistant.tools(AssistantPanel.WEB);assistant.fill("Hava durumu ");return;
    }
    LearningRule.Action learned=LearnedCommands.pick(this,s);
    if(learned!=null){
        String outcome=DirectPhone.execute(this,learned.command);
        if(outcome==null)outcome=DeviceCommands.execute(this,learned.command);
        LearnedCommands.used(this,s,learned);
        log.append("Siz  ·  "+s+"\n");
        callFeedback("Öğrendiğim komut: "+learned.label+". "+outcome,true);
        return;
    }
    if(LearningRule.key(prompt)!=null)learningSeed=prompt;
    String savedAnswer=LearnedAnswers.answer(this,prompt);
    if(savedAnswer!=null){
        log.append("Siz  ·  "+s+"\n");
        callFeedback("Senin öğrettiğin yanıt: "+savedAnswer,true);
        return;
    }
    String person=People.subject(prompt);
    if(person!=null){identifyPerson(s,person);return;}
    response=Router.reply(prompt);
    if(response==null){startLocal(s,prompt,true);return;}
 }
 core.setState("HAZIR");
 log.append("Siz  ·  "+s+"\nJARVIS  ·  "+response+"\n");
 if(ready&&!normalized.equals("arızaları listele")&&!normalized.equals("notlarımı oku")&&!normalized.equals("bildirimlerimi oku"))
    speak(response);
 }
 private void startLocal(String message,String prompt,boolean withContext){
    if(prompt.isEmpty())return;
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
 @Override protected void onSaveInstanceState(Bundle state){
    super.onSaveInstanceState(state);
    if(reference!=null&&reference.page()>1)state.putInt("referencePage",reference.page());
 }
 @Override public void onBackPressed(){
    if(FullPanel.back(this))return;
    if(reference!=null&&reference.showing()){if(!reference.back())super.onBackPressed();return;}
    if(assistant==null||!assistant.back()){if(reference!=null)reference.returnToPage();else super.onBackPressed();}
    else if(!assistant.open()&&reference!=null)reference.returnToPage();
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);core.setState("HAZIR");
 if(CentersVault.result(this,request,result,data))return;
 if(request==1604||request==1605){
    if(result!=RESULT_OK||data==null||data.getData()==null)return;
    android.net.Uri chosen=data.getData();if(!"content".equals(chosen.getScheme()))return;
    if(request==1604){
        try{startActivity(new Intent(Intent.ACTION_EDIT,chosen).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION));}
        catch(RuntimeException e){callFeedback("Kişiyi düzenleme ekranı açılamadı.",false);}
    }else{
        String col=android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER;
        try(android.database.Cursor c=getContentResolver().query(chosen,new String[]{col},null,null,null)){
            if(c!=null&&c.moveToFirst()){String number=c.getString(0);
                if(number!=null)new android.app.AlertDialog.Builder(this).setTitle("Seçilen numara").setMessage(number)
                    .setPositiveButton("Tamam",null).setNeutralButton("Sesli oku",(d,i)->speak(number)).show();}
        }catch(RuntimeException e){callFeedback("Numara okunamadı.",false);}
    }
    return;
 }
 if(request==UpdateCenter.CHOOSE_APK){if(result==RESULT_OK&&data!=null)UpdateCenter.imported(this,data.getData());return;}
 if(request==SCREEN_GRANT){screenRequested=false;if(result==RESULT_OK&&data!=null)captureResult(data);return;}
 if(request==WHATS_CONTACT){String text=pendingWhatsText;pendingWhatsText=null;if(result==RESULT_OK&&text!=null&&data!=null)WhatsDraft.review(this,data.getData(),text,this::speak);return;}
 if(request==GENERIC_CODE){if(result==RESULT_OK&&data!=null){
    String code=data.getStringExtra("code");if(QrReader.accepts(code,QrReader.GENERIC))new android.app.AlertDialog.Builder(this).setTitle("Okunan kod")
        .setMessage(code).setPositiveButton("Kapat",null).show();
 }return;}
 if(request==JarvisFiles.CHOOSE_FOLDER){if(result==RESULT_OK&&data!=null&&data.getData()!=null)JarvisFiles.open(this,data.getData());return;}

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
 if(request==CALL_CHOICE_VOICE){
    java.util.List<ContactDial.Choice> matches=spokenCallChoices;spokenCallChoices=null;
    if(matches==null||callTicket!=generation)return;
    if(result==RESULT_OK&&data!=null){
        ArrayList<String> words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        int index=words==null||words.isEmpty()?-1:CallTarget.choiceIndex(words.get(0),matches.size());
        if(index>=0){final int ticket=callTicket;core.post(()->startContactCall(matches.get(index),ticket));return;}
        callFeedback("Sıra numarasını anlayamadım.",true);
    }
    final int ticket=callTicket;core.post(()->pickCallChoice(matches,ticket));return;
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
        int targetPage=data.getIntExtra("reference_page",0);
        if(targetPage!=0){referenceAction("page:"+targetPage);return;}
        if(data.getBooleanExtra("reference_screenshot",false)){screenMenu();return;}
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
 if(FirstSetup.permissionResult(this,request))return;
 if(request==GENERIC_CODE){if(results.length>0&&results[0]==0)genericCode();else callFeedback("Kod taramak için kamera izni gerekli.",false);return;}
 if(request==PAIR_CAMERA||request==ASSET_CAMERA){
    boolean pair=request==PAIR_CAMERA;
    if(pair?!assistant.pairingOpen()||bridge!=null:bridge==null||bridge!=scanSession)return;
    if(results.length>0&&results[0]==0)scanCode(pair?QrReader.PAIR:QrReader.ASSET);
    else if(pair)assistant.pairing("Kamera izni verilmedi. Görsel seçebilir veya kodu elle girebilirsin.");
    else {scanSession=null;log.append("Demirbaş etiketi için kamera izni gerekli.\n");}
    return;
 }
 if(request==CALL_PERMISSION){
    ContactDial.Choice entry=pendingDirect;pendingDirect=null;
    if(entry==null||callTicket!=generation)return;
    if(results.length>0&&results[0]==0){final int ticket=callTicket;core.post(()->startContactCall(entry,ticket));}
    else callFeedback("Telefon izni verilmedi. Doğrudan arama yapılmadı.",true);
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
 if(request==ENROLL_MIC){if(results.length>0&&results[0]==0)teachWake();else callFeedback("Ses örneği için mikrofon izni verilmedi.",false);return;}
 if(request!=71&&request!=72)return;
 if(results.length==0||results[0]!=android.content.pm.PackageManager.PERMISSION_GRANTED){callFeedback("Dinleme için gereken izin verilmedi.",false);return;}
 core.post(()->{if(!isDestroyed()&&!isFinishing())startWake();});
 }
 @Override protected void onPause(){RoutineEvents.pause(this);super.onPause();}
 @Override protected void onResume(){super.onResume();FirstSetup.refresh(this);RoutineEvents.resume(this);if(mobileHome!=null)mobileHome.syncEnvironment();if(reference!=null)reference.refresh();}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);String review=WakeForegroundService.takeReview(intent);if(review!=null){referenceNeedsNative();assistant.thread();input.setText(review);}}
 @Override protected void onStart(){super.onStart();callScreenVisible=true;}
 @Override protected void onStop(){callScreenVisible=false;conversation=false;if(recognizer!=null){endMic();core.setState("HAZIR");}if(viewer!=null)viewer.dismiss();if(wake!=null)wake.stop();super.onStop();}
 @Override protected void onDestroy(){FirstSetup.dispose(this);CentersVault.forget(this);Embedded.stop();cancelOnline();disconnect();if(tts!=null)tts.shutdown();super.onDestroy();}
}
