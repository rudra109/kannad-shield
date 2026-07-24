package com.cybersafety.guardian.core;
import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.WindowManager;

public abstract class BaseActivity extends Activity {
    @Override protected void attachBaseContext(Context newBase) { super.attachBaseContext(LocaleManager.wrap(newBase)); }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        // Set window background early to prevent black-screen flash before setContentView is called
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Ui.SURFACE));
        getWindow().setStatusBarColor(Ui.NAVY);
        getWindow().setNavigationBarColor(android.graphics.Color.WHITE);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
}
