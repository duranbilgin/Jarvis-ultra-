package com.jarvis.ultra;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.LuminanceSource;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.nio.ByteBuffer;

/** Only JARVIS codes are recognized. No URL dispatch, logging or network calls. */
final class QrReader {
    static final int PAIR=1,ASSET=2,GENERIC=3;
    static boolean accepts(String value,int mode){
        if(mode==GENERIC)return value!=null&&!value.isEmpty()&&value.length()<=1200;
        if(value==null||value.length()>64)return false;
        if(mode==ASSET)return value.matches("JARVIS-ASSET:[A-Za-z0-9_-]{1,32}");
        if(mode!=PAIR||!value.matches("[0-9.]{7,15}/[A-Za-z0-9+/]{43}=?"))return false;
        try{
            new Bridge(value).close();
            return true;
        }catch(Exception e){return false;}
    }
    private static String read(LuminanceSource image,int mode){
        for(int pass=0;pass<2;pass++){
            try{
                BinaryBitmap bits=new BinaryBitmap(new HybridBinarizer(pass==0?image:image.invert()));
                String text=mode==GENERIC?new com.google.zxing.MultiFormatReader().decode(bits).getText():
                    new QRCodeReader().decode(bits).getText();
                if(accepts(text,mode))return text;
            }catch(ReaderException ignored){}
        }
        return null;
    }
    static String pixels(int[] rgb,int width,int height,int mode){
        return read(new RGBLuminanceSource(width,height,rgb),mode);
    }
    static String frame(ByteBuffer luma,int width,int height,int rowStride,int pixelStride,int mode){
        if(width<=0||height<=0||width>4096||height>4096||rowStride<width||pixelStride<1||
           (long)(width-1)*pixelStride>=rowStride||
           (long)(height-1)*rowStride+(long)(width-1)*pixelStride>=luma.remaining())return null;
        ByteBuffer data=luma.duplicate();
        int start=data.position();
        byte[] bytes=new byte[width*height];
        for(int y=0;y<height;y++){
            int row=start+y*rowStride;
            if(pixelStride==1){
                data.position(row);data.get(bytes,y*width,width);
            }else{
                for(int x=0;x<width;x++)bytes[y*width+x]=data.get(row+x*pixelStride);
            }
        }
        return read(new PlanarYUVLuminanceSource(bytes,width,height,0,0,width,height,false),mode);
    }
}
