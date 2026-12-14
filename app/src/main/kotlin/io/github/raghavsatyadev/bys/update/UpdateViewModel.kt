package io.github.raghavsatyadev.bys.update

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.raghavsatyadev.bys.BuildConfig
import io.github.raghavsatyadev.support.AppLog
import io.github.raghavsatyadev.support.extensions.AppExtensions.kotlinFileName
import io.github.raghavsatyadev.support.preferences.AppPrefsExtensions.getPrefs
import io.github.raghavsatyadev.support.preferences.AppPrefsExtensions.savePref
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the update dialog shows. */
sealed interface UpdateState {
  data object Hidden : UpdateState

  data object Checking : UpdateState

  data object UpToDate : UpdateState

  data object CheckFailed : UpdateState

  data class Available(val update: AppUpdate) : UpdateState

  /** [progress] runs from 0 to 1. */
  data class Downloading(val update: AppUpdate, val progress: Float) : UpdateState

  data class DownloadFailed(val update: AppUpdate) : UpdateState

  /** [launchInstaller] is true until the installer has been opened once for this download. */
  data class Downloaded(val update: AppUpdate, val apk: File, val launchInstaller: Boolean) :
    UpdateState
}

/** Drives the self-updater. Does nothing in builds without `SELF_UPDATE_ENABLED` (Play). */
class UpdateViewModel(application: Application) : AndroidViewModel(application) {
  private val mutableState = MutableStateFlow<UpdateState>(UpdateState.Hidden)
  val state: StateFlow<UpdateState> = mutableState.asStateFlow()

  private var job: Job? = null
  private var autoChecked = false

  /** The quiet startup check: at most once a day, and it only speaks up about a new version. */
  fun autoCheck() {
    if (!BuildConfig.SELF_UPDATE_ENABLED || autoChecked) return
    autoChecked = true
    if (job?.isActive == true) return
    job = viewModelScope.launch {
      val last = getApplication<Application>().getPrefs(LAST_CHECK_KEY, 0L).first()
      if (System.currentTimeMillis() - last < CHECK_INTERVAL_MILLIS) return@launch
      val update = check().getOrNull() ?: return@launch
      mutableState.value = UpdateState.Available(update)
    }
  }

  /** The menu's "Check for updates": always asks GitHub and always reports the result. */
  fun checkNow() {
    if (!BuildConfig.SELF_UPDATE_ENABLED) return
    job?.cancel()
    mutableState.value = UpdateState.Checking
    job = viewModelScope.launch {
      mutableState.value =
        check()
          .fold(
            onSuccess = { update ->
              if (update != null) UpdateState.Available(update) else UpdateState.UpToDate
            },
            onFailure = { UpdateState.CheckFailed },
          )
    }
  }

  private suspend fun check(): Result<AppUpdate?> =
    try {
      val update = GitHubUpdater.findUpdate(BuildConfig.VERSION_NAME)
      getApplication<Application>().savePref(LAST_CHECK_KEY, System.currentTimeMillis())
      Result.success(update)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      AppLog.loge(false, kotlinFileName, "check", e, Exception())
      Result.failure(e)
    }

  fun download(update: AppUpdate) {
    job?.cancel()
    mutableState.value = UpdateState.Downloading(update, 0f)
    job = viewModelScope.launch {
      try {
        val apk =
          GitHubUpdater.download(getApplication(), update) { progress ->
            // Ignored once the user has cancelled.
            mutableState.update {
              if (it is UpdateState.Downloading) it.copy(progress = progress) else it
            }
          }
        mutableState.value = UpdateState.Downloaded(update, apk, launchInstaller = true)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        AppLog.loge(false, kotlinFileName, "download", e, Exception())
        mutableState.value = UpdateState.DownloadFailed(update)
      }
    }
  }

  fun onInstallerLaunched() {
    mutableState.update {
      if (it is UpdateState.Downloaded) it.copy(launchInstaller = false) else it
    }
  }

  fun dismiss() {
    job?.cancel()
    mutableState.value = UpdateState.Hidden
  }

  private companion object {
    const val LAST_CHECK_KEY = "update_last_check"
    const val CHECK_INTERVAL_MILLIS = 24L * 60 * 60 * 1000
  }
}
