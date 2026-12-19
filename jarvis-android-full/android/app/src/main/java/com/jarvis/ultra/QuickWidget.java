package com.jarvis.ultra;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;

public class QuickWidget extends AppWidgetProvider {
    public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
        RemoteViews views=new RemoteViews(c.getPackageName(),R.layout.quick);
        int[] buttons={R.id.openJarvis,R.id.openPlan,R.id.openStock};
        String[] commands={"","günlük plan","stok listesi"};
        for(int i=0;i<buttons.length;i++){
            Intent launch=new Intent(c,MainActivity.class).putExtra("review_command",commands[i]);
            views.setOnClickPendingIntent(buttons[i],PendingIntent.getActivity(c,310+i,launch,
                    PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        }
        manager.updateAppWidget(ids,views);
    }
}
