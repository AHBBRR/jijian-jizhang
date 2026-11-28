package com.mini.ledger;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 设置页：捐赠入口只在最底部以弱化小字出现。 */
public class SettingsScreen extends Screen {

    private Toggle cardToggle;

    public SettingsScreen(MainActivity a) {
        super(a, "设置", true);
        installScroll();
        build();
    }

    private void build() {
        column.removeAllViews();

        LinearLayout g1 = group();
        addRow(g1, row(R.drawable.ic_tag, 0xFFE9A15C, "分类管理", null, true), new Runnable() {
            @Override
            public void run() {
                act.push(new CategoryScreen(act));
            }
        });
        g1.addView(Ui.hairline(act, 56));
        addRow(g1, row(R.drawable.ic_export, 0xFF6E9BE8, "导出数据", "CSV", true), new Runnable() {
            @Override
            public void run() {
                act.exportCsv();
            }
        });
        g1.addView(Ui.hairline(act, 56));
        addRow(g1, row(R.drawable.ic_import, 0xFF7FB98A, "导入数据", "CSV", true), new Runnable() {
            @Override
            public void run() {
                act.confirm("导入会覆盖现有数据", "导入前会清空当前全部记账与福利卡流水，确定继续？", "继续导入",
                        new Runnable() {
                            @Override
                            public void run() {
                                act.startImport();
                            }
                        });
            }
        });

        LinearLayout g2 = group();
        LinearLayout toggleRow = row(R.drawable.ic_card, 0xFFA48BE0, "福利卡计入统计", null, false);
        cardToggle = new Toggle(act);
        cardToggle.setOn(Prefs.cardInStats(), false);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                Theme.dp(48), Theme.dp(29));
        tlp.rightMargin = Theme.dp(2);
        toggleRow.addView(cardToggle, tlp);
        cardToggle.setOnChange(new Toggle.OnChange() {
            @Override
            public void onChange(boolean value) {
                Prefs.setCardInStats(value);
                act.refreshTabScreens();
            }
        });
        toggleRow.setClickable(true);
        toggleRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cardToggle.setOn(!cardToggle.isOn(), true);
                Prefs.setCardInStats(cardToggle.isOn());
                act.refreshTabScreens();
            }
        });
        g2.addView(toggleRow);

        g2.addView(Ui.hairline(act, 56));
        addRow(g2, row(R.drawable.ic_palette, 0xFF5FB8B0, "深色模式", themeText(), true),
                new Runnable() {
                    @Override
                    public void run() {
                        showThemeSheet();
                    }
                });

        LinearLayout g3 = group();
        addRow(g3, row(R.drawable.ic_notebook, 0xFF6E9BE8, "使用教程", "30 秒上手", true),
                new Runnable() {
                    @Override
                    public void run() {
                        act.push(new GuideScreen(act));
                    }
                });
        g3.addView(Ui.hairline(act, 56));
        addRow(g3, row(R.drawable.ic_info, 0xFF9AA0AE, "关于",
                BuildConfig.VERSION_NAME, true), new Runnable() {
            @Override
            public void run() {
                act.alert("极简记账 " + BuildConfig.VERSION_NAME,
                        "秒开秒记的本地记账工具。\n\n无账号、无网络、无广告、无埋点；\n全部数据只保存在本机，卸载即清除。\n\n记账 · 福利卡 · 统计，够了。");
            }
        });

        LinearLayout g4 = group();
        addRow(g4, row(R.drawable.ic_heart, 0xFFE2796F, "请设计者喝杯咖啡", "随意", true),
                new Runnable() {
                    @Override
                    public void run() {
                        act.push(new DonationScreen(act));
                    }
                });

        LinearLayout footer = Ui.vbox(act);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, Theme.dp(16), 0, Theme.dp(38));
        TextView hint = Ui.tv(act, "不捐也能用全部功能", 10.5f, Theme.alpha(Theme.text3, 0.9f));
        hint.setGravity(Gravity.CENTER);
        footer.addView(hint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        column.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private String themeText() {
        int m = Prefs.themeMode();
        if (m == Prefs.THEME_LIGHT) {
            return "浅色";
        }
        if (m == Prefs.THEME_DARK) {
            return "深色";
        }
        return "跟随系统";
    }

    private LinearLayout group() {
        LinearLayout g = Ui.vbox(act);
        g.setBackground(Theme.round(Theme.card, 16f));
        g.setElevation(Theme.dpf(1.5f));
        g.setClipToOutline(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Theme.dp(18);
        lp.rightMargin = Theme.dp(18);
        lp.topMargin = Theme.dp(18);
        column.addView(g, lp);
        return g;
    }

    private LinearLayout row(int iconRes, int color, String title, String value, boolean chevron) {
        LinearLayout row = Ui.hbox(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(16), Theme.dp(13), Theme.dp(16), Theme.dp(13));
        row.setClickable(true);
        row.setBackground(null);

        FrameLayout box = new FrameLayout(act);
        box.setBackground(Theme.round(Theme.alpha(color, 0.14f), 8f));
        ImageView iv = new ImageView(act);
        iv.setImageResource(iconRes);
        iv.setColorFilter(color);
        box.addView(iv, new FrameLayout.LayoutParams(Theme.dp(17), Theme.dp(17), Gravity.CENTER));
        row.addView(box, new LinearLayout.LayoutParams(Theme.dp(29), Theme.dp(29)));

        TextView t = Ui.tv(act, title, 15f, Theme.text);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Theme.dp(13);
        row.addView(t, tlp);

        if (value != null) {
            TextView v = Ui.tv(act, value, 13f, Theme.text3);
            row.addView(v);
        }
        if (chevron) {
            ImageView chev = new ImageView(act);
            chev.setImageResource(R.drawable.ic_right);
            chev.setColorFilter(Theme.alpha(Theme.text3, 0.75f));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    Theme.dp(14), Theme.dp(14));
            clp.leftMargin = Theme.dp(6);
            row.addView(chev, clp);
        }
        return row;
    }

    private void addRow(LinearLayout parent, View row, final Runnable click) {
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                click.run();
            }
        });
        Ui.press(row);
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void showThemeSheet() {
        LinearLayout box = Ui.vbox(act);
        box.setBackground(Ui.roundCorners(Theme.card, 24f, 0f));
        Ui.pad(box, 22, 18, 22, 26);
        box.addView(Ui.tvM(act, "深色模式", 16f, Theme.text));

        String[] names = {"跟随系统", "浅色", "深色"};
        for (int i = 0; i < names.length; i++) {
            final int mode = i;
            LinearLayout row = Ui.hbox(act);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Theme.dp(14), 0, Theme.dp(14));
            row.setClickable(true);
            TextView t = Ui.tv(act, names[i], 15f, Theme.text);
            row.addView(t, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (Prefs.themeMode() == mode) {
                ImageView c = new ImageView(act);
                c.setImageResource(R.drawable.ic_check);
                c.setColorFilter(Theme.accent);
                row.addView(c, new LinearLayout.LayoutParams(Theme.dp(18), Theme.dp(18)));
            }
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.setThemeMode(mode);
                    act.closeOverlay();
                    act.recreate();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Theme.dp(2);
            box.addView(row, lp);
            Ui.press(row);
        }
        act.showSheet(box);
    }

    @Override
    public void refresh() {
        // 从分类管理返回后无需整体重建，保持滚动位置
    }
}
