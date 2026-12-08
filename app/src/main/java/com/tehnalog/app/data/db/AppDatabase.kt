package com.tehnalog.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Client::class, WorkOrder::class, OrderPhoto::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun clientDao(): ClientDao
    abstract fun orderDao(): OrderDao
    abstract fun photoDao(): PhotoDao

    companion object {
        private const val DB_NAME = "tehnalog.db"

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
                // Kod budućih izmjena šeme dodati Migration objekte umjesto brisanja podataka.
                .build()
    }
}
