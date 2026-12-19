package io.github.raghavsatyadev.support.preferences

import io.github.raghavsatyadev.support.core.CoreApp
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toJsonString
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toKotlinObject
import io.github.raghavsatyadev.support.models.general.APIKeyDetail
import io.github.raghavsatyadev.support.preferences.AppPrefsExtensions.getPrefs
import io.github.raghavsatyadev.support.preferences.AppPrefsExtensions.savePref
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

object AppPrefsUtil {
  suspend fun saveKeyDetail(currentKeyDetails: APIKeyDetail, currentMilliSecond: Long) {
    // Start from every stored key, so keys in cool-down (and user-added keys) are kept.
    val apiKeyDetails = getAllKeyDetails()
    val keyDetail = apiKeyDetails.find { it.key == currentKeyDetails.key }
    keyDetail?.expiry = currentMilliSecond
    saveAllKeyDetail(apiKeyDetails)
  }

  suspend fun saveAllKeyDetail(apiKeyDetails: ArrayList<APIKeyDetail>) {
    apiKeyDetails.sortBy { it.expiry }
    CoreApp.instance.savePref(Keys.API_KEY_DETAILS, apiKeyDetails.toJsonString())
  }

  fun getKeyDetails(): Flow<ArrayList<APIKeyDetail>> {
    return CoreApp.instance.getPrefs(Keys.API_KEY_DETAILS, "[]").map { it.toKotlinObject() }
  }

  suspend fun addKeyDetail(appName: String, key: String) {
    val trimmedKey = key.trim()
    if (trimmedKey.isEmpty()) return
    val apiKeyDetails = getAllKeyDetails()
    val idx = apiKeyDetails.indexOfFirst { it.key == trimmedKey }
    if (idx >= 0) {
      val existing = apiKeyDetails[idx]
      apiKeyDetails[idx] = existing.copy(appName = appName.trim().ifEmpty { existing.appName })
    } else {
      apiKeyDetails.add(APIKeyDetail(appName.trim(), trimmedKey, 0L))
    }
    saveAllKeyDetail(apiKeyDetails)
  }

  suspend fun deleteKeyDetail(key: String) {
    val apiKeyDetails = getAllKeyDetails()
    apiKeyDetails.removeAll { it.key == key }
    saveAllKeyDetail(apiKeyDetails)
  }

  private suspend fun getAllKeyDetails(): ArrayList<APIKeyDetail> {
    return CoreApp.instance.getPrefs(Keys.API_KEY_DETAILS, "[]").first().toKotlinObject()
  }

  suspend fun getNonExpiredKeyDetails(): ArrayList<APIKeyDetail> {
    val hours24 = 1000 * 60 * 60 * 24
    val differenceTime = System.currentTimeMillis() - hours24
    val allKeys = getAllKeyDetails()

    val filteredAPIKeys = allKeys.filter { it.expiry < differenceTime }.toCollection(ArrayList())
    return filteredAPIKeys
  }

  object Keys {
    const val API_KEY_DETAILS = "api_key_details"

    /** The folder of local videos picked for the review, as a persisted tree URI. */
    const val REVIEW_FOLDER_URI = "review_folder_uri"
  }
}
