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

/** Primary user workflow chosen in Step 1 of onboarding. */
enum class BulkOnboardingGoal(val id: String, val label: String) {
  PASTE_SONGS("paste_songs", "Paste song & topic lists"),
  JSON_BATCH("json_batch", "Import & batch-search JSON"),
  REVIEW_VIDEOS("review_videos", "Compare YouTube vs local videos");

  companion object {
    fun fromId(id: String?): BulkOnboardingGoal = entries.firstOrNull { it.id == id } ?: PASTE_SONGS
  }
}

/** How pasted or typed bulk text is split into individual YouTube queries. */
enum class BulkSeparatorMode(val id: String, val label: String, val shortLabel: String) {
  SMART("smart", "Smart (lines & commas)", "Lines & commas"),
  NEWLINE_ONLY("newline", "One title per line", "One per line"),
  COMMA_ONLY("comma", "Comma-separated", "Comma-separated");

  fun parse(raw: String): List<String> {
    val parts =
      when (this) {
        SMART -> raw.split('\n', '\r', ',', ';')
        NEWLINE_ONLY -> raw.split('\n', '\r')
        COMMA_ONLY -> raw.split(',', ';', '\n', '\r')
      }
    return parts
      .map { it.trim().trimStart('-', '*', '•', ' ').trim() }
      .filter { it.isNotEmpty() }
      .distinct()
  }

  fun hasTriggerDelimiter(text: String): Boolean =
    when (this) {
      SMART -> text.contains('\n') || text.contains(',') || text.contains(';')
      NEWLINE_ONLY -> text.contains('\n')
      COMMA_ONLY -> text.contains(',') || text.contains(';') || text.contains('\n')
    }

  fun next(): BulkSeparatorMode = entries[(ordinal + 1) % entries.size]

  companion object {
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
  val goal: BulkOnboardingGoal = BulkOnboardingGoal.PASTE_SONGS,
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
  private const val KEY_GOAL = "goal"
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
    goal: BulkOnboardingGoal,
    separatorMode: BulkSeparatorMode,
    resultAction: BulkResultAction,
    starterQueries: List<String> = emptyList(),
  ) {
    val updated =
      BysOnboardingConfig(
        hasCompleted = true,
        goal = goal,
        separatorMode = separatorMode,
        resultAction = resultAction,
        pendingStarterQueries = starterQueries,
      )
    state.value = updated
    prefs(context).edit {
      putBoolean(KEY_COMPLETED, true)
      putString(KEY_GOAL, goal.id)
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
          primaryGoalId = cfg.goal.id,
          answers =
            OnboardingAnswers(
              selections =
                mapOf(
                  STEP_GOAL to setOf(cfg.goal.id),
                  STEP_SEPARATOR to setOf(cfg.separatorMode.id),
                  STEP_RESULT_ACTION to setOf(cfg.resultAction.id),
                )
            ),
        )
      }

      override suspend fun saveSummary(summary: OnboardingSummary) {
        val goal = BulkOnboardingGoal.fromId(summary.primaryGoalId)
        val sep = BulkSeparatorMode.fromId(summary.answers.selectedOption(STEP_SEPARATOR))
        val action = BulkResultAction.fromId(summary.answers.selectedOption(STEP_RESULT_ACTION))
        complete(context, goal, sep, action)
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
      goal = BulkOnboardingGoal.fromId(p.getString(KEY_GOAL, null)),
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
