package com.horizontv.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.horizontv.launcher.model.AccentPreset
import com.horizontv.launcher.model.SeasonalTrending
import com.horizontv.launcher.model.StreamingSearchItem
import com.horizontv.launcher.model.TrendingBrowserTab
import java.util.Locale

@Composable
fun TrendingBrowserDialog(
  regionCode: String,
  serviceCount: Int,
  activeTab: TrendingBrowserTab,
  movies: List<StreamingSearchItem>,
  shows: List<StreamingSearchItem>,
  seasonalItems: List<StreamingSearchItem>,
  hasMoreMovies: Boolean,
  hasMoreShows: Boolean,
  hasMoreSeasonal: Boolean,
  isLoading: Boolean,
  accent: AccentPreset,
  onSelectTab: (TrendingBrowserTab) -> Unit,
  onLoadMore: () -> Unit,
  onClickItem: (StreamingSearchItem) -> Unit,
  onDismiss: () -> Unit,
) {
  val moviesTabRequester = remember { FocusRequester() }
  val seasonal = remember { SeasonalTrending.current() }
  val activeItems = when (activeTab) {
    TrendingBrowserTab.MOVIES -> movies
    TrendingBrowserTab.SHOWS -> shows
    TrendingBrowserTab.SEASONAL -> seasonalItems
  }
  val hasMore = when (activeTab) {
    TrendingBrowserTab.MOVIES -> hasMoreMovies
    TrendingBrowserTab.SHOWS -> hasMoreShows
    TrendingBrowserTab.SEASONAL -> hasMoreSeasonal
  }

  LaunchedEffect(Unit) {
    runCatching { moviesTabRequester.requestFocus() }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.74f))
        .padding(horizontal = 48.dp, vertical = 28.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0B111E),
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
          .widthIn(max = 1020.dp)
          .fillMaxWidth()
          .height(570.dp),
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          // Header: Title + Movies/TV Tabs + Close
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
                  imageVector = Icons.Rounded.LocalFireDepartment,
                  contentDescription = null,
                  tint = accent.primary,
                  modifier = Modifier
                    .padding(8.dp)
                    .size(20.dp),
                )
              }
              Column {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "Trending on Your Services",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                  )
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.primary.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.42f)),
                  ) {
                    Text(
                      text = regionCode,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = accent.primary,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
                Text(
                  text = if (activeTab == TrendingBrowserTab.SEASONAL && seasonal != null) {
                    seasonal.subtitle
                  } else {
                    "Filtered to your $serviceCount selected streaming services • Ad-free"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.65f),
                )
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              TrendingBrowserTabPill(
                label = if (movies.isNotEmpty()) "Movies (${movies.size})" else "Movies",
                selected = activeTab == TrendingBrowserTab.MOVIES,
                accent = accent,
                onClick = { onSelectTab(TrendingBrowserTab.MOVIES) },
                modifier = Modifier.focusRequester(moviesTabRequester),
              )
              TrendingBrowserTabPill(
                label = if (shows.isNotEmpty()) "TV Shows (${shows.size})" else "TV Shows",
                selected = activeTab == TrendingBrowserTab.SHOWS,
                accent = accent,
                onClick = { onSelectTab(TrendingBrowserTab.SHOWS) },
              )
              if (seasonal != null) {
                val seasonalAccent = accent.copy(primary = seasonal.accentColor)
                TrendingBrowserTabPill(
                  label = if (seasonalItems.isNotEmpty()) {
                    "${seasonal.emoji} ${seasonal.label} (${seasonalItems.size})"
                  } else {
                    "${seasonal.emoji} ${seasonal.label}"
                  },
                  selected = activeTab == TrendingBrowserTab.SEASONAL,
                  accent = seasonalAccent,
                  onClick = { onSelectTab(TrendingBrowserTab.SEASONAL) },
                )
              }
              Spacer(Modifier.width(4.dp))
              TrendingBrowserCloseButton(accent = accent, onClick = onDismiss)
            }
          }

          // Grid Content
          if (isLoading && activeItems.isEmpty()) {
            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator(color = accent.primary)
                Text(
                  text = "Loading trending titles…",
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White.copy(alpha = 0.80f),
                )
              }
            }
          } else if (activeItems.isEmpty()) {
            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "No trending titles found for your selected streaming services.",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.75f),
              )
            }
          } else {
            LazyVerticalGrid(
              columns = GridCells.Fixed(4),
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
              contentPadding = PaddingValues(vertical = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(items = activeItems, key = { "tb_${it.id}" }) { item ->
                TrendingBrowserGridCard(
                  item = item,
                  accent = accent,
                  onClick = { onClickItem(item) },
                )
              }

              if (hasMore) {
                item(span = { GridItemSpan(4) }) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(top = 6.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    TrendingLoadMoreButton(
                      isLoading = isLoading,
                      accent = accent,
                      onClick = onLoadMore,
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
}

@Composable
private fun TrendingBrowserGridCard(
  item: StreamingSearchItem,
  accent: AccentPreset,
  onClick: () -> Unit,
) {
  var focused by remember { mutableStateOf(false) }
  val topProvider = item.offers.firstOrNull()?.providerName
  val scoreLabel = when {
    item.imdbScore != null -> "★ ${String.format(Locale.US, "%.1f", item.imdbScore)}"
    item.tomatoMeter != null -> "${item.tomatoMeter}%"
    else -> null
  }
  val borderColor by animateColorAsState(
    targetValue = if (focused) accent.primary else Color.White.copy(alpha = 0.12f),
    label = "tbCardBorder",
  )

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFF121B2E),
    border = BorderStroke(if (focused) 2.4.dp else 1.dp, borderColor),
    modifier = Modifier
      .fillMaxWidth()
      .height(104.dp)
      .clip(RoundedCornerShape(14.dp))
      .onFocusChanged { focused = it.isFocused }
      .clickable(onClick = onClick),
  ) {
    Row(modifier = Modifier.fillMaxSize()) {
      Box(
        modifier = Modifier
          .width(70.dp)
          .height(104.dp)
          .background(Color.Black.copy(alpha = 0.40f)),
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
                  listOf(accent.primary.copy(alpha = 0.28f), Color(0xFF0E1525)),
                ),
              ),
          )
        }
      }

      Column(
        modifier = Modifier
          .weight(1f)
          .height(104.dp)
          .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold,
            lineHeight = 16.sp,
          ),
          color = Color.White,
          maxLines = 2,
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

@Composable
private fun TrendingBrowserTabPill(
  label: String,
  selected: Boolean,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var focused by remember { mutableStateOf(false) }
  val bg by animateColorAsState(
    targetValue = when {
      focused -> accent.primary
      selected -> accent.primary.copy(alpha = 0.24f)
      else -> Color.White.copy(alpha = 0.08f)
    },
    label = "tbTabBg",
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
    modifier = modifier
      .onFocusChanged { focused = it.isFocused }
      .clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
      color = if (focused) accent.onPrimary else Color.White,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
  }
}

@Composable
private fun TrendingLoadMoreButton(
  isLoading: Boolean,
  accent: AccentPreset,
  onClick: () -> Unit,
) {
  var focused by remember { mutableStateOf(false) }
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (focused) accent.primary else Color.White.copy(alpha = 0.10f),
    border = BorderStroke(
      width = if (focused) 2.dp else 1.dp,
      color = if (focused) Color.White else Color.White.copy(alpha = 0.18f),
    ),
    modifier = Modifier
      .onFocusChanged { focused = it.isFocused }
      .clickable(enabled = !isLoading, onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          color = if (focused) accent.onPrimary else accent.primary,
          strokeWidth = 2.dp,
          modifier = Modifier.size(16.dp),
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.ExpandMore,
          contentDescription = null,
          tint = if (focused) accent.onPrimary else Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = if (isLoading) "Loading more…" else "Load More Titles",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = if (focused) accent.onPrimary else Color.White,
      )
    }
  }
}

@Composable
private fun TrendingBrowserCloseButton(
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
        imageVector = Icons.Rounded.Close,
        contentDescription = "Close",
        tint = if (focused) accent.onPrimary else Color.White,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}
