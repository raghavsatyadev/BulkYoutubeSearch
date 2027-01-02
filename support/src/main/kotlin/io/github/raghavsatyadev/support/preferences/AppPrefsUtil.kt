package io.github.raghavsatyadev.support.preferences

import io.github.raghavsatyadev.support.core.CoreApp
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toJsonString
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toKotlinObject
import io.github.raghavsatyadev.support.models.general.APIKeyDetail
import io.github.raghavsatyadev.support.preferences.AppPrefsExtensions.getPrefs
import io.github.raghavsatyadev.support.preferences.AppPrefsExtensions.savePref
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object AppPrefsUtil {
  private val keysMutex = Mutex()
  private val YOUTUBE_QUOTA_ZONE: ZoneId = ZoneId.of("America/Los_Angeles")

  /**
   * Returns the epoch millis of the next midnight in Pacific time (`America/Los_Angeles`) after
   * [exhaustedAtMillis], which is when YouTube Data API daily quotas reset.
   */
  fun nextQuotaResetMillis(exhaustedAtMillis: Long): Long {
    if (exhaustedAtMillis <= 0L) return 0L
    val zoned = Instant.ofEpochMilli(exhaustedAtMillis).atZone(YOUTUBE_QUOTA_ZONE)
    return zoned
      .toLocalDate()
      .plusDays(1)
      .atStartOfDay(YOUTUBE_QUOTA_ZONE)
      .toInstant()
      .toEpochMilli()
  }

  /** True while a key exhausted at [expiry] is still before the next Pacific midnight reset. */
  fun isKeyQuotaExhausted(expiry: Long, nowMillis: Long = System.currentTimeMillis()): Boolean =
    expiry > 0L && nowMillis < nextQuotaResetMillis(expiry)

  suspend fun saveKeyDetail(currentKeyDetails: APIKeyDetail, currentMilliSecond: Long) {
    keysMutex.withLock {
      // Only update an existing key; never re-add a key the user deleted concurrently.
      val apiKeyDetails = getAllKeyDetails()
      val keyDetail = apiKeyDetails.find { it.key == currentKeyDetails.key } ?: return@withLock
      keyDetail.expiry = currentMilliSecond
      writeAllKeyDetails(apiKeyDetails)
    }
  }

  private suspend fun writeAllKeyDetails(apiKeyDetails: ArrayList<APIKeyDetail>) {
    apiKeyDetails.sortBy { it.expiry }
    val encrypted = ApiKeyCrypto.encrypt(apiKeyDetails.toJsonString())
    CoreApp.instance.savePref(Keys.API_KEY_DETAILS, encrypted)
    CoreApp.instance.savePref(Keys.BUILT_IN_KEYS_SEEDED, true)
  }

  fun getKeyDetails(): Flow<ArrayList<APIKeyDetail>> {
    return CoreApp.instance.getPrefs(Keys.API_KEY_DETAILS, "[]").map { decodeStoredKeys(it) }
  }

  suspend fun addKeyDetail(appName: String, key: String) {
    val trimmedKey = key.trim()
    if (trimmedKey.isEmpty()) return
    keysMutex.withLock {
      val apiKeyDetails = getAllKeyDetails()
      val idx = apiKeyDetails.indexOfFirst { it.key == trimmedKey }
      if (idx >= 0) {
        val existing = apiKeyDetails[idx]
        apiKeyDetails[idx] = existing.copy(appName = appName.trim().ifEmpty { existing.appName })
      } else {
        apiKeyDetails.add(APIKeyDetail(appName.trim(), trimmedKey, 0L))
      }
      writeAllKeyDetails(apiKeyDetails)
    }
  }

  suspend fun deleteKeyDetail(key: String) {
    keysMutex.withLock {
      val apiKeyDetails = getAllKeyDetails()
      apiKeyDetails.removeAll { it.key == key }
      writeAllKeyDetails(apiKeyDetails)
    }
  }

  /**
   * Stores [builtIn] keys only once before keys have ever been seeded or saved, and returns the
   * ones added. Stored keys that ran out of quota keep their cool-down, and deleted ones stay
   * deleted even if the user removes every key.
   */
  suspend fun seedBuiltInKeys(builtIn: List<APIKeyDetail>): ArrayList<APIKeyDetail> {
    return keysMutex.withLock {
      val alreadySeeded = CoreApp.instance.getPrefs(Keys.BUILT_IN_KEYS_SEEDED, false).first()
      if (alreadySeeded) return@withLock ArrayList()
      if (getAllKeyDetails().isNotEmpty()) {
        CoreApp.instance.savePref(Keys.BUILT_IN_KEYS_SEEDED, true)
        return@withLock ArrayList()
      }
      if (builtIn.isEmpty()) return@withLock ArrayList()
      writeAllKeyDetails(ArrayList(builtIn))
      ArrayList(builtIn)
    }
  }

  /** Replaces the stored key list while keeping known quota cool-downs, under the shared lock. */
  suspend fun replaceKeyDetails(parsed: List<Pair<String, String>>) {
    keysMutex.withLock {
      val known = getAllKeyDetails().associateBy { it.key }
      val updated =
        parsed.mapTo(ArrayList()) { (name, key) ->
          APIKeyDetail(name, key, known[key]?.expiry ?: 0L)
        }
      writeAllKeyDetails(updated)
    }
  }

  private suspend fun getAllKeyDetails(): ArrayList<APIKeyDetail> {
    val raw = CoreApp.instance.getPrefs(Keys.API_KEY_DETAILS, "[]").first()
    val decoded = decodeStoredKeys(raw)
    // Upgrade legacy plaintext DataStore entries to Android Keystore ciphertext in place.
    if (raw.isNotBlank() && raw != "[]" && !ApiKeyCrypto.isEncrypted(raw) && decoded.isNotEmpty()) {
      CoreApp.instance.savePref(Keys.API_KEY_DETAILS, ApiKeyCrypto.encrypt(decoded.toJsonString()))
    }
    return decoded
  }

  private fun decodeStoredKeys(raw: String): ArrayList<APIKeyDetail> = runCatching {
    ApiKeyCrypto.decryptOrPlain(raw).toKotlinObject<ArrayList<APIKeyDetail>>()
  }
    .getOrElse { ArrayList() }

  suspend fun getNonExpiredKeyDetails(): ArrayList<APIKeyDetail> {
    val now = System.currentTimeMillis()
    val allKeys = keysMutex.withLock { getAllKeyDetails() }
    return allKeys.filter { !isKeyQuotaExhausted(it.expiry, now) }.toCollection(ArrayList())
  }

  suspend fun saveLastSearchStopReason(reasonName: String) {
    CoreApp.instance.savePref(Keys.LAST_SEARCH_STOP_REASON, reasonName)
  }

  fun getLastSearchStopReason(): Flow<String> {
    return CoreApp.instance.getPrefs(Keys.LAST_SEARCH_STOP_REASON, "")
  }

  object Keys {
    const val API_KEY_DETAILS = "api_key_details"

    /** True once built-in keys were seeded or an existing install already had saved keys. */
    const val BUILT_IN_KEYS_SEEDED = "built_in_keys_seeded"

    /** Stop reason name recorded by the latest finished search (one-time or periodic). */
    const val LAST_SEARCH_STOP_REASON = "last_search_stop_reason"

    /** The folder of local videos picked for the review, as a persisted tree URI. */
    const val REVIEW_FOLDER_URI = "review_folder_uri"
  }
}
