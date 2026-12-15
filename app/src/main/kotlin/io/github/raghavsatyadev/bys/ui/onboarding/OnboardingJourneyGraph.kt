package io.github.raghavsatyadev.bys.ui.onboarding

import androidx.compose.runtime.Immutable
import io.github.raghavsatyadev.appkit.onboarding.ChecklistSparkGraphic
import io.github.raghavsatyadev.appkit.onboarding.MediaPlaybackGraphic
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingIcons
import io.github.raghavsatyadev.appkit.onboarding.OnboardingMedia
import io.github.raghavsatyadev.appkit.onboarding.OnboardingOption
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupItem
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSummaryHighlight
import io.github.raghavsatyadev.appkit.onboarding.OnboardingVideoSource
import io.github.raghavsatyadev.appkit.onboarding.SparkFocusGraphic

const val STEP_GOAL = "goal"
const val STEP_SEPARATOR = "separator"
const val STEP_RESULT_ACTION = "result_action"
const val STEP_SETUP = "setup"
const val STEP_WALKTHROUGH = "walkthrough"
const val STEP_READY = "ready"

val STARTER_SAMPLE_QUERIES: List<String> =
  listOf("Daft Punk Instant Crush", "Nujabes Feather", "Khruangbin Time")

/** Live prerequisite state rendered inside the in-flow [OnboardingStep.SetupStep]. */
@Immutable
data class BysSetupState(
  val keysCount: Int = 0,
  val selectedJsonFile: String? = null,
  val reviewFolderSelected: Boolean = false,
  val starterBatchCount: Int = 0,
  val hasClipboardText: Boolean = false,
  val separatorMode: BulkSeparatorMode = BulkSeparatorMode.SMART,
  val resultAction: BulkResultAction = BulkResultAction.IN_APP_PLAYER,
)

/** Callbacks invoked directly from the in-flow setup checklist. */
data class BysSetupCallbacks(
  val onAddApiKey: () -> Unit = {},
  val onLoadStarterBatch: () -> Unit = {},
  val onPasteClipboard: () -> Unit = {},
  val onPickJsonFile: () -> Unit = {},
  val onPickReviewFolder: () -> Unit = {},
  val onCycleSeparator: () -> Unit = {},
  val onCycleResultAction: () -> Unit = {},
)

/**
 * Pure branching onboarding graph for Bulk YouTube Search.
 *
 * Step 1 selects the primary workflow, Step 2 branches to the most relevant configuration choice,
 * Step 3 completes main prerequisites in-flow (API key + workflow-specific setup), Step 4 previews
 * the batch pipeline with video/storyboard + live chip demo, and Step 5 recaps before Home.
 */
