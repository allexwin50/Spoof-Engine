package com.example.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

data class FloatingNavItem(
  val route: String,
  @StringRes val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

/**
 * Floating pill navigation bar with 3 equal fixed-width buttons,
 * darker Monet-tinted surfaces, and smooth color-only selection transitions.
 */
@Composable
fun FloatingPillNavBar(
  items: List<FloatingNavItem>,
  currentRoute: String,
  onSelect: (FloatingNavItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrimBaseColor = MaterialTheme.colorScheme.background
  val bottomScrim = Brush.verticalGradient(
    0.0f to Color.Transparent,
    0.35f to scrimBaseColor.copy(alpha = 0.62f),
    0.70f to scrimBaseColor.copy(alpha = 0.92f),
    1.0f to scrimBaseColor,
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .background(bottomScrim)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(start = 14.dp, end = 14.dp, top = 28.dp, bottom = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surfaceContainer,
      contentColor = MaterialTheme.colorScheme.onSurface,
      tonalElevation = 0.dp,
      shadowElevation = 0.dp,
      modifier = Modifier
        .widthIn(max = 420.dp)
        .fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items.forEach { item ->
          val selected = currentRoute == item.route
          val label = stringResource(item.labelRes)

          val bgColor by animateColorAsState(
            targetValue = if (selected) {
              MaterialTheme.colorScheme.secondaryContainer
            } else {
              MaterialTheme.colorScheme.surfaceContainerHigh
            },
            animationSpec = tween(durationMillis = 180),
            label = "nav_item_bg_${item.route}",
          )
          val fgColor by animateColorAsState(
            targetValue = if (selected) {
              MaterialTheme.colorScheme.onSecondaryContainer
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            animationSpec = tween(durationMillis = 180),
            label = "nav_item_fg_${item.route}",
          )

          Surface(
            shape = CircleShape,
            color = bgColor,
            contentColor = fgColor,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clip(CircleShape)
              .clickable(
                role = Role.Tab,
                onClick = { onSelect(item) },
              )
              .testTag("nav_${item.route}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}
