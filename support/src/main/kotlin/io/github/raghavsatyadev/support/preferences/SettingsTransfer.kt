package io.github.raghavsatyadev.support.preferences

import android.content.Context
import io.github.raghavsatyadev.appkit.settings.SettingsImportResult
import io.github.raghavsatyadev.appkit.settings.SettingsTransferEnvelope
import io.github.raghavsatyadev.appkit.settings.jsonFields
import io.github.raghavsatyadev.support.models.general.APIKeyDetail
import io.github.raghavsatyadev.support.preferences.AppPrefsExtensions.getPrefs
import io.github.raghavsatyadev.support.preferences.AppPrefsExtensions.savePref
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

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
    val document =
      ENVELOPE.wrap(
        mapOf(
          "apiKeys" to
            JsonArray(
              keys.map {
                buildJsonObject {
                  put("appName", it.appName)
                  put("key", it.key)
                }
              }
            ),
          "reviewFolderUri" to (folder.ifEmpty { null }?.let(::JsonPrimitive) ?: JsonNull),
        )
      )
    return PRETTY.encodeToString(JsonObject.serializer(), document)
  }

  /** Applies [text] and returns the result document as JSON. */
  suspend fun importJson(text: String): String {
    val root =
      try {
        Json.parseToJsonElement(text).jsonObject
      } catch (e: Exception) {
        return SettingsImportResult.failure("Not a valid settings file: ${e.message}").toJson()
      }
    ENVELOPE.checkApp(root)?.let { error ->
      return SettingsImportResult.failure(error).toJson()
    }
    val granted = context.contentResolver.persistedUriPermissions.map { it.uri.toString() }
    // Field savers are plain lambdas; the suspending writes run afterwards, in order.
    val writes = mutableListOf<suspend () -> Unit>()
    val fields = jsonFields {
      custom(
        "apiKeys",
        expected = "a list of {\"appName\": \"...\", \"key\": \"...\"} with non-empty values",
        parse = { parseKeys(it) },
      ) { parsed ->
        writes += {
          // Keep the quota cool-down of keys that were already known.
          val known = AppPrefsUtil.getKeyDetails().first().associateBy { it.key }
          AppPrefsUtil.saveAllKeyDetail(
            parsed.mapTo(ArrayList()) { (name, key) ->
              APIKeyDetail(name, key, known[key]?.expiry ?: 0L)
            }
          )
        }
      }
      custom(
        "reviewFolderUri",
        expected =
          "null or a folder the app was already granted; pick a new folder in the Review screen",
        parse = {
          when {
            it is JsonNull -> ""
            it is JsonPrimitive && it.isString -> it.content
            else -> null
          }
        },
        validate = { uri ->
          if (uri.isEmpty() || uri in granted) null
          else
            "only null or a folder the app was already granted can be set; pick a new folder in " +
              "the Review screen"
        },
      ) { uri ->
        writes += { context.savePref(AppPrefsUtil.Keys.REVIEW_FOLDER_URI, uri) }
      }
    }
    val result = SettingsImportResult.Builder()
    fields.applyPatch(ENVELOPE.body(root), result)
    writes.forEach { it() }
    return result.build().toJson()
  }

  private fun parseKeys(value: JsonElement): List<Pair<String, String>>? {
    val array = value as? JsonArray ?: return null
    return array.map { item ->
      val obj = item as? JsonObject ?: return null
      val name = (obj["appName"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
      val key = (obj["key"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
      if (name.isNullOrEmpty() || key.isNullOrEmpty()) return null
      name to key
    }
  }

  private companion object {
    val ENVELOPE =
      SettingsTransferEnvelope(
        appId = "bys",
        schemaUrl =
          "https://raw.githubusercontent.com/raghavsatyadev/BulkYoutubeSearch/master/docs/" +
            "settings.schema.json",
      )
    val PRETTY = Json { prettyPrint = true }
  }
}
