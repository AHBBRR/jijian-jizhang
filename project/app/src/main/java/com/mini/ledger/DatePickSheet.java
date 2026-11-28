package com.mini.ledger;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;

/**
 * 三级联动日期选择器：默认是「日」，点中间的日期进「月」，再点一下进「年」；
 * 选完年自动回到月、选完月自动回到日，选到日就回调。
 * <p>左右箭头在每一级翻页：日 = 上 / 下个月，月 = 上 / 下一年，年 = 上 / 下 12 年。
 */
public final class DatePickSheet {

    public interface OnPick {
        void onPick(long dayStart);
    }

    private static final long DAY_MS = 86400000L;
    private static final int MODE_DAY = 0;
    private static final int MODE_MONTH = 1;
    private static final int MODE_YEAR = 2;
    private static final int MIN_YEAR = 1970;
    private static final int MAX_YEAR = 2100;

    private DatePickSheet() {
    }

    /**
     * @param selected 初始选中的日期（毫秒）；0 表示今天
     * @param minTs    允许的最早日期（毫秒，按天取整）；0 表示不限
     * @param maxTs    允许的最晚日期（毫秒，按天取整）；0 表示不限
     */
    public static void show(MainActivity act, String title, long selected,
                            long minTs, long maxTs, OnPick cb) {
        new Picker(act, title, selected, minTs, maxTs, cb).open();
    }

    private static final class Picker {

        private final MainActivity act;
        private final String title;
        private final OnPick cb;
        private final long minDay;
        private final long maxDay;
        private final long selDay;
        private final long today;

        private final Calendar view = Calendar.getInstance();
        private int mode = MODE_DAY;
        private int pageYear;

        private LinearLayout weekRow;
        private LinearLayout grid;
        private TextView mid;

        Picker(MainActivity act, String title, long selected, long minTs, long maxTs, OnPick cb) {
            this.act = act;
            this.title = title;
            this.cb = cb;
            this.minDay = minTs > 0 ? TimeUtil.dayStart(minTs) : 0L;
            this.maxDay = maxTs > 0 ? TimeUtil.dayStart(maxTs) : 0L;
            long s = selected > 0 ? TimeUtil.dayStart(selected) : TimeUtil.dayStart();
            this.selDay = clampDay(s);
            this.today = TimeUtil.dayStart();
            view.clear();
            view.setTimeInMillis(this.selDay);
            pageYear = view.get(Calendar.YEAR) / 12 * 12;
        }

        private long clampDay(long day) {
            long d = day;
            if (minDay > 0 && d < minDay) {
                d = minDay;
            }
            if (maxDay > 0 && d > maxDay) {
                d = maxDay;
            }
            return d;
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

            LinearLayout head = Ui.hbox(act);
            head.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams hlp2 = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(46));
            hlp2.topMargin = Theme.dp(6);
            box.addView(head, hlp2);

