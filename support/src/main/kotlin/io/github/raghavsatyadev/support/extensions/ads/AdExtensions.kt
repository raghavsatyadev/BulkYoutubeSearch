@file:Suppress("MemberVisibilityCanBePrivate", "unused")

package io.github.raghavsatyadev.support.extensions.ads

import android.app.Activity
import androidx.activity.ComponentActivity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.interstitial.InterstitialAd
import io.github.raghavsatyadev.support.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AdExtensions {
  private var interstitialAd: InterstitialAd? = null
  private var interstitialLoading = false

  private val _videoInPip = MutableStateFlow(false)

  /**
   * True while a YouTube video plays in picture-in-picture: no banner or interstitial is shown
   * then, so no ad sits under the floating player or plays over it.
   */
  val videoInPip: StateFlow<Boolean> = _videoInPip.asStateFlow()

  fun setVideoInPip(inPip: Boolean) {
    _videoInPip.value = inPip
  }

  // region Activity
  /**
   * Shows the preloaded interstitial, then runs [onAdClosed]. With no ad ready, no ad consent, or a
   * video in picture-in-picture, the action runs at once: ads never hold an action back.
   */
  fun ComponentActivity.showInterstitialAd(onAdClosed: () -> Unit) {
    val ad = interstitialAd
    val blocked = !AdConsent.canShowAds.value || videoInPip.value || isInPictureInPictureMode
    if (BuildConfig.DEBUG || ad == null || blocked) {
      loadInterstitialAd()
      onAdClosed()
      return
    }
    interstitialAd = null
    ad.fullScreenContentCallback =
      object : FullScreenContentCallback() {
        override fun onAdDismissedFullScreenContent() {
          onAdClosed()
          loadInterstitialAd()
        }

        override fun onAdFailedToShowFullScreenContent(p0: AdError) {
          onAdClosed()
          loadInterstitialAd()
        }
      }
    ad.show(this)
  }

  /** Preloads one interstitial unless one is ready or loading, or consent blocks ads. */
  fun Activity.loadInterstitialAd() {
    if (BuildConfig.DEBUG || interstitialAd != null || interstitialLoading) return
    if (!AdConsent.canShowAds.value) return
    interstitialLoading = true
    AdUtil.loadInterstitialAd(this) {
      interstitialAd = it
      interstitialLoading = false
    }
  }

  // endregion
}
