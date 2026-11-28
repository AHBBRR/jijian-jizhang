package com.mini.ledger;

import android.app.Application;

public class App extends Application {

    private static App inst;

    @Override
    public void onCreate() {
        super.onCreate();
        inst = this;
        Prefs.init(this);
        Theme.apply(this);
    }

    public static App get() {
        return inst;
    }
}
