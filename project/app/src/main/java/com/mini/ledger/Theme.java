package com.mini.ledger;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;

/** 全局视觉变量：低饱和 iOS 风格配色、圆角、字体、dp 换算。 */
public final class Theme {

    public static boolean dark;

    public static int bg, bg2, card, card2, text, text2, text3, sep;
    public static int accent, accentSoft, expense, income, danger, glassTint;

    private static float density;

    private Theme() {
    }

    public static void apply(Context c) {
        density = c.getResources().getDisplayMetrics().density;
        int mode = Prefs.themeMode();
        boolean sysNight = (c.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        dark = mode == Prefs.THEME_DARK || (mode == Prefs.THEME_FOLLOW && sysNight);

        if (dark) {
            bg = 0xFF121214;
            bg2 = 0xFF17171A;
            card = 0xFF1C1C1F;
            card2 = 0xFF26262A;
            text = 0xFFF2F2F5;
            text2 = 0xFF9A9AA2;
            text3 = 0xFF6A6A72;
            sep = 0xFF2A2A30;
            accent = 0xFF7A9BFF;
            accentSoft = 0x337A9BFF;
            expense = 0xFFFF8A7A;
            income = 0xFF4FD49B;
            danger = 0xFFFF6B60;
            glassTint = 0xB8121214;
        } else {
            bg = 0xFFF6F6F8;
            bg2 = 0xFFEFEFF3;
            card = 0xFFFFFFFF;
            card2 = 0xFFF2F2F6;
            text = 0xFF1C1C1E;
            text2 = 0xFF8A8A8F;
            text3 = 0xFFB7B7BD;
            sep = 0xFFE9E9EE;
            accent = 0xFF4C7DF7;
            accentSoft = 0x1A4C7DF7;
            expense = 0xFFEF6F62;
            income = 0xFF39B98A;
            danger = 0xFFE8503F;
            glassTint = 0xC9FFFFFF;
        }
    }

    public static int dp(float v) {
        return Math.round(v * density);
    }

    public static float dpf(float v) {
        return v * density;
    }

    public static int sp2px(float sp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp,
                App.get().getResources().getDisplayMetrics()));
    }

    public static GradientDrawable round(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dpf(radiusDp));
        return g;
    }

    public static GradientDrawable roundStroke(int color, float radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable g = round(color, radiusDp);
        g.setStroke(Math.max(1, dp(strokeDp)), strokeColor);
        return g;
    }

    public static GradientDrawable circle(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    public static GradientDrawable gradientRound(int top, int bottom, float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, bottom});
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dpf(radiusDp));
        return g;
    }

    public static Typeface fontRegular() {
        return Typeface.create("sans-serif", Typeface.NORMAL);
    }

    public static Typeface fontMedium() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    public static Typeface fontLight() {
        return Typeface.create("sans-serif-light", Typeface.NORMAL);
    }

    public static int alpha(int color, float a) {
        int al = Math.max(0, Math.min(255, Math.round(a * 255)));
        return (color & 0x00FFFFFF) | (al << 24);
    }

    public static int mix(int c1, int c2, float t) {
        float it = 1f - t;
        int a = Math.round(((c1 >>> 24) & 0xFF) * it + ((c2 >>> 24) & 0xFF) * t);
        int r = Math.round(((c1 >> 16) & 0xFF) * it + ((c2 >> 16) & 0xFF) * t);
        int g = Math.round(((c1 >> 8) & 0xFF) * it + ((c2 >> 8) & 0xFF) * t);
        int b = Math.round((c1 & 0xFF) * it + (c2 & 0xFF) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
