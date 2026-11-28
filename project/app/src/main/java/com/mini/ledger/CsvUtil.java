package com.mini.ledger;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 单文件 CSV 全量备份：分类 / 卡类型 / 福利卡 / 流水 一起导出，导入时整体覆盖。 */
public final class CsvUtil {

    private static final String[] HEAD = {"类型", "时间", "名称", "金额", "备注", "附加", "颜色", "附加2"};
    private static final SimpleDateFormat FMT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA);
    private static final SimpleDateFormat DAY_FMT = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);

    private CsvUtil() {
    }

    public static String exportText() {
        StringBuilder sb = new StringBuilder(8192);
        sb.append('\uFEFF');
        sb.append(row(HEAD)).append("\r\n");
        Db db = Db.get();

        for (int kind = 0; kind <= 1; kind++) {
            for (Cat c : db.cats(kind)) {
                sb.append(row(new String[]{"分类", "", c.name, "0", c.icon,
                        kind == 0 ? "支出" : "收入", hex(c.color),
                        kind == 1 ? (c.link ? "联动预算" : "不联动") : ""})).append("\r\n");
            }
        }
        for (String t : db.cardTypes()) {
            sb.append(row(new String[]{"卡类型", "", t, "0", "", "", "", ""})).append("\r\n");
        }
        for (Card c : db.cards()) {
            long delta = 0;
            for (Txn t : db.txns(c.id)) {
                delta += t.delta;
            }
            long initial = c.balance - delta;
            sb.append(row(new String[]{"福利卡", FMT.format(new Date(c.created)), c.name,
                    Money.plain(initial), nvl(c.note), nvl(c.type), "",
                    c.expire > 0 ? DAY_FMT.format(new Date(c.expire)) : "长期"})).append("\r\n");
        }
        for (Rec r : db.recsBetween(0, Long.MAX_VALUE)) {
            sb.append(row(new String[]{r.kind == 0 ? "支出" : "收入",
                    FMT.format(new Date(r.ts)), r.catName, Money.plain(r.amount),
                    nvl(r.note), "", "", ""})).append("\r\n");
        }
        for (Txn t : db.txnsBetween(0, Long.MAX_VALUE, false)) {
            sb.append(row(new String[]{t.delta < 0 ? "卡消费" : "卡充值",
                    FMT.format(new Date(t.ts)), nvl(t.cardName), Money.plain(Math.abs(t.delta)),
                    nvl(t.note), "", "", ""})).append("\r\n");
        }
        return sb.toString();
    }

    /** 返回 {记账条数, 卡流水条数}。 */
    public static int[] importText(String text) {
        List<String[]> rows = parse(text);
        Db db = Db.get();
        db.clearAll();
        int catCount = 0;

        for (String[] r : rows) {
            String type = cell(r, 0);
            if (type == null) {
                continue;
            }
            if ("分类".equals(type)) {
                int kind = "收入".equals(cell(r, 5)) ? 1 : 0;
                String name = cell(r, 2);
                if (name == null || name.length() == 0) {
                    continue;
                }
                if (db.catIdByName(kind, name) >= 0) {
                    continue;
                }
                String icon = nvl(cell(r, 4));
                int color = parseColor(cell(r, 6), Icons.PALETTE[catCount % Icons.PALETTE.length]);
                String flag = cell(r, 7).trim();
                boolean link;
                if ("联动预算".equals(flag)) {
                    link = true;
                } else if ("不联动".equals(flag)) {
                    link = false;
                } else {
                    // 老备份没有第 8 列：收入分类里的「退款」按默认联动处理
                    link = kind == 1 && "退款".equals(name);
                }
                db.addCat(kind, name, icon.length() == 0 ? "other" : icon, color, link);
                catCount++;
            } else if ("卡类型".equals(type)) {
                String name = cell(r, 2);
                if (name != null && name.length() > 0 && !db.cardTypes().contains(name)) {
                    db.addCardType(name);
                }
            } else if ("福利卡".equals(type)) {
                String name = cell(r, 2);
                if (name == null || name.length() == 0) {
                    continue;
                }
                long bal = Money.parse(nvl(cell(r, 3)));
                db.addCard(name, Math.max(0, bal), nvl(cell(r, 5)), nvl(cell(r, 4)),
                        parseDay(cell(r, 7)));
            }
        }

        if (catCount == 0) {
            db.seedIfEmpty();
        }

        int recs = 0;
        int txns = 0;
        for (String[] r : rows) {
            String type = cell(r, 0);
            if (type == null) {
                continue;
            }
            if ("支出".equals(type) || "收入".equals(type)) {
                int kind = "收入".equals(type) ? 1 : 0;
                String catName = cell(r, 2);
                if (catName == null || catName.length() == 0) {
                    continue;
                }
                long catId = db.catIdByName(kind, catName);
                if (catId < 0) {
                    catId = db.addCat(kind, catName, "other", Icons.PALETTE[0]);
                }
                long amount = Money.parse(cell(r, 3));
                if (amount <= 0) {
                    continue;
                }
                db.addRec(amount, kind, catId, nvl(cell(r, 4)), parseTs(cell(r, 1)));
                recs++;
            } else if ("卡消费".equals(type) || "卡充值".equals(type)) {
                String cardName = cell(r, 2);
                if (cardName == null || cardName.length() == 0) {
                    continue;
                }
                long cardId = db.cardIdByName(cardName);
                if (cardId < 0) {
                    db.addCard(cardName, 0, "其他", "");
                    cardId = db.cardIdByName(cardName);
                }
                long amount = Money.parse(cell(r, 3));
                if (amount <= 0) {
                    continue;
                }
                long delta = "卡消费".equals(type) ? -amount : amount;
                db.addTxn(cardId, delta, nvl(cell(r, 4)), parseTs(cell(r, 1)));
                txns++;
            }
        }
        return new int[]{recs, txns};
    }

    // ---------------- 内部工具 ----------------

    private static String row(String[] cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(quote(cells[i]));
        }
        return sb.toString();
    }

    private static String quote(String s) {
        if (s == null) {
            return "";
        }
        boolean need = s.indexOf(',') >= 0 || s.indexOf('"') >= 0
                || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0;
        if (!need) {
            return s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private static List<String[]> parse(String text) {
        List<String[]> rows = new ArrayList<>();
        if (text == null) {
            return rows;
        }
        if (text.length() > 0 && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        List<String> cur = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (quoted) {
                if (ch == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    field.append(ch);
                }
            } else if (ch == '"') {
                quoted = true;
            } else if (ch == ',') {
                cur.add(field.toString());
                field.setLength(0);
            } else if (ch == '\n') {
                cur.add(field.toString());
                field.setLength(0);
                rows.add(cur.toArray(new String[0]));
                cur.clear();
            } else if (ch != '\r') {
                field.append(ch);
            }
        }
        if (field.length() > 0 || !cur.isEmpty()) {
            cur.add(field.toString());
            rows.add(cur.toArray(new String[0]));
        }
        if (!rows.isEmpty()) {
            String[] first = rows.get(0);
            if (first.length > 0 && "类型".equals(first[0])) {
                rows.remove(0);
            }
        }
        return rows;
    }

    private static String cell(String[] r, int i) {
        return i < r.length ? r[i] : "";
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }

    private static String hex(int color) {
        return String.format(Locale.US, "#%08X", color);
    }

    private static int parseColor(String s, int fallback) {
        if (s == null || s.length() != 9 || s.charAt(0) != '#') {
            return fallback;
        }
        try {
            return (int) Long.parseLong(s.substring(1), 16);
        } catch (Exception e) {
            return fallback;
        }
    }

    /** 到期日：yyyy-MM-dd；空或「长期」都按 0（长期）处理。 */
    private static long parseDay(String s) {
        if (s == null || s.trim().length() < 8 || "长期".equals(s.trim())) {
            return 0L;
        }
        try {
            Date d = DAY_FMT.parse(s.trim());
            return d == null ? 0L : TimeUtil.dayStart(d.getTime());
        } catch (ParseException e) {
            return 0L;
        }
    }

    private static long parseTs(String s) {        if (s == null || s.length() == 0) {
            return System.currentTimeMillis();
        }
        try {
            Date d = FMT.parse(s);
            return d == null ? System.currentTimeMillis() : d.getTime();
        } catch (ParseException e) {
            return System.currentTimeMillis();
        }
    }
}
