package com.jarvis.ultra;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;
import java.util.function.Consumer;

final class AppDeck {
    private static final String[] NAMES={"WhatsApp","Instagram","YouTube","TikTok","Telegram","Kamera","Spotify","Chrome","Takvim","Galeri","Dosyalar","Hesap Makinesi","Gmail","Google Haritalar","Facebook","Ayarlar"};
    private static final String[] COMMANDS={"whatsapp aç","instagram aç","youtube aç","tiktok aç","telegram aç","kamerayı aç","spotify aç","chrome aç","takvimi aç","galeri aç","dosyaları aç","hesap makinesini aç","gmail aç","haritalar aç","facebook aç","ayarları aç"};
    private static final int[] GLYPHS={11,6,7,8,11,6,7,0,9,6,2,1,2,10,11,14};
    static void open(Activity a, Consumer<String> command){
        Hud h=new Hud(a);
        Dialog d=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
        LinearLayout root=h.stack();root.setBackgroundColor(Hud.INK);root.setPadding(h.dp(18),h.dp(20),h.dp(18),h.dp(12));
        root.addView(h.text("J.A.R.V.I.S.  /  KOMUT KATALOĞU",11,Hud.CYAN,true));
        root.addView(h.text("Uygulama yönetimi",24,Hud.WHITE,true),h.space(8));
        EditText search=new EditText(a);search.setSingleLine(true);search.setTextColor(Hud.WHITE);search.setHintTextColor(Hud.SOFT);
        search.setHint("Uygulama ara");search.setPadding(h.dp(12),0,h.dp(12),0);search.setMinHeight(h.dp(52));
        search.setBackground(h.shape(Hud.PANEL,Hud.EDGE,14));root.addView(search,h.space(14));
        java.util.List<android.content.pm.ResolveInfo> installed=new java.util.ArrayList<>(a.getPackageManager()
            .queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0));
        installed.sort(new android.content.pm.ResolveInfo.DisplayNameComparator(a.getPackageManager()));
        ScrollView scroll=new ScrollView(a);LinearLayout grid=h.stack();scroll.addView(grid);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        Runnable render=()->{
            grid.removeAllViews();
            String q=search.getText().toString().toLowerCase(Locale.forLanguageTag("tr-TR")).trim();
            LinearLayout row=null;int shown=0;
            for(int i=0;i<NAMES.length;i++){
                if(!NAMES[i].toLowerCase(Locale.forLanguageTag("tr-TR")).contains(q))continue;
                final int at=i;
                if(shown++%2==0){row=h.row();grid.addView(row,h.space(9));}
                TextView card=h.action(NAMES[i],false,()->{
                    if(at!=1){d.dismiss();command.accept(COMMANDS[at]);return;}
                    instagram(a,d,command);
                });
                card.setMinHeight(h.dp(74));card.setCompoundDrawables(null,new Glyph(GLYPHS[i],h.dp(22),Hud.CYAN),null,null);
                card.setCompoundDrawablePadding(h.dp(6));
                LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.setMargins(h.dp(4),0,h.dp(4),0);row.addView(card,cp);
            }
            java.util.Set<String> seen=new java.util.HashSet<>();
            for(android.content.pm.ResolveInfo info:installed){
                if(info.activityInfo==null||!info.activityInfo.exported||info.activityInfo.packageName.equals(a.getPackageName()))continue;
                String title=info.loadLabel(a.getPackageManager()).toString();
                if(!title.toLowerCase(Locale.forLanguageTag("tr-TR")).contains(q)||!seen.add(info.activityInfo.packageName)||
                    java.util.Arrays.stream(NAMES).anyMatch(name->name.equalsIgnoreCase(title))||shown>=90)continue;
                if(shown++%2==0){row=h.row();grid.addView(row,h.space(9));}
                TextView card=h.action(title,false,()->{
                    try{a.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        .setClassName(info.activityInfo.packageName,info.activityInfo.name));d.dismiss();}
                    catch(RuntimeException e){Toast.makeText(a,"Uygulama açılamadı.",0).show();}
                });
                card.setMinHeight(h.dp(64));LinearLayout.LayoutParams item=new LinearLayout.LayoutParams(0,-2,1);
                item.setMargins(h.dp(4),0,h.dp(4),0);row.addView(card,item);
            }
            if(shown==0)grid.addView(h.text("Eşleşen uygulama bulunamadı.",14,Hud.SOFT,false),h.space(18));
        };
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){render.run();}
            public void afterTextChanged(android.text.Editable s){}
        });
        render.run();
        root.addView(h.action("Geri",false,d::dismiss),h.space(12));
        root.setFocusableInTouchMode(true);root.requestFocus();
        d.setContentView(root);d.show();d.getWindow().setLayout(-1,-1);
        d.getWindow().setStatusBarColor(Hud.INK);d.getWindow().setNavigationBarColor(Hud.INK);
        d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    private static void instagram(Activity a,Dialog deck,Consumer<String> command){
        new android.app.AlertDialog.Builder(a).setTitle("Instagram • Desteklenen işlemler")
          .setItems(new String[]{"Uygulamayı aç","Reels’i aç","Önceki Reels","Sonraki Reels","Video bitince geç","Kaydırmayı durdur"},(dialog,i)->{
              deck.dismiss();
              if(i==1){
                  try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.instagram.com/reels/")).setPackage("com.instagram.android"));}
                  catch(RuntimeException e){Toast.makeText(a,"Instagram Reels açılamadı.",Toast.LENGTH_SHORT).show();}
              }else command.accept(i==0?"instagram aç":i==2?"önceki reels":i==3?"sonraki reels":i==4?"reels video bitince geç":"kaydırmayı durdur");
          }).setNegativeButton("Geri",null).show();
    }
}
