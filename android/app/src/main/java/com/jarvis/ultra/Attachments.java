package com.jarvis.ultra;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;

/** Read a single chosen document on a worker. No permission grants are retained. */
final class Attachments {
    static final String WORD="application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    static Intent pick(){
        return new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
            .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY,true)
            .putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","application/pdf",WORD,
                "text/plain","text/csv","text/markdown","text/tab-separated-values"});
    }
    static String extract(Context context,Uri uri)throws Exception{
        if(!"content".equals(uri.getScheme()))throw new IOException();
        String mime=context.getContentResolver().getType(uri);
        if(mime==null)throw new IOException();
        if(mime.startsWith("image/"))return Photo.text(context.getContentResolver(),uri);
        try(InputStream source=context.getContentResolver().openInputStream(uri)){
            if(source==null)throw new IOException();
            if(mime.startsWith("text/"))return DocumentText.plain(source);
            if(!WORD.equals(mime)&&!"application/pdf".equals(mime))throw new IOException();
            File file=File.createTempFile("jv-read-",".tmp",context.getCacheDir());
            try{
                try(OutputStream out=new FileOutputStream(file)){
                    DocumentText.copy(source,out,DocumentText.SOURCE_LIMIT);
                }
                if(WORD.equals(mime)){
                    try(InputStream word=new FileInputStream(file)){return DocumentText.docx(word);}
                }
                return pdf(file);
            }finally{file.delete();}
        }
    }
    private static String pdf(File file)throws Exception{
        StringBuilder text=new StringBuilder();
        try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY);
            PdfRenderer pdf=new PdfRenderer(fd)){
            for(int i=0;i<Math.min(3,pdf.getPageCount())&&text.length()<DocumentText.LIMIT;i++){
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                try(PdfRenderer.Page page=pdf.openPage(i)){
                    int w=page.getWidth(),h=page.getHeight();
                    if(w<1||h<1||Math.max(w,h)>30000)throw new IOException();
                    float scale=1800f/Math.max(w,h);
                    Bitmap image=Bitmap.createBitmap(Math.max(1,Math.round(w*scale)),
                        Math.max(1,Math.round(h*scale)),Bitmap.Config.ARGB_8888);
                    try{
                        image.eraseColor(Color.WHITE);
                        page.render(image,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        String found=Photo.ocr(image);
                        if(!found.isEmpty()){
                            if(text.length()>0)text.append("\n\n");
                            text.append(found);
                        }
                    }finally{image.recycle();}
                }
            }
        }
        return DocumentText.preview(text.toString());
    }
}
