package com.mini.ledger;

/** 分类图标 key 到矢量线性图标的映射，自定义分类时也从这里挑选。 */
public final class Icons {

    public static final String[] ALL = {
            "food", "transport", "shopping", "home", "fun", "medical", "daily", "other",
            "salary", "gift", "finance", "parttime", "refund", "card", "wallet", "tag", "heart", "notebook"
    };

    private Icons() {
    }

    public static int res(String key) {
        if (key == null) {
            return R.drawable.ic_other;
        }
        switch (key) {
            case "food": return R.drawable.ic_food;
            case "transport": return R.drawable.ic_transport;
            case "shopping": return R.drawable.ic_shopping;
            case "home": return R.drawable.ic_home;
            case "fun": return R.drawable.ic_fun;
            case "medical": return R.drawable.ic_medical;
            case "daily": return R.drawable.ic_daily;
            case "salary": return R.drawable.ic_salary;
            case "gift": return R.drawable.ic_gift;
            case "finance": return R.drawable.ic_finance;
            case "parttime": return R.drawable.ic_parttime;
            case "refund": return R.drawable.ic_refund;
            case "card": return R.drawable.ic_card;
            case "wallet": return R.drawable.ic_wallet;
            case "tag": return R.drawable.ic_tag;
            case "heart": return R.drawable.ic_heart;
            case "notebook": return R.drawable.ic_notebook;
            case "other":
            default: return R.drawable.ic_other;
        }
    }

    /** 与分类图标配套的柔和配色。 */
    public static final int[] PALETTE = {
            0xFFE9A15C, 0xFF6E9BE8, 0xFFE88AA6, 0xFF7FB98A, 0xFFA48BE0,
            0xFF5FB8B0, 0xFFD9B75E, 0xFF9AA0AE, 0xFFE2796F, 0xFF8C8CE8
    };
}
