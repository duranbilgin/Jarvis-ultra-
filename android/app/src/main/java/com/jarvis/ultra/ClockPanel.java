package com.jarvis.ultra;

import android.app.TimePickerDialog;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;
import static com.jarvis.ultra.Hud.*;

/** City selections exist only while this panel is open. No location or network permissions. */
final class ClockPanel {
    private final MainActivity app;
    private final AssistantPanel ui;
    private final Runnable back;
    private final Hud h;
    private JSONObject[] cities;
    private String[] names;
    private int origin, destination;
    private int minutes=-1, shift;

    ClockPanel(MainActivity app,AssistantPanel ui,Runnable back) {
        this.app=app;this.ui=ui;this.back=back;h=new Hud(app);
    }
    void start(){
        try{
            JSONArray data=YankiEngine.request(app,"cities",new JSONObject()).getJSONArray("zones");
            cities=new JSONObject[data.length()];
            names=new String[data.length()];
            for(int i=0;i<cities.length;i++){
                cities[i]=data.getJSONObject(i);
                names[i]=cities[i].getString("city");
                if("İstanbul".equals(names[i]))origin=i;
                if("Londra".equals(names[i]))destination=i;
            }
            show();
        }catch(Exception ex){Toast.makeText(app,"Şehir listesi açılamadı.",Toast.LENGTH_SHORT).show();}
    }
    private void choose(boolean first){
        LinearLayout list=ui.page(first?"İlk şehir":"İkinci şehir",false,this::show);
        EditText filter=ui.field("Şehir ara","",false);
        int start=list.getChildCount();
        for(int i=0;i<cities.length;i++){
            final int index=i;
            boolean selected=index==(first?origin:destination);
            ui.tile(12,selected?MINT:CYAN,names[i],selected?"Seçili":cities[i].optString("zone").replace('_',' '),()->{
                if(first)origin=index;else destination=index;
                show();
            });
        }
        ui.filterTiles(filter,start,names);
    }
    private void time(){
        try{
            ZonedDateTime now=ZonedDateTime.now(ZoneId.of(cities[origin].getString("zone")));
            int t=minutes<0?now.getHour()*60+now.getMinute():minutes;
            new TimePickerDialog(app,(picker,hour,min)->{minutes=hour*60+min;show();},t/60,t%60,true).show();
        }catch(Exception ex){Toast.makeText(app,"Saat dilimi verisi bulunamadı.",Toast.LENGTH_SHORT).show();}
    }
    private void show(){
        LinearLayout col=ui.page("Dünya saati",false,back);
        ui.globe();
        ui.section("ÇEVRİMDIŞI  /  "+cities.length+" SEÇENEK");
        ui.tile(12,MINT,names[origin],"İlk şehir  ·  Değiştir",()->choose(true));
        ui.tile(12,VIOLET,names[destination],"İkinci şehir  ·  Değiştir",()->choose(false));
        LinearLayout controls=h.row();
        String hour=minutes<0?"Saat seç":String.format(Locale.ROOT,"%02d:%02d",minutes/60,minutes%60);
        h.split(controls,h.action("Yer değiştir",false,()->{int city=origin;origin=destination;destination=city;show();}),
                h.action(hour,true,this::time));
        col.addView(controls,h.space(12));
        if(minutes>=0){
            LinearLayout dates=h.row();
            String[] choices={"Dün","Bugün","Yarın"};
            TextView[] labels=new TextView[3];
            for(int i=0;i<choices.length;i++){
                final int value=i-1;
                labels[i]=h.action(choices[i],value==shift,()->{shift=value;show();});
            }
            h.split(dates,labels);
            col.addView(dates,h.space(9));
        }
        ui.section(minutes<0?"ŞİMDİ":"İLK ŞEHRE GÖRE");
        TextView result=h.text("",15,WHITE,true);
        result.setLineSpacing(h.dp(6),1);
        result.setPadding(h.dp(14),h.dp(14),h.dp(14),h.dp(14));
        result.setBackground(h.shape(PANEL,EDGE,14));
        result.setTextIsSelectable(true);
        col.addView(result,h.space(8));
        int ticket=ui.token();
        new Runnable(){
            public void run(){
                if(!ui.current(ticket))return;
                try{
                    JSONObject q=new JSONObject().put("zones",new JSONArray().put(cities[origin]).put(cities[destination]))
                        .put("minutes",minutes).put("shift",shift);
                    result.setText(WorldClock.resolve(q,Instant.now()));
                    if(minutes<0)result.postDelayed(this,60050-System.currentTimeMillis()%60000);
                }catch(Exception e){result.setText("Saat dönüştürülemedi. Şehirleri yeniden seç.");}
            }
        }.run();
        if(minutes>=0)col.addView(h.action("Şimdiye dön",false,()->{minutes=-1;shift=0;show();}),h.space(9));
        ui.note("Sesle de sorabilirsin. Örneğin “İstanbul’da saat 14:30 iken Londra’da saat kaç?”");
    }
}
