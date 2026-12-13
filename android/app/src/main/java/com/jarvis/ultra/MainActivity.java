package com.jarvis.ultra;
import android.app.Activity; import android.os.Bundle; import android.speech.tts.TextToSpeech; import android.widget.*; import android.graphics.Color; import java.util.Locale;
public class MainActivity extends Activity {
 private TextToSpeech tts; private boolean ready;
 @Override public void onCreate(Bundle b){super.onCreate(b); LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setPadding(32,64,32,32); l.setBackgroundColor(Color.rgb(7,21,34)); TextView title=new TextView(this); title.setText("JARVIS ULTRA"); title.setTextSize(32); title.setTextColor(Color.CYAN); l.addView(title); Button test=new Button(this); test.setText("Ses testi"); l.addView(test); setContentView(l); tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS) ready=tts.setLanguage(Locale.forLanguageTag("tr-TR"))>=0;}); test.setOnClickListener(v->{if(ready)tts.speak("Merhaba, sistem hazır.",TextToSpeech.QUEUE_FLUSH,null,"test");else Toast.makeText(this,"Türkçe ses motoru hazır değil",Toast.LENGTH_LONG).show();}); }
 @Override protected void onDestroy(){if(tts!=null)tts.shutdown();super.onDestroy();}
}
