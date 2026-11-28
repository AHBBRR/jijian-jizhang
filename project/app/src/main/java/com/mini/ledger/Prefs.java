package com.mini.ledger;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

/** 轻量设置存储：主题、福利卡统计开关、三档预算等，全部落在应用私有目录。 */
public final class Prefs {

    public static final int THEME_FOLLOW = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    /** 预算的三档：年 / 月 / 每 N 天，可以各设各的；年、月的起始日也能改。 */
    public static final int BUDGET_YEAR = 0;
    public static final int BUDGET_MONTH = 1;
    public static final int BUDGET_DAYS = 2;

    private static final String K_YEAR = "budget_year_amount";
    private static final String K_MONTH = "budget_month_amount";
    private static final String K_DAYS_AMOUNT = "budget_days_amount";
    private static final String K_DAYS_N = "budget_days";
    private static final String K_DAYS_START = "budget_days_start";
    // v1.1.6：年 / 月预算也可以自选起始日（年 = 几月几日，月 = 每月几号）
    private static final String K_YEAR_START_M = "budget_year_start_month";
    private static final String K_YEAR_START_D = "budget_year_start_day";
    private static final String K_MONTH_START_D = "budget_month_start_day";

    // v1.1.4 及之前的单一预算键，仅用于一次性迁移
    private static final String OLD_AMOUNT = "budget_amount";
    private static final String OLD_TYPE = "budget_type";
    private static final String OLD_START = "budget_start";
    private static final String OLD_DAYS = "budget_days";
    private static final String K_MIGRATED = "budget_split_migrated";

    private static SharedPreferences sp;

    private Prefs() {
    }

    public static void init(Context c) {
        if (sp == null) {
            sp = c.getApplicationContext().getSharedPreferences("ledger", Context.MODE_PRIVATE);
            migrateBudget();
        }
    }

    /**
     * v1.1.5：预算从「一档 + 周期类型」拆成「年 / 月 / 每 N 天」三档。
     * 老数据按原类型放进对应的一档，其余两档留空，升级后金额不变、行为不变。
     */
    private static void migrateBudget() {
        if (sp == null || !sp.contains(OLD_AMOUNT)) {
            return;
        }
        if (!sp.getBoolean(K_MIGRATED, false)) {
            long amount = sp.getLong(OLD_AMOUNT, 0L);
            long start = sp.getLong(OLD_START, 0L);
            int type = sp.getInt(OLD_TYPE, 0);
            int days = Math.max(1, Math.min(366, sp.getInt(OLD_DAYS, 30)));
            SharedPreferences.Editor e = sp.edit();
            if (amount > 0) {
                if (type == 1) {
                    e.putLong(K_MONTH, amount);
                    // 老版本「按月」的起算日 = 每月几号，接着用
                    if (start > 0) {
                        e.putInt(K_MONTH_START_D, Math.max(1, Math.min(31, dayOf(start))));
                    }
                } else if (type == 2) {
                    e.putLong(K_YEAR, amount);
                    if (start > 0) {
                        e.putInt(K_YEAR_START_M, monthOf(start));
                        e.putInt(K_YEAR_START_D, dayOf(start));
                    }
                } else {
                    e.putLong(K_DAYS_AMOUNT, amount);
                    e.putInt(K_DAYS_N, days);
                    e.putLong(K_DAYS_START, start > 0 ? start : TimeUtil.dayStart());
                }
            }
            e.putBoolean(K_MIGRATED, true);
            // 注意：budget_days 现在是「每 N 天」的 N，不能一起删掉
            e.remove(OLD_AMOUNT).remove(OLD_TYPE).remove(OLD_START);
            e.apply();
        }
    }

    public static int themeMode() {
        return sp.getInt("theme", THEME_FOLLOW);
    }

    public static void setThemeMode(int mode) {
        sp.edit().putInt("theme", mode).apply();
    }

    public static final int STATS_NORMAL = 0;
    public static final int STATS_ADVANCED = 1;

    public static int statsMode() {
        return sp.getInt("stats_mode", STATS_NORMAL);
    }

