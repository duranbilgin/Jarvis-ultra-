package com.jarvis.ultra;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/** Bundled detectors run only on a worker. Pixels never go to the chat provider. */
final class Photo {
    static final class Result {
        final String text,labels;
        Result(String text,String labels){this.text=text;this.labels=labels;}
        String display(){
            if(text.isEmpty()&&labels.isEmpty())return "Metin veya nesne tanınamadı. Daha net bir görüntü dene.";
            return (text.isEmpty()?"":"Okunan metin\n"+text)+(text.isEmpty()||labels.isEmpty()?"":"\n\n")+
                (labels.isEmpty()?"":"Olası etiketler\n"+labels);
        }
    }
    static String label(String raw){
        switch(raw){
            case "Document":return "Belge";
            case "Text":return "Metin";
            case "Paper":return "Kâğıt";
            case "Font":return "Yazı tipi";
            case "Handwriting":return "El yazısı";
            case "Book":return "Kitap";
            case "Product":return "Ürün";
            case "Hand":return "El";
            case "Person":return "Kişi";
            case "Plant":return "Bitki";
            case "Flower":return "Çiçek";
            case "Food":return "Yiyecek";
            case "Cat":return "Kedi";
            case "Dog":return "Köpek";
            case "Sky":return "Gökyüzü";
            case "Tree":return "Ağaç";
            case "Water":return "Su";
            case "Building":return "Bina";
            case "Car":return "Otomobil";
            case "Vehicle":return "Araç";
            case "Furniture":return "Mobilya";
            case "Room":return "Oda";
            case "Table":return "Masa";
            case "Tool":return "Alet";
            case "Computer":return "Bilgisayar";
            case "Laptop":return "Dizüstü bilgisayar";
            case "Screenshot":return "Ekran görüntüsü";
            case "Technology":return "Teknoloji";
            case "Electronics":return "Elektronik";
            case "Mobile phone":return "Cep telefonu";
            case "Gadget":return "Elektronik cihaz";
            case "Machine":return "Makine";
            default:return raw;
        }
    }
    static String text(ContentResolver resolver,Uri uri)throws IOException {
        Bitmap image=load(resolver,uri,2048);
        try{return ocr(image);}finally{image.recycle();}
    }
    static String ocr(Bitmap pixels){
        InputImage image=InputImage.fromBitmap(pixels,0);
        try(TextRecognizer reader=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)){
            return DocumentText.preview(Tasks.await(reader.process(image),20,TimeUnit.SECONDS).getText().trim());
        }catch(InterruptedException e){Thread.currentThread().interrupt();return "";}
        catch(Exception ignored){return "";}
    }
    static Result analyze(Bitmap pixels){
        InputImage image=InputImage.fromBitmap(pixels,0);
        String text=ocr(pixels);
        StringBuilder labels=new StringBuilder();
        try(ImageLabeler detector=ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)){
            int count=0;
            for(ImageLabel item:Tasks.await(detector.process(image),20,TimeUnit.SECONDS)){
                if(item.getConfidence()<.60f)continue;
                if(count++>0)labels.append("  •  ");
                labels.append(label(item.getText())).append(" %").append(Math.round(item.getConfidence()*100));
                if(count==4)break;
            }
        }catch(Exception ignored){}
        return new Result(text,labels.toString());
    }
    static String read(Bitmap image){return analyze(image).display();}
    static Result describe(ContentResolver resolver,Uri uri)throws IOException {
        Bitmap image=load(resolver,uri,2048);
        try{return analyze(image);}finally{image.recycle();}
    }
    static String readCode(ContentResolver resolver,Uri uri,int mode)throws IOException {
        Bitmap image=load(resolver,uri,1280);
        try{
            int w=image.getWidth(),h=image.getHeight();
            int[] pixels=new int[w*h];
            image.getPixels(pixels,0,w,0,0,w,h);
            return QrReader.pixels(pixels,w,h,mode);
        }finally{image.recycle();}
    }
    private static Bitmap load(ContentResolver resolver,Uri uri,int maxSize)throws IOException {
        if(!"content".equals(uri.getScheme()))throw new IOException();
        BitmapFactory.Options options=new BitmapFactory.Options();
        options.inJustDecodeBounds=true;
        try(InputStream in=resolver.openInputStream(uri)){BitmapFactory.decodeStream(in,null,options);}
        int size=Math.max(options.outWidth,options.outHeight);
        if(options.outWidth<1||options.outHeight<1||size>65536)throw new IOException();
        options.inSampleSize=1;
        while(size/options.inSampleSize>maxSize)options.inSampleSize*=2;
        options.inJustDecodeBounds=false;
        Bitmap bitmap;
        try(InputStream in=resolver.openInputStream(uri)){bitmap=BitmapFactory.decodeStream(in,null,options);}
        if(bitmap==null)throw new IOException();
        try{
            int orientation=1;
            try(InputStream in=resolver.openInputStream(uri)){
                orientation=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);
            }catch(IOException ignored){}
            if(orientation>=2&&orientation<=8){
                Matrix transform=new Matrix();
                if(orientation==2||orientation==4||orientation==5||orientation==7)transform.setScale(-1,1);
                if(orientation==3||orientation==4)transform.postRotate(180);
                if(orientation==6||orientation==7)transform.postRotate(90);
                if(orientation==5||orientation==8)transform.postRotate(-90);
                Bitmap fixed=Bitmap.createBitmap(bitmap,0,0,bitmap.getWidth(),bitmap.getHeight(),transform,true);
                if(fixed!=bitmap){bitmap.recycle();bitmap=fixed;}
            }
            return bitmap;
        }catch(RuntimeException failure){bitmap.recycle();throw failure;}
    }
}
