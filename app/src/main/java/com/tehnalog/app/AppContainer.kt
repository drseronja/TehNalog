package com.tehnalog.app

import android.content.Context
import com.tehnalog.app.data.BackupManager
import com.tehnalog.app.data.PhotoStore
import com.tehnalog.app.data.Repository
import com.tehnalog.app.data.SettingsStore
import com.tehnalog.app.data.db.AppDatabase

/** Ručni "dependency injection" – jedna instanca svega za cijelu aplikaciju. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase = AppDatabase.build(appContext)
    val photoStore = PhotoStore(appContext)
    val repository = Repository(database, photoStore)
    val backupManager = BackupManager(appContext, database, photoStore)
    val settings = SettingsStore(appContext)
}
