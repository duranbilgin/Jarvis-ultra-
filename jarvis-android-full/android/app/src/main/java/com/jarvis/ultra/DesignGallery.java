package com.jarvis.ultra;
import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;
import java.io.InputStream;
import java.util.Arrays;

final class DesignGallery {
    private static final String[] TITLES={"Açılış","Ana kontrol","Enerji çekirdeği","Sohbet",
        "Telefon kontrol merkezi","Sistem telemetrisi","Uygulama yönetimi","Ekran analizi ve kamera",
        "Hafıza merkezi","Kendini geliştirme","Otomasyon","Güvenlik","Yapay zekâ bağlantıları",
        "Ayarlar","Yüzen küre ve kilit ekranı","Renk paleti","Alt navigasyon","Arayüz durumları"};
    static void open(Activity app){
        try{
            String[] files=app.getAssets().list("design");
            if(files==null||files.length==0)return;
            Arrays.sort(files);
            String[] titles=new String[files.length];
            for(int i=0;i<files.length;i++){
                int n=Integer.parseInt(files[i].substring(0,2));
                titles[i]=n+". "+TITLES[n-1];
            }
            new AlertDialog.Builder(app).setTitle("Tasarım galerisi • Konsept")
                .setItems(titles,(d,n)->show(app,files[n],titles[n])).setNegativeButton("Kapat",null).show();
        }catch(Exception e){android.widget.Toast.makeText(app,"Tasarım galerisi açılamadı.",0).show();}
    }
    private static void show(Activity app,String file,String title){
        try(InputStream in=app.getAssets().open("design/"+file)){
            Bitmap bitmap=BitmapFactory.decodeStream(in);
            if(bitmap==null)throw new IllegalStateException();
            ImageView image=new ImageView(app);image.setImageBitmap(bitmap);
            image.setAdjustViewBounds(true);image.setContentDescription(title);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setMaxHeight((int)(app.getResources().getDisplayMetrics().heightPixels*.73));
            AlertDialog panel=new AlertDialog.Builder(app).setTitle(title+" • Taslak").setView(image)
                .setPositiveButton("Kapat",null).setNeutralButton("Galeri",(d,w)->open(app)).create();
            panel.setOnDismissListener(d->image.setImageDrawable(null));panel.show();
        }catch(Exception e){android.widget.Toast.makeText(app,"Tasarım açılamadı.",0).show();}
    }
}
