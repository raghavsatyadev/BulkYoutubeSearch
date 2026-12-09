@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.github.raghavsatyadev.bys.ui.components

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import io.github.raghavsatyadev.bys.ui.theme.animationsEnabled

/** The [SharedTransitionScope] around the nav host, or null outside it (previews). */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

const val BULK_QUERY_CONTAINER = "bulk-query-card"
const val REMAINING_CONTAINER = "remaining-tile"
const val FOUND_HERO_CONTAINER = "found-hero-tile"
const val FOUND_ACTION_CONTAINER = "found-action-tile"
const val MANAGE_KEYS_CONTAINER = "manage-keys-tile"
const val REVIEW_CONTAINER = "review-strip"

/** The container of review item [key]: its row in the review list and its player screen. */
fun reviewItemContainer(key: String): String = "review-item-$key"

const val CONTAINER_DURATION = 400
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * A container transform: the card and the screen it opens mark their containers with the same
 * [key], and the screen grows out of the card. Every back plays it in reverse; the edge swipe
 * scrubs its bounds (the corner and fades play out on release). The [fullScreen] side rounds its
 * corners from [cardCorner] to square as it opens. Does nothing outside the nav host or with
 * animations off.
 */
@Composable
fun Modifier.sharedContainer(
  key: String,
  fullScreen: Boolean = false,
  cardCorner: Dp = 20.dp,
): Modifier {
  val transition = LocalSharedTransitionScope.current ?: return this
  if (!animationsEnabled()) return this
  val visibility = LocalNavAnimatedContentScope.current
  val enter = if (fullScreen) fadeIn(tween(150)) else fadeIn(tween(90, delayMillis = 240))
  val exit = if (fullScreen) fadeOut(tween(90, delayMillis = 240)) else fadeOut(tween(90))
  val corner by
    visibility.transition.animateDp(
      transitionSpec = { tween(CONTAINER_DURATION, easing = Emphasized) },
      label = "container corner",
    ) {
      if (fullScreen && it == EnterExitState.Visible) 0.dp else cardCorner
    }
  val containerShape = RoundedCornerShape(corner)
  val backdrop = MaterialTheme.colorScheme.background
  return with(transition) {
    // navigation3 1.3 drives predictive back as a deferred transition: only the scene's own
    // fade/scale/slide follow the finger, and by default (FollowContainer) a shared element
    // just copies the scene's scale and offset. The grow/shrink scenes have neither, so the
    // screen sat frozen until release. SeekToTarget moves the bounds with the gesture's progress.
    val sharedState =
      rememberSharedContentState(
        key = key,
        config = SharedContentConfig(SharedTransitionScope.DeferredTransitionBehavior.SeekToTarget),
      )
    this@sharedContainer.sharedBounds(
        sharedContentState = sharedState,
        animatedVisibilityScope = visibility,
        enter = enter,
        exit = exit,
        boundsTransform =
          BoundsTransform { _, _ -> tween(CONTAINER_DURATION, easing = Emphasized) },
        resizeMode =
          SharedTransitionScope.ResizeMode.scaleToBounds(
            ContentScale.FillWidth,
            Alignment.TopCenter,
          ),
        clipInOverlayDuringTransition = OverlayClip(containerShape),
      )
      .skipToLookaheadSize()
      // A screen shrinking into its card is an opaque, rounded surface the whole way: nothing
      // inside it (a FAB, the bottom bar) draws past the shrinking bounds, and the screen behind
      // never shows through it. With no matching card (a deeper route pushed on top), keep corners
      // square.
      .then(
        if (fullScreen) {
          Modifier.graphicsLayer {
              val shouldClip = sharedState.isMatchFound && corner > 0.dp
              shape = containerShape
              clip = shouldClip
            }
            .background(backdrop)
        } else {
          Modifier
        }
      )
  }
}
