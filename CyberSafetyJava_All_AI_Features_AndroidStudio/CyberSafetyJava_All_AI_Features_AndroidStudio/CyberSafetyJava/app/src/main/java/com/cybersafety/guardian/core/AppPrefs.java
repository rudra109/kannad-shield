package com.cybersafety.guardian.core;
import android.content.Context;
import android.content.SharedPreferences;

public final class AppPrefs {
    private static final String FILE = "cybershield_prefs";
    private AppPrefs() {}
    private static SharedPreferences p(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE); }
    public static boolean onboardingDone(Context c) { return p(c).getBoolean("onboarding_done", false); }
    public static void setOnboardingDone(Context c, boolean v) { p(c).edit().putBoolean("onboarding_done", v).apply(); }
    public static String language(Context c) { return p(c).getString("language", "en"); }
    public static void setLanguage(Context c, String v) { p(c).edit().putString("language", v).apply(); }
    public static boolean shakeEnabled(Context c) { return p(c).getBoolean("shake_enabled", false); }
    public static void setShakeEnabled(Context c, boolean v) { p(c).edit().putBoolean("shake_enabled", v).apply(); }
    public static boolean silentShake(Context c) { return p(c).getBoolean("silent_shake", true); }
    public static void setSilentShake(Context c, boolean v) { p(c).edit().putBoolean("silent_shake", v).apply(); }

    public static boolean voiceEnabled(Context c) { return p(c).getBoolean("voice_enabled", false); }
    public static void setVoiceEnabled(Context c, boolean v) { p(c).edit().putBoolean("voice_enabled", v).apply(); }
    public static String voicePhrase(Context c) { return p(c).getString("voice_phrase", "help me now"); }
    public static void setVoicePhrase(Context c, String v) { p(c).edit().putString("voice_phrase", v.toLowerCase()).apply(); }
    public static boolean silentVoice(Context c) { return p(c).getBoolean("silent_voice", true); }
    public static void setSilentVoice(Context c, boolean v) { p(c).edit().putBoolean("silent_voice", v).apply(); }
    public static boolean voiceSmsOnly(Context c) { return p(c).getBoolean("voice_sms_only", false); }
    public static void setVoiceSmsOnly(Context c, boolean v) { p(c).edit().putBoolean("voice_sms_only", v).apply(); }

    public static boolean activeIncident(Context c) { return p(c).getBoolean("active_incident", false); }
    public static void setActiveIncident(Context c, boolean v) { p(c).edit().putBoolean("active_incident", v).apply(); }
    public static String activeIncidentId(Context c) { return p(c).getString("active_incident_id", ""); }
    public static void setActiveIncidentId(Context c, String v) { p(c).edit().putString("active_incident_id", v).apply(); }
    public static String lastLocation(Context c) { return p(c).getString("last_location", "Location pending"); }
    public static void setLastLocation(Context c, String v) { p(c).edit().putString("last_location", v).apply(); }
    public static String draft(Context c) { return SecureBox.decrypt(p(c).getString("cyber_draft", "")); }
    public static void setDraft(Context c, String v) { p(c).edit().putString("cyber_draft", SecureBox.encrypt(v)).apply(); }
}
