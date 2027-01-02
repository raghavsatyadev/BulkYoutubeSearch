package io.github.raghavsatyadev.support.extensions.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation.PrivacyOptionsRequirementStatus
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform
import io.github.raghavsatyadev.support.AppLog
import io.github.raghavsatyadev.support.BuildConfig
import io.github.raghavsatyadev.support.extensions.AppExtensions.kotlinFileName
import io.github.raghavsatyadev.support.extensions.GoogleExtensions.checkPlayServiceAvailability
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Google UMP consent before any ad request. The Mobile Ads SDK starts only once
 * [com.google.android.ump.ConsentInformation.canRequestAds] is true, and no banner or interstitial
 * loads until [canShowAds] turns true.
 */
object AdConsent {
  private val adsStarted = AtomicBoolean(false)
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _canShowAds = MutableStateFlow(false)

  /** True once consent allows ad requests and the Mobile Ads SDK has started. */
  val canShowAds: StateFlow<Boolean> = _canShowAds.asStateFlow()

  private val _privacyOptionsRequired = MutableStateFlow(false)

  /** True when the user must be able to reopen the consent form (for example in the EEA or UK). */
  val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

  /**
   * Refreshes the consent status and shows the consent form when one is required. Call from the
   * launcher activity's `onCreate` on every launch.
   */
  fun gather(activity: Activity) {
    val info = UserMessagingPlatform.getConsentInformation(activity)
    info.requestConsentInfoUpdate(
      activity,
      ConsentRequestParameters.Builder().build(),
      {
        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
          logError("gather", error)
          refresh(activity)
        }
      },
      { error ->
        logError("gather", error)
        refresh(activity)
      },
    )
    // Consent given in an earlier session lets ads start while the update runs.
    refresh(activity)
  }

  /** Reopens the consent form so the user can change their choice. */
  fun showPrivacyOptions(activity: Activity) {
    UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
      logError("showPrivacyOptions", error)
      refresh(activity)
    }
  }

  private fun refresh(context: Context) {
    val appContext = context.applicationContext
    val info = UserMessagingPlatform.getConsentInformation(appContext)
    _privacyOptionsRequired.value =
      info.privacyOptionsRequirementStatus == PrivacyOptionsRequirementStatus.REQUIRED
    if (!info.canRequestAds()) {
      _canShowAds.value = false
      return
    }
    if (adsStarted.get()) {
      _canShowAds.value = true
      return
    }
    if (!appContext.checkPlayServiceAvailability()) return
    if (!adsStarted.compareAndSet(false, true)) return
    // Initialising on a background thread keeps it off the main thread at launch.
    scope.launch { MobileAds.initialize(appContext) { _canShowAds.value = true } }
  }

  private const val UMP_PUBLISHER_MISCONFIGURATION_CODE = 3

  private fun logError(method: String, error: FormError?) {
    if (error == null) return
    if (BuildConfig.DEBUG && error.errorCode == UMP_PUBLISHER_MISCONFIGURATION_CODE) {
      AppLog.log(
        AppLog.LogLevel.D,
        true,
        kotlinFileName,
        "$method : ${error.errorCode}: ${error.message}",
      )
      return
    }
    AppLog.loge(true, kotlinFileName, method, "${error.errorCode}: ${error.message}", Exception())
  }
}
