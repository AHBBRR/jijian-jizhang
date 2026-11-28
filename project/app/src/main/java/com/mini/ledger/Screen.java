package com.mini.ledger;

import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** 每个页面的基类：顶部毛玻璃条 + 可滚动内容区。 */
public abstract class Screen extends FrameLayout {

    public final MainActivity act;
    public final Header header;
    protected ScrollView scroll;
    protected LinearLayout column;
    private int bottomInset;

    public Screen(MainActivity a, String title, boolean back) {
        super(a);
        act = a;
        setBackgroundColor(Theme.bg);
        header = new Header(a, title, back);
        header.setBackAction(new Runnable() {
            @Override
            public void run() {
                if (!onBack()) {
                    act.pop();
                }
            }
        });
        addView(header, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, Theme.dp(Header.HEIGHT_DP)));
    }

    /** 建立标准滚动内容区（内容会从毛玻璃条下方穿过）。 */
    protected void installScroll() {
        scroll = new ScrollView(act);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        column = Ui.vbox(act);
        column.setPadding(0, Theme.dp(Header.HEIGHT_DP + 8), 0,
                bottomInset + Theme.dp(26));
        scroll.addView(column, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        addView(scroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        bringChildToFront(header);
        header.bindSource(scroll);
        getViewTreeObserver().addOnScrollChangedListener(new ViewTreeObserver.OnScrollChangedListener() {
            @Override
            public void onScrollChanged() {
                header.refresh();
            }
        });
    }

    public void setBottomInset(int px) {
        bottomInset = px;
        if (column != null) {
            column.setPadding(0, Theme.dp(Header.HEIGHT_DP + 8), 0, px + Theme.dp(26));
        }
    }

    public boolean onBack() {
        return false;
    }

    public void onShow() {
    }

    public void refresh() {
    }
}
