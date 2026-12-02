package io.github.raghavsatyadev.support.preferences

import android.content.Context
import io.github.raghavsatyadev.support.models.general.APIKeyDetail
import io.github.raghavsatyadev.support.preferences.AppPrefsExtensions.getPrefs
import io.github.raghavsatyadev.support.preferences.AppPrefsExtensions.savePref
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/**
 * Every user setting as one JSON document, so an AI agent can read or set all of them at once. The
 * format is published as `docs/settings.schema.json`; see `docs/agent-settings.md`.
 *
 * Import applies only the fields present and checks each one: a bad field is reported and skipped,
 * the rest still apply. Unknown keys are reported as ignored.
 */
class SettingsTransfer(private val context: Context) {

  suspend fun exportJson(): String {
    val keys = AppPrefsUtil.getKeyDetails().first()
    val folder = context.getPrefs(AppPrefsUtil.Keys.REVIEW_FOLDER_URI, "").first()
    return JSONObject()
      .put("\$schema", SCHEMA_URL)
      .put("schemaVersion", SCHEMA_VERSION)
      .put("app", APP_ID)
      .put(
        "apiKeys",
        JSONArray(keys.map { JSONObject().put("appName", it.appName).put("key", it.key) }),
      )
      .put("reviewFolderUri", folder.ifEmpty { null } ?: JSONObject.NULL)
      .toString(2)
  }

  /** Applies [text] and returns the result document as JSON. */
  suspend fun importJson(text: String): String {
    val applied = mutableListOf<String>()
    val errors = mutableListOf<String>()
    val root =
      try {
        JSONObject(text)
      } catch (e: Exception) {
        return result(listOf(), listOf(), listOf("Not a valid settings file: ${e.message}"))
      }
    val ignored = root.keys().asSequence().filter { it !in KNOWN_KEYS }.toList()
    val app = root.optString("app", APP_ID)
    if (app != APP_ID) return result(listOf(), ignored, listOf("This file is for \"$app\""))

    if (root.has("apiKeys")) {
      val parsed = parseKeys(root.opt("apiKeys"))
      if (parsed == null) {
        errors +=
          "apiKeys: must be a list of {\"appName\": \"...\", \"key\": \"...\"} with non-empty values"
      } else {
        // Keep the quota cool-down of keys that were already known.
        val known = AppPrefsUtil.getKeyDetails().first().associateBy { it.key }
        AppPrefsUtil.saveAllKeyDetail(
          parsed.mapTo(ArrayList()) { (name, key) ->
            APIKeyDetail(name, key, known[key]?.expiry ?: 0L)
          }
        )
        applied += "apiKeys"
      }
    }
    if (root.has("reviewFolderUri")) {
      val uri = root.opt("reviewFolderUri")
      val granted = context.contentResolver.persistedUriPermissions.map { it.uri.toString() }
      when {
        uri == JSONObject.NULL || uri == "" -> {
          context.savePref(AppPrefsUtil.Keys.REVIEW_FOLDER_URI, "")
          applied += "reviewFolderUri"
        }
        uri is String && uri in granted -> {
          context.savePref(AppPrefsUtil.Keys.REVIEW_FOLDER_URI, uri)
          applied += "reviewFolderUri"
        }
        else ->
          errors +=
            "reviewFolderUri: only null or a folder the app was already granted can be set; pick a new folder in the Review screen"
      }
    }
    return result(applied, ignored, errors)
  }

  private fun parseKeys(value: Any?): List<Pair<String, String>>? {
    val array = value as? JSONArray ?: return null
    return (0 until array.length()).map { i ->
      val item = array.optJSONObject(i) ?: return null
      val name = item.optString("appName").trim()
      val key = item.optString("key").trim()
      if (name.isEmpty() || key.isEmpty()) return null
      name to key
    }
  }

  private fun result(applied: List<String>, ignored: List<String>, errors: List<String>) =
    JSONObject()
      .put("ok", errors.isEmpty())
      .put("applied", JSONArray(applied))
      .put("ignored", JSONArray(ignored))
      .put("errors", JSONArray(errors))
      .toString(2)

  private companion object {
    const val SCHEMA_VERSION = 1
    const val APP_ID = "bys"
    const val SCHEMA_URL =
      "https://raw.githubusercontent.com/raghavsatyadev/BulkYoutubeSearch/master/docs/settings.schema.json"
    val KNOWN_KEYS = setOf("\$schema", "schemaVersion", "app", "apiKeys", "reviewFolderUri")
  }
}
