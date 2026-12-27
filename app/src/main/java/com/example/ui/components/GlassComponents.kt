package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ambient blurred Monet orbs placed behind the main scaffold content for depth & glassmorphism.
 */
@Composable
fun MonetAmbientBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val primaryOrb = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
  val secondaryOrb = MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f)
  val tertiaryOrb = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)

  val orbBlurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    Modifier.blur(64.dp)
  } else {
    Modifier
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .offset(x = 60.dp, y = (-40).dp)
        .size(260.dp)
        .then(orbBlurModifier)
        .clip(CircleShape)
        .background(
          Brush.radialGradient(
            colors = listOf(primaryOrb, Color.Transparent),
          )
        ),
    )
    Box(
      modifier = Modifier
        .align(Alignment.CenterStart)
        .offset(x = (-80).dp, y = (-60).dp)
        .size(240.dp)
        .then(orbBlurModifier)
        .clip(CircleShape)
        .background(
          Brush.radialGradient(
            colors = listOf(secondaryOrb, Color.Transparent),
          )
        ),
    )
    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .offset(x = 40.dp, y = 40.dp)
        .size(220.dp)
        .then(orbBlurModifier)
        .clip(CircleShape)
        .background(
          Brush.radialGradient(
            colors = listOf(tertiaryOrb, Color.Transparent),
          )
        ),
    )

    CompositionLocalProvider(
      LocalContentColor provides MaterialTheme.colorScheme.onBackground,
    ) {
      content()
    }
  }
}

/**
 * Translucent Monet-tinted glass card with subtle highlight border.
 */
@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(22.dp),
  highlighted: Boolean = false,
  tonalElevation: Dp = 2.dp,
  content: @Composable () -> Unit,
) {
  val containerColor = if (highlighted) {
    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
  } else {
    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
  }

  val borderColor = if (highlighted) {
    MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
  } else {
    MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
  }

  val contentColor = if (highlighted) {
    MaterialTheme.colorScheme.onPrimaryContainer
  } else {
    MaterialTheme.colorScheme.onSurface
  }

  Surface(
    modifier = modifier,
    shape = shape,
    color = containerColor,
    contentColor = contentColor,
    tonalElevation = tonalElevation,
    border = BorderStroke(1.dp, borderColor),
    content = content,
  )
}
