package io.github.raghavsatyadev.bys.ui.onboarding

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingPreferences
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** How pasted or typed bulk text is split into individual YouTube queries. */
enum class BulkSeparatorMode(val id: String, val label: String, val shortLabel: String) {
  SMART("smart", "Smart (lines & commas)", "Lines & commas"),
  NEWLINE_ONLY("newline", "One title per line", "One per line"),
  COMMA_ONLY("comma", "Comma-separated", "Comma-separated");

  private fun delimiters(): CharArray =
    when (this) {
      SMART -> SMART_DELIMITERS
      NEWLINE_ONLY -> NEWLINE_DELIMITERS
      COMMA_ONLY -> COMMA_DELIMITERS
    }

  fun parse(raw: String): List<String> =
    raw
      .split(*delimiters())
      .map { it.trim().trimStart('-', '*', '•', ' ').trim() }
      .filter { it.isNotEmpty() }
      .distinct()

  fun hasTriggerDelimiter(text: String): Boolean = text.indexOfAny(delimiters()) >= 0

  /**
   * Splits at the last delimiter so finished items become chips while any trailing text still being
   * typed stays in the draft field.
   */
  fun splitCommittedAndDraft(raw: String): Pair<List<String>, String> {
    val lastDelimiter = raw.lastIndexOfAny(delimiters())
    if (lastDelimiter < 0) return emptyList<String>() to raw
    val committed = parse(raw.substring(0, lastDelimiter))
    val remaining = raw.substring(lastDelimiter + 1).trimStart()
    return committed to remaining
  }

  fun next(): BulkSeparatorMode = entries[(ordinal + 1) % entries.size]

  companion object {
    private val SMART_DELIMITERS = charArrayOf('\n', '\r', ',', ';')
    private val NEWLINE_DELIMITERS = charArrayOf('\n', '\r')
    private val COMMA_DELIMITERS = charArrayOf(',', ';')

    fun fromId(id: String?): BulkSeparatorMode = entries.firstOrNull { it.id == id } ?: SMART
  }
}

/** Default action when tapping a found video result. */
enum class BulkResultAction(val id: String, val label: String) {
  IN_APP_PLAYER("in_app", "In-app YouTube player"),
  OPEN_YOUTUBE("youtube", "Open in YouTube app"),
  QUEUE_REVIEW("review", "Side-by-side review");

  fun next(): BulkResultAction = entries[(ordinal + 1) % entries.size]

  companion object {
    fun fromId(id: String?): BulkResultAction = entries.firstOrNull { it.id == id } ?: IN_APP_PLAYER
  }
}

/** Persisted onboarding completion state and user workflow defaults. */
@Immutable
data class BysOnboardingConfig(
  val hasCompleted: Boolean = false,
  val separatorMode: BulkSeparatorMode = BulkSeparatorMode.SMART,
  val resultAction: BulkResultAction = BulkResultAction.IN_APP_PLAYER,
  val pendingStarterQueries: List<String> = emptyList(),
)

/**
 * Synchronous SharedPreferences-backed store for BYS onboarding state so first launch never
 * flickers between Dashboard and Onboarding, while implementing AppKit's [OnboardingPreferences].
 */
object OnboardingPrefs {
  private const val FILE = "onboarding_prefs"
  private const val KEY_COMPLETED = "completed"
  private const val KEY_SEPARATOR = "separator_mode"
  private const val KEY_RESULT_ACTION = "result_action"
  private const val KEY_STARTER_QUERIES = "starter_queries"

  private val state = MutableStateFlow<BysOnboardingConfig?>(null)

  fun config(context: Context): StateFlow<BysOnboardingConfig?> {
    if (state.value == null) {
      state.value = readFromPrefs(context)
    }
    return state.asStateFlow()
  }

  fun current(context: Context): BysOnboardingConfig {
    val existing = state.value
    if (existing != null) return existing
    return readFromPrefs(context).also { state.value = it }
  }

  fun complete(
    context: Context,
    separatorMode: BulkSeparatorMode,
    resultAction: BulkResultAction,
    starterQueries: List<String> = emptyList(),
  ) {
    val updated =
      BysOnboardingConfig(
        hasCompleted = true,
        separatorMode = separatorMode,
        resultAction = resultAction,
        pendingStarterQueries = starterQueries,
      )
    state.value = updated
    prefs(context).edit {
      putBoolean(KEY_COMPLETED, true)
      putString(KEY_SEPARATOR, separatorMode.id)
      putString(KEY_RESULT_ACTION, resultAction.id)
      putString(KEY_STARTER_QUERIES, starterQueries.joinToString("\n"))
    }
  }

  fun updateSeparatorMode(context: Context, mode: BulkSeparatorMode) {
    val updated = current(context).copy(separatorMode = mode)
    state.value = updated
    prefs(context).edit { putString(KEY_SEPARATOR, mode.id) }
  }

  fun updateResultAction(context: Context, action: BulkResultAction) {
    val updated = current(context).copy(resultAction = action)
    state.value = updated
    prefs(context).edit { putString(KEY_RESULT_ACTION, action.id) }
  }

  fun consumeStarterQueries(context: Context) {
    val cur = current(context)
    if (cur.pendingStarterQueries.isEmpty()) return
    state.value = cur.copy(pendingStarterQueries = emptyList())
    prefs(context).edit { remove(KEY_STARTER_QUERIES) }
  }

  fun reset(context: Context) {
    val cur = current(context)
    state.value = cur.copy(hasCompleted = false)
    prefs(context).edit { putBoolean(KEY_COMPLETED, false) }
  }

  fun asPreferences(context: Context): OnboardingPreferences =
    object : OnboardingPreferences {
      override suspend fun readSummary(): OnboardingSummary {
        val cfg = current(context)
        return OnboardingSummary(
          hasCompletedOnboarding = cfg.hasCompleted,
          answers =
            OnboardingAnswers(selections = mapOf(STEP_SEPARATOR to setOf(cfg.separatorMode.id))),
        )
      }

      override suspend fun saveSummary(summary: OnboardingSummary) {
        val sep = BulkSeparatorMode.fromId(summary.answers.selectedOption(STEP_SEPARATOR))
        complete(context, sep, current(context).resultAction)
      }

      override suspend fun resetOnboarding() {
        reset(context)
      }
    }

  private fun readFromPrefs(context: Context): BysOnboardingConfig {
    val p = prefs(context)
    val starterRaw = p.getString(KEY_STARTER_QUERIES, "").orEmpty()
    val starter = starterRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }
    return BysOnboardingConfig(
      hasCompleted = p.getBoolean(KEY_COMPLETED, false),
      separatorMode = BulkSeparatorMode.fromId(p.getString(KEY_SEPARATOR, null)),
      resultAction = BulkResultAction.fromId(p.getString(KEY_RESULT_ACTION, null)),
      pendingStarterQueries = starter,
    )
  }

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}

/** Reactive onboarding config for composables. */
@Composable
fun rememberOnboardingConfig(): BysOnboardingConfig {
  val context = LocalContext.current
  return OnboardingPrefs.config(context).collectAsState().value ?: OnboardingPrefs.current(context)
}
