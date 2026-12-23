package io.github.raghavsatyadev.support.models.db.song_detail

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.RawQuery
import androidx.room3.RoomRawQuery
import androidx.room3.Transaction
import io.github.raghavsatyadev.support.Constants
import io.github.raghavsatyadev.support.database.BaseDao
import io.github.raghavsatyadev.support.database.BaseDataUtil
import io.github.raghavsatyadev.support.database.RoomDBUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class SongDetailDataUtil : BaseDataUtil<SongDetail, SongDetailDataUtil.SongDetailDao>() {
  companion object {
    @Volatile private var instance: SongDetailDataUtil? = null

    @Synchronized
    fun getInstance(): SongDetailDataUtil {
      if (instance == null) instance = SongDetailDataUtil()
      return instance!!
    }
  }

  override fun getDao(): SongDetailDao {
    return RoomDBUtil.getDatabase().songDetailDao()
  }

  override fun getTableName(): String {
    return Constants.DB.Tables.SONG_DETAIL_TABLE
  }

  override fun getPrimaryKey(): String {
    return Constants.DB.Tables.SONG_DETAIL_ID
  }

  fun getAllSortedLive(
    retrievalMode: SongRetrievalMode = SongRetrievalMode.FOUND
  ): Flow<ArrayList<SongDetail>> {
    val foundQueryPart = buildLinkFilter(retrievalMode)
    val selectQueryPart = "SELECT * FROM `${getTableName()}`"
    val orderQueryPart = " ORDER BY `${buildOrderByPart(retrievalMode)}` COLLATE NOCASE"
    val query = RoomRawQuery("$selectQueryPart$foundQueryPart$orderQueryPart")
    return getDao().getAllLive(query).map { it as ArrayList<SongDetail> }
  }

  private fun buildOrderByPart(retrievalMode: SongRetrievalMode): String {
    return when (retrievalMode) {
      SongRetrievalMode.FOUND -> "title"
      SongRetrievalMode.NOT_FOUND,
      SongRetrievalMode.STOPPED,
      SongRetrievalMode.ALL -> Constants.DB.Tables.SONG_DETAIL_OLD_TITLE
    }
  }

  private fun buildLinkFilter(retrievalMode: SongRetrievalMode): String {
    val emptyCol = Constants.DB.Tables.SONG_DETAIL_EMPTY_SEARCH_COUNT
    return when (retrievalMode) {
      SongRetrievalMode.FOUND -> " WHERE `link` != ''"
      SongRetrievalMode.NOT_FOUND ->
        " WHERE `link` == '' AND `$emptyCol` < ${Constants.DB.MAX_EMPTY_SEARCHES}"
      SongRetrievalMode.STOPPED ->
        " WHERE `link` == '' AND `$emptyCol` >= ${Constants.DB.MAX_EMPTY_SEARCHES}"
      SongRetrievalMode.ALL -> ""
    }
  }

  suspend fun getAllSorted(
    retrievalMode: SongRetrievalMode = SongRetrievalMode.FOUND
  ): ArrayList<SongDetail> {
    return getAllSortedLive(retrievalMode).first()
  }

  suspend fun upsert(songDetails: ArrayList<SongDetail>) {
    getDao().upsert(songDetails)
  }

  suspend fun incrementEmptySearchCount(id: Int) {
    getDao().incrementEmptySearchCount(id)
  }

  suspend fun resetStoppedEmptySearchCounts() {
    getDao().resetStoppedEmptySearchCounts()
  }

  /** Resets empty-search counts for specific unlinked titles so re-submitted songs search again. */
  suspend fun resetEmptySearchCounts(oldTitles: List<String>) {
    if (oldTitles.isEmpty()) return
    oldTitles.chunked(500).forEach { chunk -> getDao().resetEmptySearchCounts(chunk) }
  }

  fun getCountLive(retrievalMode: SongRetrievalMode = SongRetrievalMode.FOUND): Flow<Long> {
    return getDao()
      .getCountLive(
        RoomRawQuery(
          "SELECT COUNT(`link`) FROM `${getTableName()}`${
                    buildLinkFilter(
                        retrievalMode
                    )
                }"
        )
      )
  }

  @Dao
  interface SongDetailDao : BaseDao<SongDetail> {
    @Transaction
    suspend fun upsert(songDetails: ArrayList<SongDetail>) {
      songDetails.forEach { songDetail ->
        val existingSongDetail = getItemByOldTitle(songDetail.oldTitle)
        if (existingSongDetail != null) {
          songDetail.id = existingSongDetail.id
          // An import without dates must not erase dates already fetched.
          if (songDetail.publishedAt.isEmpty())
            songDetail.publishedAt = existingSongDetail.publishedAt
          if (songDetail.link.isNotEmpty()) {
            songDetail.emptySearchCount = 0
            update(songDetail)
          }
        } else {
          insertIgnore(songDetail)
        }
      }
    }

    @Query(
      "SELECT * FROM ${Constants.DB.Tables.SONG_DETAIL_TABLE} WHERE ${Constants.DB.Tables.SONG_DETAIL_OLD_TITLE} = :oldTitle LIMIT 1"
    )
    suspend fun getItemByOldTitle(oldTitle: String): SongDetail?

    @RawQuery(observedEntities = [SongDetail::class])
    fun getAllLive(query: RoomRawQuery): Flow<List<SongDetail>>

    @Query(
      "UPDATE ${Constants.DB.Tables.SONG_DETAIL_TABLE} " +
        "SET ${Constants.DB.Tables.SONG_DETAIL_EMPTY_SEARCH_COUNT} = " +
        "${Constants.DB.Tables.SONG_DETAIL_EMPTY_SEARCH_COUNT} + 1 " +
        "WHERE ${Constants.DB.Tables.SONG_DETAIL_ID} = :id"
    )
    suspend fun incrementEmptySearchCount(id: Int)

    @Query(
      "UPDATE ${Constants.DB.Tables.SONG_DETAIL_TABLE} " +
        "SET ${Constants.DB.Tables.SONG_DETAIL_EMPTY_SEARCH_COUNT} = 0 " +
        "WHERE ${Constants.DB.Tables.SONG_DETAIL_LINK} = '' " +
        "AND ${Constants.DB.Tables.SONG_DETAIL_EMPTY_SEARCH_COUNT} >= :threshold"
    )
    suspend fun resetStoppedEmptySearchCounts(threshold: Int = Constants.DB.MAX_EMPTY_SEARCHES)

    @Query(
      "UPDATE ${Constants.DB.Tables.SONG_DETAIL_TABLE} " +
        "SET ${Constants.DB.Tables.SONG_DETAIL_EMPTY_SEARCH_COUNT} = 0 " +
        "WHERE ${Constants.DB.Tables.SONG_DETAIL_LINK} = '' " +
        "AND ${Constants.DB.Tables.SONG_DETAIL_OLD_TITLE} IN (:oldTitles)"
    )
    suspend fun resetEmptySearchCounts(oldTitles: List<String>)

    @RawQuery(observedEntities = [SongDetail::class])
    fun getCountLive(query: RoomRawQuery): Flow<Long>
  }
}

enum class SongRetrievalMode {
  FOUND,
  NOT_FOUND,
  STOPPED,
  ALL,
}
