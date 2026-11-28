package com.mini.ledger;

import android.content.Context;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 轻量 UI 构件工厂，统一圆角、留白、字体与按压缩放反馈。 */
public final class Ui {

    private Ui() {
    }

    public static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    public static TextView tv(Context c, CharSequence s, float sizeSp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, sizeSp);
        t.setTextColor(color);
        t.setTypeface(Theme.fontRegular());
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView tvM(Context c, CharSequence s, float sizeSp, int color) {
        TextView t = tv(c, s, sizeSp, color);
        t.setTypeface(Theme.fontMedium());
        return t;
    }

    public static TextView tvL(Context c, CharSequence s, float sizeSp, int color) {
        TextView t = tv(c, s, sizeSp, color);
        t.setTypeface(Theme.fontLight());
        return t;
    }

    public static ImageView icon(Context c, int res, int tint, int sizeDp) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setColorFilter(tint);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Theme.dp(sizeDp), Theme.dp(sizeDp));
        v.setLayoutParams(lp);
        return v;
    }

    /** 圆角色块 + 线性图标，用于分类/列表左侧。 */
    public static FrameLayout badge(Context c, int iconRes, int color, int sizeDp, float radiusDp) {
        FrameLayout box = new FrameLayout(c);
        box.setBackground(Theme.round(Theme.alpha(color, Theme.dark ? 0.22f : 0.14f), radiusDp));
        ImageView iv = new ImageView(c);
        iv.setImageResource(iconRes);
        iv.setColorFilter(color);
        int s = Theme.dp(sizeDp * 0.52f);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(s, s, Gravity.CENTER);
        box.addView(iv, lp);
        box.setLayoutParams(new LinearLayout.LayoutParams(Theme.dp(sizeDp), Theme.dp(sizeDp)));
        return box;
    }

    public static View spacer(Context c, float hDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, Theme.dp(hDp)));
        return v;
    }

    public static View hSpacer(Context c, float wDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(Theme.dp(wDp), 1));
        return v;
    }

    public static View hairline(Context c, float insetLeftDp) {
        View v = new View(c);
        v.setBackgroundColor(Theme.sep);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(0.6f)));
        lp.leftMargin = Theme.dp(insetLeftDp);
        v.setLayoutParams(lp);
        return v;
    }

    public static void pad(View v, float l, float t, float r, float b) {
        v.setPadding(Theme.dp(l), Theme.dp(t), Theme.dp(r), Theme.dp(b));
    }

    /** iOS 式按压：轻微缩小 + 松手回弹。 */
    public static void press(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        view.animate().cancel();
                        view.animate().scaleX(0.955f).scaleY(0.955f)
                                .setDuration(110).setInterpolator(new DecelerateInterpolator(2f)).start();
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        view.animate().cancel();
                        view.animate().scaleX(1f).scaleY(1f)
                                .setDuration(220).setInterpolator(new OvershootInterpolator(1.4f)).start();
                        break;
                    default:
                        break;
                }
                return false;
            }
        });
    }

    public static LinearLayout.LayoutParams llp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams llpW(float weight) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
    }

    public static LinearLayout.LayoutParams llp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static FrameLayout.LayoutParams flp(int w, int h) {
        return new FrameLayout.LayoutParams(w, h);
    }

    public static TextView primaryButton(Context c, String text) {
        TextView b = tvM(c, text, 16f, 0xFFFFFFFF);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Theme.round(Theme.accent, 18f));
        b.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Theme.dp(52)));
        press(b);
        return b;
    }

    public static TextView textButton(Context c, String text) {
        TextView b = tvM(c, text, 15f, Theme.accent);
        b.setGravity(Gravity.CENTER);
        b.setPadding(Theme.dp(10), Theme.dp(6), Theme.dp(10), Theme.dp(6));
        press(b);
        return b;
    }

    /** 统一卡片容器：白底、16dp 圆角、轻阴影。 */
    public static LinearLayout card(Context c) {
        LinearLayout l = vbox(c);
        l.setBackground(Theme.round(Theme.card, 16f));
        l.setElevation(Theme.dpf(1.5f));
        pad(l, 16, 14, 16, 14);
        return l;
    }

    public static void setMargins(View v, float l, float t, float r, float b) {
        ViewGroup.LayoutParams raw = v.getLayoutParams();
        if (raw instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) raw;
            lp.leftMargin = Theme.dp(l);
            lp.topMargin = Theme.dp(t);
            lp.rightMargin = Theme.dp(r);
            lp.bottomMargin = Theme.dp(b);
            v.setLayoutParams(lp);
        }
    }

    public static void setTypeNumber(TextView t) {
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setLetterSpacing(-0.01f);
    }

    /** 四角可控圆角矩形：上圆下直 / 上直下圆，用于底部面板与上滑面板。 */
    public static android.graphics.drawable.GradientDrawable roundCorners(int color, float topDp, float bottomDp) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(color);
        float t = Theme.dpf(topDp);
        float b = Theme.dpf(bottomDp);
        g.setCornerRadii(new float[]{t, t, t, t, b, b, b, b});
        return g;
    }
}
