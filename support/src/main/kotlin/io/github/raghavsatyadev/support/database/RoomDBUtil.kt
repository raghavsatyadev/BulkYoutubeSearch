package io.github.raghavsatyadev.support.database

import androidx.room3.Room
import io.github.raghavsatyadev.appkit.database.EncryptedDatabaseDriver
import io.github.raghavsatyadev.support.BuildConfig
import io.github.raghavsatyadev.support.Constants
import io.github.raghavsatyadev.support.core.CoreApp
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetailDataUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object RoomDBUtil {
  @Volatile private var database: AppDatabase? = null

  @Synchronized
  fun getDatabase(): AppDatabase {
    if (database == null) {
      val dbFile = CoreApp.instance.getDatabasePath(Constants.DB.NAME)
      // Builds up to 0.0.8 kept the found songs here unencrypted; the driver moves them across.
      val plainFile = CoreApp.instance.getDatabasePath(Constants.DB.PLAIN_NAME)
      val builder =
        Room.databaseBuilder<AppDatabase>(CoreApp.instance, name = dbFile.absolutePath)
          .addMigrations(*MigrationUtil.migrations)
          .setDriver(EncryptedDatabaseDriver(CoreApp.instance, plainFile))
          .setQueryCoroutineContext(Dispatchers.IO)
      if (BuildConfig.DEBUG) {
        builder.fallbackToDestructiveMigration(true)
      }
      database = builder.build()
    }
    return database!!
  }

  fun deleteAll() {
    CoreApp.instance.launch { SongDetailDataUtil.getInstance().deleteAll() }
  }
}
