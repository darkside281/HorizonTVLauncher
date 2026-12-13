package com.horizontv.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.horizontv.launcher.model.AccentPreset
import com.horizontv.launcher.model.SurprisePick
import com.horizontv.launcher.model.SurpriseSourceFilter
import com.horizontv.launcher.model.SurpriseTypeFilter
import java.util.Locale

@Composable
fun SurpriseMeDialog(
  pick: SurprisePick?,
  isLoading: Boolean,
  error: String?,
  typeFilter: SurpriseTypeFilter,
  sourceFilter: SurpriseSourceFilter,
  serverLabel: String?,
  accent: AccentPreset,
  onSelectFilter: (SurpriseTypeFilter) -> Unit,
  onSelectSource: (SurpriseSourceFilter) -> Unit,
  onSpinAgain: () -> Unit,
  onWatchNow: (SurprisePick) -> Unit,
  onDismiss: () -> Unit,
) {
  val primaryBtnRequester = remember { FocusRequester() }
  val spinBtnRequester = remember { FocusRequester() }

  LaunchedEffect(pick?.itemId, isLoading) {
    if (!isLoading) {
      runCatching {
        if (pick != null) primaryBtnRequester.requestFocus() else spinBtnRequester.requestFocus()
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.72f))
        .padding(horizontal = 64.dp, vertical = 38.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0C1220),
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
          .widthIn(max = 880.dp)
          .fillMaxWidth()
          .height(500.dp),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          // Background fanart
          if (pick?.backdropImage != null) {
            Image(
              bitmap = pick.backdropImage,
              contentDescription = pick.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    0.0f to Color(0xFF0A0F1A).copy(alpha = 0.55f),
                    0.35f to Color(0xFF0A0F1A).copy(alpha = 0.42f),
                    0.68f to Color(0xFF0A0F1A).copy(alpha = 0.86f),
                    1.0f to Color(0xFF0A0F1A).copy(alpha = 0.97f),
                  ),
                ),
            )
          } else {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.linearGradient(
                    listOf(
                      accent.primary.copy(alpha = 0.22f),
                      Color(0xFF0B111E),
                      Color(0xFF070B14),
                    ),
                  ),
                ),
            )
          }

          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            // Top bar: Header + Type Filter Pills + Close
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color = accent.primary.copy(alpha = 0.20f),
                  border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.48f)),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Casino,
                    contentDescription = null,
                    tint = accent.primary,
                    modifier = Modifier
                      .padding(8.dp)
                      .size(20.dp),
                  )
                }
                Column {
                  Text(
                    text = "Movie Night Picker",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                  )
                  Text(
                    text = when {
                      pick?.provider != null -> "Unwatched from ${pick.provider.label}"
                      pick?.streamingItem != null -> {
                        val svc = pick.streamingItem.offers.firstOrNull()?.providerName
                        if (!svc.isNullOrBlank()) "Streaming on $svc • My Services" else "Picked from your streaming services"
                      }
                      else -> "Unwatched & streaming picks"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f),
                  )
                }
              }

              Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  SurpriseTypeFilter.entries.forEach { filter ->
                    SurpriseFilterPill(
                      label = filter.label,
                      selected = typeFilter == filter,
                      accent = accent,
                      onClick = { onSelectFilter(filter) },
                    )
                  }
                  Spacer(Modifier.width(4.dp))
                  SurpriseIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    accent = accent,
                    onClick = onDismiss,
                  )
                }

                if (serverLabel != null) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    SurpriseSourceFilter.entries.forEach { src ->
                      val srcLabel = if (src == SurpriseSourceFilter.SERVER) serverLabel else src.label
                      SurpriseFilterPill(
                        label = srcLabel,
                        selected = sourceFilter == src,
                        accent = accent,
                        onClick = { onSelectSource(src) },
                      )
                    }
                  }
                }
              }
            }

            // Center / Bottom Details
            if (isLoading) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth(),
                contentAlignment = Alignment.Center,
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  CircularProgressIndicator(color = accent.primary)
                  Text(
                    text = "Finding something great to watch…",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.86f),
                  )
                }
              }
            } else if (pick == null) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth(),
                contentAlignment = Alignment.Center,
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  Text(
                    text = error ?: "No unwatched titles found for this filter.",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.85f),
                  )
                  SurpriseActionButton(
                    icon = Icons.Rounded.Refresh,
                    label = "Try Again",
                    primary = true,
                    accent = accent,
                    onClick = onSpinAgain,
                    modifier = Modifier.focusRequester(spinBtnRequester),
                  )
                }
              }
            } else {
              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                if (pick.logoImage != null) {
                  Image(
                    bitmap = pick.logoImage,
                    contentDescription = pick.title,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomStart,
                    modifier = Modifier
                      .height(78.dp)
                      .widthIn(max = 360.dp),
                  )
                } else {
                  Text(
                    text = pick.title,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                // Metadata chips row
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  SurpriseMetaChip(if (pick.isShow) "TV Show" else "Movie", accent.primary)
                  pick.year?.let { SurpriseMetaChip(it.toString(), Color.White.copy(alpha = 0.85f)) }
                  pick.runtimeMinutes?.let { mins ->
                    val label = if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m"
                    SurpriseMetaChip(label, Color.White.copy(alpha = 0.85f))
                  }
                  pick.rating?.let { r ->
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(3.dp),
                      modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF5C518).copy(alpha = 0.20f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFFF5C518),
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text = String.format(Locale.US, "%.1f", r),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFF5C518),
                      )
                    }
                  }
                  pick.ageRating?.let { SurpriseMetaChip(it, Color.White.copy(alpha = 0.78f)) }
                  if (pick.genres.isNotEmpty()) {
                    Text(
                      text = pick.genres.joinToString(" • "),
                      style = MaterialTheme.typography.labelMedium,
                      color = Color.White.copy(alpha = 0.72f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                if (!pick.overview.isNullOrBlank()) {
                  Text(
                    text = pick.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 700.dp),
                  )
                }

                Spacer(Modifier.height(4.dp))

                Row(
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  val watchLabel = when {
                    pick.provider != null -> "Watch on ${pick.provider.label}"
                    pick.streamingItem?.offers?.size == 1 -> "Watch on ${pick.streamingItem.offers.first().providerName}"
                    else -> "Watch Options"
                  }
                  SurpriseActionButton(
                    icon = Icons.Rounded.PlayArrow,
                    label = watchLabel,
                    primary = true,
                    accent = accent,
                    onClick = { onWatchNow(pick) },
                    modifier = Modifier.focusRequester(primaryBtnRequester),
                  )
                  SurpriseActionButton(
                    icon = Icons.Rounded.Casino,
                    label = "Spin Again",
                    primary = false,
                    accent = accent,
                    onClick = onSpinAgain,
                    modifier = Modifier.focusRequester(spinBtnRequester),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SurpriseMetaChip(text: String, textColor: Color) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = Color.White.copy(alpha = 0.11f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
      color = textColor,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
    )
  }
}

@Composable
private fun SurpriseFilterPill(
  label: String,
  selected: Boolean,
  accent: AccentPreset,
  onClick: () -> Unit,
) {
  var focused by remember { mutableStateOf(false) }
  val bg by animateColorAsState(
    targetValue = when {
      focused -> accent.primary
      selected -> accent.primary.copy(alpha = 0.24f)
      else -> Color.White.copy(alpha = 0.08f)
    },
    label = "surpriseFilterBg",
  )
  Surface(
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(
      width = if (focused) 2.dp else 1.dp,
      color = when {
        focused -> Color.White
        selected -> accent.primary.copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.14f)
      },
    ),
    modifier = Modifier
      .onFocusChanged { focused = it.isFocused }
      .clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
      color = if (focused) accent.onPrimary else Color.White,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
    )
  }
}

