package com.jarvis.ultra;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;

/** Full-screen field register. All operations share the existing, locally encrypted ticket store. */
final class FieldTickets {
    private final MainActivity app;
    private final FullPanel p;
    private List<Tickets.Row> all;
    private final LinearLayout list;
    private final TextView count;
    private final EditText search;
    private final Spinner filter;
    private int limit=12;
    private FieldTickets(MainActivity a,FullPanel panel,List<Tickets.Row> rows){
        app=a;p=panel;all=rows;
        p.action("＋  Yeni arıza kaydı",this::form);
        p.action("Vardiya devri",this::handoff);
        count=p.h.text("",14,Hud.WHITE,true);p.body.addView(count,p.h.space(7));
        search=edit("Numara, konum, kategori veya açıklama ara",100,false);
        p.body.addView(search,p.h.space(7));
        filter=select("Durum filtresi",new String[]{"Tümü","Açık","Kapalı","Acil"});
        p.body.addView(filter,p.h.space(6));
        p.action("Sayısal özeti kopyala",this::copySummary);
        list=p.h.stack();p.body.addView(list,p.h.space(8));
        search.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int start,int len,int after){}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count){limit=12;draw();}
            @Override public void afterTextChanged(Editable e){}
        });
        filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(AdapterView<?> parent,View v,int pos,long id){limit=12;draw();}
            @Override public void onNothingSelected(AdapterView<?> parent){}
        });
        p.body.setFocusableInTouchMode(true);p.body.requestFocus();
        draw();
    }
    static void open(MainActivity a){
        FullPanel.content(a,"Saha Merkezi","Arıza kaydet, konum ve öncelik ekle, açık işleri filtrele. Kayıtlar internete gönderilmez.",p->{
            try{new FieldTickets(a,p,Tickets.list(a));}
            catch(Exception e){p.note("Kayıtlar açılamadı. Mevcut kayıtlara dokunulmadı.");}
        });
    }
    private EditText edit(String label,int max,boolean multiline){
        EditText e=new EditText(app);e.setHint(label);e.setContentDescription(label);
        e.setTextColor(Hud.WHITE);e.setHintTextColor(Hud.SOFT);e.setTextSize(16);
        e.setSingleLine(!multiline);
        if(multiline){e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setMinLines(2);e.setMaxLines(5);}
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.setPadding(p.h.dp(12),p.h.dp(8),p.h.dp(12),p.h.dp(8));
        e.setMinHeight(p.h.dp(52));e.setBackground(p.h.shape(Hud.INK,0xff256181,12));
        return e;
    }
    private Spinner select(String name,String[] options){
        Spinner s=new Spinner(app);s.setContentDescription(name);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(app,android.R.layout.simple_spinner_item,options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(adapter);s.setMinimumHeight(p.h.dp(48));return s;
    }
    private void form(){
        FullPanel.content(app,"Yeni saha kaydı","Hasta adı veya başka kişisel bilgi yazma. Kayıt yalnızca bu cihazda tutulur.",entry->{
            Spinner category=select("Arıza kategorisi",Tickets.CATEGORIES);
            Spinner priority=select("Arıza önceliği",Tickets.PRIORITIES);
            EditText place=edit("Konum, örn. B blok / 2. kat",90,false);
            EditText text=edit("Arıza açıklaması (zorunlu)",500,true);
            entry.section("KATEGORİ");entry.body.addView(category,entry.h.space(6));
            entry.section("ÖNCELİK");entry.body.addView(priority,entry.h.space(6));
            entry.body.addView(place,entry.h.space(8));entry.body.addView(text,entry.h.space(10));
            entry.action("Kaydı oluştur",()->{
                String value=text.getText().toString().trim();
                if(value.isEmpty()){text.setError("Arıza açıklaması gerekli.");text.requestFocus();return;}
                try{
                    int id=Tickets.add(app,category.getSelectedItem().toString(),value,place.getText().toString(),priority.getSelectedItem().toString());
                    hideKeyboard(text);entry.close();refresh();toast("Arıza #"+id+" kaydedildi.");
                }catch(Exception e){entry.note("Kayıt yazılamadı. Alanları ve cihaz depolamasını kontrol et.");}
            });
        });
    }
    private void hideKeyboard(EditText e){
        android.view.inputmethod.InputMethodManager im=app.getSystemService(android.view.inputmethod.InputMethodManager.class);
        if(im!=null)im.hideSoftInputFromWindow(e.getWindowToken(),0);
    }
    private List<Tickets.Row> filtered(){
        int kind=filter.getSelectedItemPosition();
        String q=search.getText().toString();List<Tickets.Row> matches=new ArrayList<>();
        for(Tickets.Row r:all){
            if((kind==1&&!r.open())||(kind==2&&r.open())||(kind==3&&!"Acil".equals(r.priority)))continue;
            if(r.matches(q))matches.add(r);
        }
        return matches;
    }
    private void draw(){
        list.removeAllViews();List<Tickets.Row> selected=filtered();
        long open=all.stream().filter(Tickets.Row::open).count();
        count.setText(open+" açık  •  "+(all.size()-open)+" kapalı  •  "+selected.size()+" eşleşme");
        if(selected.isEmpty()){list.addView(p.h.text("Bu filtreye uygun kayıt yok.",14,Hud.SOFT,false),p.h.space(8));return;}
        for(int i=0;i<Math.min(limit,selected.size());i++){
            Tickets.Row r=selected.get(i);
            LinearLayout card=p.h.stack();card.setPadding(p.h.dp(13),p.h.dp(10),p.h.dp(13),p.h.dp(10));
            card.setBackground(p.h.shape(0xff071827,0xff24516b,14));
            card.addView(p.h.text("#"+r.id+"  •  "+r.category+"  •  "+r.stage+"  •  "+r.priority,13,
                "Acil".equals(r.priority)&&r.open()?0xffffaa00:Hud.CYAN,true),p.h.space(6));
            card.addView(p.h.text(r.text,16,Hud.WHITE,false),p.h.space(4));
            if(!r.place.isEmpty())card.addView(p.h.text("Konum: "+r.place,13,Hud.SOFT,false),p.h.space(4));
            card.addView(p.h.text("Açılış: "+r.date+(r.open()?"":"  •  Kapanış: "+r.end),12,Hud.SOFT,false),p.h.space(4));
            if(!r.role.isEmpty())card.addView(p.h.text("Sorumlu ekip: "+r.role,13,Hud.SOFT,false),p.h.space(4));
            if(!r.next.isEmpty())card.addView(p.h.text("Sonraki adım: "+r.next,13,Hud.SOFT,false),p.h.space(4));
            if(r.open()){
                card.addView(p.h.action("Takip bilgilerini düzenle",false,()->editProgress(r)),p.h.space(4));
                if(Tickets.REVIEW.equals(r.stage))card.addView(p.h.action("Teyit et ve kapat",false,()->confirmVerify(r)),p.h.space(4));
                else card.addView(p.h.action("Teyitsiz kapat",false,()->confirmClose(r)),p.h.space(4));
            }
            list.addView(card,p.h.space(9));
        }
        if(selected.size()>limit)list.addView(p.h.action("Daha fazla kayıt göster",false,()->{limit+=12;draw();}),p.h.space(5));
    }
    private void editProgress(Tickets.Row row){
        FullPanel.content(app,"Arıza #"+row.id+" · Takip","Sorumlu ekip ve sonraki adım, vardiya devrinde görünür. Kişisel bilgi ekleme.",entry->{
            Spinner state=select("İş durumu",Tickets.STAGES);
            state.setSelection(Math.max(0,java.util.Arrays.asList(Tickets.STAGES).indexOf(row.stage)));
            EditText role=edit("Sorumlu ekip veya görev",70,false);role.setText(row.role);
            EditText next=edit("Sonraki adım",240,true);next.setText(row.next);
            entry.section("İŞ DURUMU");entry.body.addView(state,entry.h.space(7));
            entry.body.addView(role,entry.h.space(8));entry.body.addView(next,entry.h.space(10));
            entry.action("Takip bilgilerini kaydet",()->{
                try{
                    boolean changed=Tickets.updateField(app,row.id,state.getSelectedItem().toString(),
                        role.getText().toString(),next.getText().toString());
                    hideKeyboard(next);entry.close();refresh();
                    toast(changed?"Takip bilgileri kaydedildi.":"Açık kayıt bulunamadı.");
                }catch(Exception e){toast("Takip bilgileri kaydedilemedi.");}
            });
        });
    }
    private void confirmVerify(Tickets.Row row){
        new AlertDialog.Builder(app).setTitle("İşin tamamlandığı kontrol edildi mi?")
            .setMessage("Arıza #"+row.id+" teyitli olarak kapanır ve bugünkü devirde kapalı görünür.")
            .setNegativeButton("Vazgeç",null).setPositiveButton("Teyit et",(d,w)->{
                try{
                    boolean changed=Tickets.verifyField(app,row.id);refresh();
                    toast(changed?"Teyit kaydedildi.":"Kayıt artık teyit beklemiyor.");
                }catch(Exception ex){toast("Teyit kaydedilemedi.");}
            }).show();
    }
    private void handoff(){
        FullPanel.content(app,"Vardiya Devri","Açık işler ve bugün kapatılan kayıtlar. Önizleme kayıtları değiştirmez.",entry->{
            final List<Tickets.Row> report;
            try{report=Tickets.handoff(Tickets.list(app),Tickets.today());}
            catch(Exception ex){entry.note("Devir kayıtları açılamadı.");return;}
            if(report.isEmpty()){entry.note("Devredilecek veya bugün kapanan kayıt yok.");return;}
            int[] shown={0};
            Runnable more=()->{
                for(int i=shown[0];i<Math.min(shown[0]+20,report.size());i++){
                    Tickets.Row r=report.get(i);
                    entry.section("#"+r.id+" · "+r.stage+(r.open()&&"Acil".equals(r.priority)?" · ACİL":""));
                    entry.note(r.category+" · "+(r.place.isEmpty()?"Konum yok":r.place)+"\n"+r.text
                        +"\nSorumlu: "+(r.role.isEmpty()?"Atanmadı":r.role)
                        +(r.open()?"\nSonraki adım: "+(r.next.isEmpty()?"Belirtilmedi":r.next):"\nKapanış: "+r.end));
                }
                shown[0]=Math.min(shown[0]+20,report.size());
            };
            // Keep initial rendering bounded; additional pages require a tap.
            more.run();
            if(report.size()>20)entry.action("Sonraki 20 kaydı göster",()->{
                if(shown[0]>=report.size())toast("Tüm kayıtlar gösterildi.");else more.run();
            });
        });
    }
    private void confirmClose(Tickets.Row row){
        new AlertDialog.Builder(app).setTitle("Arıza #"+row.id+" kapatılsın mı?")
            .setMessage("Kayda kapanış saati eklenir. Açıklama silinmez.")
            .setNegativeButton("Vazgeç",null).setPositiveButton("Kaydı kapat",(d,w)->{
                try{
                    boolean changed=Tickets.close(app,row.id);
                    refresh();toast(changed?"Arıza #"+row.id+" kapatıldı.":"Açık kayıt bulunamadı.");
                }catch(Exception ex){toast("Kapanış kaydedilemedi.");}
            }).show();
    }
    private void refresh(){
        try{all=Tickets.list(app);draw();}
        catch(Exception e){toast("Kayıt listesi yenilenemedi.");}
    }
    private void copySummary(){
        List<Tickets.Row> within=filtered();StringBuilder out=new StringBuilder("JARVIS • Saha özeti\n");
        long open=within.stream().filter(Tickets.Row::open).count();
        long urgent=within.stream().filter(r->r.open()&&"Acil".equals(r.priority)).count();
        out.append(open).append(" açık • ").append(within.size()-open).append(" kapalı • ").append(urgent).append(" açık acil\n");
        for(String c:Tickets.CATEGORIES){
            long n=within.stream().filter(r->Tickets.fold(r.category).equals(Tickets.fold(c))).count();
            if(n>0)out.append(c).append(": ").append(n).append('\n');
        }
        ClipboardManager cb=app.getSystemService(ClipboardManager.class);
        if(cb==null){toast("Pano kullanılamıyor.");return;}
        cb.setPrimaryClip(ClipData.newPlainText("Saha özeti",out.toString()));
        toast("Sayısal özet kopyalandı; açıklama ve konum eklenmedi.");
    }
    private void toast(String s){Toast.makeText(app,s,Toast.LENGTH_SHORT).show();}
}
