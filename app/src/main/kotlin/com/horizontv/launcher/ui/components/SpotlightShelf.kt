package com.horizontv.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.horizontv.launcher.data.JustWatchClient
import com.horizontv.launcher.model.AccentPreset
import com.horizontv.launcher.model.ContinueWatchingItem
import com.horizontv.launcher.model.SpotlightShelfTab
import com.horizontv.launcher.model.StreamingSearchItem
import com.horizontv.launcher.model.TileCornerStyle

@Composable
fun EditorialSpotlightShelf(
  activeTab: SpotlightShelfTab,
  continueItems: List<ContinueWatchingItem>,
  trendingItems: List<StreamingSearchItem>,
  accent: AccentPreset,
  cardSurface: Color,
  cornerStyle: TileCornerStyle,
  shelfEntryRequester: FocusRequester,
  upFocusRequester: FocusRequester?,
  downFocusRequester: FocusRequester?,
  onSelectTab: (SpotlightShelfTab) -> Unit,
  onFocusContinueItem: (ContinueWatchingItem) -> Unit,
  onClickContinueItem: (ContinueWatchingItem) -> Unit,
  onFocusTrendingItem: (StreamingSearchItem) -> Unit,
  onClickTrendingItem: (StreamingSearchItem) -> Unit,
  onOpenMoreTrending: () -> Unit,
  compactHeight: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val effectiveTab = when {
    activeTab == SpotlightShelfTab.CONTINUE && continueItems.isNotEmpty() -> SpotlightShelfTab.CONTINUE
    activeTab == SpotlightShelfTab.TRENDING && trendingItems.isNotEmpty() -> SpotlightShelfTab.TRENDING
    continueItems.isNotEmpty() -> SpotlightShelfTab.CONTINUE
    trendingItems.isNotEmpty() -> SpotlightShelfTab.TRENDING
    else -> activeTab
  }

  val cardHeight = if (compactHeight) 144.dp else 182.dp
  val expandedWidth = if (compactHeight) 272.dp else 340.dp
  val posterWidth = if (compactHeight) 104.dp else 128.dp

  val listState = rememberLazyListState()
  val cardRequesters = remember { mutableMapOf<String, FocusRequester>() }
  var expandedIndex by remember(effectiveTab) { mutableIntStateOf(0) }
  val backdropClient = remember { JustWatchClient() }

  val firstVisibleCardRequester: FocusRequester? = when (effectiveTab) {
    SpotlightShelfTab.CONTINUE -> {
      val idx = listState.firstVisibleItemIndex.coerceIn(0, (continueItems.size - 1).coerceAtLeast(0))
      continueItems.getOrNull(idx)?.let { cardRequesters.getOrPut("cw_${it.itemId}") { FocusRequester() } }
    }
    SpotlightShelfTab.TRENDING -> {
      val idx = listState.firstVisibleItemIndex.coerceIn(0, (trendingItems.size - 1).coerceAtLeast(0))
      trendingItems.getOrNull(idx)?.let { cardRequesters.getOrPut("tr_${it.id}") { FocusRequester() } }
    }
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Editorial Tab Strip: Continue  |  Trending (always mounted -> guaranteed focus anchor!)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(22.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val tabs = buildList {
        if (continueItems.isNotEmpty()) add(SpotlightShelfTab.CONTINUE)
        if (trendingItems.isNotEmpty()) add(SpotlightShelfTab.TRENDING)
        if (isEmpty()) {
          add(SpotlightShelfTab.CONTINUE)
          add(SpotlightShelfTab.TRENDING)
        }
      }
      tabs.forEachIndexed { idx, tab ->
        SpotlightTabText(
          label = tab.label,
          selected = effectiveTab == tab,
          accent = accent,
          onClick = { onSelectTab(tab) },
          modifier = Modifier
            .then(if (idx == 0) Modifier.focusRequester(shelfEntryRequester) else Modifier)
            .focusProperties {
              if (upFocusRequester != null) up = upFocusRequester
              if (firstVisibleCardRequester != null) {
                down = firstVisibleCardRequester
              } else if (downFocusRequester != null) {
                down = downFocusRequester
              }
              if (idx == 0) left = FocusRequester.Cancel
              if (idx == tabs.lastIndex) right = FocusRequester.Cancel
            },
        )
      }
    }

    if (effectiveTab == SpotlightShelfTab.CONTINUE && continueItems.isNotEmpty()) {
      LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(end = 48.dp),
      ) {
        itemsIndexed(items = continueItems, key = { _, it -> "sp_cw_${it.provider.id}_${it.itemId}" }) { idx, item ->
          val isExpanded = idx == expandedIndex
          val req = cardRequesters.getOrPut("cw_${item.itemId}") { FocusRequester() }
          SpotlightHeroCard(
            title = item.title,
            subtitle = listOf(item.subtitle, item.remainingLabel, item.provider.label)
              .filter { it.isNotBlank() }
              .joinToString(" · "),
            posterImage = item.thumbnail,
            landscapeImage = item.thumbnail,
            progress = item.progress,
            isExpanded = isExpanded,
            cardHeight = cardHeight,
            expandedWidth = expandedWidth,
            posterWidth = posterWidth,
            accent = accent,
            cardSurface = cardSurface,
            cornerRadiusDp = cornerStyle.radiusDp,
            blockLeft = idx == 0,
            blockRight = idx == continueItems.lastIndex,
            upFocusRequester = shelfEntryRequester,
            downFocusRequester = downFocusRequester,
            focusRequester = req,
            onFocused = {
              expandedIndex = idx
              onFocusContinueItem(item)
            },
            onClick = { onClickContinueItem(item) },
          )
        }
      }
    } else if (trendingItems.isNotEmpty()) {
      LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(end = 48.dp),
      ) {
        itemsIndexed(items = trendingItems, key = { _, it -> "sp_tr_${it.id}" }) { idx, item ->
          val isExpanded = idx == expandedIndex
          val req = cardRequesters.getOrPut("tr_${item.id}") { FocusRequester() }
          val landscapeBitmap by produceState<ImageBitmap?>(
            initialValue = null,
            key1 = item.id,
            key2 = isExpanded,
          ) {
            value = if (isExpanded) {
              val url = item.backdropUrl
                ?: item.imdbId?.let { "https://images.metahub.space/background/medium/$it/img" }
              url?.let { backdropClient.downloadBackdrop(it) }
            } else {
              null
            }
          }
          val topProvider = item.offers.firstOrNull()?.providerName.orEmpty()
          val subtitle = buildList {
            add(if (item.objectType.equals("SHOW", ignoreCase = true)) "Series" else "Film")
            item.genres.firstOrNull()?.let { add(it) }
            if (topProvider.isNotBlank()) add(topProvider)
          }.joinToString(" · ")

          SpotlightHeroCard(
            title = item.title,
            subtitle = subtitle,
            posterImage = item.poster,
            landscapeImage = landscapeBitmap ?: item.poster,
            progress = null,
            isExpanded = isExpanded,
            cardHeight = cardHeight,
            expandedWidth = expandedWidth,
            posterWidth = posterWidth,
            accent = accent,
            cardSurface = cardSurface,
            cornerRadiusDp = cornerStyle.radiusDp,
            blockLeft = idx == 0,
            blockRight = false,
            upFocusRequester = shelfEntryRequester,
            downFocusRequester = downFocusRequester,
            focusRequester = req,
            onFocused = {
              expandedIndex = idx
              onFocusTrendingItem(item)
            },
            onClick = { onClickTrendingItem(item) },
          )
        }
        item(key = "sp_tr_more") {
          SpotlightMoreCard(
            cardHeight = cardHeight,
            posterWidth = posterWidth,
            accent = accent,
            cardSurface = cardSurface,
            cornerRadiusDp = cornerStyle.radiusDp,
            upFocusRequester = shelfEntryRequester,
            downFocusRequester = downFocusRequester,
            onClick = onOpenMoreTrending,
          )
        }
      }
    } else {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(cardHeight),
        contentAlignment = Alignment.CenterStart,
      ) {
        Text(
          text = "Enable Continue Watching or Trending on Your Services to populate the Spotlight shelf.",
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.60f),
        )
      }
    }
  }
}