@Composable
private fun SurpriseActionButton(
  icon: ImageVector,
  label: String,
  primary: Boolean,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var focused by remember { mutableStateOf(false) }
  val bg by animateColorAsState(
    targetValue = when {
      focused -> accent.primary
      primary -> accent.primary.copy(alpha = 0.28f)
      else -> Color.White.copy(alpha = 0.10f)
    },
    label = "surpriseActionBg",
  )
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = bg,
    border = BorderStroke(
      width = if (focused) 2.2.dp else 1.dp,
      color = when {
        focused -> Color.White
        primary -> accent.primary.copy(alpha = 0.75f)
        else -> Color.White.copy(alpha = 0.18f)
      },
    ),
    modifier = modifier
      .onFocusChanged { focused = it.isFocused }
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (focused) accent.onPrimary else Color.White,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = if (focused) accent.onPrimary else Color.White,
      )
    }
  }
}

@Composable
private fun SurpriseIconButton(
  icon: ImageVector,
  contentDescription: String,
  accent: AccentPreset,
  onClick: () -> Unit,
) {
  var focused by remember { mutableStateOf(false) }
  Surface(
    shape = CircleShape,
    color = if (focused) accent.primary else Color.White.copy(alpha = 0.10f),
    border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) Color.White else Color.White.copy(alpha = 0.18f)),
    modifier = Modifier
      .size(36.dp)
      .onFocusChanged { focused = it.isFocused }
      .clickable(onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = if (focused) accent.onPrimary else Color.White,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}
