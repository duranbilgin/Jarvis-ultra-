package com.jarvis.ultra;

import android.content.*;

public final class ScrollStop extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent intent){
        ScreenControlService.stopScrolling();
    }
}