fun buildBysOnboardingSteps(
  answers: OnboardingAnswers,
  setupState: BysSetupState,
  callbacks: BysSetupCallbacks,
): List<OnboardingStep> {
  val goal = BulkOnboardingGoal.fromId(answers.selectedOption(STEP_GOAL))
  val chosenSeparator =
    answers.selectedOption(STEP_SEPARATOR)?.let { BulkSeparatorMode.fromId(it) }
      ?: setupState.separatorMode
  val chosenAction =
    answers.selectedOption(STEP_RESULT_ACTION)?.let { BulkResultAction.fromId(it) }
      ?: setupState.resultAction

  val step1Goal =
    OnboardingStep.ChoiceStep(
      id = STEP_GOAL,
      eyebrow = "Welcome to BYS",
      title = "How do you use bulk YouTube search?",
      subtitle = "Pick your main workflow and we'll configure everything in-flow.",
      media = OnboardingMedia.Graphic { BulkPipelineGraphic(it) },
      options =
        listOf(
          OnboardingOption(
            id = BulkOnboardingGoal.PASTE_SONGS.id,
            title = "Paste a list of songs or topics",
            subtitle = "Drop lines from notes or clipboard and queue every search at once",
            icon = OnboardingIcons.Sparkle,
            badge = "Fastest",
          ),
          OnboardingOption(
            id = BulkOnboardingGoal.JSON_BATCH.id,
            title = "Import & batch-search JSON lists",
            subtitle = "Load a JSON file of titles, run background searches, and export links",
            icon = OnboardingIcons.Play,
          ),
          OnboardingOption(
            id = BulkOnboardingGoal.REVIEW_VIDEOS.id,
            title = "Compare YouTube vs local videos",
            subtitle = "Play matched YouTube videos side-by-side with your local folder",
            icon = OnboardingIcons.Shield,
          ),
        ),
    )

  val step2Branch: OnboardingStep =
    when (goal) {
      BulkOnboardingGoal.PASTE_SONGS ->
        OnboardingStep.ChoiceStep(
          id = STEP_SEPARATOR,
          eyebrow = "List parsing",
          title = "How are your lists separated?",
          subtitle = "You can switch this anytime right from the Home search canvas.",
          media = OnboardingMedia.Interactive { BulkLivePreviewCard(chosenSeparator, it) },
          options =
            listOf(
              OnboardingOption(
                id = BulkSeparatorMode.SMART.id,
                title = BulkSeparatorMode.SMART.label,
                subtitle = "Automatically splits line breaks, commas, and semicolons",
                icon = OnboardingIcons.Sparkle,
                badge = "Recommended",
              ),
              OnboardingOption(
                id = BulkSeparatorMode.NEWLINE_ONLY.id,
                title = BulkSeparatorMode.NEWLINE_ONLY.label,
                subtitle = "Best when song titles themselves contain commas",
                icon = OnboardingIcons.Check,
              ),
              OnboardingOption(
                id = BulkSeparatorMode.COMMA_ONLY.id,
                title = BulkSeparatorMode.COMMA_ONLY.label,
                subtitle = "Great for quick comma-separated tags or playlists",
                icon = OnboardingIcons.Play,
              ),
            ),
        )
      BulkOnboardingGoal.JSON_BATCH,
      BulkOnboardingGoal.REVIEW_VIDEOS ->
        OnboardingStep.ChoiceStep(
          id = STEP_RESULT_ACTION,
          eyebrow = "Result playback",
          title = "How should found videos open?",
          subtitle = "Choose the default action when you tap any matched song.",
          media =
            OnboardingMedia.Video(
              source =
                OnboardingVideoSource(
                  uri = "",
                  title =
                    if (goal == BulkOnboardingGoal.REVIEW_VIDEOS) {
                      "Side-by-side YouTube & local review"
                    } else {
                      "Batch search & instant video launch"
                    },
                  subtitle =
                    if (goal == BulkOnboardingGoal.REVIEW_VIDEOS) {
                      "Sync playback, mute local audio, and tag Match or Mismatch."
                    } else {
                      "Background workers rotate API keys automatically and save links."
                    },
                  durationLabel = "0:08",
                ),
              fallbackGraphic = { MediaPlaybackGraphic(it) },
            ),
          options =
            listOf(
              OnboardingOption(
                id = BulkResultAction.IN_APP_PLAYER.id,
                title = BulkResultAction.IN_APP_PLAYER.label,
                subtitle = "Watch with Picture-in-Picture without leaving BYS",
                icon = OnboardingIcons.Play,
                badge = if (goal == BulkOnboardingGoal.JSON_BATCH) "Recommended" else null,
              ),
              OnboardingOption(
                id = BulkResultAction.OPEN_YOUTUBE.id,
                title = BulkResultAction.OPEN_YOUTUBE.label,
                subtitle = "Jump straight into the YouTube app or browser",
                icon = OnboardingIcons.ArrowForward,
              ),
              OnboardingOption(
                id = BulkResultAction.QUEUE_REVIEW.id,
                title = BulkResultAction.QUEUE_REVIEW.label,
                subtitle = "Verify matches alongside your local video files",
                icon = OnboardingIcons.Shield,
                badge = if (goal == BulkOnboardingGoal.REVIEW_VIDEOS) "Recommended" else null,
              ),
            ),
        )
    }

  val setupItems = buildSetupItems(goal, setupState, chosenSeparator, chosenAction, callbacks)

  val step3Setup =
    OnboardingStep.SetupStep(
      id = STEP_SETUP,
      eyebrow = "Quick setup",
      title = "Configure your workspace",
      subtitle = "Set up your essentials right here so Home is ready on tap one.",
      media = OnboardingMedia.Graphic { ChecklistSparkGraphic(it) },
      items = setupItems,
    )

  val step4Walkthrough =
    OnboardingStep.WalkthroughStep(
      id = STEP_WALKTHROUGH,
      eyebrow = "How it works",
      title = "Paste 10 titles → Instant YouTube matches",
      subtitle =
        when (goal) {
          BulkOnboardingGoal.PASTE_SONGS ->
            "Home is laser-focused on your bulk list so you can paste and search in two taps."
          BulkOnboardingGoal.JSON_BATCH ->
            "Queue JSON lists or pasted titles, then export clean video links whenever you're ready."
          BulkOnboardingGoal.REVIEW_VIDEOS ->
            "Search in bulk, then compare matched YouTube videos against your local library."
        },
      media =
        OnboardingMedia.Video(
          source =
            OnboardingVideoSource(
              uri = "",
              title = "Paste 10 titles → Instant YouTube matches",
              subtitle = "Live chip parsing, background key rotation, and 1-tap playback.",
              durationLabel = "0:08",
            ),
          caption = "Batch search pipeline",
          fallbackGraphic = { BulkPipelineGraphic(it) },
        ),
      highlights =
        when (goal) {
          BulkOnboardingGoal.PASTE_SONGS ->
            listOf(
              "Tap Paste from Clipboard to turn any list into editable song chips",
              "Hit Search All to queue background YouTube lookups with automatic key rotation",
              "Find saved results, JSON import/export, and API keys tucked cleanly below",
            )
          BulkOnboardingGoal.JSON_BATCH ->
            listOf(
              "Import JSON song lists or paste new queries directly on Home",
              "Daily and one-time workers finish large batches across multiple API keys",
              "Share clean JSON link exports from the Queue & Import screen",
            )
          BulkOnboardingGoal.REVIEW_VIDEOS ->
            listOf(
              "Match your song list on YouTube first, then open Review from Home",
              "Play YouTube and your local file together with synced controls",
              "Automatic daily backup keeps every Match / Mismatch verdict safe",
            )
        },
      interactiveDemo = { BulkLivePreviewCard(chosenSeparator, it) },
    )

  val summaryItems = buildList {
    add(OnboardingSummaryHighlight("Workflow", goal.label, OnboardingIcons.Sparkle))
    add(OnboardingSummaryHighlight("List parsing", chosenSeparator.label, OnboardingIcons.Check))
    add(OnboardingSummaryHighlight("Video action", chosenAction.label, OnboardingIcons.Play))
    add(
      OnboardingSummaryHighlight(
        "YouTube API keys",
        if (setupState.keysCount > 0) "${setupState.keysCount} ready"
        else "Add anytime in API Keys",
        OnboardingIcons.Shield,
      )
    )
    if (setupState.starterBatchCount > 0) {
      add(
        OnboardingSummaryHighlight(
          "Starter batch",
          "${setupState.starterBatchCount} songs preloaded on Home",
          OnboardingIcons.Check,
        )
      )
    }
    if (!setupState.selectedJsonFile.isNullOrBlank()) {
      add(
        OnboardingSummaryHighlight(
          "Imported list",
          setupState.selectedJsonFile,
          OnboardingIcons.Check,
        )
      )
    }
    if (setupState.reviewFolderSelected) {
      add(
        OnboardingSummaryHighlight(
          "Local videos folder",
          "Connected & ready for review",
          OnboardingIcons.Check,
        )
      )
    }
  }

  val step5Ready =
    OnboardingStep.ReadyStep(
      id = STEP_READY,
      eyebrow = "All set",
      title = "Ready to search in bulk",
      subtitle =
        "Your Home screen is tuned for fast bulk lookups. Replay this guide anytime in Settings.",
      media = OnboardingMedia.Graphic { SparkFocusGraphic(it) },
      summaryItems = summaryItems,
      primaryActionLabel = "Start searching",
    )

  return listOf(step1Goal, step2Branch, step3Setup, step4Walkthrough, step5Ready)
}

