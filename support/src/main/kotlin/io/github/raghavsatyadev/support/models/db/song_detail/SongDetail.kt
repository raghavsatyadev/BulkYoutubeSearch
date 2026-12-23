package io.github.raghavsatyadev.support.models.db.song_detail

import android.os.Parcelable
import androidx.annotation.Keep
import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.raghavsatyadev.support.Constants.DB.Tables
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Keep
@Parcelize
@Serializable
@Entity(
  tableName = Tables.SONG_DETAIL_TABLE,
  indices = [Index(value = [Tables.SONG_DETAIL_LINK, Tables.SONG_DETAIL_OLD_TITLE], unique = true)],
)
data class SongDetail(
  @Transient
  @SerialName(Tables.SONG_DETAIL_ID)
  @ColumnInfo(Tables.SONG_DETAIL_ID)
  @PrimaryKey(autoGenerate = true)
  var id: Int = 0,
  var artist: String = "",
  var thumbnailHigh: String = "",
  var thumbnailLow: String = "",
  var title: String = "",
  var description: String = "",
  @SerialName(Tables.SONG_DETAIL_LINK) @ColumnInfo(Tables.SONG_DETAIL_LINK) var link: String = "",
  /** When YouTube says the video was published (ISO-8601); empty until known. */
  @ColumnInfo(Tables.SONG_DETAIL_PUBLISHED_AT, defaultValue = "''") var publishedAt: String = "",
  @SerialName(Tables.SONG_DETAIL_OLD_TITLE)
  @ColumnInfo(Tables.SONG_DETAIL_OLD_TITLE)
  var oldTitle: String,
  /**
   * Consecutive searches that returned no videos; daily retries stop at
   * [Constants.DB.MAX_EMPTY_SEARCHES].
   */
  @ColumnInfo(Tables.SONG_DETAIL_EMPTY_SEARCH_COUNT, defaultValue = "0")
  var emptySearchCount: Int = 0,
) : Parcelable
