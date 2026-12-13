package com.horizontv.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.horizontv.launcher.model.AccentPreset
import com.horizontv.launcher.model.HomeTileSize
import com.horizontv.launcher.model.StreamingSearchItem
import com.horizontv.launcher.model.TileCornerStyle
import com.horizontv.launcher.model.TileFocusStyle
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun TrendingRowSection(
  items: List<StreamingSearchItem>,
  regionLabel: String,
  accent: AccentPreset,
  cardSurface: Color,
  tileSize: HomeTileSize,
  listState: LazyListState,
  upFocusRequester: FocusRequester?,
  downFocusRequester: FocusRequester?,
  focusRequesterFor: (String) -> FocusRequester,
  onFocused: (StreamingSearchItem) -> Unit,
  onClickItem: (StreamingSearchItem) -> Unit,
  onOpenMoreTrending: () -> Unit = {},
  compactVerticalPadding: Boolean = false,
  cornerStyle: TileCornerStyle = TileCornerStyle.ROUNDED,
  focusStyle: TileFocusStyle = TileFocusStyle.GLOW,
  tileOpacity: Float = 1.0f,
  tileSpacingDp: Dp = 18.dp,
) {
  if (items.isEmpty()) return
  val verticalPad = if (compactVerticalPadding) 10.dp else 16.dp
  val scope = rememberCoroutineScope()

  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 36.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "Trending on Your Services",
        style = MaterialTheme.typography.titleLarge,
        color = Color.White,
      )
      Surface(
        shape = RoundedCornerShape(50),
        color = accent.primary.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.42f)),
      ) {
        Text(
          text = regionLabel,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = accent.primary,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
        )
      }
    }

    LazyRow(
      state = listState,
      horizontalArrangement = Arrangement.spacedBy(tileSpacingDp),
      contentPadding = PaddingValues(top = verticalPad, bottom = verticalPad, start = 36.dp, end = 64.dp),
    ) {
      itemsIndexed(items = items, key = { _, it -> "tr_${it.id}" }) { idx, item ->
        TrendingPosterCard(
          item = item,
          accent = accent,
          cardSurface = cardSurface,
          tileSize = tileSize,
          cornerStyle = cornerStyle,
          focusStyle = focusStyle,
          tileOpacity = tileOpacity,
          blockLeft = idx == 0,
          blockRight = false,
          focusRequester = focusRequesterFor(item.id),
          upFocusRequester = upFocusRequester,
          downFocusRequester = downFocusRequester,
          onFocused = { onFocused(item) },
          onClick = { onClickItem(item) },
        )
      }
      item(key = "tr_more_tile") {
        TrendingMoreTile(
          accent = accent,
          cardSurface = cardSurface,
          tileSize = tileSize,
          cornerStyle = cornerStyle,
          focusStyle = focusStyle,
          tileOpacity = tileOpacity,
          upFocusRequester = upFocusRequester,
          downFocusRequester = downFocusRequester,
          onFocused = {
            items.lastOrNull()?.let(onFocused)
            scope.launch {
              listState.animateScrollToItem(items.size)
              listState.animateScrollBy(160f)
            }
          },
          onClick = onOpenMoreTrending,
        )
      }
    }
  }
}