private fun buildSetupItems(
  goal: BulkOnboardingGoal,
  setupState: BysSetupState,
  chosenSeparator: BulkSeparatorMode,
  chosenAction: BulkResultAction,
  callbacks: BysSetupCallbacks,
): List<OnboardingSetupItem> = buildList {
  // 1. YouTube Data API Key (core prerequisite for every branch)
  add(
    OnboardingSetupItem(
      id = "api_key",
      title = "YouTube Data API key",
      subtitle =
        if (setupState.keysCount > 0) {
          "${setupState.keysCount} API key(s) saved for automatic quota rotation."
        } else {
          "Required to run live YouTube searches. Add one now or skip to explore first."
        },
      actionLabel = if (setupState.keysCount > 0) "Add another" else "Add key",
      status =
        if (setupState.keysCount > 0) OnboardingSetupStatus.Completed
        else OnboardingSetupStatus.Pending,
      required = false,
      helperHint = "Keys stay on your device and rotate automatically when daily quota resets.",
      icon = OnboardingIcons.Shield,
      onAction = callbacks.onAddApiKey,
    )
  )

  // 2. Workflow-specific prerequisite
  when (goal) {
    BulkOnboardingGoal.PASTE_SONGS -> {
      val loaded = setupState.starterBatchCount > 0
      add(
        OnboardingSetupItem(
          id = "starter_batch",
          title =
            if (setupState.hasClipboardText && !loaded) "Paste clipboard into Home"
            else "Preload a starter song batch",
          subtitle =
            when {
              loaded -> "${setupState.starterBatchCount} songs queued on Home ready to search."
              setupState.hasClipboardText ->
                "Clipboard text detected — import it straight onto your Home canvas."
              else -> "Load 3 sample songs onto Home so you can try bulk search immediately."
            },
          actionLabel =
            when {
              loaded -> "Loaded"
              setupState.hasClipboardText -> "Paste now"
              else -> "Load 3 songs"
            },
          status = if (loaded) OnboardingSetupStatus.Completed else OnboardingSetupStatus.Pending,
          icon = OnboardingIcons.Sparkle,
          onAction =
            if (setupState.hasClipboardText && !loaded) callbacks.onPasteClipboard
            else callbacks.onLoadStarterBatch,
        )
      )
      add(
        OnboardingSetupItem(
          id = "default_result_action",
          title = "Default video action",
          subtitle = "Currently: ${chosenAction.label}. Tap to switch.",
          actionLabel = "Switch",
          status = OnboardingSetupStatus.Completed,
          icon = OnboardingIcons.Play,
          onAction = callbacks.onCycleResultAction,
        )
      )
    }

    BulkOnboardingGoal.JSON_BATCH -> {
      val picked = !setupState.selectedJsonFile.isNullOrBlank()
      add(
        OnboardingSetupItem(
          id = "import_json",
          title = "Import a JSON song list",
          subtitle =
            if (picked) "Loaded: ${setupState.selectedJsonFile}"
            else "Pick a JSON array of song titles or an exported BYS links file.",
          actionLabel = if (picked) "Change file" else "Pick JSON",
          status = if (picked) OnboardingSetupStatus.Completed else OnboardingSetupStatus.Pending,
          icon = OnboardingIcons.Play,
          onAction = callbacks.onPickJsonFile,
        )
      )
      add(
        OnboardingSetupItem(
          id = "separator_preset",
          title = "List separator mode",
          subtitle = "Currently: ${chosenSeparator.label}. Tap to switch.",
          actionLabel = "Switch",
          status = OnboardingSetupStatus.Completed,
          icon = OnboardingIcons.Check,
          onAction = callbacks.onCycleSeparator,
        )
      )
    }

    BulkOnboardingGoal.REVIEW_VIDEOS -> {
      add(
        OnboardingSetupItem(
          id = "review_folder",
          title = "Local videos folder",
          subtitle =
            if (setupState.reviewFolderSelected) "Folder connected — local videos will auto-index."
            else "Choose the folder holding your downloaded videos (e.g. Movies/BYS).",
          actionLabel = if (setupState.reviewFolderSelected) "Change" else "Pick folder",
          status =
            if (setupState.reviewFolderSelected) OnboardingSetupStatus.Completed
            else OnboardingSetupStatus.Pending,
          icon = OnboardingIcons.Shield,
          onAction = callbacks.onPickReviewFolder,
        )
      )
      add(
        OnboardingSetupItem(
          id = "separator_preset",
          title = "List separator mode",
          subtitle = "Currently: ${chosenSeparator.label}. Tap to switch.",
          actionLabel = "Switch",
          status = OnboardingSetupStatus.Completed,
          icon = OnboardingIcons.Check,
          onAction = callbacks.onCycleSeparator,
        )
      )
    }
  }
}