            FrameLayout prev = arrow(R.drawable.ic_left);
            prev.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    shift(-1);
                }
            });
            head.addView(prev, new LinearLayout.LayoutParams(Theme.dp(46), Theme.dp(46)));

            mid = Ui.tvM(act, "", 17f, Theme.text);
            mid.setGravity(Gravity.CENTER);
            mid.setClickable(true);
            mid.setBackground(Theme.round(Theme.card2, 10f));
            mid.setPadding(Theme.dp(10), Theme.dp(6), Theme.dp(10), Theme.dp(6));
            mid.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchMode();
                }
            });
            Ui.press(mid);
            head.addView(mid, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            FrameLayout next = arrow(R.drawable.ic_right);
            next.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    shift(1);
                }
            });
            head.addView(next, new LinearLayout.LayoutParams(Theme.dp(46), Theme.dp(46)));

            weekRow = Ui.hbox(act);
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(26));
            wlp.topMargin = Theme.dp(8);
            box.addView(weekRow, wlp);
            String[] week = {"一", "二", "三", "四", "五", "六", "日"};
            for (int i = 0; i < 7; i++) {
                TextView w = Ui.tv(act, week[i], 11.5f, Theme.text3);
                w.setGravity(Gravity.CENTER);
                weekRow.addView(w, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            }

            grid = Ui.vbox(act);
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            glp.topMargin = Theme.dp(4);
            box.addView(grid, glp);

            TextView cancel = Ui.textButton(act, "取消");
            cancel.setTextColor(Theme.text2);
            LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(40));
            clp2.topMargin = Theme.dp(6);
            box.addView(cancel, clp2);
            cancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    act.closeOverlay();
                }
            });

            render();
            act.showSheet(box);
        }

        private FrameLayout arrow(int res) {
            FrameLayout box = new FrameLayout(act);
            box.setClickable(true);
            ImageView iv = new ImageView(act);
            iv.setImageResource(res);
            iv.setColorFilter(Theme.text2);
            box.addView(iv, new FrameLayout.LayoutParams(Theme.dp(19), Theme.dp(19), Gravity.CENTER));
            Ui.press(box);
            return box;
        }

        private void switchMode() {
            if (mode == MODE_DAY) {
                mode = MODE_MONTH;
            } else if (mode == MODE_MONTH) {
                mode = MODE_YEAR;
                pageYear = Math.max(MIN_YEAR, view.get(Calendar.YEAR) / 12 * 12);
            } else {
                mode = MODE_DAY;
            }
            render();
        }

        private void shift(int dir) {
            if (mode == MODE_DAY) {
                view.add(Calendar.MONTH, dir);
                if (view.get(Calendar.YEAR) < MIN_YEAR) {
                    view.add(Calendar.YEAR, MIN_YEAR - view.get(Calendar.YEAR));
                } else if (view.get(Calendar.YEAR) > MAX_YEAR) {
                    view.add(Calendar.YEAR, MAX_YEAR - view.get(Calendar.YEAR));
                }
            } else if (mode == MODE_MONTH) {
                view.add(Calendar.YEAR, dir);
                if (view.get(Calendar.YEAR) < MIN_YEAR) {
                    view.set(Calendar.YEAR, MIN_YEAR);
                } else if (view.get(Calendar.YEAR) > MAX_YEAR) {
                    view.set(Calendar.YEAR, MAX_YEAR);
                }
            } else {
                int y = pageYear + dir * 12;
                if (y < MIN_YEAR) {
                    y = MIN_YEAR;
                }
                if (y > MAX_YEAR - 11) {
                    y = MAX_YEAR - 11;
                }
                pageYear = y;
            }
            render();
        }

        private void render() {
            grid.removeAllViews();
            weekRow.setVisibility(mode == MODE_DAY ? View.VISIBLE : View.GONE);
            int y = view.get(Calendar.YEAR);
            int m = view.get(Calendar.MONTH) + 1;
            if (mode == MODE_DAY) {
                mid.setText(y + "年" + m + "月");
                renderDays();
            } else if (mode == MODE_MONTH) {
                mid.setText(y + "年");
                renderMonths();
            } else {
                mid.setText(pageYear + " – " + (pageYear + 11));
                renderYears();
            }
        }

        private void renderDays() {
            int y = view.get(Calendar.YEAR);
            int m = view.get(Calendar.MONTH) + 1;
            if (y < MIN_YEAR || y > MAX_YEAR) {
                return;
            }
            Calendar first = Calendar.getInstance();
            first.setTimeInMillis(TimeUtil.monthStart(y, m));
            int lead = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            int total = first.getActualMaximum(Calendar.DAY_OF_MONTH);
            for (int r = 0; r < 6; r++) {
                LinearLayout row = Ui.hbox(act);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(44)));
                for (int c = 0; c < 7; c++) {
                    int day = r * 7 + c - lead + 1;
                    if (day < 1 || day > total) {
                        row.addView(new View(act), new LinearLayout.LayoutParams(0,
                                ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                        continue;
                    }
                    Calendar d = (Calendar) first.clone();
                    d.add(Calendar.DAY_OF_MONTH, day - 1);
                    long ts = TimeUtil.dayStart(d.getTimeInMillis());
                    row.addView(dayCell(day, ts), new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                }
                grid.addView(row);
            }
        }

        private View dayCell(int day, final long ts) {
            boolean enabled = (minDay == 0 || ts >= minDay) && (maxDay == 0 || ts <= maxDay);
            boolean selected = ts == selDay;
            boolean isToday = ts == today;
            FrameLayout cell = new FrameLayout(act);
            TextView t = Ui.tvM(act, String.valueOf(day), 15f,
                    selected ? 0xFFFFFFFF
                            : (enabled ? (isToday ? Theme.accent : Theme.text)
                            : Theme.alpha(Theme.text3, 0.42f)));
            t.setGravity(Gravity.CENTER);
            if (selected) {
                t.setBackground(Theme.circle(Theme.accent));
            }
            cell.addView(t, new FrameLayout.LayoutParams(Theme.dp(34), Theme.dp(34), Gravity.CENTER));
            if (enabled) {
                cell.setClickable(true);
                cell.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pick(ts);
                    }
                });
                Ui.press(cell);
            }
            return cell;
        }

        private void renderMonths() {
            int y = view.get(Calendar.YEAR);
            int curMonth = view.get(Calendar.MONTH) + 1;
            int selMonth = TimeUtil.month(selDay);
            for (int r = 0; r < 4; r++) {
                LinearLayout row = Ui.hbox(act);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(52)));
                for (int c = 0; c < 3; c++) {
                    final int m = r * 3 + c + 1;
                    boolean enabled = monthEnabled(y, m);
                    boolean selected = y == TimeUtil.year(selDay) && m == selMonth;
                    TextView t = Ui.tvM(act, m + "月", 15f,
                            selected ? Theme.accent
                                    : (enabled ? Theme.text : Theme.alpha(Theme.text3, 0.42f)));
                    t.setGravity(Gravity.CENTER);
                    if (selected) {
                        t.setBackground(Theme.round(Theme.accentSoft, 12f));
                    }
                    FrameLayout cell = new FrameLayout(act);
                    cell.addView(t, new FrameLayout.LayoutParams(
                            Theme.dp(76), Theme.dp(38), Gravity.CENTER));
                    if (enabled) {
                        cell.setClickable(true);
                        cell.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                view.set(Calendar.MONTH, m - 1);
                                view.set(Calendar.DAY_OF_MONTH, 1);
                                mode = MODE_DAY;
                                render();
                            }
                        });
                        Ui.press(cell);
                    }
                    row.addView(cell, new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                }
                grid.addView(row);
            }
        }

        private boolean monthEnabled(int y, int m) {
            long start = TimeUtil.monthStart(y, m);
            long end = TimeUtil.monthEnd(y, m) - DAY_MS;
            if (maxDay > 0 && start > maxDay) {
                return false;
            }
            return minDay == 0 || end >= minDay;
        }

        private void renderYears() {
            int selYear = TimeUtil.year(selDay);
            for (int r = 0; r < 4; r++) {
                LinearLayout row = Ui.hbox(act);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(52)));
                for (int c = 0; c < 3; c++) {
                    final int y = pageYear + r * 3 + c;
                    boolean enabled = yearEnabled(y);
                    boolean selected = y == selYear;
                    TextView t = Ui.tvM(act, String.valueOf(y), 15f,
                            selected ? Theme.accent
                                    : (enabled ? Theme.text : Theme.alpha(Theme.text3, 0.42f)));
                    t.setGravity(Gravity.CENTER);
                    if (selected) {
                        t.setBackground(Theme.round(Theme.accentSoft, 12f));
                    }
                    FrameLayout cell = new FrameLayout(act);
                    cell.addView(t, new FrameLayout.LayoutParams(
                            Theme.dp(86), Theme.dp(38), Gravity.CENTER));
                    if (enabled) {
                        cell.setClickable(true);
                        cell.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                view.set(Calendar.YEAR, y);
                                view.set(Calendar.DAY_OF_MONTH, 1);
                                mode = MODE_MONTH;
                                render();
                            }
                        });
                        Ui.press(cell);
                    }
                    row.addView(cell, new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                }
                grid.addView(row);
            }
        }

        private boolean yearEnabled(int y) {
            if (y < MIN_YEAR || y > MAX_YEAR) {
                return false;
            }
            if (maxDay > 0 && TimeUtil.yearStart(y) > maxDay) {
                return false;
            }
            return minDay == 0 || TimeUtil.yearEnd(y) > minDay;
        }

        private void pick(long dayStart) {
            act.closeOverlay();
            cb.onPick(dayStart);
        }
    }
}