@Composable
private fun TrendingMoreTile(
  accent: AccentPreset,
  cardSurface: Color,
  tileSize: HomeTileSize,
  cornerStyle: TileCornerStyle,
  focusStyle: TileFocusStyle,
  tileOpacity: Float,
  upFocusRequester: FocusRequester?,
  downFocusRequester: FocusRequester?,
  onFocused: () -> Unit,
  onClick: () -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }
  val cardHeight = tileSize.heightDp.dp
  val cardWidth = (tileSize.heightDp * 1.45f).coerceAtLeast(136f).dp
  val cornerRadius = cornerStyle.radiusDp.dp
  val cardShape = RoundedCornerShape(cornerRadius)
  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.06f else 1.0f,
    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
    label = "trMoreScale",
  )
  val borderColor by animateColorAsState(
    targetValue = when {
      !isFocused -> accent.primary.copy(alpha = 0.36f)
      focusStyle == TileFocusStyle.OUTLINE -> Color.White
      else -> accent.primary
    },
    label = "trMoreBorder",
  )

  Box(
    modifier = Modifier
      .zIndex(if (isFocused) 2f else 0f)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
        alpha = if (isFocused) 1f else tileOpacity.coerceIn(0.45f, 1f)
      }
      .width(cardWidth)
      .height(cardHeight)
      .clip(cardShape)
      .focusProperties {
        if (upFocusRequester != null) up = upFocusRequester
        if (downFocusRequester != null) down = downFocusRequester
        right = FocusRequester.Cancel
      }
      .onFocusChanged { fs ->
        isFocused = fs.isFocused
        if (fs.isFocused) onFocused()
      }
      .clickable(onClick = onClick),
  ) {
    Surface(
      shape = cardShape,
      color = if (isFocused) accent.primary.copy(alpha = 0.24f) else cardSurface.copy(alpha = 0.88f),
      border = BorderStroke(if (isFocused) 2.4.dp else 1.2.dp, borderColor),
      modifier = Modifier.fillMaxSize(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.GridView,
          contentDescription = null,
          tint = accent.primary,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = "More Trending",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Movies & TV",
          style = MaterialTheme.typography.labelSmall,
          color = accent.primary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun TrendingPosterCard(
  item: StreamingSearchItem,
  accent: AccentPreset,
  cardSurface: Color,
  tileSize: HomeTileSize,
  cornerStyle: TileCornerStyle,
  focusStyle: TileFocusStyle,
  tileOpacity: Float,
  blockLeft: Boolean,
  blockRight: Boolean,
  focusRequester: FocusRequester,
  upFocusRequester: FocusRequester?,
  downFocusRequester: FocusRequester?,
  onFocused: () -> Unit,
  onClick: () -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }

  // Match the Hero / Continue Watching 16:9 card proportions so cards are large, readable,
  // and fit cleanly inside the single-row dock without ever clipping vertically.
  val cardHeight = tileSize.heightDp.dp
  val cardWidth = (tileSize.widthDp * 1.18f).coerceAtLeast(196f).dp
  val posterWidth = (tileSize.heightDp * 0.68f).dp
  val isCompactHeight = tileSize.heightDp < 100
  val cornerRadius = cornerStyle.radiusDp.dp
  val cardShape = RoundedCornerShape(cornerRadius)

  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.06f else 1.0f,
    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
    label = "trScale",
  )
  val borderColor by animateColorAsState(
    targetValue = when {
      !isFocused -> Color.White.copy(alpha = 0.14f)
      focusStyle == TileFocusStyle.OUTLINE -> Color.White
      focusStyle == TileFocusStyle.ZOOM -> Color.White.copy(alpha = 0.25f)
      else -> accent.primary
    },
    label = "trBorder",
  )

  val topProvider = item.offers.firstOrNull()?.providerName
  val scoreLabel = when {
    item.imdbScore != null -> "★ ${String.format(Locale.US, "%.1f", item.imdbScore)}"
    item.tomatoMeter != null -> "${item.tomatoMeter}%"
    else -> null
  }

  Box(
    modifier = Modifier
      .zIndex(if (isFocused) 2f else 0f)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
        alpha = if (isFocused) 1f else tileOpacity.coerceIn(0.35f, 1f)
      }
      .then(
        if (isFocused && focusStyle == TileFocusStyle.GLOW) {
          Modifier.drawBehind {
            val pad = 7.dp.toPx()
            drawRoundRect(
              color = accent.glow.copy(alpha = 0.38f),
              topLeft = Offset(-pad, -pad),
              size = Size(size.width + pad * 2, size.height + pad * 2),
              cornerRadius = CornerRadius((cornerRadius + 6.dp).toPx()),
            )
          }
        } else {
          Modifier
        },
      )
      .width(cardWidth)
      .height(cardHeight)
      .clip(cardShape)
      .focusRequester(focusRequester)
      .focusProperties {
        if (upFocusRequester != null) up = upFocusRequester
        if (downFocusRequester != null) down = downFocusRequester
        if (blockLeft) left = FocusRequester.Cancel
        if (blockRight) right = FocusRequester.Cancel
      }
      .onFocusChanged { fs ->
        isFocused = fs.isFocused
        if (fs.isFocused) onFocused()
      }
      .clickable(onClick = onClick),
  ) {
    Surface(
      shape = cardShape,
      color = cardSurface.copy(alpha = 0.92f),
      border = BorderStroke(
        width = if (isFocused) 2.4.dp else 1.dp,
        color = borderColor,
      ),
      modifier = Modifier.fillMaxSize(),
    ) {
      Row(modifier = Modifier.fillMaxSize()) {
        // Left: Crisp uncropped 2:3 Poster
        Box(
          modifier = Modifier
            .width(posterWidth)
            .height(cardHeight)
            .background(Color.Black.copy(alpha = 0.35f)),
        ) {
          if (item.poster != null) {
            Image(
              bitmap = item.poster,
              contentDescription = item.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.linearGradient(
                    listOf(accent.primary.copy(alpha = 0.32f), cardSurface),
                  ),
                ),
            )
          }
        }

        // Right: Readable Title, Rating/Year & Service Chip (zero clipping at any tile size)
        Column(
          modifier = Modifier
            .weight(1f)
            .height(cardHeight)
            .background(
              Brush.horizontalGradient(
                listOf(
                  Color(0xFF0B111E).copy(alpha = 0.96f),
                  Color(0xFF10192B).copy(alpha = 0.90f),
                ),
              ),
            )
            .padding(
              horizontal = 10.dp,
              vertical = if (isCompactHeight) 6.dp else 8.dp,
            ),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.Bold,
              lineHeight = 16.sp,
            ),
            color = Color.White,
            maxLines = if (isCompactHeight) 1 else 2,
            overflow = TextOverflow.Ellipsis,
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (scoreLabel != null) {
              Text(
                text = scoreLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFFF5C518),
                maxLines = 1,
              )
            }
            if (item.year != null) {
              Text(
                text = item.year.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1,
              )
            }
          }

          if (!topProvider.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = accent.primary.copy(alpha = 0.20f),
              border = BorderStroke(0.8.dp, accent.primary.copy(alpha = 0.45f)),
            ) {
              Text(
                text = topProvider,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
              )
            }
          }
        }
      }
    }
  }
}
