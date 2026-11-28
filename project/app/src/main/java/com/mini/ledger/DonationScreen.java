package com.mini.ledger;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.InputStream;

/** 捐赠页：仅展示两张收款码，无任何引导与营销元素。 */
public class DonationScreen extends Screen {

    private Bitmap wx;
    private Bitmap ali;
    private int qrSize;

    public DonationScreen(MainActivity a) {
        super(a, "请设计者喝杯咖啡", true);
        installScroll();
        wx = load("wx.jpg");
        ali = load("zfb.jpg");
        build();
    }

    private Bitmap load(String name) {
        InputStream in = null;
        try {
            in = act.getAssets().open(name);
            return BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            return null;
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Exception ignored) {
            }
        }
    }

    private void build() {
        int screenW = getResources().getDisplayMetrics().widthPixels;
        qrSize = (screenW - Theme.dp(18 * 2) - Theme.dp(12) - Theme.dp(10 * 2)) / 2;

        LinearLayout intro = Ui.vbox(act);
        intro.setBackground(Theme.round(Theme.card, 18f));
        intro.setElevation(Theme.dpf(1.5f));
        intro.setPadding(Theme.dp(20), Theme.dp(20), Theme.dp(20), Theme.dp(18));

        TextView text = Ui.tv(act,
                "如果这个 App 帮你省了点时间，可以随意打赏一杯咖啡的钱。\n"
                        + "金额随意，几块几毛都是心意，不捐也完全不影响使用。",
                14f, Theme.text2);
        text.setLineSpacing(Theme.dpf(6), 1f);
        intro.addView(text);

        TextView sub = Ui.tv(act, "记账、福利卡、统计全部免费且完整，捐赠不附带任何额外权益。",
                11f, Theme.text3);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Theme.dp(10);
        intro.addView(sub, slp);

        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ilp.leftMargin = Theme.dp(18);
        ilp.rightMargin = Theme.dp(18);
        ilp.topMargin = Theme.dp(20);
        column.addView(intro, ilp);

        TextView scanHint = Ui.tv(act, "扫一扫，随意打赏", 12f, Theme.text2);
        scanHint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams shlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shlp.topMargin = Theme.dp(24);
        column.addView(scanHint, shlp);

        LinearLayout qrRow = Ui.hbox(act);
        LinearLayout left = qrCard("微信", wx);
        LinearLayout right = qrCard("支付宝", ali);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l1.rightMargin = Theme.dp(6);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l2.leftMargin = Theme.dp(6);
        qrRow.addView(left, l1);
        qrRow.addView(right, l2);

        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.leftMargin = Theme.dp(18);
        rlp.rightMargin = Theme.dp(18);
        rlp.topMargin = Theme.dp(18);
        column.addView(qrRow, rlp);

        LinearLayout foot = Ui.vbox(act);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, Theme.dp(28), 0, Theme.dp(40));
        TextView t1 = Ui.tv(act, "点击二维码可放大查看", 11f, Theme.text3);
        t1.setGravity(Gravity.CENTER);
        foot.addView(t1);
        TextView t2 = Ui.tv(act, "本页纯展示，不影响任何功能；不收集任何信息。", 10.5f,
                Theme.alpha(Theme.text3, 0.8f));
        t2.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams t2lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        t2lp.topMargin = Theme.dp(5);
        foot.addView(t2, t2lp);
        column.addView(foot);
    }

    private LinearLayout qrCard(String label, final Bitmap bmp) {
        LinearLayout card = Ui.vbox(act);
        card.setGravity(Gravity.CENTER);
        card.setBackground(Theme.round(Theme.card, 16f));
        card.setElevation(Theme.dpf(1.5f));
        card.setPadding(Theme.dp(10), Theme.dp(10), Theme.dp(10), Theme.dp(12));

        View holder;
        if (bmp != null) {
            FrameLayout box = new FrameLayout(act);
            box.setBackground(Theme.round(0xFFFFFFFF, 12f));
            box.setClipToOutline(true);
            box.setPadding(Theme.dp(6), Theme.dp(6), Theme.dp(6), Theme.dp(6));
            ImageView iv = new ImageView(act);
            iv.setImageBitmap(bmp);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            box.addView(iv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            box.setClickable(true);
            box.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    zoom(bmp);
                }
            });
            holder = box;
        } else {
            TextView t = Ui.tv(act, "收款码缺失", 12f, Theme.text3);
            t.setGravity(Gravity.CENTER);
            holder = t;
        }
        card.addView(holder, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, qrSize));

        TextView name = Ui.tv(act, label, 12f, Theme.text2);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(9);
        card.addView(name, lp);
        return card;
    }

    private void zoom(Bitmap bmp) {
        int w = (int) (getResources().getDisplayMetrics().widthPixels * 0.86f);
        FrameLayout box = new FrameLayout(act);
        box.setBackground(Theme.round(0xFFFFFFFF, 18f));
        box.setPadding(Theme.dp(10), Theme.dp(10), Theme.dp(10), Theme.dp(10));
        ImageView iv = new ImageView(act);
        iv.setImageBitmap(bmp);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        box.addView(iv, new FrameLayout.LayoutParams(w, w));
        box.setClickable(true);
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.closeOverlay();
            }
        });
        act.showDialog(box);
    }
}
