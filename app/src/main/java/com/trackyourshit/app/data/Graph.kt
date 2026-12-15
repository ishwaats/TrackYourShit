package com.trackyourshit.app.data

import android.content.Context

/** Tiny service locator: one database and one settings store for the whole app. */
object Graph {
    lateinit var db: AppDatabase
        private set
    lateinit var prefs: Prefs
        private set

    fun init(ctx: Context) {
        db = AppDatabase.build(ctx)
        prefs = Prefs(ctx)
    }
}
