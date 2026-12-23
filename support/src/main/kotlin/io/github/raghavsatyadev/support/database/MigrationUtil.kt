package io.github.raghavsatyadev.support.database

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import io.github.raghavsatyadev.support.Constants

object MigrationUtil {

  private val MIGRATION_1_2: Migration =
    object : Migration(1, 2) {
      override suspend fun migrate(connection: SQLiteConnection) {}
    }

  /** Adds the release date. Without it the destructive fallback would wipe every found song. */
  private val MIGRATION_2_3: Migration =
    object : Migration(2, 3) {
      override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
          "ALTER TABLE `${Constants.DB.Tables.SONG_DETAIL_TABLE}` ADD COLUMN " +
            "`${Constants.DB.Tables.SONG_DETAIL_PUBLISHED_AT}` TEXT NOT NULL DEFAULT ''"
        )
      }
    }

  /** Adds the table of song reviews; the found songs stay as they are. */
  private val MIGRATION_3_4: Migration =
    object : Migration(3, 4) {
      override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
          "CREATE TABLE IF NOT EXISTS `${Constants.DB.Tables.SONG_REVIEW_TABLE}` (" +
            "`oldTitle` TEXT NOT NULL, `link` TEXT NOT NULL, `verdict` TEXT NOT NULL, " +
            "`reviewedAt` INTEGER NOT NULL, `localPath` TEXT NOT NULL, PRIMARY KEY(`oldTitle`))"
        )
      }
    }

  /** Tracks consecutive empty searches so the daily worker stops retrying dead queries. */
  private val MIGRATION_4_5: Migration =
    object : Migration(4, 5) {
      override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
          "ALTER TABLE `${Constants.DB.Tables.SONG_DETAIL_TABLE}` ADD COLUMN " +
            "`${Constants.DB.Tables.SONG_DETAIL_EMPTY_SEARCH_COUNT}` INTEGER NOT NULL DEFAULT 0"
        )
      }
    }

  val migrations: Array<Migration>
    get() = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
}
