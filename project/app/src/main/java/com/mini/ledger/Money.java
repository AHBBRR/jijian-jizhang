package com.mini.ledger;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** 金额一律以「分」为单位存取，避免浮点误差。 */
public final class Money {

    private Money() {
    }

    public static String plain(long cents) {
        long a = Math.abs(cents);
        String s = String.format(Locale.US, "%d.%02d", a / 100, a % 100);
        return cents < 0 ? "-" + s : s;
    }

    public static String fmt(long cents) {
        long a = Math.abs(cents);
        String s = String.format(Locale.US, "%,d.%02d", a / 100, a % 100);
        return cents < 0 ? "-" + s : s;
    }

    public static String yuan(long cents) {
        return "¥" + fmt(cents);
    }

    public static String signed(long cents) {
        return (cents >= 0 ? "+" : "-") + "¥" + fmt(Math.abs(cents));
    }

    /** 返回 -1 表示输入不合法。 */
    public static long parse(String raw) {
        if (raw == null) {
            return -1;
        }
        String t = raw.trim().replace(",", "").replace("¥", "").replace("。", ".");
        if (t.length() == 0 || t.equals(".") || t.equals("-")) {
            return -1;
        }
        try {
            BigDecimal d = new BigDecimal(t);
            if (d.scale() > 2) {
                d = d.setScale(2, RoundingMode.HALF_UP);
            }
            return d.movePointRight(2).longValueExact();
        } catch (Exception e) {
            return -1;
        }
    }
}
