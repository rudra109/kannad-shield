package com.cybersafety.guardian.core;
import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;

public final class LocaleManager {
    private LocaleManager() {}
    public static Context wrap(Context context) {
        String lang = AppPrefs.language(context);
        Locale locale = new Locale(lang);
        Locale.setDefault(locale);
        
        android.content.res.Resources res = context.getResources();
        Configuration config = new Configuration(res.getConfiguration());
        
        if (android.os.Build.VERSION.SDK_INT >= 24) {
            config.setLocales(new android.os.LocaleList(locale));
        } else {
            config.setLocale(locale);
        }
        
        // Force update resources (deprecated but necessary on many devices to prevent fallback)
        res.updateConfiguration(config, res.getDisplayMetrics());
        
        return context.createConfigurationContext(config);
    }
}