    public static void setStatsMode(int mode) {
        sp.edit().putInt("stats_mode", mode).apply();
    }

    // ---------------- 预算：三档并存 ----------------

    private static String amountKey(int kind) {
        if (kind == BUDGET_YEAR) {
            return K_YEAR;
        }
        if (kind == BUDGET_MONTH) {
            return K_MONTH;
        }
        return K_DAYS_AMOUNT;
    }

    public static long budgetAmount(int kind) {
        return Math.max(0L, sp.getLong(amountKey(kind), 0L));
    }

    /** 传 0 表示清除这一档。 */
    public static void setBudgetAmount(int kind, long amount) {
        SharedPreferences.Editor e = sp.edit();
        if (amount > 0) {
            e.putLong(amountKey(kind), amount);
        } else {
            e.remove(amountKey(kind));
        }
        e.apply();
    }

    /** 「每 N 天」的 N，默认 30（v1.1.2 之前固定 30 天）。 */
    public static int budgetDays() {
        return Math.max(1, Math.min(366, sp.getInt(K_DAYS_N, 30)));
    }

    public static void setBudgetDays(int n) {
        sp.edit().putInt(K_DAYS_N, Math.max(1, Math.min(366, n))).apply();
    }

    /** 「每 N 天」周期的起算日，0 表示还没设过（按今天起算）。 */
    public static long budgetDaysStart() {
        return sp.getLong(K_DAYS_START, 0L);
    }

    public static void setBudgetDaysStart(long ts) {
        sp.edit().putLong(K_DAYS_START, Math.max(0L, ts)).apply();
    }

    private static int monthOf(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return c.get(Calendar.MONTH) + 1;
    }

    private static int dayOf(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return c.get(Calendar.DAY_OF_MONTH);
    }

    // ---------------- 年 / 月预算的起始日 ----------------

    /** 年预算从每年几月开始（1–12），默认 1 = 自然年。 */
    public static int budgetYearStartMonth() {
        return Math.max(1, Math.min(12, sp.getInt(K_YEAR_START_M, 1)));
    }

    /** 年预算从每月几号开始（1–31），大月之外按当月最后一天算。 */
    public static int budgetYearStartDay() {
        // 2 月留到 29 日（闰年也能对上），其余按当月上限
        int max = TimeUtil.daysInMonth(2024, budgetYearStartMonth());
        return Math.max(1, Math.min(max, sp.getInt(K_YEAR_START_D, 1)));
    }

    public static void setBudgetYearStart(int month1, int day) {
        int m = Math.max(1, Math.min(12, month1));
        int max = TimeUtil.daysInMonth(2024, m);
        sp.edit()
                .putInt(K_YEAR_START_M, m)
                .putInt(K_YEAR_START_D, Math.max(1, Math.min(max, day)))
                .apply();
    }

    /** 月预算从每月几号开始（1–31），默认 1 = 自然月。 */
    public static int budgetMonthStartDay() {
        return Math.max(1, Math.min(31, sp.getInt(K_MONTH_START_D, 1)));
    }

    public static void setBudgetMonthStartDay(int day) {
        sp.edit().putInt(K_MONTH_START_D, Math.max(1, Math.min(31, day))).apply();
    }

    /** 年预算是否还是「自然年」（1 月 1 日起算）。 */
    public static boolean yearStartNatural() {
        return budgetYearStartMonth() == 1 && budgetYearStartDay() == 1;
    }

    /** 月预算是否还是「自然月」（1 日起算）。 */
    public static boolean monthStartNatural() {
        return budgetMonthStartDay() == 1;
    }

    public static boolean anyBudget() {
        return budgetAmount(BUDGET_YEAR) > 0 || budgetAmount(BUDGET_MONTH) > 0
                || budgetAmount(BUDGET_DAYS) > 0;
    }

    public static void clearBudgets() {
        sp.edit().remove(K_YEAR).remove(K_MONTH).remove(K_DAYS_AMOUNT).apply();
    }

    public static boolean cardInStats() {
        return sp.getBoolean("card_stats", false);
    }

    public static void setCardInStats(boolean v) {
        sp.edit().putBoolean("card_stats", v).apply();
    }
}
