package io.github.raghavsatyadev.bys.update

import android.app.Activity
import android.content.Context
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.GitHubReleasesClient
import io.github.raghavsatyadev.appkit.updater.android.AndroidGitHubUpdater
import io.github.raghavsatyadev.bys.BuildConfig

/** Self-update from GitHub Releases (Dev and Git flavors only; Prod is a no-op). */
fun createAppUpdates(context: Context, currentActivity: () -> Activity?): AppUpdates =
  AndroidGitHubUpdater(
    context = context,
    client =
      GitHubReleasesClient(
        owner = "raghavsatyadev",
        repo = "BulkYoutubeSearch",
        userAgent = "BulkYoutubeSearch",
      ),
    currentVersion = BuildConfig.VERSION_NAME,
    currentActivity = currentActivity,
  )
