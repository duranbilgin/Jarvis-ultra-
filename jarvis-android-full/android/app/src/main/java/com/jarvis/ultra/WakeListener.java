package com.jarvis.ultra;
import android.content.*;
import android.os.*;
import android.speech.*;
import java.util.*;
public final class WakeListener implements RecognitionListener {
 public interface Callback {void command(String text);void status(String text);}
 private final Context context;private final Callback callback;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private SpeechRecognizer recognizer;private boolean enabled;
 public WakeListener(Context c,Callback cb){context=c;callback=cb;}
 public void start(){
 if(enabled)return;
 if(Build.VERSION.SDK_INT<31||!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)){callback.status("Çevrimdışı ses tanıma bu cihazda hazır değil");return;}
 try{recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(context);recognizer.setRecognitionListener(this);enabled=true;listen();}catch(Exception e){stop();callback.status("Ses tanıma başlatılamadı");}
 }
 private void listen(){if(!enabled||recognizer==null)return;Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"tr-TR");i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);try{recognizer.startListening(i);}catch(Exception e){stop();callback.status("Dinleme başlatılamadı");}}
 public void stop(){enabled=false;handler.removeCallbacksAndMessages(null);if(recognizer!=null){recognizer.destroy();recognizer=null;}}
 @Override public void onResults(Bundle b){
    if(!enabled)return;
    ArrayList<String> options=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    float[] confidence=b.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES);
    if(options!=null&&!options.isEmpty()){
        String cmd=WakePhrase.command(options.get(0),context.getSharedPreferences("appearance",0).getString("wakePhrase",""));
        boolean strict=context.getSharedPreferences("appearance",0).getBoolean("wakeStrict",false);
        if(strict&&confidence!=null&&confidence.length>0&&confidence[0]>=0&&confidence[0]<.70f)cmd=null;
        if(cmd!=null&&!cmd.isEmpty()){stop();callback.status("Uyandırma algılandı");callback.command(cmd);return;}
        if(cmd!=null)callback.status("Uyandırma kelimesini ve komutu aynı cümlede söyle.");
    }
    handler.postDelayed(this::listen,1000);
 }
 @Override public void onError(int error){if(!enabled)return;if(error==SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS||error==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED||error==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE){stop();callback.status("Mikrofon izni veya Türkçe çevrimdışı model gerekli");return;}handler.postDelayed(this::listen,2500);}
 @Override public void onReadyForSpeech(Bundle b){callback.status("JARVIS uyandırma kelimesi bekleniyor");}
 @Override public void onBeginningOfSpeech(){}
 @Override public void onRmsChanged(float v){}
 @Override public void onBufferReceived(byte[] b){}
 @Override public void onEndOfSpeech(){}
 @Override public void onPartialResults(Bundle b){}
 @Override public void onEvent(int e,Bundle b){}
}
