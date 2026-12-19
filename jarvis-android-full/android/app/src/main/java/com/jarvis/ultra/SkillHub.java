package com.jarvis.ultra;

import android.app.*;
import android.widget.*;
import android.view.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import org.json.*;

final class SkillHub {
    private final Activity a;
    private final Catalog catalog;
    private final LinearLayout area;
    private final TextView result;
    private static final String[] KINDS={"Gelir","Gider","Borç","Alacak","Alışveriş","Günlük","Alışkanlık","Su","Yakıt","Araç bakımı","Park yeri","Doğum günü","Kargo","Vardiya","Fazla mesai","İzin","Hedef","Abonelik","Randevu","Fatura"};
    private static final String[] MEASURES={"TL","TL","TL","TL","adet","","kez","mL","L","","","","","saat","saat","gün","","TL","","TL"};
    private interface Operation{void run()throws Exception;}
    private void safe(Operation operation){
        try{operation.run();}catch(Exception e){result.setText("İşlem tamamlanamadı. Girdileri, sıfıra bölmeyi ve kayıt kapasitesini kontrol edin.");}
    }
    private TextView label(LinearLayout parent,String text){
        TextView v=new TextView(a);v.setText(text);v.setTextSize(16);v.setTextColor(0xff86e9ff);
        v.setPadding(14,16,14,10);parent.addView(v);return v;
    }
    private EditText input(String hint,String value){
        EditText e=new EditText(a);e.setHint(hint);e.setSingleLine();e.setText(value);area.addView(e);return e;
    }
    private void button(LinearLayout parent,String title,Operation op){
        Button b=new Button(a);b.setText(title);b.setAllCaps(false);b.setOnClickListener(v->safe(op));parent.addView(b);
    }
    private void fill(Spinner view,List<String> values){
        ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_item,values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        view.setAdapter(adapter);
    }
    private Spinner select(List<String> values){
        Spinner s=new Spinner(a);
        fill(s,values);area.addView(s,new LinearLayout.LayoutParams(-1,(int)(48*a.getResources().getDisplayMetrics().density)));
        return s;
    }
    private void selected(Spinner view,Operation operation){
        view.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> parent){}
            public void onItemSelected(AdapterView<?> p,View v,int i,long id){safe(operation);}
        });
    }
    private List<String> keys(JSONObject obj){
        List<String> items=new ArrayList<>();
        Iterator<String> it=obj.keys();while(it.hasNext())items.add(it.next());
        return items;
    }
    private String value(Spinner spinner){return spinner.getSelectedItem().toString();}
    private void reset(){area.removeAllViews();result.setText("");}
    private void units(){
        reset();
        Spinner type=select(keys(catalog.units));
        EditText amount=input("Miktar","1");
        label(area,"Kaynak birim");
        Spinner source=select(Collections.singletonList("m"));
        label(area,"Hedef birim");
        Spinner dest=select(Collections.singletonList("cm"));
        selected(type,()->{
            List<String> names=keys(catalog.units.getJSONObject(value(type)));
            fill(source,names);fill(dest,names);
            source.setSelection(names.contains("km")?names.indexOf("km"):0);
            dest.setSelection(names.contains("m")?names.indexOf("m"):1);
        });
        button(area,"Dönüştür",()->{
            double n=Catalog.convert(Catalog.number(amount.getText().toString()),catalog.units.getJSONObject(value(type)),value(source),value(dest));
            result.setText(amount.getText()+" "+value(source)+" = "+Catalog.format(n)+" "+value(dest));
        });
        button(area,"Birimleri değiştir",()->{
            int i=source.getSelectedItemPosition();
            source.setSelection(dest.getSelectedItemPosition());dest.setSelection(i);
        });
    }
    private void formulas()throws Exception{
        reset();
        List<String> names=new ArrayList<>();
        for(int i=0;i<catalog.forms.length();i++){
            JSONObject f=catalog.forms.getJSONObject(i);
            names.add(f.getString("title"));
        }
        Spinner form=select(names);
        LinearLayout fields=new LinearLayout(a);fields.setOrientation(LinearLayout.VERTICAL);area.addView(fields);
        List<EditText> inputs=new ArrayList<>();
        selected(form,()->{
            inputs.clear();fields.removeAllViews();result.setText("");
            JSONObject f=catalog.forms.getJSONObject(form.getSelectedItemPosition());
            JSONArray labels=f.getJSONArray("fields");
            label(fields,f.getString("category")+" • Örnek değerleri değiştirin");
            for(int i=0;i<labels.length();i++){
                label(fields,labels.getString(i));
                EditText e=new EditText(a);e.setSingleLine();e.setText(f.getJSONArray("example").getString(i));
                fields.addView(e);inputs.add(e);
            }
        });
        button(area,"Hesapla",()->{
            JSONObject f=catalog.forms.getJSONObject(form.getSelectedItemPosition());
            List<String> data=new ArrayList<>();
            for(EditText e:inputs)data.add(e.getText().toString());
            result.setText(Catalog.format(Catalog.compute(f,String.join(";",data)))+" "+f.getString("unit"));
        });
    }
    private JSONArray records()throws Exception{
        String raw=Notes.store(a,"personal",null);
        return raw.isEmpty()?new JSONArray():new JSONArray(raw);
    }
    private void list(int index)throws Exception{
        JSONArray rows=records();
        BigDecimal sum=BigDecimal.ZERO;
        StringBuilder out=new StringBuilder();
        for(int i=rows.length()-1;i>=0;i--){
            JSONArray row=rows.getJSONArray(i);
            if(row.getInt(1)!=index)continue;
            String qty=row.getString(3);
            if(!qty.isEmpty())sum=sum.add(new BigDecimal(qty));
            out.append(row.getString(0)).append(" • ").append(row.getString(2)).append(" ").append(qty).append(" ").append(MEASURES[index]).append("\n");
        }
        result.setText(out.length()==0?"Kayıt yok.":(MEASURES[index].isEmpty()?"":"Toplam "+sum+" "+MEASURES[index]+"\n")+out);
    }
    private void book(){
        reset();
        Spinner category=select(Arrays.asList(KINDS));
        EditText note=input("Açıklama veya tarih",""),amount=input("Miktar","");
        selected(category,()->{
            int i=category.getSelectedItemPosition();
            amount.setVisibility(MEASURES[i].isEmpty()?View.GONE:View.VISIBLE);
            amount.setHint(MEASURES[i]);amount.setText("");note.setText("");list(i);
        });
        button(area,"Kaydı ekle",()->{
            int i=category.getSelectedItemPosition();
            String text=note.getText().toString().trim();
            String qty=MEASURES[i].isEmpty()?"":amount.getText().toString().trim().replace(',','.');
            if(text.isEmpty()||text.length()>300||!MEASURES[i].isEmpty()&&!qty.matches("[0-9]{1,9}([.][0-9]{1,2})?"))
                throw new IllegalArgumentException();
            JSONArray rows=records();
            rows.put(new JSONArray().put(LocalDate.now().toString()).put(i).put(text).put(qty));
            Notes.store(a,"personal",rows.toString());note.setText("");amount.setText("");list(i);
        });
        button(area,"Bu ayın bütçesi",()->{
            JSONArray rows=records();BigDecimal[] totals={BigDecimal.ZERO,BigDecimal.ZERO};
            String month=YearMonth.now().toString();
            for(int j=0;j<rows.length();j++){
                JSONArray row=rows.getJSONArray(j);int k=row.getInt(1);
                if(k<2&&row.getString(0).startsWith(month))totals[k]=totals[k].add(new BigDecimal(row.getString(3)));
            }
            result.setText(month+" • Gelir "+totals[0]+" TL\nGider "+totals[1]+" TL\nFark "+totals[0].subtract(totals[1])+" TL");
        });
        button(area,"Son kaydı geri al",()->{
            JSONArray rows=records();int last=rows.length()-1;
            if(last<0){result.setText("Kayıt yok.");return;}
            JSONArray row=rows.getJSONArray(last);
            new AlertDialog.Builder(a).setTitle("Son kayıt silinsin mi?").setMessage(KINDS[row.getInt(1)]+" • "+row.getString(2))
                .setNegativeButton("İptal",null).setPositiveButton("Sil",(d,w)->safe(()->{
                    rows.remove(last);Notes.store(a,"personal",rows.toString());list(category.getSelectedItemPosition());
                })).show();
        });
        label(area,"Kayıtlar cihazda şifrelenir. Defter kayıtları alarm kurmaz.");
    }
    private void clocks(){
        reset();
        List<String> zones=new ArrayList<>(ZoneId.getAvailableZoneIds());Collections.sort(zones);
        Spinner zone=select(zones);
        zone.setSelection(Math.max(0,zones.indexOf("Europe/Istanbul")));
        selected(zone,()->result.setText(ZonedDateTime.now(ZoneId.of(value(zone))).format(DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm:ss  z  XXX",Router.TR))));
    }
    static Catalog load(Activity a)throws Exception{
        try(java.io.InputStream in=a.getAssets().open("catalog.json");java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream()){
            byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)bytes.write(buf,0,n);
            return new Catalog(bytes.toString("UTF-8"));
        }
    }
    SkillHub(Activity activity)throws Exception{
        a=activity;catalog=load(a);
        LinearLayout body=new LinearLayout(a);body.setOrientation(LinearLayout.VERTICAL);
        body.setBackgroundColor(0xff07192a);body.setPadding(18,18,18,18);
        LinearLayout tabs=new LinearLayout(a);
        HorizontalScrollView bar=new HorizontalScrollView(a);bar.addView(tabs);body.addView(bar);
        ScrollView scroll=new ScrollView(a);LinearLayout content=new LinearLayout(a);content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        area=new LinearLayout(a);area.setOrientation(LinearLayout.VERTICAL);content.addView(area);
        result=label(content,"");result.setTextIsSelectable(true);result.setTextSize(19);
        button(tabs,"Birim",this::units);button(tabs,"Hesaplar",this::formulas);
        button(tabs,"Defter",this::book);button(tabs,"Dünya saati",this::clocks);
        Dialog dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
        button(body,"Kapat",dialog::dismiss);
        dialog.setContentView(body);dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show();units();
    }
}
