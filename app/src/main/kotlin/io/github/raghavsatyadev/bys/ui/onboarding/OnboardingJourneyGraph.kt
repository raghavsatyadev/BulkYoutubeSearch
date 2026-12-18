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

const val STEP_FEATURES = "features"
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
)

/**
 * The setup guide for Bulk YouTube Search. Everyone sees every step: what the app does, how lists
 * are split, how videos open, optional setup, a preview of the batch pipeline, and a recap before
 * Home.
 */
fun buildBysOnboardingSteps(
  answers: OnboardingAnswers,
  setupState: BysSetupState,
  callbacks: BysSetupCallbacks,
): List<OnboardingStep> {
  val chosenSeparator =
    answers.selectedOption(STEP_SEPARATOR)?.let { BulkSeparatorMode.fromId(it) }
      ?: setupState.separatorMode
  val chosenAction =
    answers.selectedOption(STEP_RESULT_ACTION)?.let { BulkResultAction.fromId(it) }
      ?: setupState.resultAction

  val featuresStep =
    OnboardingStep.WalkthroughStep(
      id = STEP_FEATURES,
      eyebrow = "Welcome to BYS",
      title = "Search YouTube in bulk",
      subtitle = "Everything below is included. Next, a short setup.",
      media = OnboardingMedia.Graphic { BulkPipelineGraphic(it) },
      highlights =
        listOf(
          "Paste a list of songs or topics and search them all at once",
          "Import a JSON list, search in the background and export the links",
          "Compare YouTube matches side by side with your local videos",
        ),
    )

  val separatorStep =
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

  val resultActionStep =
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
              title = "Batch search & instant video launch",
              subtitle = "Background workers rotate API keys automatically and save links.",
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
            badge = "Recommended",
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
          ),
        ),
    )

  val setupStep =
    OnboardingStep.SetupStep(
      id = STEP_SETUP,
      eyebrow = "Quick setup",
      title = "Configure your workspace",
      subtitle = "Set up your essentials right here so Home is ready on tap one.",
      media = OnboardingMedia.Graphic { ChecklistSparkGraphic(it) },
      items = buildSetupItems(setupState, callbacks),
    )

  val walkthroughStep =
    OnboardingStep.WalkthroughStep(
      id = STEP_WALKTHROUGH,
      eyebrow = "How it works",
      title = "Paste 10 titles → Instant YouTube matches",
      subtitle = "Home is built around your list, so you can paste and search in two taps.",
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
        listOf(
          "Tap Paste from Clipboard to turn any list into editable song chips",
          "Hit Search All to queue background YouTube lookups with automatic key rotation",
          "Open Review from Home to play a match next to your local file",
        ),
      interactiveDemo = { BulkLivePreviewCard(chosenSeparator, it) },
    )

  val summaryItems = buildList {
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

  val readyStep =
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

  return listOf(
    featuresStep,
    separatorStep,
    resultActionStep,
    setupStep,
    walkthroughStep,
    readyStep,
  )
}

private fun buildSetupItems(
  setupState: BysSetupState,
  callbacks: BysSetupCallbacks,
): List<OnboardingSetupItem> = buildList {
  // 1. YouTube Data API key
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

  // 2. Optional extras, one per feature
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
      required = false,
      icon = OnboardingIcons.Sparkle,
      onAction =
        if (setupState.hasClipboardText && !loaded) callbacks.onPasteClipboard
        else callbacks.onLoadStarterBatch,
    )
  )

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
      required = false,
      icon = OnboardingIcons.Play,
      onAction = callbacks.onPickJsonFile,
    )
  )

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
      required = false,
      icon = OnboardingIcons.Shield,
      onAction = callbacks.onPickReviewFolder,
    )
  )
}
