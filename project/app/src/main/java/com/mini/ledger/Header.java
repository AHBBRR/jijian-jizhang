package com.mini.ledger;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 顶部毛玻璃导航条：返回键 + 居中标题 + 右侧操作区。 */
public class Header extends FrameLayout {

    public static final int HEIGHT_DP = 54;

    private final GlassView glass;
    private final TextView title;
    private final LinearLayout leftBox;
    private final LinearLayout rightBox;
    private final View hairline;
    private Runnable backAction;

    public Header(Context c, String text, boolean withBack) {
        super(c);
        glass = new GlassView(c);
        addView(glass, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(4), 0, Theme.dp(6), 0);
        addView(row, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        if (withBack) {
            FrameLayout back = new FrameLayout(c);
            back.setClickable(true);
            ImageView iv = new ImageView(c);
            iv.setImageResource(R.drawable.ic_left);
            iv.setColorFilter(Theme.text);
            back.addView(iv, new FrameLayout.LayoutParams(Theme.dp(21), Theme.dp(21), Gravity.CENTER));
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (backAction != null) {
                        backAction.run();
                    }
                }
            });
            Ui.press(back);
            row.addView(back, new LinearLayout.LayoutParams(Theme.dp(44), Theme.dp(44)));
        }

        leftBox = new LinearLayout(c);
        leftBox.setOrientation(LinearLayout.VERTICAL);
        leftBox.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(leftBox, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        rightBox = new LinearLayout(c);
        rightBox.setOrientation(LinearLayout.HORIZONTAL);
        rightBox.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(rightBox, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        title = Ui.tvM(c, text, 17f, Theme.text);
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER);
        tlp.leftMargin = Theme.dp(56);
        tlp.rightMargin = Theme.dp(56);
        addView(title, tlp);

        hairline = new View(c);
        hairline.setBackgroundColor(Theme.alpha(Theme.sep, 0.85f));
        addView(hairline, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, 1, Gravity.BOTTOM));
    }

    public void setTitle(String text) {
        title.setText(text);
    }

    public void hideTitle() {
        title.setVisibility(View.GONE);
    }

    public void setCustomLeft(View v) {
        leftBox.removeAllViews();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Theme.dp(12);
        leftBox.addView(v, lp);
        title.setVisibility(View.GONE);
    }

    public void setBackAction(Runnable r) {
        backAction = r;
    }

    public View addAction(int iconRes, Runnable r) {
        FrameLayout box = new FrameLayout(getContext());
        box.setClickable(true);
        ImageView iv = new ImageView(getContext());
        iv.setImageResource(iconRes);
        iv.setColorFilter(Theme.text);
        box.addView(iv, new FrameLayout.LayoutParams(Theme.dp(21), Theme.dp(21), Gravity.CENTER));
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                r.run();
            }
        });
        Ui.press(box);
        rightBox.addView(box, new LinearLayout.LayoutParams(Theme.dp(44), Theme.dp(44)));
        return box;
    }

    public void hideHairline() {
        hairline.setVisibility(View.GONE);
    }

    public TextView addTextAction(String text, final Runnable r) {
        TextView t = Ui.tvM(getContext(), text, 15f, Theme.accent);
        t.setPadding(Theme.dp(12), Theme.dp(8), Theme.dp(8), Theme.dp(8));
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                r.run();
            }
        });
        Ui.press(t);
        rightBox.addView(t);
        return t;
    }

    public void bindSource(View v) {
        glass.setSource(v);
    }

    public void refresh() {
        glass.refresh();
    }

    public void refreshNow() {
        glass.refreshNowBlocking();
    }

    /** 供内部圆角卡片复用。 */
    public static GradientDrawable sheetBg(int color, float topRadiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadii(new float[]{topRadiusDp * 3, topRadiusDp * 3, topRadiusDp * 3, topRadiusDp * 3, 0, 0, 0, 0});
        return g;
    }
}
