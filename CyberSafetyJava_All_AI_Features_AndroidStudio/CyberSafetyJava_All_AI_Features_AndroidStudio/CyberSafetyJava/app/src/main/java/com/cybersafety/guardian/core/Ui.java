package com.cybersafety.guardian.core;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public final class Ui {
    public static Bitmap circle(Bitmap src) {
        if (src == null) return null;
        int size = Math.min(src.getWidth(), src.getHeight());
        Bitmap dst = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(dst);
        Paint paint = new Paint();
        paint.setAntiAlias(true);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        int left = (size - src.getWidth()) / 2;
        int top = (size - src.getHeight()) / 2;
        canvas.drawBitmap(src, left, top, paint);
        return dst;
    }

    /**
     * Creates a default circular avatar drawable (person silhouette on dark blue background).
     * Used in home screen when no profile photo is set.
     */
    public static android.graphics.drawable.Drawable defaultAvatarDrawable(android.content.Context c) {
        int sizePx = dp(c, 48);
        Bitmap bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // Background circle
        paint.setColor(0xFF6C63FF); // PRIMARY purple
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, paint);
        // Head circle
        paint.setColor(Color.WHITE);
        float headR = sizePx * 0.22f;
        canvas.drawCircle(sizePx / 2f, sizePx * 0.38f, headR, paint);
        // Body arc
        android.graphics.RectF bodyRect = new android.graphics.RectF(
            sizePx * 0.18f, sizePx * 0.56f, sizePx * 0.82f, sizePx * 1.15f);
        canvas.drawOval(bodyRect, paint);
        // Clip to circle
        Bitmap result = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas resultCanvas = new Canvas(result);
        paint.setXfermode(null);
        paint.setColor(0xFF6C63FF);
        resultCanvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        resultCanvas.drawBitmap(bmp, 0, 0, paint);
        return new android.graphics.drawable.BitmapDrawable(c.getResources(), result);
    }

    public static Bitmap decodeSampledBitmapFromFile(String path, int reqWidth, int reqHeight) {
        try {
            android.graphics.BitmapFactory.Options options = new android.graphics.BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeFile(path, options);
            int inSampleSize = 1;
            int height = options.outHeight;
            int width = options.outWidth;
            if (height > reqHeight || width > reqWidth) {
                int halfHeight = height / 2;
                int halfWidth = width / 2;
                while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                    inSampleSize *= 2;
                }
            }
            options.inSampleSize = inSampleSize;
            options.inJustDecodeBounds = false;
            return android.graphics.BitmapFactory.decodeFile(path, options);
        } catch (Exception e) {
            android.util.Log.e("Ui", "Error decoding sampled bitmap", e);
            return null;
        }
    }
    public static void ripple(View v) {
        v.setClickable(true);
        v.setFocusable(true);
        android.graphics.drawable.Drawable background = v.getBackground();
        Context c = v.getContext();
        int[] attrs = new int[]{android.R.attr.selectableItemBackground};
        android.content.res.TypedArray ta = c.obtainStyledAttributes(attrs);
        android.graphics.drawable.Drawable ripple = ta.getDrawable(0);
        ta.recycle();
        if (ripple == null) return; // Theme can't resolve ripple — skip silently
        if (background == null) {
            v.setBackground(ripple);
        } else {
            v.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{background, ripple}));
        }
    }

    public static void rippleRound(View v) {
        v.setClickable(true);
        v.setFocusable(true);
        android.graphics.drawable.Drawable background = v.getBackground();
        Context c = v.getContext();
        int[] attrs = new int[]{android.R.attr.selectableItemBackgroundBorderless};
        android.content.res.TypedArray ta = c.obtainStyledAttributes(attrs);
        android.graphics.drawable.Drawable ripple = ta.getDrawable(0);
        ta.recycle();
        if (ripple == null) return; // Theme can't resolve ripple — skip silently
        if (background == null) {
            v.setBackground(ripple);
        } else {
            v.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{background, ripple}));
        }
    }

    public static final int NAVY=Color.rgb(7,17,31), NAVY_2=Color.rgb(14,27,45), SURFACE=Color.rgb(245,247,251);
    public static final int CARD=Color.WHITE, PRIMARY=Color.rgb(108,99,255), DANGER=Color.rgb(240,68,94);
    public static final int SUCCESS=Color.rgb(26,169,129), WARNING=Color.rgb(242,169,59);
    public static final int TEXT=Color.rgb(16,32,52), MUTED=Color.rgb(99,112,131), DIVIDER=Color.rgb(228,233,241);
    private Ui(){}
    public static int dp(Context c,int v){return Math.round(v*c.getResources().getDisplayMetrics().density);}
    public static LinearLayout column(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);l.setClipToPadding(false);return l;}
    public static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    public static ScrollView scroll(Context c, View child) {
        ScrollView s = new ScrollView(c);
        s.setFillViewport(true);
        s.setScrollbarFadingEnabled(true);
        s.setOverScrollMode(android.view.View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        // Hardware layer for smooth scrolling — reduces overdraw lag
        s.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null);
        s.addView(child, new ScrollView.LayoutParams(-1, -2));
        return s;
    }
    public static TextView text(Context c,String v,int size,int color,boolean bold){TextView t=new TextView(c);t.setText(v);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(0,1.08f);if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));else t.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));return t;}
    public static TextView title(Context c,String v){return text(c,v,24,TEXT,true);}
    public static TextView section(Context c,String v){TextView t=text(c,v,17,TEXT,true);t.setPadding(0,dp(c,10),0,dp(c,8));return t;}
    public static TextView caption(Context c,String v){return text(c,v,13,MUTED,false);}
    public static EditText input(Context c,String hint){EditText e=new EditText(c);e.setHint(hint);e.setTextSize(15);e.setTextColor(TEXT);e.setHintTextColor(Color.rgb(140,151,166));e.setPadding(dp(c,16),dp(c,13),dp(c,16),dp(c,13));e.setBackground(round(Color.WHITE,16,DIVIDER,1));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(c,7),0,dp(c,7));e.setLayoutParams(p);return e;}
    public static EditText multiline(Context c,String hint){EditText e=input(c,hint);e.setMinLines(4);e.setGravity(Gravity.TOP);e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);return e;}
    public static Button button(Context c,String label,int bg){Button b=new Button(c);b.setText(label);b.setTextColor(Color.WHITE);b.setTextSize(15);b.setAllCaps(false);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));b.setPadding(dp(c,16),dp(c,12),dp(c,16),dp(c,12));b.setBackground(round(bg,dp(c,25),Color.TRANSPARENT,0));b.setMinHeight(dp(c,50));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(c,6),0,dp(c,6));b.setLayoutParams(p);return b;}
    public static Button outlineButton(Context c,String label,int color){Button b=button(c,label,Color.TRANSPARENT);b.setTextColor(color);b.setBackground(round(Color.WHITE,dp(c,25),color,1));return b;}
    public static TextView chip(Context c,String label,int color){TextView t=text(c,label,12,color,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(c,10),dp(c,6),dp(c,10),dp(c,6));int a=Color.argb(25,Color.red(color),Color.green(color),Color.blue(color));t.setBackground(round(a,20,color,1));return t;}
    public static LinearLayout card(Context c){LinearLayout l=column(c);l.setPadding(dp(c,16),dp(c,16),dp(c,16),dp(c,16));l.setBackground(round(CARD,20,DIVIDER,1));l.setElevation(dp(c,2));l.setClipToOutline(true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(c,7),0,dp(c,7));l.setLayoutParams(p);return l;}
    public static Space space(Context c,int h){Space s=new Space(c);s.setLayoutParams(new LinearLayout.LayoutParams(1,dp(c,h)));return s;}
    public static GradientDrawable round(int color,int radius,int strokeColor,int strokeDp){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(radius);if(strokeDp>0)g.setStroke(strokeDp,strokeColor);return g;}
    public static GradientDrawable gradient(int start,int end,int radius){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,end});g.setCornerRadius(radius);return g;}
    public static LinearLayout topBar(Activity a,String title,String subtitle){LinearLayout bar=column(a);bar.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));bar.setPadding(dp(a,18),dp(a,12),dp(a,18),dp(a,14));bar.setBackgroundColor(NAVY);LinearLayout line=row(a);line.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));TextView back=text(a,"‹",36,Color.WHITE,false);back.setGravity(Gravity.CENTER);back.setOnClickListener(v->a.finish());LinearLayout labels=column(a);labels.addView(text(a,title,20,Color.WHITE,true));if(subtitle!=null&&!subtitle.isEmpty())labels.addView(text(a,subtitle,12,0xFFB6C3D6,false));line.addView(back,new LinearLayout.LayoutParams(dp(a,34),-2));line.addView(labels,new LinearLayout.LayoutParams(0,-2,1));bar.addView(line);return bar;}
    public static LinearLayout screen(Activity a,String title,String subtitle){LinearLayout root=column(a);root.setBackgroundColor(SURFACE);root.addView(topBar(a,title,subtitle));LinearLayout content=column(a);content.setPadding(dp(a,18),dp(a,14),dp(a,18),dp(a,32));root.addView(scroll(a,content),new LinearLayout.LayoutParams(-1,0,1));root.setTag(content);return root;}
    public static LinearLayout contentOf(LinearLayout screen){return (LinearLayout)screen.getTag();}
    public static LinearLayout keyValue(Context c,String key,String value){LinearLayout r=row(c);TextView k=text(c,key,13,MUTED,false);TextView v=text(c,value,14,TEXT,true);v.setGravity(Gravity.END);r.addView(k,new LinearLayout.LayoutParams(0,-2,1));r.addView(v,new LinearLayout.LayoutParams(0,-2,1));r.setPadding(0,dp(c,5),0,dp(c,5));return r;}
    public static LinearLayout actionCard(Context c,String icon,String title,String subtitle,int accent,View.OnClickListener listener){LinearLayout card=card(c);LinearLayout r=row(c);r.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));TextView i=text(c,icon,26,accent,true);i.setGravity(Gravity.CENTER);i.setBackground(round(Color.argb(20,Color.red(accent),Color.green(accent),Color.blue(accent)),16,Color.TRANSPARENT,0));r.addView(i,new LinearLayout.LayoutParams(dp(c,48),dp(c,48)));LinearLayout labels=column(c);labels.setPadding(dp(c,13),0,0,0);labels.addView(text(c,title,16,TEXT,true));labels.addView(text(c,subtitle,12,MUTED,false));r.addView(labels,new LinearLayout.LayoutParams(0,-2,1));r.addView(text(c,"›",28,MUTED,false));card.addView(r);card.setOnClickListener(listener);return card;}
    public static void toast(Context c,String m){Toast.makeText(c,m,Toast.LENGTH_LONG).show();}
    public static void info(Context c,String t,String m){new AlertDialog.Builder(c).setTitle(t).setMessage(m).setPositiveButton("OK",null).show();}
}
