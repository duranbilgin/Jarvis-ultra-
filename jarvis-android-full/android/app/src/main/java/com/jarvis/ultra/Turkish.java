package com.jarvis.ultra;

import android.content.Context;
import android.content.res.Configuration;

final class Turkish {
    static Context context(Context base){
        Configuration config=new Configuration(base.getResources().getConfiguration());
        config.setLocale(Router.TR);
        return base.createConfigurationContext(config);
    }
}
