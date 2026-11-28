package com.mini.ledger;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 底部毛玻璃 Tab 栏：记账 / 福利卡 / 统计。 */
public class TabBar extends FrameLayout {

    public interface Listener {
        void onTab(int index);
    }

    private final GlassView glass;
    private final LinearLayout row;
    private final Item[] items = new Item[3];
    private int selected;
    private Listener listener;

    private static final int[] ICONS = {R.drawable.ic_notebook, R.drawable.ic_card, R.drawable.ic_pie};
    private static final String[] LABELS = {"记账", "福利卡", "统计"};

    private static class Item {
        LinearLayout box;
        ImageView icon;
        TextView label;
    }

    public TabBar(Context c, int heightPx, int contentHeightPx) {
        super(c);
        glass = new GlassView(c);
        addView(glass, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, contentHeightPx);
        rlp.gravity = Gravity.TOP;
        addView(row, rlp);

        for (int i = 0; i < 3; i++) {
            final int index = i;
            Item it = new Item();
            it.box = new LinearLayout(c);
            it.box.setOrientation(LinearLayout.VERTICAL);
            it.box.setGravity(Gravity.CENTER);
            it.box.setClickable(true);
            it.icon = new ImageView(c);
            it.icon.setImageResource(ICONS[i]);
            it.box.addView(it.icon, new LinearLayout.LayoutParams(Theme.dp(23), Theme.dp(23)));
            it.label = Ui.tv(c, LABELS[i], 10f, Theme.text3);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            llp.topMargin = Theme.dp(3);
            it.box.addView(it.label, llp);
            it.box.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onTab(index);
                    }
                }
            });
            Ui.press(it.box);
            row.addView(it.box, new LinearLayout.LayoutParams(0, contentHeightPx, 1f));
            items[i] = it;
        }

        View line = new View(c);
        line.setBackgroundColor(Theme.alpha(Theme.sep, 0.8f));
        addView(line, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, 1, Gravity.TOP));

        setSelected(0);
    }

    public void setSource(View v) {
        glass.setSource(v);
    }

    public void refresh() {
        glass.refresh();
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setSelected(int index) {
        selected = index;
        for (int i = 0; i < 3; i++) {
            boolean on = i == index;
            items[i].icon.setColorFilter(on ? Theme.accent : Theme.text3);
            items[i].label.setTextColor(on ? Theme.accent : Theme.text3);
            items[i].label.setTypeface(on ? Theme.fontMedium() : Theme.fontRegular());
        }
    }

    public int selected() {
        return selected;
    }
}
