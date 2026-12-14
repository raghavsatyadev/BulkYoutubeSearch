package io.github.raghavsatyadev.bys.update

import android.app.Activity
import android.content.Context
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import java.lang.ref.WeakReference

/**
 * One process-wide [AppUpdates] from the flavor's [createAppUpdates], so the state (a download in
 * progress) survives activity recreation. [attach] tells it which activity can show the installer.
 */
object AppUpdatesHolder {
  @Volatile private var instance: AppUpdates? = null
  @Volatile private var activity = WeakReference<Activity>(null)

  fun get(context: Context): AppUpdates =
    instance
      ?: synchronized(this) {
        instance
          ?: createAppUpdates(context.applicationContext) { activity.get() }.also { instance = it }
      }

  fun attach(activity: Activity) {
    this.activity = WeakReference(activity)
  }
}
