package com.mini.ledger;

public class Rec {
    public long id;
    public long amount;
    public int kind;       // 0 支出 1 收入
    public long catId;
    public String note;
    public long ts;

    // 展示用冗余字段
    public String catName;
    public String icon;
    public int color;
}
