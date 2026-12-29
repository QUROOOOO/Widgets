package com.archak.tessera.core.designsystem

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Official Material 3 Expressive spring physics constants from m3.material.io:
 * - Spatial specs are underdamped (< 1.0 damping) for organic movement & shape morphs.
 * - Effects specs are critically damped (1.0 damping) so color & alpha never overshoot.
 */
object M3ExpressiveMotion {

  fun <T> fastSpatial(): SpringSpec<T> = spring(
    dampingRatio = 0.6f,
    stiffness = 800f,
  )

  fun <T> defaultSpatial(): SpringSpec<T> = spring(
    dampingRatio = 0.8f,
    stiffness = 380f,
  )

  fun <T> slowSpatial(): SpringSpec<T> = spring(
    dampingRatio = 0.8f,
    stiffness = 200f,
  )

  fun <T> fastEffects(): SpringSpec<T> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 3800f,
  )

  fun <T> defaultEffects(): SpringSpec<T> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 1600f,
  )

  fun <T> slowEffects(): SpringSpec<T> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 800f,
  )
}

fun Modifier.expressiveBounceClick(
  enabled: Boolean = true,
  pressedScale: Float = 0.96f,
  onClick: () -> Unit,
): Modifier = composed {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed && enabled) pressedScale else 1f,
    animationSpec = M3ExpressiveMotion.fastSpatial(),
    label = "expressiveBounceScale",
  )
  this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .clickable(
      interactionSource = interactionSource,
      indication = null,
      enabled = enabled,
      onClick = onClick,
    )
}
