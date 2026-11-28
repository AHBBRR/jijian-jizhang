package com.mini.ledger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 统计计算：全部在本地内存中完成，福利卡消费是否计入由设置开关决定。 */
public final class Stats {

    public static final long CARD_CAT = -1L;

    public static class Slice {
        public long catId;
        public String name;
        public String icon;
        public int color;
        public long sum;
        public int count;
        public boolean card;
    }

    public static class Result {
        public long expense;
        public long income;
        public long cardExpense;
        public int cardCount;
        public final List<Slice> slices = new ArrayList<>();

        public long balance() {
            return income - expense;
        }
    }

    private Stats() {
    }

    public static Result range(long start, long end, boolean withCard) {
        Result r = new Result();
        List<Rec> recs = Db.get().recsBetween(start, end);
        Map<Long, Slice> map = new HashMap<>();
        for (Rec rec : recs) {
            if (rec.kind == 0) {
                r.expense += rec.amount;
                Slice s = map.get(rec.catId);
                if (s == null) {
                    s = new Slice();
                    s.catId = rec.catId;
                    s.name = rec.catName;
                    s.icon = rec.icon;
                    s.color = rec.color;
                    map.put(rec.catId, s);
                }
                s.sum += rec.amount;
                s.count++;
            } else {
                r.income += rec.amount;
            }
        }
        if (withCard) {
            List<Txn> outs = Db.get().txnsBetween(start, end, true);
            long sum = 0;
            for (Txn t : outs) {
                sum += -t.delta;
            }
            if (sum > 0) {
                Slice s = new Slice();
                s.catId = CARD_CAT;
                s.name = "福利卡消费";
                s.icon = "card";
                s.color = 0xFF8E8E93;
                s.sum = sum;
                s.count = outs.size();
                s.card = true;
                map.put(CARD_CAT, s);
                r.cardExpense = sum;
                r.cardCount = outs.size();
                r.expense += sum;
            }
        }
        r.slices.addAll(map.values());
        Collections.sort(r.slices, new Comparator<Slice>() {
            @Override
            public int compare(Slice a, Slice b) {
                return Long.compare(b.sum, a.sum);
            }
        });
        return r;
    }

    public static Result month(int year, int month1, boolean withCard) {
        return range(TimeUtil.monthStart(year, month1), TimeUtil.monthEnd(year, month1), withCard);
    }

    /** 高级统计用的洞察数据：环比、峰值、构成特征。 */
    public static class Insight {
        public long prevExpense;
        public int count;
        public long maxRec;
        public String maxRecName = "";
        public long maxRecTs;
        public long maxDay;
        public long maxDayTs;
        public long weekend;
        public long weekday;
        public String topName = "";
        public int topCount;
    }

    /** 统计区间内的洞察；prevExpense 取等长的上一段区间。 */
    public static Insight insight(long start, long end, boolean withCard) {
        Insight in = new Insight();
        long span = Math.max(86400000L, end - start);
        in.prevExpense = range(start - span, start, withCard).expense;

        Map<Long, Integer> counts = new HashMap<>();
        Map<Long, String> names = new HashMap<>();
        Map<Long, Long> days = new HashMap<>();
        for (Rec r : Db.get().recsBetween(start, end)) {
            if (r.kind != 0) {
                continue;
            }
            in.count++;
            if (r.amount > in.maxRec) {
                in.maxRec = r.amount;
                in.maxRecName = r.catName;
                in.maxRecTs = r.ts;
            }
            Integer c = counts.get(r.catId);
            counts.put(r.catId, c == null ? 1 : c + 1);
            names.put(r.catId, r.catName);

            long day = TimeUtil.dayStart(r.ts);
            Long sum = days.get(day);
            days.put(day, (sum == null ? 0 : sum) + r.amount);

            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.setTimeInMillis(r.ts);
            int dow = cal.get(java.util.Calendar.DAY_OF_WEEK);
            if (dow == java.util.Calendar.SATURDAY || dow == java.util.Calendar.SUNDAY) {
                in.weekend += r.amount;
            } else {
                in.weekday += r.amount;
            }
        }
        for (Map.Entry<Long, Long> e : days.entrySet()) {
            if (e.getValue() > in.maxDay) {
                in.maxDay = e.getValue();
                in.maxDayTs = e.getKey();
            }
        }
        for (Map.Entry<Long, Integer> e : counts.entrySet()) {
            if (e.getValue() > in.topCount) {
                in.topCount = e.getValue();
                in.topName = names.get(e.getKey());
            }
        }
        return in;
    }

    /** 下标 1..31，返回当月每日支出。 */
    public static long[] dailyExpense(int year, int month1, boolean withCard) {
        long[] out = new long[32];
        long start = TimeUtil.monthStart(year, month1);
        long end = TimeUtil.monthEnd(year, month1);
        for (Rec r : Db.get().recsBetween(start, end)) {
            if (r.kind == 0) {
                java.util.Calendar c = java.util.Calendar.getInstance();
                c.setTimeInMillis(r.ts);
                out[c.get(java.util.Calendar.DAY_OF_MONTH)] += r.amount;
            }
        }
        if (withCard) {
            for (Txn t : Db.get().txnsBetween(start, end, true)) {
                java.util.Calendar c = java.util.Calendar.getInstance();
                c.setTimeInMillis(t.ts);
                out[c.get(java.util.Calendar.DAY_OF_MONTH)] += -t.delta;
            }
        }
        return out;
    }
}
