package com.jarvis.ultra;

import java.time.*;
import java.util.regex.*;
import android.content.*;
import android.provider.CalendarContract;

final class CalendarDraft {
    private static final Pattern TIMED=Pattern.compile("(?iu)^takvime ekle (bugün|yarın|\\d{4}-\\d{2}-\\d{2})(?: saat)? ([0-2]?\\d):([0-5]\\d) (.{1,140})$");
    private static final Pattern REPEAT=Pattern.compile("(?iu)^hatırlatma her (gün|hafta|ay)(?: saat)? ([0-2]?\\d):([0-5]\\d) (.{1,140})$");
    final ZonedDateTime start;final String title,rrule;
    CalendarDraft(ZonedDateTime start,String title,String rrule){this.start=start;this.title=title;this.rrule=rrule;}
    static CalendarDraft parse(String raw,ZonedDateTime now){
        Matcher timed=TIMED.matcher(raw),repeat=REPEAT.matcher(raw);
        try{
            if(timed.matches()){
                String token=timed.group(1).toLowerCase(Router.TR);
                LocalDate date=token.equals("bugün")?now.toLocalDate():token.equals("yarın")?now.toLocalDate().plusDays(1):LocalDate.parse(token);
                LocalTime hour=LocalTime.of(Integer.parseInt(timed.group(2)),Integer.parseInt(timed.group(3)));
                return new CalendarDraft(ZonedDateTime.of(date,hour,now.getZone()),timed.group(4).trim(),"");
            }
            if(repeat.matches()){
                String token=repeat.group(1).toLowerCase(Router.TR),freq=token.equals("gün")?"DAILY":token.equals("hafta")?"WEEKLY":"MONTHLY";
                LocalTime hour=LocalTime.of(Integer.parseInt(repeat.group(2)),Integer.parseInt(repeat.group(3)));
                ZonedDateTime begin=ZonedDateTime.of(now.toLocalDate(),hour,now.getZone());
                if(!begin.isAfter(now))begin=begin.plusDays(1);
                return new CalendarDraft(begin,repeat.group(4).trim(),"FREQ="+freq);
            }
            return null;
        }catch(DateTimeException e){throw new IllegalArgumentException("Tarihi ve saati kontrol et.");}
    }
    String open(Context context){
        Intent event=new Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE,title)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,start.toInstant().toEpochMilli())
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME,start.plusMinutes(30).toInstant().toEpochMilli());
        if(!rrule.isEmpty())event.putExtra(CalendarContract.Events.RRULE,rrule);
        context.startActivity(event);
        return rrule.isEmpty()?"Tarihli etkinlik taslağı açıldı. Takvimde kaydet.":
            "Tekrarlı taslak açıldı. Uygulamanın tekrarı desteklediğini ve bildirimi takvimde açık olduğunu kontrol edip kaydet.";
    }
}
