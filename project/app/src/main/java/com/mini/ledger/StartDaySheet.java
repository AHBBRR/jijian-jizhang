package com.mini.ledger;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 预算周期的「起始日」面板。
 * <p>年预算：先点月份，再点几号；月预算：直接点每月几号。
 * 这里只关心「每年几月几日 / 每月几号」，跟具体年份无关，选完即回调。
 */
public final class StartDaySheet {

    public interface OnPick {
        void onPick(int month1, int day);
    }

    private StartDaySheet() {
    }

    /**
     * @param withMonth true = 选「每年几月几日」（先选月再选日）；false = 选「每月几号」
     * @param month1    当前起始月份（1–12），withMonth 为 false 时忽略
     * @param day       当前起始日（1–31）
     */
    public static void show(MainActivity act, String title, boolean withMonth,
                            int month1, int day, OnPick cb) {
        new Picker(act, title, withMonth, month1, day, cb).open();
    }

    private static final class Picker {

        private final MainActivity act;
        private final String title;
        private final boolean withMonth;
        private final OnPick cb;

        private int selMonth;
        private int selDay;
        private boolean monthStage;

        private TextView caption;
        private LinearLayout grid;
        private View backLink;

        Picker(MainActivity act, String title, boolean withMonth, int month1, int day, OnPick cb) {
            this.act = act;
            this.title = title;
            this.withMonth = withMonth;
            this.cb = cb;
            this.selMonth = Math.max(1, Math.min(12, month1));
            this.selDay = Math.max(1, Math.min(31, day));
            // 年预算先让用户确认月份，月预算直接看日期
            this.monthStage = withMonth;
        }

        void open() {
            LinearLayout box = Ui.vbox(act);
            box.setBackground(Ui.roundCorners(Theme.card, 24f, 0f));
            Ui.pad(box, 18, 10, 18, 18);

            View handle = new View(act);
            handle.setBackground(Theme.round(Theme.alpha(Theme.text3, 0.5f), 2f));
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(Theme.dp(36), Theme.dp(4));
            hlp.gravity = Gravity.CENTER_HORIZONTAL;
            hlp.topMargin = Theme.dp(4);
            box.addView(handle, hlp);

            TextView cap = Ui.tvM(act, title, 15.5f, Theme.text);
            cap.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Theme.dp(14);
            box.addView(cap, clp);

            TextView hint = Ui.tv(act, withMonth ? "每年从这一天开始新的预算周期"
                    : "每月从这一天开始新的预算周期", 11.5f, Theme.text3);
            hint.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams hlp2 = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hlp2.topMargin = Theme.dp(6);
            box.addView(hint, hlp2);

            caption = Ui.tvM(act, "", 12.5f, Theme.text2);
            caption.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp2.topMargin = Theme.dp(14);
            box.addView(caption, clp2);

            grid = Ui.vbox(act);
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            glp.topMargin = Theme.dp(8);
            box.addView(grid, glp);

            TextView back = Ui.textButton(act, "‹ 重新选月份");
            back.setTextColor(Theme.accent);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(34));
            blp.topMargin = Theme.dp(4);
            box.addView(back, blp);
            backLink = back;
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    monthStage = true;
                    render();
                }
            });

            TextView cancel = Ui.textButton(act, "取消");
            cancel.setTextColor(Theme.text2);
            LinearLayout.LayoutParams clp3 = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(40));
            box.addView(cancel, clp3);
            cancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    act.closeOverlay();
                }
            });

            render();
            act.showSheet(box);
        }

        private void render() {
            grid.removeAllViews();
            grid.setVisibility(View.VISIBLE);
            backLink.setVisibility(withMonth && !monthStage ? View.VISIBLE : View.GONE);
            if (monthStage) {
                caption.setText("选择月份");
                renderMonths();
            } else {
                caption.setText(withMonth ? (selMonth + " 月 · 选择几号") : "选择每月几号");
                renderDays(dayCount());
            }
        }

        /** 年预算按所选月份的天数限制（2 月留到 29 日，闰年也能对齐）；月预算固定 1–31。 */
        private int dayCount() {
            if (!withMonth) {
                return 31;
            }
            // 用闰年取上限，2 月才能选到 29 日
            return TimeUtil.daysInMonth(2024, selMonth);
        }

        private void renderMonths() {
            for (int r = 0; r < 4; r++) {
                LinearLayout row = Ui.hbox(act);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(52)));
                for (int c = 0; c < 3; c++) {
                    final int m = r * 3 + c + 1;
                    boolean selected = m == selMonth;
                    TextView t = Ui.tvM(act, m + "月", 15f,
                            selected ? Theme.accent : Theme.text);
                    t.setGravity(Gravity.CENTER);
                    if (selected) {
                        t.setBackground(Theme.round(Theme.accentSoft, 12f));
                    }
                    FrameLayout cell = new FrameLayout(act);
                    cell.addView(t, new FrameLayout.LayoutParams(
                            Theme.dp(76), Theme.dp(38), Gravity.CENTER));
                    cell.setClickable(true);
                    cell.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            selMonth = m;
                            // 换到天数更少的月份时，把日期收进合法范围
                            selDay = Math.min(selDay, dayCount());
                            monthStage = false;
                            render();
                        }
                    });
                    Ui.press(cell);
                    row.addView(cell, new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                }
                grid.addView(row);
            }
        }

        private void renderDays(int count) {
            int rows = (count + 6) / 7;
            for (int r = 0; r < rows; r++) {
                LinearLayout row = Ui.hbox(act);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(44)));
                for (int c = 0; c < 7; c++) {
                    final int day = r * 7 + c + 1;
                    if (day > count) {
                        row.addView(new View(act), new LinearLayout.LayoutParams(0,
                                ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                        continue;
                    }
                    boolean selected = day == selDay;
                    FrameLayout cell = new FrameLayout(act);
                    TextView t = Ui.tvM(act, String.valueOf(day), 15f,
                            selected ? 0xFFFFFFFF : Theme.text);
                    t.setGravity(Gravity.CENTER);
                    if (selected) {
                        t.setBackground(Theme.circle(Theme.accent));
                    }
                    cell.addView(t, new FrameLayout.LayoutParams(
                            Theme.dp(34), Theme.dp(34), Gravity.CENTER));
                    cell.setClickable(true);
                    cell.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            pick(day);
                        }
                    });
                    Ui.press(cell);
                    row.addView(cell, new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                }
                grid.addView(row);
            }
        }

        private void pick(int day) {
            int month = withMonth ? selMonth : 1;
            act.closeOverlay();
            cb.onPick(month, day);
        }
    }
}
