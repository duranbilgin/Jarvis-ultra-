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
 LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setPadding(32,64,32,32); l.setBackgroundColor(Color.rgb(7,21,34));
 TextView title=new TextView(this); title.setText("JARVIS ULTRA"); title.setTextSize(32); title.setTextColor(Color.CYAN); l.addView(title); core=new CoreView(this); l.addView(core,new LinearLayout.LayoutParams(-1,(int)(160*getResources().getDisplayMetrics().density)));
 ScrollView scroll=new ScrollView(this); log=new TextView(this); log.setTextColor(Color.WHITE); log.setText("JARVIS: Sistem hazır.\n"); scroll.addView(log); l.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
 input=new EditText(this); input.setSingleLine(true); input.setHint("Komut yazın"); l.addView(input);
 Button send=new Button(this); send.setText("Komutu çalıştır"); l.addView(send);
 Button mic=new Button(this); mic.setText("Türkçe sesli komut"); l.addView(mic);
 Button wakeOn=new Button(this);wakeOn.setText("YAMAÇ JARVIS dinle");l.addView(wakeOn);Button wakeOff=new Button(this);wakeOff.setText("Dinlemeyi durdur");l.addView(wakeOff);Button bg=new Button(this);bg.setText("Arka planda dinle");l.addView(bg);Button stopBg=new Button(this);stopBg.setText("Arka plan dinlemeyi durdur");l.addView(stopBg);setContentView(l);String review=getIntent().getStringExtra("review_command");if(review!=null)input.setText(review);bg.setOnClickListener(v->{pendingBackground=true;if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},71);return;}if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},72);return;}wake.stop();try{startForegroundService(new Intent(this,WakeForegroundService.class));}catch(Exception e){log.append("Arka plan dinleme başlatılamadı.\n");}});stopBg.setOnClickListener(v->stopService(new Intent(this,WakeForegroundService.class)));wake=new WakeListener(this,new WakeListener.Callback(){public void command(String text){runCommand(text);}public void status(String text){log.append(text+"\n");}});wakeOn.setOnClickListener(v->{pendingBackground=false;if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},71);}else {stopService(new Intent(this,WakeForegroundService.class));wake.start();}});wakeOff.setOnClickListener(v->wake.stop());
 tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS) ready=tts.setLanguage(Locale.forLanguageTag("tr-TR"))>=0;});
 send.setOnClickListener(v->{String s=input.getText().toString().trim();input.setText("");runCommand(s);});
 mic.setOnClickListener(v->{stopService(new Intent(this,WakeForegroundService.class));wake.stop();core.setState("DİNLİYOR");Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"tr-TR");try{startActivityForResult(i,42);}catch(Exception e){core.setState("HAZIR");log.append("Ses tanıma hizmeti bulunamadı.\n");}});
 }
 private void runCommand(String s){if(s.isEmpty())return;String normalized=s.toLowerCase(new Locale("tr","TR"));if(normalized.equals("jarvis dur")||normalized.equals("bütün işlemleri durdur")){generation++;wake.stop();stopService(new Intent(this,WakeForegroundService.class));if(tts!=null)tts.stop();core.setState("HAZIR");log.append("Dinleme ve seslendirme durduruldu.\n");return;}core.setState("İŞLİYOR");if(s.toLowerCase(new Locale("tr","TR")).startsWith("sohbet ")){log.append("Siz: "+s+"\nJARVIS: Düşünüyorum...\n");final int token=++generation;new Thread(()->{String answer=LocalAssistant.chat(s.substring(7));runOnUiThread(()->{if(isFinishing()||isDestroyed()||token!=generation)return;core.setState("HAZIR");log.append("JARVIS: "+answer+"\n");if(ready)tts.speak(answer,TextToSpeech.QUEUE_FLUSH,null,"chat");});}).start();return;}String a;try{a=DeviceCommands.execute(this,s);}catch(Exception e){a="Komut gerçekleştirilemedi.";android.util.Log.w("Jarvis","Command failure: "+e.getClass().getSimpleName());}if(a.equals("Bu komut henüz desteklenmiyor")){runCommand("sohbet "+s);return;}core.setState("HAZIR");log.append("Siz: "+s+"\nJARVIS: "+a+"\n");if(ready)tts.speak(a,TextToSpeech.QUEUE_FLUSH,null,"reply");}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);core.setState("HAZIR");if(request==42&&result==RESULT_OK&&data!=null){ArrayList<String> list=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(list!=null&&!list.isEmpty())runCommand(list.get(0));}}
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
 super.onRequestPermissionsResult(request,permissions,results);
 if(request!=71&&request!=72)return;
 if(results.length==0||results[0]!=android.content.pm.PackageManager.PERMISSION_GRANTED){log.append("Gerekli izin verilmedi.\n");return;}
 if(!pendingBackground){stopService(new Intent(this,WakeForegroundService.class));wake.start();return;}
 if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},72);return;}
 wake.stop();try{startForegroundService(new Intent(this,WakeForegroundService.class));}catch(Exception e){log.append("Arka plan dinleme başlatılamadı.\n");}
 }
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);String review=intent.getStringExtra("review_command");if(review!=null)input.setText(review);}
 @Override protected void onStop(){if(wake!=null)wake.stop();super.onStop();}
 @Override protected void onDestroy(){if(tts!=null)tts.shutdown();super.onDestroy();}
}
