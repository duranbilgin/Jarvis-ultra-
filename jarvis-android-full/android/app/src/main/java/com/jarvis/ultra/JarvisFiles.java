package com.jarvis.ultra;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.text.*;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** The user chooses one document tree; this panel never requests or retains broad storage access. */
final class JarvisFiles {
    static final int CHOOSE_FOLDER=207;
    private static final int MAX_RESULTS=250,MAX_COPY=32*1024*1024;
    private static final String[] COLUMNS={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,
        Document.COLUMN_MIME_TYPE,Document.COLUMN_FLAGS,Document.COLUMN_SIZE};
    static void show(Activity app){
        try{app.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
            .putExtra(Intent.EXTRA_LOCAL_ONLY,true)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION),CHOOSE_FOLDER);}
        catch(RuntimeException e){toast(app,"Android klasör seçicisi kullanılamadı.");}
    }
    static void open(Activity app,Uri tree){
        try{
            if(!"content".equals(tree.getScheme())||!DocumentsContract.isTreeUri(tree))throw new IOException();
            String root=DocumentsContract.getTreeDocumentId(tree);
            new Folder(app,tree,root,"Seçilen klasör",null).read();
        }catch(Exception e){toast(app,"Android klasör erişimi açılamadı.");}
    }
    private static void toast(Activity app,String message){
        if(!app.isDestroyed()&&!app.isFinishing())Toast.makeText(app,message,Toast.LENGTH_SHORT).show();
    }
    private static final class Entry {
        final String id,name,mime;
        final int flags;
        final long size;
        Entry(Cursor c){
            id=c.getString(0);name=display(c.getString(1));mime=c.getString(2);
            flags=c.getInt(3);size=c.isNull(4)?-1:c.getLong(4);
        }
        boolean folder(){return Document.MIME_TYPE_DIR.equals(mime);}
        boolean has(int f){return (flags&f)!=0;}
    }
    private static String display(String text){
        if(text==null||text.isEmpty())return "Adsız";
        String clean=text.replaceAll("[\\p{Cc}\\p{Cf}]"," ").trim();
        return clean.length()>180?clean.substring(0,180)+"…":clean;
    }
    private static String size(long bytes){
        return bytes<1024?bytes+" bayt":bytes<1024L*1024?String.format(Router.TR,"%.1f KB",bytes/1024d):
            String.format(Router.TR,"%.1f MB",bytes/(1024d*1024));
    }
    private interface Work{void run()throws Exception;}
    private interface Named{void run(String value);}
    private static final class Folder {
        final Activity app;final Uri tree;final String id,title;final Folder parent;
        final ContentResolver provider;
        AlertDialog dialog;
        List<Entry> entries=new ArrayList<>();
        int folderFlags;
        boolean limited,largeOnly;
        Folder(Activity a,Uri t,String i,String n,Folder p){app=a;tree=t;id=i;title=n;parent=p;provider=a.getContentResolver();}
        Uri doc(String i){return DocumentsContract.buildDocumentUriUsingTree(tree,i);}
        void job(Work action,Runnable success,String error){
            new Thread(()->{
                try{action.run();app.runOnUiThread(()->{
                    if(!app.isDestroyed()&&!app.isFinishing())success.run();
                });}catch(Exception e){app.runOnUiThread(()->toast(app,error));}
            },"jarvis-files").start();
        }
        void read(){
            job(()->{
                try(Cursor props=provider.query(doc(id),new String[]{Document.COLUMN_FLAGS},null,null,null)){
                    folderFlags=props!=null&&props.moveToFirst()?props.getInt(0):0;
                }
                List<Entry> found=new ArrayList<>();limited=false;
                Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,id);
                try(Cursor c=provider.query(children,COLUMNS,null,null,null)){
                    if(c==null)throw new IOException();
                    while(c.moveToNext()){
                        if(found.size()==MAX_RESULTS){limited=true;break;}
                        Entry entry=new Entry(c);
                        if(entry.id!=null)found.add(entry);
                    }
                }
                found.sort(Comparator.comparing((Entry e)->!e.folder()).thenComparing(e->e.name.toLowerCase(Router.TR)));
                entries=found;
            },this::render,"Klasör okunamadı. İzni ve dosya sağlayıcısını kontrol et.");
        }
        private boolean create(){return (folderFlags&Document.FLAG_DIR_SUPPORTS_CREATE)!=0;}
        void render(){
            if(dialog!=null&&dialog.isShowing())dialog.dismiss();
            Hud hud=new Hud(app);LinearLayout box=hud.stack();box.setPadding(hud.dp(12),0,hud.dp(12),0);
            EditText query=new EditText(app);query.setSingleLine(true);query.setHint("Bu klasörde ara");box.addView(query);
            CheckBox large=new CheckBox(app);large.setText("Yalnızca büyük dosyalar (10 MB+)");large.setChecked(largeOnly);box.addView(large);
            TextView info=hud.text("",12,Hud.SOFT,false);box.addView(info,hud.space(4));
            ListView list=new ListView(app);list.setChoiceMode(ListView.CHOICE_MODE_NONE);
            box.addView(list,new LinearLayout.LayoutParams(-1,hud.dp(300)));
            List<Entry> shown=new ArrayList<>();ArrayAdapter<String> adapter=new ArrayAdapter<>(app,android.R.layout.simple_list_item_1,new ArrayList<>());
            list.setAdapter(adapter);
            Runnable filter=()->{
                String search=query.getText().toString().trim().toLowerCase(Router.TR);
                shown.clear();adapter.clear();
                for(Entry e:entries){
                    if(!e.name.toLowerCase(Router.TR).contains(search))continue;
                    if(largeOnly&&(e.folder()||e.size<10*1024L*1024))continue;
                    shown.add(e);adapter.add((e.folder()?"▸  ":"•  ")+e.name+(e.size>=0&&!e.folder()?"  ·  "+size(e.size):""));
                }
                info.setText(shown.size()+" kayıt"+(limited?" • İlk 250 kayıt tarandı":""));
            };
            large.setOnCheckedChangeListener((b,on)->{largeOnly=on;filter.run();});
            query.addTextChangedListener(new TextWatcher(){
                public void beforeTextChanged(CharSequence s,int st,int n,int after){}
                public void onTextChanged(CharSequence s,int st,int before,int n){filter.run();}
                public void afterTextChanged(Editable e){}
            });
            list.setOnItemClickListener((l,v,i,key)->entryMenu(shown.get(i)));
            AlertDialog.Builder b=new AlertDialog.Builder(app).setTitle(title).setView(box)
                .setNegativeButton(parent!=null?"Üst klasör":"Kapat",(d,i)->{if(parent!=null)parent.read();});
            if(create())b.setNeutralButton("Oluştur",(d,i)->createMenu());else b.setNeutralButton("Yenile",(d,i)->read());
            dialog=b.create();dialog.show();
            dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
            filter.run();
        }
        void createMenu(){
            new AlertDialog.Builder(app).setTitle("Bu klasörde oluştur")
                .setItems(new String[]{"Klasör","Metin dosyası"},(d,i)->{
                    if(i==0)name("Klasör adı","",typed->job(()->newDoc(Document.MIME_TYPE_DIR,typed),this::read,"Klasör oluşturulamadı."));
                    else name("Metin dosyası adı","Not.txt",this::createText);
                }).setNegativeButton("Vazgeç",(d,i)->read()).setOnCancelListener(d->read()).show();
        }
        Uri newDoc(String mime,String name)throws Exception{
            Uri dest=DocumentsContract.createDocument(provider,doc(id),mime,name);
            if(dest==null)throw new IOException();
            return dest;
        }
        void createText(String file){
            EditText value=new EditText(app);value.setMinLines(3);value.setHint("Metni yaz");value.setFilters(new InputFilter[]{new InputFilter.LengthFilter(16000)});
            new AlertDialog.Builder(app).setTitle("Yeni metin dosyası").setView(value).setNegativeButton("Vazgeç",(d,i)->read())
                .setPositiveButton("Kaydet",(d,i)->{
                    byte[] data=value.getText().toString().getBytes(StandardCharsets.UTF_8);
                    job(()->{
                        Uri out=newDoc("text/plain",file.endsWith(".txt")?file:file+".txt");
                        try(OutputStream stream=provider.openOutputStream(out,"wt")){if(stream==null)throw new IOException();stream.write(data);}
                        catch(Exception e){cleanup(out);throw e;}
                    },this::read,"Metin dosyası kaydedilemedi.");
                }).setOnCancelListener(d->read()).show();
        }
        void entryMenu(Entry e){
            List<String> verbs=new ArrayList<>();
            List<Runnable> jobs=new ArrayList<>();
            if(e.folder()){add(verbs,jobs,"Klasörü aç",()->{if(dialog!=null)dialog.dismiss();new Folder(app,tree,e.id,e.name,this).read();});}
            else{
                add(verbs,jobs,"Aç",()->launch(e,false));
                add(verbs,jobs,"Paylaş",()->launch(e,true));
                if(create()&&e.size<=MAX_COPY){
                    add(verbs,jobs,"Bu klasöre kopyala",()->name("Yeni kopya adı","Kopya - "+e.name,n->copy(e,n,false)));
                    add(verbs,jobs,"Bu dosyadan ZIP oluştur",()->name("ZIP adı",e.name+".zip",n->copy(e,n,true)));
                }
            }
            if(!e.folder()&&e.has(Document.FLAG_SUPPORTS_MOVE)){
                List<String> ids=new ArrayList<>(),names=new ArrayList<>();
                if(parent!=null){ids.add(parent.id);names.add("Üst klasör: "+parent.title);}
                for(Entry folder:entries)if(folder.folder()&&folder.has(Document.FLAG_DIR_SUPPORTS_CREATE)){
                    ids.add(folder.id);names.add(folder.name);
                }
                if(!ids.isEmpty())add(verbs,jobs,"Taşı…",()->new AlertDialog.Builder(app).setTitle("Hedef klasörü seç")
                    .setItems(names.toArray(new String[0]),(chooser,i)->new AlertDialog.Builder(app).setTitle("Dosya taşınsın mı?")
                        .setMessage(e.name+" → "+names.get(i)).setNegativeButton("İptal",null)
                        .setPositiveButton("Taşı",(confirm,w)->job(()->{
                            if(DocumentsContract.moveDocument(provider,doc(e.id),doc(id),doc(ids.get(i)))==null)throw new IOException();
                        },this::read,"Dosya bu klasöre taşınamadı.")).show())
                    .setNegativeButton("İptal",null).show());
            }
            if(e.has(Document.FLAG_SUPPORTS_RENAME))add(verbs,jobs,"Yeniden adlandır",()->name("Yeni ad",e.name,n->job(()->{
                if(DocumentsContract.renameDocument(provider,doc(e.id),n)==null)throw new IOException();
            },this::read,"Ad değiştirilemedi.")));
            if(!e.folder()&&e.has(Document.FLAG_SUPPORTS_DELETE))add(verbs,jobs,"Sil…",()->new AlertDialog.Builder(app)
                .setTitle("Dosya silinsin mi?").setMessage(e.name+"\nBu işlem Android dosya sağlayıcısına iletilir ve geri alınamayabilir.")
                .setNegativeButton("İptal",null).setPositiveButton("Sil",(d,i)->job(()->{
                     if(!DocumentsContract.deleteDocument(provider,doc(e.id)))throw new IOException();
                },this::read,"Dosya silinemedi.")).show());
            new AlertDialog.Builder(app).setTitle(e.name).setItems(verbs.toArray(new String[0]),(d,i)->jobs.get(i).run())
                .setNegativeButton("Kapat",null).show();
        }
        void launch(Entry e,boolean share){
            Uri from=doc(e.id);
            String mime=e.mime==null?"application/octet-stream":e.mime;
            Intent intent=share?new Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM,from):
                new Intent(Intent.ACTION_VIEW).setDataAndType(from,mime);
            intent.setClipData(ClipData.newRawUri(e.name,from));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try{app.startActivity(Intent.createChooser(intent,share?"Dosyayı paylaş":"Dosyayı aç"));}
            catch(RuntimeException failure){toast(app,"Uyumlu uygulama bulunamadı.");}
        }
        void copy(Entry original,String name,boolean archive){
            job(()->{
                Uri out=newDoc(archive?"application/zip":(original.mime==null?"application/octet-stream":original.mime),
                    archive&&!name.toLowerCase(Locale.ROOT).endsWith(".zip")?name+".zip":name);
                try(InputStream src=provider.openInputStream(doc(original.id));OutputStream dst=provider.openOutputStream(out,"wt")){
                    if(src==null||dst==null)throw new IOException();
                    if(archive){
                        try(ZipOutputStream zip=new ZipOutputStream(dst)){
                            String entry=original.name.replace('/','_').replace('\\','_');
                            if(entry.equals(".")||entry.equals(".."))entry="belge";
                            zip.putNextEntry(new ZipEntry(entry));
                            DocumentText.copy(src,zip,MAX_COPY);
                            zip.closeEntry();
                        }
                    }else DocumentText.copy(src,dst,MAX_COPY);
                }catch(Exception e){cleanup(out);throw e;}
            },this::read,archive?"ZIP oluşturulamadı (en çok 32 MB).":"Kopyalanamadı (en çok 32 MB).");
        }
        void cleanup(Uri out){try{DocumentsContract.deleteDocument(provider,out);}catch(Exception ignored){}}
        void name(String t,String suggestion,Named use){
            EditText input=new EditText(app);input.setSingleLine(true);input.setText(suggestion);
            input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(120)});
            AlertDialog ask=new AlertDialog.Builder(app).setTitle(t).setView(input)
                .setNegativeButton("İptal",null).setPositiveButton("Devam",null).create();
            ask.setOnShowListener(d->ask.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                String value=input.getText().toString().trim();
                if(!validName(value)){input.setError("Geçerli bir ad yaz.");return;}
                ask.dismiss();use.run(value);
            }));
            ask.show();
        }
    }
    private static boolean validName(String name){
        return !name.isEmpty()&&!name.equals(".")&&!name.equals("..")&&name.length()<=120&&
            !name.matches(".*[/\\\\].*")&&!name.matches(".*[\\p{Cc}\\p{Cf}].*");
    }
    private static void add(List<String> verbs,List<Runnable> jobs,String text,Runnable job){verbs.add(text);jobs.add(job);}
}
