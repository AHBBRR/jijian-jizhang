package com.mini.ledger;

public class Card {
    public long id;
    public String name;
    public long balance;
    public String type;
    public String note;
    public long created;
    /** 到期日（当天 0 点）；0 表示长期有效。 */
    public long expire;
}
