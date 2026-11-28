package com.mini.ledger;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 福利卡列表：卡片式布局 + 右下角悬浮新建按钮。 */
public class CardsScreen extends Screen {

    private LinearLayout column2;
    private FrameLayout fab;

    public CardsScreen(MainActivity a) {
        super(a, "福利卡", false);
        header.addAction(R.drawable.ic_plus, new Runnable() {
            @Override
            public void run() {
                act.push(new CardEditScreen(act, -1));
            }
        });
        installScroll();
        setBottomInset(act.tabHeight());
        buildFab();
        fill();
    }

    private void buildFab() {
        fab = new FrameLayout(act);
        fab.setBackground(Theme.circle(Theme.accent));
        fab.setElevation(Theme.dpf(8));
        ImageView iv = new ImageView(act);
        iv.setImageResource(R.drawable.ic_plus);
        iv.setColorFilter(0xFFFFFFFF);
        fab.addView(iv, new FrameLayout.LayoutParams(Theme.dp(24), Theme.dp(24), Gravity.CENTER));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                Theme.dp(56), Theme.dp(56), Gravity.BOTTOM | Gravity.END);
        lp.rightMargin = Theme.dp(20);
        lp.bottomMargin = act.tabHeight() + Theme.dp(16);
        addView(fab, lp);
        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.push(new CardEditScreen(act, -1));
            }
        });
        Ui.press(fab);
    }

    private void fill() {
        if (column == null) {
            return;
        }
        column.removeAllViews();
        List<Card> cards = Db.get().cards();
        long total = 0;
        for (Card c : cards) {
            total += c.balance;
        }

        LinearLayout head = Ui.hbox(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Theme.dp(20), Theme.dp(2), Theme.dp(20), Theme.dp(4));
        TextView l = Ui.tv(act, "共 " + cards.size() + " 张福利卡", 12.5f, Theme.text2);
        head.addView(l, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(Ui.tvM(act, "合计 " + Money.yuan(total), 13f, Theme.text));
        column.addView(head, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (cards.isEmpty()) {
            LinearLayout empty = Ui.vbox(act);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Theme.dp(90), 0, Theme.dp(60));
            ImageView icon = new ImageView(act);
            icon.setImageResource(R.drawable.ic_card);
            icon.setColorFilter(Theme.alpha(Theme.text3, 0.55f));
            empty.addView(icon, new LinearLayout.LayoutParams(Theme.dp(46), Theme.dp(46)));
            TextView t = Ui.tv(act, "还没有福利卡", 15f, Theme.text2);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Theme.dp(14);
            empty.addView(t, lp);
            TextView h = Ui.tv(act, "点右下角 + 添加餐卡 / 购物卡 / 交通卡", 12f,
                    Theme.alpha(Theme.text3, 0.9f));
            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp2.topMargin = Theme.dp(6);
            empty.addView(h, lp2);
            column.addView(empty);
            return;
        }

        for (final Card card : cards) {
            View art = CardArt.build(act, card, 118);
            art.setClickable(true);
            art.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    act.push(new CardDetailScreen(act, card.id));
                }
            });
            art.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    cardMenu(card);
                    return true;
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(118));
            lp.leftMargin = Theme.dp(20);
            lp.rightMargin = Theme.dp(20);
            lp.bottomMargin = Theme.dp(14);
            column.addView(art, lp);
        }
        column.addView(Ui.spacer(act, 40));
    }

    private void cardMenu(final Card card) {
        LinearLayout box = Ui.vbox(act);
        box.setBackground(Ui.roundCorners(Theme.card, 24f, 0f));
        Ui.pad(box, 22, 18, 22, 26);
        box.addView(Ui.tv(act, card.name, 13f, Theme.text2));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Theme.dp(12);
        box.addView(menuRow(R.drawable.ic_pencil, Theme.accent, "编辑", Theme.text), tlp);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = Theme.dp(6);
        box.addView(menuRow(R.drawable.ic_delete, Theme.danger, "删除", Theme.danger), dlp);
        act.showSheet(box);
    }

    private View menuRow(int iconRes, int iconTint, String text, int color) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Theme.dp(13), 0, Theme.dp(13));
        row.addView(Ui.icon(act, iconRes, iconTint, 20), new LinearLayout.LayoutParams(
                Theme.dp(20), Theme.dp(20)));
        TextView t = Ui.tvM(act, text, 15f, color);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Theme.dp(14);
        row.addView(t, lp);
        return row;
    }

    @Override
    public void refresh() {
        fill();
    }

    @Override
    public void onShow() {
        fill();
    }
}