@Composable
private fun SpotlightTabText(
  label: String,
  selected: Boolean,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val textColor by animateColorAsState(
    targetValue = when {
      isFocused -> accent.onPrimary
      selected -> Color.White
      else -> Color.White.copy(alpha = 0.48f)
    },
    label = "spotlightTabText",
  )
  Surface(
    shape = RoundedCornerShape(50),
    color = if (isFocused) accent.primary else Color.Transparent,
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleMedium.copy(
        fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
      ),
      color = textColor,
      modifier = Modifier.padding(horizontal = if (isFocused) 14.dp else 2.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun SpotlightHeroCard(
  title: String,
  subtitle: String,
  posterImage: ImageBitmap?,
  landscapeImage: ImageBitmap?,
  progress: Float?,
  isExpanded: Boolean,
  cardHeight: Dp,
  expandedWidth: Dp,
  posterWidth: Dp,
  accent: AccentPreset,
  cardSurface: Color,
  cornerRadiusDp: Int,
  blockLeft: Boolean,
  blockRight: Boolean,
  upFocusRequester: FocusRequester?,
  downFocusRequester: FocusRequester?,
  focusRequester: FocusRequester?,
  onFocused: () -> Unit,
  onClick: () -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }
  val cardWidth by animateDpAsState(
    targetValue = if (isExpanded) expandedWidth else posterWidth,
    animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
    label = "spotlightWidth",
  )
  val shape = RoundedCornerShape(cornerRadiusDp.dp)
  val borderColor by animateColorAsState(
    targetValue = if (isFocused) Color.White else Color.White.copy(alpha = 0.12f),
    label = "spotlightBorder",
  )

  Column(
    modifier = Modifier.width(cardWidth),
    verticalArrangement = Arrangement.spacedBy(7.dp),
  ) {
    Surface(
      shape = shape,
      color = cardSurface,
      border = BorderStroke(if (isFocused) 2.5.dp else 1.dp, borderColor),
      modifier = Modifier
        .fillMaxWidth()
        .height(cardHeight)
        .clip(shape)
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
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
      Box(modifier = Modifier.fillMaxSize()) {
        val activeBmp = if (isExpanded) (landscapeImage ?: posterImage) else (posterImage ?: landscapeImage)
        if (activeBmp != null) {
          Image(
            bitmap = activeBmp,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.linearGradient(
                  listOf(accent.primary.copy(alpha = 0.30f), cardSurface),
                ),
              ),
          )
        }

        if (progress != null && progress > 0.01f) {
          Box(
            modifier = Modifier
              .align(Alignment.BottomStart)
              .fillMaxWidth()
              .height(4.dp)
              .background(Color.Black.copy(alpha = 0.55f)),
          ) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                .background(accent.primary),
            )
          }
        }
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 2.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (isExpanded && subtitle.isNotBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.62f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun SpotlightMoreCard(
  cardHeight: Dp,
  posterWidth: Dp,
  accent: AccentPreset,
  cardSurface: Color,
  cornerRadiusDp: Int,
  upFocusRequester: FocusRequester?,
  downFocusRequester: FocusRequester?,
  onClick: () -> Unit,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(cornerRadiusDp.dp)
  Surface(
    shape = shape,
    color = if (isFocused) accent.primary.copy(alpha = 0.28f) else cardSurface.copy(alpha = 0.80f),
    border = BorderStroke(
      width = if (isFocused) 2.5.dp else 1.dp,
      color = if (isFocused) Color.White else accent.primary.copy(alpha = 0.35f),
    ),
    modifier = Modifier
      .width(posterWidth)
      .height(cardHeight)
      .clip(shape)
      .focusProperties {
        if (upFocusRequester != null) up = upFocusRequester
        if (downFocusRequester != null) down = downFocusRequester
        right = FocusRequester.Cancel
      }
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(14.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = "More",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
      )
      Text(
        text = "Movies & TV",
        style = MaterialTheme.typography.labelSmall,
        color = accent.primary,
      )
    }
  }
}
