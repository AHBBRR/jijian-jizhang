package com.mini.ledger;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * 预算：年 / 月 / 每 N 天三档，可以只设一档，也可以都设。
 * <p>三档都能自选起始日：年预算「每年几月几日」、月预算「每月几号」，没动过就是自然年 / 自然月。
 * 每 N 天按用户自己选的起算日滚动；遇到小月，起始日按当月最后一天算（如「每月 31 日」在 2 月即月末）。
 * <p>「已用」= 区间支出 − 该区间内「联动预算」的收入（退款等），所以退款多了已用可以是负数，
 * 剩余也就可能超过 100%。
 */
public final class Budget {

    public static final int YEAR = 0;
    public static final int MONTH = 1;
    public static final int DAYS = 2;

    private static final long DAY_MS = 86400000L;

    private Budget() {
    }

    public static long amount(int kind) {
        return Prefs.budgetAmount(kind);
    }

    public static boolean active(int kind) {
        return Prefs.budgetAmount(kind) > 0;
    }

    public static boolean any() {
        return Prefs.anyBudget();
    }

    public static int days() {
        return Prefs.budgetDays();
    }

    /** 返回当前周期的 {开始, 结束}（左闭右开）。 */
    public static long[] period(int kind, long now) {
        if (kind == YEAR) {
            int m = Prefs.budgetYearStartMonth();
            int d = Prefs.budgetYearStartDay();
            int y = TimeUtil.year(now);
            long cur = TimeUtil.anchor(y, m, d);
            if (now >= cur) {
                return new long[]{cur, TimeUtil.anchor(y + 1, m, d)};
            }
            return new long[]{TimeUtil.anchor(y - 1, m, d), cur};
        }
        if (kind == MONTH) {
            int d = Prefs.budgetMonthStartDay();
            int y = TimeUtil.year(now);
            int m = TimeUtil.month(now);
            long cur = TimeUtil.anchor(y, m, d);
            if (now >= cur) {
                return new long[]{cur, shiftedAnchor(y, m, 1, d)};
            }
            return new long[]{shiftedAnchor(y, m, -1, d), cur};
        }
        long start = Prefs.budgetDaysStart();
        if (start <= 0) {
            start = TimeUtil.dayStart(now);
        }
        return dayCycle(start, now, days());
    }

    /** 相邻月份的同一「几号」锚点，跨年自动进位。 */
    private static long shiftedAnchor(int year, int month1, int delta, int day) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month1 - 1, 1, 0, 0, 0);
        c.add(Calendar.MONTH, delta);
        return TimeUtil.anchor(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, day);
    }

    private static long[] dayCycle(long start, long now, int n) {
        long span = Math.max(1, n) * DAY_MS;
        long k = (now - start) / span;
        if (k < 0) {
            k = 0;
        }
        long cs = start + k * span;
        return new long[]{cs, cs + span};
    }

    /**
     * 区间内「已用」：支出 − 联动预算的收入（可选把福利卡消费算进来）。
     * 结果可能为负（退款多于本期支出），调用方不要当成异常。
     */
    public static long spent(long start, long end, boolean withCard) {
        long sum = Db.get().sum(0, start, end) - Db.get().linkedIncome(start, end);
        if (withCard) {
            for (Txn t : Db.get().txnsBetween(start, end, true)) {
                sum += -t.delta;
            }
        }
        return sum;
    }

    /** 周期还剩几天（含今天，至少 1 天）。 */
    public static int daysLeft(long cycleEnd, long now) {
        long left = cycleEnd - now;
        if (left <= 0) {
            return 1;
        }
        return (int) Math.max(1, Math.ceil(left / (double) DAY_MS));
    }

    public static String label(int kind) {
        if (kind == YEAR) {
            return "年预算";
        }
        if (kind == MONTH) {
            return "月预算";
        }
        return days() + " 天预算";
    }

    /** 周期显示：短周期「M月d日 - M月d日」，长周期带年份。 */
    public static String cycleLabel(long start, long end) {
        SimpleDateFormat md = new SimpleDateFormat("M月d日", Locale.CHINA);
        SimpleDateFormat ymd = new SimpleDateFormat("yyyy年M月d日", Locale.CHINA);
        boolean longSpan = (end - start) > 100 * DAY_MS;
        SimpleDateFormat f = longSpan ? ymd : md;
        return f.format(new java.util.Date(start)) + " - " + f.format(new java.util.Date(end - 1));
    }

    /** 一句话说明补足规则，用于预算卡与设置面板。 */
    public static String rule(int kind) {
        return rule(kind, Prefs.budgetYearStartMonth(), Prefs.budgetYearStartDay(),
                Prefs.budgetMonthStartDay(), days(), Prefs.budgetDaysStart());
    }

    /** 面板里的草稿还没保存时，用这版按草稿值算文案。 */
    public static String rule(int kind, int yearMonth, int yearDay, int monthDay,
                              int n, long daysStart) {
        if (kind == YEAR) {
            if (yearMonth == 1 && yearDay == 1) {
                return "自然年：每年 1 月 1 日自动补足";
            }
            String s = "每年 " + yearMonth + " 月 " + yearDay + " 日自动补足";
            if (yearMonth == 2 && yearDay == 29) {
                s += "（平年按 2 月 28 日）";
            }
            return s;
        }
        if (kind == MONTH) {
            if (monthDay == 1) {
                return "自然月：每月 1 日自动补足";
            }
            String s = "每月 " + monthDay + " 日自动补足";
            if (monthDay >= 29) {
                s += "（小月按最后一天）";
            }
            return s;
        }
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(daysStart > 0 ? daysStart : TimeUtil.dayStart());
        return "每 " + Math.max(1, n) + " 天补足一次（从 " + (c.get(Calendar.MONTH) + 1) + "月"
                + c.get(Calendar.DAY_OF_MONTH) + "日 起算）";
    }

    /** 起始日的一行文案，用于设置面板每个区块右侧的小按钮。 */
    public static String startText(int kind) {
        return startText(kind, Prefs.budgetYearStartMonth(), Prefs.budgetYearStartDay(),
                Prefs.budgetMonthStartDay(), Prefs.budgetDaysStart());
    }

    public static String startText(int kind, int yearMonth, int yearDay, int monthDay,
                                   long daysStart) {
        if (kind == YEAR) {
            return "每年 " + yearMonth + " 月 " + yearDay + " 日";
        }
        if (kind == MONTH) {
            return "每月 " + monthDay + " 日";
        }
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(daysStart > 0 ? daysStart : TimeUtil.dayStart());
        return "从 " + (c.get(Calendar.MONTH) + 1) + "月" + c.get(Calendar.DAY_OF_MONTH) + "日 起算";
    }

    /** 剩余天数说明：年 / 月 / N 天各自说人话，起始日挪过就改说「本期」。 */
    public static String leftText(int kind, long cycleEnd, long now) {
        int left = daysLeft(cycleEnd, now);
        if (kind == YEAR) {
            return (Prefs.yearStartNatural() ? "今年还剩 " : "本期还剩 ") + left + " 天";
        }
        if (kind == MONTH) {
            return (Prefs.monthStartNatural() ? "本月还剩 " : "本期还剩 ") + left + " 天";
        }
        return "本期还剩 " + left + " 天";
    }
}
