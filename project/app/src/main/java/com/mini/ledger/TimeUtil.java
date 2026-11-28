package com.mini.ledger;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class TimeUtil {

    private static final String[] WEEK = {"周日", "周一", "周二", "周三", "周四", "周五", "周六"};

    private TimeUtil() {
    }

    public static long dayStart(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long dayStart() {
        return dayStart(System.currentTimeMillis());
    }

    public static long dayEnd(long ts) {
        return dayStart(ts) + 24L * 3600 * 1000;
    }

    public static long monthStart(int year, int month1) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month1 - 1, 1, 0, 0, 0);
        return c.getTimeInMillis();
    }

    public static long monthEnd(int year, int month1) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month1 - 1, 1, 0, 0, 0);
        c.add(Calendar.MONTH, 1);
        return c.getTimeInMillis();
    }

    public static long yearStart(int year) {
        return monthStart(year, 1);
    }

    public static long yearEnd(int year) {
        return monthStart(year + 1, 1);
    }

    /** 某年某月的天数。 */
    public static int daysInMonth(int year, int month1) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, Math.max(1, Math.min(12, month1)) - 1, 1, 0, 0, 0);
        return c.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    /**
     * 预算周期的锚点：某年某月某日的 0 点，日超出当月天数时按当月最后一天算
     * （比如「每月 31 日」在 2 月就是 2 月 28 / 29 日）。
     */
    public static long anchor(int year, int month1, int day) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, Math.max(1, Math.min(12, month1)) - 1, 1, 0, 0, 0);
        int max = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        c.set(Calendar.DAY_OF_MONTH, Math.max(1, Math.min(day, max)));
        return c.getTimeInMillis();
    }

    public static int year(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return c.get(Calendar.YEAR);
    }

    public static int month(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return c.get(Calendar.MONTH) + 1;
    }

    public static String hhmm(long ts) {
        return new SimpleDateFormat("HH:mm", Locale.CHINA).format(new Date(ts));
    }

    public static String dateTime(long ts) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date(ts));
    }

    public static String dateCn(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return (c.get(Calendar.MONTH) + 1) + "月" + c.get(Calendar.DAY_OF_MONTH) + "日 " + WEEK[c.get(Calendar.DAY_OF_WEEK) - 1];
    }

    public static String stamp() {
        return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(new Date());
    }
}
