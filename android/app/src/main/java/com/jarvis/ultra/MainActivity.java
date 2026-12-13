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
public class MainActivity extends Activity {
 private TextToSpeech tts; private boolean ready;
 private TextView log; private EditText input; private CoreView core; private WakeListener wake; private boolean pendingBackground; private int generation;
 @Override public void onCreate(Bundle b){
 super.onCreate(b);
 LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setPadding(24,48,24,24); l.setBackgroundColor(Color.rgb(7,21,34));
 TextView title=new TextView(this); title.setText("JARVIS ULTRA"); title.setTextSize(32); title.setTextColor(Color.CYAN); l.addView(title); core=new CoreView(this); l.addView(core,new LinearLayout.LayoutParams(-1,(int)(125*getResources().getDisplayMetrics().density)));
 ScrollView scroll=new ScrollView(this); log=new TextView(this); log.setTextColor(Color.WHITE); log.setText("JARVIS: Sistem hazır.\n"); scroll.addView(log); l.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
 input=new EditText(this); input.setSingleLine(true); input.setHint("Komut yazın"); l.addView(input);
 Button send=new Button(this); send.setText("Komutu çalıştır"); l.addView(send);
 Button mic=new Button(this); mic.setText("Türkçe sesli komut"); l.addView(mic);
 Button wakeOn=new Button(this);wakeOn.setText("YAMAÇ JARVIS dinle");l.addView(wakeOn);Button wakeOff=new Button(this);wakeOff.setText("Dinlemeyi durdur");l.addView(wakeOff);Button bg=new Button(this);bg.setText("Arka planda dinle");l.addView(bg);Button stopBg=new Button(this);stopBg.setText("Arka plan dinlemeyi durdur");l.addView(stopBg);LinearLayout actions=new LinearLayout(this);
 for(Button button:new Button[]{send,mic,wakeOn,wakeOff,bg,stopBg}){l.removeView(button);actions.addView(button);}
 HorizontalScrollView strip=new HorizontalScrollView(this);strip.addView(actions);l.addView(strip);
 LinearLayout tools=new LinearLayout(this);
 pc=new Button(this);pc.setText("Bilgisayarım");pc.setOnClickListener(v->computer());tools.addView(pc);
 Button stop=new Button(this);stop.setText("DURDUR");stop.setTextColor(Color.RED);stop.setOnClickListener(v->runCommand("jarvis dur"));tools.addView(stop);
 l.addView(tools);
 android.view.Window window=getWindow();
 window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
 l.setOnApplyWindowInsetsListener((view,insets)->{
     view.setPadding(24,insets.getSystemWindowInsetTop()+12,24,insets.getSystemWindowInsetBottom()+8);
     return insets;
 });
 tools.removeView(pc);
 String[] names={"Bilgisayarım","Pil","Bellek","Dosyalar","Takvim","Ayarlar"};
 String[] commands={"","pil durumunu söyle","ram durumunu söyle","dosyaları aç","takvimi aç","ayarları aç"};
 LinearLayout cards=new LinearLayout(this);cards.setOrientation(1);
 for(int row=0;row<2;row++){
     LinearLayout line=new LinearLayout(this);
     for(int col=0;col<3;col++){
         int index=row*3+col;
         Button card=index==0?pc:new Button(this);
         card.setText(names[index]);card.setAllCaps(false);card.setTextSize(12);
         card.setTextColor(Color.CYAN);card.setBackgroundColor(Color.rgb(14,45,66));
         if(index!=0)card.setOnClickListener(v->runCommand(commands[index]));
         LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-2,1);
         params.setMargins(4,4,4,4);line.addView(card,params);
     }
     cards.addView(line);
 }
 l.addView(cards,l.indexOfChild(input));
 tools.removeView(stop);actions.removeView(send);actions.removeView(mic);
 for(Button button:new Button[]{send,mic,stop}){
     button.setTextSize(12);button.setAllCaps(false);
     tools.addView(button,new LinearLayout.LayoutParams(0,-2,1));
 }
 send.setText("Gönder");mic.setText("Mikrofon");
 l.getViewTreeObserver().addOnGlobalLayoutListener(()->{
     boolean compact=l.getHeight()<550*getResources().getDisplayMetrics().density;
     cards.setVisibility(compact?android.view.View.GONE:android.view.View.VISIBLE);
     core.setVisibility(compact?android.view.View.GONE:android.view.View.VISIBLE);
 });
 setContentView(l);
 log.addTextChangedListener(new android.text.TextWatcher(){
 public void beforeTextChanged(CharSequence s,int a,int b,int c){}
 public void onTextChanged(CharSequence s,int a,int b,int c){}
 public void afterTextChanged(android.text.Editable s){scroll.post(()->scroll.fullScroll(ScrollView.FOCUS_DOWN));}
 });
 String review=getIntent().getStringExtra("review_command");if(review!=null)input.setText(review);bg.setOnClickListener(v->{pendingBackground=true;if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},71);return;}if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},72);return;}wake.stop();try{startForegroundService(new Intent(this,WakeForegroundService.class));}catch(Exception e){log.append("Arka plan dinleme başlatılamadı.\n");}});stopBg.setOnClickListener(v->stopService(new Intent(this,WakeForegroundService.class)));wake=new WakeListener(this,new WakeListener.Callback(){public void command(String text){runCommand(text);}public void status(String text){log.append(text+"\n");}});wakeOn.setOnClickListener(v->{pendingBackground=false;if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},71);}else {stopService(new Intent(this,WakeForegroundService.class));wake.start();}});wakeOff.setOnClickListener(v->wake.stop());
 tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS) ready=tts.setLanguage(Locale.forLanguageTag("tr-TR"))>=0;});
 send.setOnClickListener(v->{String s=input.getText().toString().trim();input.setText("");runCommand(s);});
 mic.setOnClickListener(v->{stopService(new Intent(this,WakeForegroundService.class));wake.stop();core.setState("DİNLİYOR");Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"tr-TR");try{startActivityForResult(i,42);}catch(Exception e){core.setState("HAZIR");log.append("Ses tanıma hizmeti bulunamadı.\n");}});
 }
 private Bridge bridge;
 private boolean busy;
 private byte[] file;
 private android.app.AlertDialog approval;
 private Button pc;

 private android.app.AlertDialog viewer;
 private ImageView preview;

 private void viewDesktop(){
    preview=new ImageView(this);
    preview.setAdjustViewBounds(true);
    viewer=new android.app.AlertDialog.Builder(this).setTitle("PC • ana ekran")
        .setView(preview).setNegativeButton("İzlemeyi durdur",null).create();
    viewer.setOnDismissListener(d->{preview=null;viewer=null;});
    viewer.show();
    request("frame","");
 }

 private void disconnect(){
    if(viewer!=null)viewer.dismiss();
    if(bridge!=null)bridge.close();
    bridge=null;
    busy=false;
    file=null;
    if(approval!=null)approval.dismiss();
    pc.setText("Bilgisayarım");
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

 private void computer(){
    if(bridge==null){
        EditText code=new EditText(this);
        code.setHint("PC adresi/kod");
        code.setInputType(129);
        new android.app.AlertDialog.Builder(this).setTitle("Telefonum alanındaki kodu girin")
            .setView(code).setPositiveButton("Eşleştir",(d,w)->{
                try{
                    bridge=new Bridge(code.getText().toString());
                    request("pair","");
                }catch(Exception e){log.append("Geçersiz kod.\n");}
            }).setNegativeButton("İptal",null).show();
        return;
    }
    new android.app.AlertDialog.Builder(this).setTitle("Bilgisayarım")
        .setItems(new String[]{"Word belgesi oluştur ve al","İstek al","Bağlantıyı kes","Ana ekranı izle","PC modeline sor","Ortak notu PC’den al","Ortak notu PC’ye gönder","Excel oluştur","PDF oluştur","Sunum oluştur","Arıza raporunu Excel’e aktar"},(d,w)->{
            if(w==2){disconnect();return;}
            if(busy){log.append("Lütfen önceki isteği bekleyin.\n");return;}
            if(w==1){request("poll","");return;}
            if(w==5||w==6){syncPad(w==6);return;}
            if(w==3){viewDesktop();return;}
            EditText body=new EditText(this);
            if(w==10){
                try{
                    String report=Tickets.run(this,"","arızaları listele");
                    if(!report.startsWith("No;")){log.append(report+"\n");return;}
                    body.setText(report.replace('\n','|'));
                }catch(Exception e){log.append("Rapor oluşturulamadı.\n");return;}
            }
            String op=w==4?"chat":w==7||w==10?"xlsx":w==8?"pdf":w==9?"pptx":"word";
            body.setHint(w==4?"Sorunuzu yazın":"PC'ye gönderilecek belge içeriği");
            new android.app.AlertDialog.Builder(this).setTitle(w==4?"PC modeline sor":"PC'ye kaydet")
                .setView(body).setNegativeButton("İptal",null)
                .setPositiveButton("Gönder",(dialog,index)->{
                    String value=body.getText().toString().trim();
                    if(value.isEmpty()||value.length()>4000)log.append("1–4000 karakter girin.\n");
                    else if(bridge!=null)request(op,value);
                }).show();
        }).show();
 }

 private void request(String op,String text){
    Bridge current=bridge;
    busy=true;
    pc.setText("Bekliyor…");
    new Thread(()->{
        try{
            org.json.JSONObject result=current.request(op,text);
            byte[] bytes=result.has("jpeg")?android.util.Base64.decode(result.getString("jpeg"),2):null;
            android.graphics.Bitmap bitmap=bytes==null?null:android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);
            runOnUiThread(()->{
                if(current!=bridge)return;
                busy=false;
                pc.setText("Bilgisayarım • eşleşti");
                try{
                    if(result.has("error")){
                        if(viewer!=null)viewer.dismiss();
                        log.append(result.getString("error")+"\n");
                    }else if(op.equals("pad")){receivePad(result);
                    }else if(op.equals("frame")){
                        if(viewer==null||!viewer.isShowing())return;
                        if(bitmap==null){viewer.dismiss();log.append("Görüntü okunamadı.\n");return;}
                        ImageView target=preview;
                        target.setImageBitmap(bitmap);
                        target.postDelayed(()->{
                            if(current==bridge&&preview==target&&viewer.isShowing()&&!busy)request("frame","");
                        },500);
                    }else if(op.equals("chat")){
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
 private String lastPrompt;

 private void configureOnline(){
    LinearLayout form=new LinearLayout(this);
    form.setOrientation(LinearLayout.VERTICAL);
    EditText address=new EditText(this), model=new EditText(this), secret=new EditText(this);
    address.setHint("https://…/v1/chat/completions");
    model.setHint("Model adı");
    secret.setHint("Yeni API anahtarı");
    secret.setInputType(129);secret.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
    secret.setSaveEnabled(false);
    for(EditText field:new EditText[]{address,model,secret}){field.setSingleLine();form.addView(field);}
    try{
        String raw=Notes.store(this,"provider",null);
        if(!raw.isEmpty()){
            org.json.JSONObject saved=new org.json.JSONObject(raw);
            address.setText(saved.getString("url"));model.setText(saved.getString("model"));
        }
    }catch(Exception e){log.append("Ayarlar okunamadı.\n");}
    new android.app.AlertDialog.Builder(this).setTitle("Çevrimiçi sağlayıcı • ücretli olabilir")
        .setView(form).setNegativeButton("İptal",null)
        .setNeutralButton("Ayarları sil",(d,w)->{
            if(getSharedPreferences("provider",0).edit().clear().commit())log.append("Sağlayıcı ayarları silindi.\n");
        }).setPositiveButton("Kaydet",(d,w)->{
            try{
                String url=address.getText().toString().trim(), id=model.getText().toString().trim();
                String key=secret.getText().toString().trim();
                Online.endpoint(url);
                if(id.isEmpty()||id.length()>200||url.length()>2048||!key.matches("[!-~]{1,4096}"))throw new IllegalArgumentException();
                Notes.store(this,"provider",new org.json.JSONObject().put("url",url).put("model",id).put("key",key).toString());
                log.append("Kaydedildi. Test için ‘bağlantını kontrol et’ yazın.\n");
            }catch(Exception e){log.append("HTTPS adresini, modeli ve anahtarı kontrol edin.\n");}
        }).show();
 }

 private void onlineChat(String prompt){
    if(prompt==null||prompt.isEmpty()){log.append("Gönderilecek soru yok.\n");return;}
    if(online!=null){log.append("Önce etkin yanıtı durdurun.\n");return;}
    try{
        org.json.JSONObject settings=new org.json.JSONObject(Notes.store(this,"provider",null));
        String destination=settings.getString("url")+" • "+settings.getString("model");
        approval=new android.app.AlertDialog.Builder(this).setTitle("Ücretli olabilir • gönderilsin mi?")
            .setMessage(destination+"\n\n"+prompt).setNegativeButton("İptal",null)
            .setPositiveButton("Gönder",(d,w)->{
                Online client=new Online();
                online=client;lastPrompt=prompt;
                log.append("Siz: "+prompt+"\nÇevrimiçi: ");
                core.setState("İŞLİYOR");
                new Thread(()->{
                    String status=client.stream(settings,prompt,chunk->runOnUiThread(()->{
                        if(online==client)log.append(chunk);
                    }));
                    runOnUiThread(()->{
                        if(online!=client)return;
                        online=null;core.setState("HAZIR");log.append("\n"+status+"\n");
                    });
                }).start();
            }).show();
    }catch(Exception e){log.append("Önce ‘sağlayıcı ayarları’ komutunu kullanın.\n");}
 }
 private void cancelOnline(){
    if(online!=null){online.stop();online=null;}
 }
 private void runCommand(String s){s=Router.canon(s);
 if(s.isEmpty())return;
 if(s.equalsIgnoreCase("dur"))s="jarvis dur";
 final String query=s;
 String normalized=s.toLowerCase(new Locale("tr","TR"));if(normalized.equals("jarvis dur")||normalized.equals("bütün işlemleri durdur")){generation++;Embedded.stop();cancelOnline();ScreenControlService.stopScrolling();disconnect();wake.stop();stopService(new Intent(this,WakeForegroundService.class));if(tts!=null)tts.stop();core.setState("HAZIR");log.append("Dinleme ve seslendirme durduruldu.\n");return;}if(normalized.equals("notlarımı sil")||normalized.equals("notlarımı sil onayla")){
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
 if(normalized.equals("modelleri listele")){
    final int token=++generation;
    new Thread(()->{
        String result=Embedded.status(this)+"\nOllama • "+LocalAssistant.models();
        runOnUiThread(()->{if(token==generation&&!isDestroyed())log.append(result+"\n");});
    }).start();
    return;
 }
 if(normalized.startsWith("çevir ")){runCommand("sohbet Şu çeviri isteğini yerine getir: "+s.substring(6));return;}
 if(normalized.equals("sağlayıcı ayarları")){configureOnline();return;}
 if(normalized.equals("bağlantını kontrol et")){onlineChat("Türkçe olarak yalnızca Merhaba yaz.");return;}
 if(normalized.equals("yeniden dene")){onlineChat(lastPrompt);return;}
 if(normalized.startsWith("çevrimiçi ")){onlineChat(s.substring("çevrimiçi ".length()));return;}
 if(normalized.equals("görseli yorumla")){
    Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
    try{startActivityForResult(pick,85);}catch(Exception e){log.append("Dosya seçici yok.\n");}
    return;
 }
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
 if(normalized.matches("^(feneri aç|feneri kapat|saat kaç|pil durumunu söyle),? sonra .+")){
     String[] stages=s.split("(?iu),? sonra ",2);
     runCommand(stages[0]);runCommand(stages[1]);return;
 }
 String response=DeviceCommands.execute(this,s);
 if("Bu komut henüz desteklenmiyor".equals(response)){
    String prompt=normalized.startsWith("sohbet ")?s.substring(7):s;
    response=Router.reply(prompt);
    if(response==null){
        if(prompt.isEmpty())return;
        Embedded.stop();
        int ticket=Embedded.ticket();
        final int token=++generation;
        log.append("Siz  ·  "+s+"\n");
        core.setState("DÜŞÜNÜYOR");
        new Thread(()->{
            String answer=Embedded.chat(getApplicationContext(),prompt,ticket);
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed()||token!=generation)return;
                core.setState("HAZIR");
                log.append("JARVIS  ·  "+answer+"\n");
                if(ready)tts.speak(answer,TextToSpeech.QUEUE_FLUSH,null,"chat");
            });
        }).start();
        return;
    }
 }
 core.setState("HAZIR");
 log.append("Siz  ·  "+s+"\nJARVIS  ·  "+response+"\n");
 if(ready&&!normalized.equals("arızaları listele")&&!normalized.equals("notlarımı oku")&&!normalized.equals("bildirimlerimi oku"))
    tts.speak(response,TextToSpeech.QUEUE_FLUSH,null,"reply");
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);core.setState("HAZIR");if(request==83){
 byte[] dataBytes=file;file=null;
 if(result==RESULT_OK&&data!=null&&dataBytes!=null){
 try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
 out.write(dataBytes);
 }catch(Exception e){log.append("Telefona kayıt doğrulanamadı.\n");return;}
 log.append("Belge seçilen konuma yazıldı.\n");
 }return;
 }
 if(request==85&&result==RESULT_OK&&data!=null&&data.getData()!=null){
    final int token=++generation;
    core.setState("İŞLİYOR");
    new Thread(()->{
        String reply=Photo.describe(getContentResolver(),data.getData());
        runOnUiThread(()->{
            if(token!=generation||isDestroyed())return;
            core.setState("HAZIR");log.append("JARVIS: "+reply+"\n");
        });
    }).start();
 }
 if(request==42&&result==RESULT_OK&&data!=null){ArrayList<String> list=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(list!=null&&!list.isEmpty())runCommand(list.get(0));}}
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
 super.onRequestPermissionsResult(request,permissions,results);
 if(request!=71&&request!=72)return;
 if(results.length==0||results[0]!=android.content.pm.PackageManager.PERMISSION_GRANTED){log.append("Gerekli izin verilmedi.\n");return;}
 if(!pendingBackground){stopService(new Intent(this,WakeForegroundService.class));wake.start();return;}
 if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},72);return;}
 wake.stop();try{startForegroundService(new Intent(this,WakeForegroundService.class));}catch(Exception e){log.append("Arka plan dinleme başlatılamadı.\n");}
 }
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);String review=intent.getStringExtra("review_command");if(review!=null)input.setText(review);}
 @Override protected void onStop(){if(viewer!=null)viewer.dismiss();if(wake!=null)wake.stop();super.onStop();}
 @Override protected void onDestroy(){Embedded.stop();cancelOnline();disconnect();if(tts!=null)tts.shutdown();super.onDestroy();}
}
