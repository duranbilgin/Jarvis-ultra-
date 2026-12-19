package com.jarvis.ultra;

import static org.junit.Assert.*;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.nio.ByteBuffer;
import java.util.Base64;
import org.junit.Test;

public class QrReaderTest {
    private static final String KEY=Base64.getEncoder().encodeToString(new byte[32]);
    private static final String CODE="192.168.1.20/"+KEY;
    private static final int SIZE=400;
    @Test public void acceptsOnlyLocalPairingAndWorkshopCodes(){
        assertTrue(QrReader.accepts(CODE,QrReader.PAIR));
        assertTrue(QrReader.accepts("100.68.20.10/"+KEY,QrReader.PAIR));
        for(String invalid:new String[]{"8.8.8.8/"+KEY,"100.63.2.2/"+KEY,"https://example.com",CODE+"\n",
            "192.168.2.2/no","192.168.1.2/"+KEY+"x","JARVIS-ASSET:A1",null})
            assertFalse(QrReader.accepts(invalid,QrReader.PAIR));
        assertFalse(QrReader.accepts(CODE,QrReader.ASSET));
        assertFalse(QrReader.accepts("JARVIS-ASSET:abc/def",QrReader.ASSET));
    }
    @Test public void readsPaddedCameraLumaWithoutChangingPosition()throws Exception {
        BitMatrix bits=new QRCodeWriter().encode(CODE,BarcodeFormat.QR_CODE,SIZE,SIZE);
        for(int stride:new int[]{1,2}){
            int row=SIZE*stride+8;
            ByteBuffer frame=ByteBuffer.allocateDirect(3+row*SIZE);
            frame.position(3);
            for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++)
                frame.put(3+y*row+x*stride,(byte)(bits.get(SIZE-1-y,x)?0:255));
            assertEquals(CODE,QrReader.frame(frame,SIZE,SIZE,row,stride,QrReader.PAIR));
            assertEquals(3,frame.position());
            frame.limit(40);
            assertNull(QrReader.frame(frame,SIZE,SIZE,row,stride,QrReader.PAIR));
        }
    }
    @Test public void readsInvertedAssetFromPicture()throws Exception {
        String code="JARVIS-ASSET:POMPA-03";
        BitMatrix bits=new QRCodeWriter().encode(code,BarcodeFormat.QR_CODE,SIZE,SIZE);
        int[] image=new int[SIZE*SIZE];
        for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++)image[y*SIZE+x]=bits.get(x,y)?0xffffffff:0xff000000;
        assertEquals(code,QrReader.pixels(image,SIZE,SIZE,QrReader.ASSET));
        assertNull(QrReader.pixels(image,SIZE,SIZE,QrReader.PAIR));
    }
}
