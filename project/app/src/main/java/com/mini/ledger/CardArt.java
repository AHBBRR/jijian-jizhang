package com.mini.ledger;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 福利卡卡面：按类型给出的柔和渐变 + 大号余额 + 右下角有效期。 */
public final class CardArt {

    /** 到期前多少天开始标红提醒。 */
    public static final int SOON_DAYS = 31;

    private static final java.text.SimpleDateFormat EXP = new java.text.SimpleDateFormat(
            "yyyy年M月d日", java.util.Locale.CHINA);

    private CardArt() {
    }

    /** 距离到期还有多少天（负数为已过期）；长期返回 Integer.MAX_VALUE。 */
    public static int daysToExpire(long expire) {
        if (expire <= 0) {
            return Integer.MAX_VALUE;
        }
        long diff = TimeUtil.dayStart(expire) - TimeUtil.dayStart();
        return (int) Math.round(diff / 86400000.0);
    }

    public static boolean soon(long expire) {
        return expire > 0 && daysToExpire(expire) <= SOON_DAYS;
    }

    /** 卡面 / 详情用的一句话：长期 / 2027年3月1日（· 即将过期 / · 已过期）。 */
    public static String expiryText(long expire) {
        if (expire <= 0) {
            return "长期";
        }
        String d = EXP.format(new java.util.Date(TimeUtil.dayStart(expire)));
        int days = daysToExpire(expire);
        if (days < 0) {
            return d + " · 已过期";
        }
        if (days <= SOON_DAYS) {
            return d + " · 即将过期";
        }
        return d;
    }

    public static int[] colors(String type) {
        if ("餐卡".equals(type)) {
            return new int[]{0xFFE8A05C, 0xFFDC8442};
        }
        if ("购物卡".equals(type)) {
            return new int[]{0xFFE88AA6, 0xFFD16F8E};
        }
        if ("交通卡".equals(type)) {
            return new int[]{0xFF6E9BE8, 0xFF5379CE};
        }
        return new int[]{0xFF7FB98A, 0xFF5E9E6F};
    }

    public static View build(Context c, Card card, int heightDp) {
        int[] cs = colors(card.type);
        FrameLayout box = new FrameLayout(c);
        box.setBackground(Theme.gradientRound(cs[0], cs[1], 20f));
        box.setClipChildren(true);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Theme.dp(heightDp)));

        View c1 = new View(c);
        c1.setBackground(Theme.circle(0x14FFFFFF));
        FrameLayout.LayoutParams l1 = new FrameLayout.LayoutParams(Theme.dp(150), Theme.dp(150));
        l1.gravity = Gravity.TOP | Gravity.END;
        l1.rightMargin = Theme.dp(-46);
        l1.topMargin = Theme.dp(-52);
        box.addView(c1, l1);

        View c2 = new View(c);
        c2.setBackground(Theme.circle(0x0FFFFFFF));
        FrameLayout.LayoutParams l2 = new FrameLayout.LayoutParams(Theme.dp(96), Theme.dp(96));
        l2.gravity = Gravity.BOTTOM | Gravity.START;
        l2.leftMargin = Theme.dp(-30);
        l2.bottomMargin = Theme.dp(-34);
        box.addView(c2, l2);

        LinearLayout col = Ui.vbox(c);
        col.setPadding(Theme.dp(18), Theme.dp(16), Theme.dp(18), Theme.dp(16));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        box.addView(col, clp);

        TextView name = Ui.tvM(c, card.name, 16f, 0xF2FFFFFF);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(name);

        View flex = new View(c);
        col.addView(flex, new LinearLayout.LayoutParams(1, 0, 1f));

        TextView bal = Ui.tvM(c, Money.yuan(card.balance), (heightDp > 100 ? 30f : 26f), 0xFFFFFFFF);
        bal.setLetterSpacing(-0.02f);
        col.addView(bal);

        // 右下角：有效期。「长期」或具体日期；一个月内到期 / 已过期标红
        boolean soon = soon(card.expire);
        TextView exp = Ui.tv(c, expiryText(card.expire), 10.5f, soon ? 0xFFC62828 : 0xE6FFFFFF);
        exp.setSingleLine(true);
        exp.setGravity(Gravity.END);
        exp.setBackground(Theme.round(soon ? 0xF2FFECEC : 0x26FFFFFF, 8f));
        exp.setPadding(Theme.dp(8), Theme.dp(3), Theme.dp(8), Theme.dp(3));
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        elp.topMargin = Theme.dp(6);
        elp.gravity = Gravity.END;
        col.addView(exp, elp);

        if (card.type != null && card.type.length() > 0) {
            TextView tag = Ui.tv(c, card.type, 10.5f, 0xF2FFFFFF);
            tag.setBackground(Theme.round(0x2EFFFFFF, 8f));
            tag.setPadding(Theme.dp(8), Theme.dp(3), Theme.dp(8), Theme.dp(3));
            FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            tlp.gravity = Gravity.TOP | Gravity.END;
            tlp.topMargin = Theme.dp(16);
            tlp.rightMargin = Theme.dp(16);
            box.addView(tag, tlp);
        }
        return box;
    }
}
