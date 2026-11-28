package com.mini.ledger;

/** 测试辅助：Robolectric 每个用例会重建应用环境，静态单例需要清掉。 */
final class TestReset {

    private TestReset() {
    }

    static void run() {
        try {
            java.lang.reflect.Field f = Db.class.getDeclaredField("inst");
            f.setAccessible(true);
            f.set(null, null);
            java.lang.reflect.Field p = Prefs.class.getDeclaredField("sp");
            p.setAccessible(true);
            p.set(null, null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
