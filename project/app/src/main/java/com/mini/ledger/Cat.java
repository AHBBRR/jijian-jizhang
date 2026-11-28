package com.mini.ledger;

public class Cat {
    public long id;
    public int kind;        // 0 支出 1 收入
    public String name;
    public String icon;
    public int color;
    public int sort;
    /** 联动预算：这类收入（退款等）回补到预算，只对收入分类有意义。 */
    public boolean link;

    public Cat() {
    }

    public Cat(int kind, String name, String icon, int color) {
        this.kind = kind;
        this.name = name;
        this.icon = icon;
        this.color = color;
    }
}
