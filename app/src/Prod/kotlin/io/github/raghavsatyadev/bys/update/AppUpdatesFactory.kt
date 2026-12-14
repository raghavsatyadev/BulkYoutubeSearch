package io.github.raghavsatyadev.bys.update

import android.app.Activity
import android.content.Context
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.NoOpAppUpdates
import io.github.raghavsatyadev.bys.BuildConfig

/** Google Play builds update through the Play Store: no self-updater, no install permission. */
@Suppress("UNUSED_PARAMETER")
fun createAppUpdates(context: Context, currentActivity: () -> Activity?): AppUpdates =
  NoOpAppUpdates(BuildConfig.VERSION_NAME)
