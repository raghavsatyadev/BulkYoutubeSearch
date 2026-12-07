package io.github.raghavsatyadev.bys.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Corner radius between two rows of a segmented list. */
val SegmentedInnerCorner: Dp = 8.dp

/** Gap between two rows of a segmented list, so the group reads as one block. */
val SegmentedGap: Dp = 2.dp

/**
 * The shape of row [index] of a [count]-row segmented list: the group reads as one rounded block,
 * [outer] on its outside corners and [inner] where two rows meet. A lone row is rounded all round.
 */
fun segmentedItemShape(
  index: Int,
  count: Int,
  outer: Dp = 24.dp,
  inner: Dp = SegmentedInnerCorner,
): RoundedCornerShape {
  if (count <= 1) return RoundedCornerShape(outer)
  val top = if (index == 0) outer else inner
  val bottom = if (index == count - 1) outer else inner
  return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}
