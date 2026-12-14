package com.horizontv.launcher.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsInputHdmi
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizontv.launcher.model.AccentPreset
import com.horizontv.launcher.model.AppInfo
import com.horizontv.launcher.model.ContinueWatchingItem
import com.horizontv.launcher.model.HomeTileSize
import com.horizontv.launcher.model.JustWatchRegion
import com.horizontv.launcher.model.LauncherUiState
import com.horizontv.launcher.model.ResolvedAppRow
import com.horizontv.launcher.model.RowTileEntry
import com.horizontv.launcher.model.StreamingSearchItem
import com.horizontv.launcher.model.TileCornerStyle
import com.horizontv.launcher.model.TileFocusStyle
import com.horizontv.launcher.model.WeatherIconStyle
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class TheaterSectionTab(val label: String) {
  HOME("Home"),
  MOVIES("Movies"),
  SHOWS("TV Shows"),
  APPS("Apps"),
}

private sealed class TheaterHeroEntry {
  abstract val id: String
  abstract val title: String
  abstract val badgeLabel: String

  data class ContinueEntry(val item: ContinueWatchingItem) : TheaterHeroEntry() {
    override val id: String get() = "cw:${item.itemId}"
    override val title: String get() = item.title
    override val badgeLabel: String get() = "On Deck"
  }

  data class TrendingEntry(val item: StreamingSearchItem) : TheaterHeroEntry() {
    override val id: String get() = "tr:${item.id}"
    override val title: String get() = item.title
    override val badgeLabel: String get() = "Trending"
  }
}

@Composable
fun TheaterHeroHome(
  state: LauncherUiState,
  cardSurface: Color,
  accent: AccentPreset,
  tileSize: HomeTileSize,
  tileCornerStyle: TileCornerStyle,
  tileFocusStyle: TileFocusStyle,
  heroRow: ResolvedAppRow,
  extraRows: List<ResolvedAppRow>,
  onLaunchApp: (AppInfo) -> Unit,
  onOpenFolder: (String) -> Unit,
  onOpenAppMenu: (AppInfo, String?) -> Unit,
  onToggleSearch: () -> Unit,
  onOpenSurpriseMe: () -> Unit,
  onOpenTvInputs: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenSystemSettings: () -> Unit,
  onFocusContinueWatchingItem: (ContinueWatchingItem) -> Unit,
  onClearContinueWatchingHover: () -> Unit,
  onOpenContinueWatchingItem: (ContinueWatchingItem) -> Unit,
  onOpenTrendingDetails: (StreamingSearchItem) -> Unit,
  onOpenTrendingBrowser: () -> Unit,
  homeFocusTrigger: Int,
  modifier: Modifier = Modifier,
) {
  var activeTab by remember { mutableStateOf(TheaterSectionTab.HOME) }
  val topBarFocusRequester = remember { FocusRequester() }
  val heroStripEntryRequester = remember { FocusRequester() }
  val appsEntryRequester = remember { FocusRequester() }
  val scrollState = rememberScrollState()

  // Live clock for top-right status strip
  var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
    while (true) {
      currentTimeMillis = System.currentTimeMillis()
      val remainder = currentTimeMillis % 60_000L
      delay((60_000L - remainder).coerceAtLeast(1_000L))
    }
  }
  val timeText = remember(currentTimeMillis, state.settings.use24HourClock) {
    val pattern = if (state.settings.use24HourClock) "HH:mm" else "h:mm a"
    SimpleDateFormat(pattern, Locale.getDefault()).format(Date(currentTimeMillis))
  }

  // Build hero strip entries according to active tab
  val heroEntries: List<TheaterHeroEntry> = remember(
    activeTab,
    state.continueWatchingItems,
    state.trendingItems,
  ) {
    when (activeTab) {
      TheaterSectionTab.HOME -> {
        if (state.continueWatchingItems.isNotEmpty()) {
          state.continueWatchingItems.map { TheaterHeroEntry.ContinueEntry(it) }
        } else {
          state.trendingItems.take(12).map { TheaterHeroEntry.TrendingEntry(it) }
        }
      }
      TheaterSectionTab.MOVIES -> {
        val cwMovies = state.continueWatchingItems.filter { !it.isEpisode }.map { TheaterHeroEntry.ContinueEntry(it) }
        val trMovies = state.trendingItems.filter { !it.objectType.equals("SHOW", ignoreCase = true) }.take(12)
          .map { TheaterHeroEntry.TrendingEntry(it) }
        (cwMovies + trMovies).take(14)
      }
      TheaterSectionTab.SHOWS -> {
        val cwShows = state.continueWatchingItems.filter { it.isEpisode }.map { TheaterHeroEntry.ContinueEntry(it) }
        val trShows = state.trendingItems.filter { it.objectType.equals("SHOW", ignoreCase = true) }.take(12)
          .map { TheaterHeroEntry.TrendingEntry(it) }
        (cwShows + trShows).take(14)
      }
      TheaterSectionTab.APPS -> emptyList()
    }
  }

  var focusedHeroId by remember { mutableStateOf<String?>(null) }
  val activeHeroEntry = remember(heroEntries, focusedHeroId) {
    heroEntries.firstOrNull { it.id == focusedHeroId } ?: heroEntries.firstOrNull()
  }

  // Cache 16:9 backdrops and Metahub ClearLogos for Trending items
  val trendingBackdropCache = remember { mutableStateMapOf<String, ImageBitmap>() }
  val trendingLogoCache = remember { mutableStateMapOf<String, ImageBitmap>() }

  LaunchedEffect(activeHeroEntry?.id) {
    when (val entry = activeHeroEntry) {
      is TheaterHeroEntry.ContinueEntry -> {
        onFocusContinueWatchingItem(entry.item)
      }
      is TheaterHeroEntry.TrendingEntry -> {
        onClearContinueWatchingHover()
        val item = entry.item
        val backdropUrl = item.backdropUrl
        if (!backdropUrl.isNullOrBlank() && trendingBackdropCache[item.id] == null) {
          val bmp = withContext(Dispatchers.IO) { fetchScaledBitmap(backdropUrl, 1280, 720) }
          if (bmp != null) trendingBackdropCache[item.id] = bmp
        }
        val imdbId = item.imdbId
        if (!imdbId.isNullOrBlank() && trendingLogoCache[item.id] == null) {
          val logoUrl = "https://images.metahub.space/logo/medium/$imdbId/img"
          val logo = withContext(Dispatchers.IO) { fetchScaledBitmap(logoUrl, 600, 220) }
          if (logo != null) trendingLogoCache[item.id] = logo
        }
      }
      null -> onClearContinueWatchingHover()
    }
  }

  // Initial focus onto the first hero card (or apps row)
  LaunchedEffect(homeFocusTrigger, activeTab, heroEntries.isNotEmpty()) {
    delay(80)
    runCatching {
      if (activeTab != TheaterSectionTab.APPS && heroEntries.isNotEmpty()) {
        heroStripEntryRequester.requestFocus()
      } else {
        appsEntryRequester.requestFocus()
      }
    }
  }

  val heroShadow = remember {
    Shadow(
      color = Color.Black.copy(alpha = 0.72f),
      offset = Offset(0f, 3f),
      blurRadius = 14f,
    )
  }

  val pinnedQuickApps = remember(heroRow.entries) {
    heroRow.entries.filterIsInstance<RowTileEntry.AppEntry>().map { it.app }.take(6)
  }

  Column(
    modifier = modifier.fillMaxSize(),
  ) {
    // ═══════════════════════════════════════════════════
    // 1. COMPACT THEATER TOP NAVIGATION BAR
    // ═══════════════════════════════════════════════════
    Surface(
      color = Color(0xCC090C12),
      border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 32.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Left: Search + Quick-Launch Pinned App Icons
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (state.settings.showSearchBar) {
            TheaterTopIconBtn(
              icon = Icons.Rounded.Search,
              contentDescription = "Search",
              accent = accent,
              onClick = onToggleSearch,
              modifier = Modifier
                .focusRequester(topBarFocusRequester)
                .focusProperties {
                  up = FocusRequester.Cancel
                  left = FocusRequester.Cancel
                  down = if (activeTab != TheaterSectionTab.APPS && heroEntries.isNotEmpty()) heroStripEntryRequester else appsEntryRequester
                },
            )
          }
          pinnedQuickApps.forEachIndexed { idx, app ->
            TheaterQuickAppIcon(
              app = app,
              accent = accent,
              onClick = { onLaunchApp(app) },
              modifier = Modifier
                .then(if (!state.settings.showSearchBar && idx == 0) Modifier.focusRequester(topBarFocusRequester) else Modifier)
                .focusProperties {
                  up = FocusRequester.Cancel
                  if (!state.settings.showSearchBar && idx == 0) left = FocusRequester.Cancel
                  down = if (activeTab != TheaterSectionTab.APPS && heroEntries.isNotEmpty()) heroStripEntryRequester else appsEntryRequester
                },
            )
          }
        }

        // Right: Section Tabs + Weather + Clock + Customize + Settings
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TheaterSectionTab.entries.forEach { tab ->
            TheaterNavTab(
              label = tab.label,
              selected = activeTab == tab,
              accent = accent,
              onClick = { activeTab = tab },
              modifier = Modifier.focusProperties {
                up = FocusRequester.Cancel
                down = if (activeTab != TheaterSectionTab.APPS && heroEntries.isNotEmpty()) heroStripEntryRequester else appsEntryRequester
              },
            )
          }

          Box(
            modifier = Modifier
              .width(1.dp)
              .height(18.dp)
              .background(Color.White.copy(alpha = 0.16f)),
          )

          if (state.settings.weatherEnabled && state.weatherData != null) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              WeatherConditionIcon(
                condition = state.weatherData.condition,
                style = WeatherIconStyle.fromId(state.settings.weatherIconStyle),
                accent = accent,
                size = 18.dp,
              )
              Text(
                text = "${state.weatherData.currentTemp}°",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White.copy(alpha = 0.90f),
                maxLines = 1,
              )
            }
          }

          if (state.settings.showClock) {
            Text(
              text = timeText,
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
              ),
              color = Color.White.copy(alpha = 0.84f),
              maxLines = 1,
            )
          }

          if (state.settings.showSurpriseMeButton) {
            TheaterTopIconBtn(
              icon = Icons.Rounded.Casino,
              contentDescription = "Surprise Me",
              accent = accent,
              onClick = onOpenSurpriseMe,
              modifier = Modifier.focusProperties {
                up = FocusRequester.Cancel
                down = if (activeTab != TheaterSectionTab.APPS && heroEntries.isNotEmpty()) heroStripEntryRequester else appsEntryRequester
              },
            )
          }

          if (state.settings.showTvInputsButton && state.tvInputs.isNotEmpty()) {
            TheaterTopIconBtn(
              icon = Icons.Rounded.SettingsInputHdmi,
              contentDescription = "TV Inputs",
              accent = accent,
              onClick = onOpenTvInputs,
              modifier = Modifier.focusProperties {
                up = FocusRequester.Cancel
                down = if (activeTab != TheaterSectionTab.APPS && heroEntries.isNotEmpty()) heroStripEntryRequester else appsEntryRequester
              },
            )
          }

          TheaterTopIconBtn(
            icon = Icons.Rounded.Palette,
            contentDescription = "Customize Horizon",
            accent = accent,
            onClick = onOpenSettings,
            modifier = Modifier.focusProperties {
              up = FocusRequester.Cancel
              down = if (activeTab != TheaterSectionTab.APPS && heroEntries.isNotEmpty()) heroStripEntryRequester else appsEntryRequester
            },
          )

          TheaterTopIconBtn(
            icon = Icons.Rounded.Settings,
            contentDescription = "System Settings",
            accent = accent,
            onClick = onOpenSystemSettings,
            modifier = Modifier.focusProperties {
              up = FocusRequester.Cancel
              right = FocusRequester.Cancel
              down = if (activeTab != TheaterSectionTab.APPS && heroEntries.isNotEmpty()) heroStripEntryRequester else appsEntryRequester
            },
          )
        }
      }
    }

    // ═══════════════════════════════════════════════════
    // 2. MAIN SCROLLABLE BODY (HERO SHOWCASE + ROWS)
    // ═══════════════════════════════════════════════════
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(scrollState)
        .padding(bottom = 36.dp),
    ) {
      if (activeTab != TheaterSectionTab.APPS && heroEntries.isNotEmpty()) {
        // FULL-BLEED CINEMATIC HERO SHOWCASE + OVERLAPPING 16:9 STRIP
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(445.dp),
        ) {
          // Backdrop image for the focused hero item
          val heroImage: ImageBitmap? = when (val entry = activeHeroEntry) {
            is TheaterHeroEntry.ContinueEntry ->
              state.continueWatchingHoverSlide?.image ?: entry.item.thumbnail
            is TheaterHeroEntry.TrendingEntry ->
              trendingBackdropCache[entry.item.id] ?: entry.item.poster
            null -> null
          }

          Crossfade(
            targetState = heroImage,
            animationSpec = tween(durationMillis = 480),
            label = "theaterHeroBackdrop",
            modifier = Modifier.fillMaxSize(),
          ) { img ->
            if (img != null) {
              Image(
                bitmap = img,
                contentDescription = activeHeroEntry?.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }

          // Cinematic left-to-right + bottom vignette gradients
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.horizontalGradient(
                  0.0f to Color(0xEC090C12),
                  0.38f to Color(0xBB090C12),
                  0.68f to Color(0x33090C12),
                  1.0f to Color(0x22090C12),
                ),
              ),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  0.0f to Color(0x22090C12),
                  0.52f to Color.Transparent,
                  0.82f to Color(0xCC090C12),
                  1.0f to Color(0xFA090C12),
                ),
              ),
          )

          // Top-right badge ("On Deck" / "Trending")
          activeHeroEntry?.let { entry ->
            Surface(
              shape = RoundedCornerShape(50),
              color = Color.Black.copy(alpha = 0.42f),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 18.dp, end = 36.dp),
            ) {
              Text(
                text = entry.badgeLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
              )
            }
          }

          // Left Hero Info Block (ClearLogo / Title, Metadata, Synopsis, Progress Bar)
          Column(
            modifier = Modifier
              .align(Alignment.TopStart)
              .fillMaxWidth(0.54f)
              .padding(start = 42.dp, top = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            val logoBmp: ImageBitmap? = when (val entry = activeHeroEntry) {
              is TheaterHeroEntry.ContinueEntry -> state.continueWatchingHoverSlide?.logoImage
              is TheaterHeroEntry.TrendingEntry -> trendingLogoCache[entry.item.id]
              null -> null
            }

            if (logoBmp != null) {
              Image(
                bitmap = logoBmp,
                contentDescription = activeHeroEntry?.title,
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                modifier = Modifier
                  .height(74.dp)
                  .fillMaxWidth(0.82f),
              )
            } else {
              Text(
                text = activeHeroEntry?.title.orEmpty(),
                style = MaterialTheme.typography.displaySmall.copy(
                  fontSize = 36.sp,
                  lineHeight = 40.sp,
                  fontWeight = FontWeight.Bold,
                  shadow = heroShadow,
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }

            when (val entry = activeHeroEntry) {
              is TheaterHeroEntry.ContinueEntry -> {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (entry.item.badge.isNotBlank()) {
                    TheaterMetaBadge(text = entry.item.badge)
                  }
                  Text(
                    text = entry.item.provider.label,
                    style = MaterialTheme.typography.labelMedium.copy(shadow = heroShadow),
                    color = Color.White.copy(alpha = 0.78f),
                  )
                }
                if (entry.item.subtitle.isNotBlank()) {
                  Text(
                    text = entry.item.subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(shadow = heroShadow),
                    color = Color.White.copy(alpha = 0.86f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                // Progress bar + remaining time
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  modifier = Modifier.padding(top = 4.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .width(210.dp)
                      .height(3.5.dp)
                      .clip(RoundedCornerShape(50))
                      .background(Color.White.copy(alpha = 0.24f)),
                  ) {
                    Box(
                      modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(entry.item.progress.coerceIn(0.04f, 1f))
                        .background(Color.White),
                    )
                  }
                  if (entry.item.remainingLabel.isNotBlank()) {
                    Text(
                      text = entry.item.remainingLabel,
                      style = MaterialTheme.typography.labelSmall.copy(shadow = heroShadow),
                      color = Color.White.copy(alpha = 0.82f),
                    )
                  }
                }
              }

              is TheaterHeroEntry.TrendingEntry -> {
                val item = entry.item
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  TheaterMetaBadge(text = item.ageCertification ?: item.typeLabel)
                  item.year?.let {
                    Text(
                      text = "$it",
                      style = MaterialTheme.typography.labelMedium.copy(shadow = heroShadow),
                      color = Color.White.copy(alpha = 0.82f),
                    )
                  }
                  if (item.genres.isNotEmpty()) {
                    Text(
                      text = item.genres.take(3).joinToString(", "),
                      style = MaterialTheme.typography.labelMedium.copy(shadow = heroShadow),
                      color = Color.White.copy(alpha = 0.80f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  item.imdbScore?.let { score ->
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFFF5C518),
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text = String.format(Locale.US, "%.1f", score),
                        style = MaterialTheme.typography.labelMedium.copy(
                          fontWeight = FontWeight.SemiBold,
                          shadow = heroShadow,
                        ),
                        color = Color.White,
                      )
                    }
                  }
                }
                if (!item.shortDescription.isNullOrBlank()) {
                  Text(
                    text = item.shortDescription,
                    style = MaterialTheme.typography.bodyMedium.copy(shadow = heroShadow),
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              null -> Unit
            }
          }

          // Overlapping 16:9 Landscape Strip at the bottom of the Hero
          val stripListState = rememberLazyListState()
          LazyRow(
            state = stripListState,
            contentPadding = PaddingValues(horizontal = 42.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
              .align(Alignment.BottomStart)
              .fillMaxWidth()
              .padding(bottom = 14.dp),
          ) {
            itemsIndexed(heroEntries, key = { _, e -> e.id }) { idx, entry ->
              val thumb: ImageBitmap? = when (entry) {
                is TheaterHeroEntry.ContinueEntry -> entry.item.thumbnail
                is TheaterHeroEntry.TrendingEntry -> trendingBackdropCache[entry.item.id] ?: entry.item.poster
              }
              val subtitleText = when (entry) {
                is TheaterHeroEntry.ContinueEntry -> entry.item.remainingLabel.ifBlank { entry.item.subtitle }
                is TheaterHeroEntry.TrendingEntry -> entry.item.offers.firstOrNull()?.providerName ?: entry.item.typeLabel
              }
              TheaterLandscapeCard(
                title = entry.title,
                subtitle = subtitleText,
                image = thumb,
                progress = (entry as? TheaterHeroEntry.ContinueEntry)?.item?.progress,
                accent = accent,
                onFocused = { focusedHeroId = entry.id },
                onClick = {
                  when (entry) {
                    is TheaterHeroEntry.ContinueEntry -> onOpenContinueWatchingItem(entry.item)
                    is TheaterHeroEntry.TrendingEntry -> onOpenTrendingDetails(entry.item)
                  }
                },
                modifier = Modifier
                  .then(if (idx == 0) Modifier.focusRequester(heroStripEntryRequester) else Modifier)
                  .focusProperties {
                    up = topBarFocusRequester
                    if (idx == 0) left = FocusRequester.Cancel
                  },
              )
            }
          }
        }
      }

      // ═══════════════════════════════════════════════════
      // 3. SECONDARY ROWS BELOW THE HERO
      // ═══════════════════════════════════════════════════
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xF5090C12))
          .padding(top = 16.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
      ) {
        // Trending row below the Hero (when Home tab is showing Continue Watching in the hero)
        if (activeTab == TheaterSectionTab.HOME &&
          state.continueWatchingItems.isNotEmpty() &&
          state.trendingItems.isNotEmpty()
        ) {
          val trListState = rememberLazyListState()
          val trRequesters = remember { mutableStateMapOf<String, FocusRequester>() }
          val regionLabel = remember(state.settings.justWatchRegion) {
            JustWatchRegion.fromCode(state.settings.justWatchRegion).label
          }
          TrendingRowSection(
            items = state.trendingItems,
            regionLabel = regionLabel,
            accent = accent,
            cardSurface = cardSurface,
            tileSize = tileSize,
            listState = trListState,
            upFocusRequester = heroStripEntryRequester,
            downFocusRequester = appsEntryRequester,
            focusRequesterFor = { id -> trRequesters.getOrPut(id) { FocusRequester() } },
            onFocused = {},
            onClickItem = onOpenTrendingDetails,
            onOpenMoreTrending = onOpenTrendingBrowser,
            cornerStyle = tileCornerStyle,
            focusStyle = tileFocusStyle,
          )
        }

        // Favorite & Custom App Rows (always accessible on Home & Apps tabs)
        val allAppRows = remember(heroRow, extraRows) { listOf(heroRow) + extraRows }
        allAppRows.forEachIndexed { rowIdx, row ->
          val rowApps = remember(row.entries) {
            row.entries.filterIsInstance<RowTileEntry.AppEntry>().map { it.app }
          }
          if (rowApps.isNotEmpty()) {
            val rowListState = rememberLazyListState()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = row.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White.copy(alpha = 0.90f),
                modifier = Modifier.padding(start = 26.dp),
              )
              LazyRow(
                state = rowListState,
                contentPadding = PaddingValues(horizontal = 26.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
              ) {
                itemsIndexed(rowApps, key = { _, app -> "${row.id}:${app.packageName}" }) { idx, app ->
                  FavoriteBannerCard(
                    app = app,
                    accent = accent,
                    cardSurface = cardSurface,
                    isReordering = false,
                    canMoveLeft = false,
                    canMoveRight = false,
                    onFocused = {},
                    onLaunch = { onLaunchApp(app) },
                    onOpenMenu = { onOpenAppMenu(app, row.id) },
                    onMoveLeft = {},
                    onMoveRight = {},
                    onFinishReorder = {},
                    tileSize = tileSize,
                    tileShape = row.tileShape,
                    cornerStyle = tileCornerStyle,
                    focusStyle = tileFocusStyle,
                    showTitle = state.settings.showTileTitles,
                    blockLeft = idx == 0,
                    blockRight = idx == rowApps.lastIndex,
                    cardFocusRequester = if (rowIdx == 0 && idx == 0) appsEntryRequester else remember { FocusRequester() },
                    upFocusRequester = if (rowIdx == 0) {
                      if (activeTab == TheaterSectionTab.APPS || heroEntries.isEmpty()) topBarFocusRequester else heroStripEntryRequester
                    } else {
                      null
                    },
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
private fun TheaterTopIconBtn(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(if (isFocused) 1.12f else 1f, spring(stiffness = 450f), label = "thBtnScale")
  val bg by animateColorAsState(
    if (isFocused) accent.primary else Color.White.copy(alpha = 0.08f),
    label = "thBtnBg",
  )
  Surface(
    shape = CircleShape,
    color = bg,
    border = BorderStroke(1.dp, if (isFocused) Color.White else Color.White.copy(alpha = 0.14f)),
    modifier = modifier
      .size(34.dp)
      .scale(scale)
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = if (isFocused) Color(0xFF0A0F18) else Color.White.copy(alpha = 0.90f),
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun TheaterQuickAppIcon(
  app: AppInfo,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(if (isFocused) 1.14f else 1f, spring(stiffness = 450f), label = "thAppScale")
  Surface(
    shape = RoundedCornerShape(9.dp),
    color = app.tintColor.copy(alpha = 0.92f),
    border = BorderStroke(
      width = if (isFocused) 2.dp else 1.dp,
      color = if (isFocused) Color.White else Color.White.copy(alpha = 0.16f),
    ),
    modifier = modifier
      .size(34.dp)
      .scale(scale)
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(onClick = onClick),
  ) {
    val bmp = app.icon ?: app.banner
    if (bmp != null) {
      Image(
        bitmap = bmp,
        contentDescription = app.label,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = app.label.take(1).uppercase(Locale.getDefault()),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
        )
      }
    }
  }
}

@Composable
private fun TheaterNavTab(
  label: String,
  selected: Boolean,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val bg by animateColorAsState(
    when {
      isFocused -> accent.primary
      selected -> Color.White.copy(alpha = 0.14f)
      else -> Color.Transparent
    },
    label = "thTabBg",
  )
  Surface(
    shape = RoundedCornerShape(50),
    color = bg,
    border = if (isFocused) BorderStroke(1.5.dp, Color.White) else null,
    modifier = modifier
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Normal,
      ),
      color = when {
        isFocused -> Color(0xFF0A0F18)
        selected -> Color.White
        else -> Color.White.copy(alpha = 0.68f)
      },
      modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
    )
  }
}

@Composable
private fun TheaterMetaBadge(text: String) {
  Surface(
    shape = RoundedCornerShape(4.dp),
    color = Color.White.copy(alpha = 0.14f),
    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.34f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = Color.White,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
private fun TheaterLandscapeCard(
  title: String,
  subtitle: String,
  image: ImageBitmap?,
  progress: Float?,
  accent: AccentPreset,
  onFocused: () -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(if (isFocused) 1.07f else 1f, spring(stiffness = 420f), label = "thCardScale")
  val shape = RoundedCornerShape(12.dp)

  Box(
    modifier = modifier
      .width(214.dp)
      .height(120.dp)
      .scale(scale)
      .clip(shape)
      .background(Color(0xFF161C28))
      .border(
        width = if (isFocused) 2.5.dp else 1.dp,
        color = if (isFocused) Color.White else Color.White.copy(alpha = 0.14f),
        shape = shape,
      )
      .onFocusChanged {
        isFocused = it.isFocused
        if (it.isFocused) onFocused()
      }
      .clickable(onClick = onClick),
  ) {
    if (image != null) {
      Image(
        bitmap = image,
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.PlayArrow,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.35f),
          modifier = Modifier.size(34.dp),
        )
      }
    }

    // Bottom readability gradient + Title
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.48f to Color.Transparent,
            1.0f to Color(0xDE080B10),
          ),
        ),
    )

    Column(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (subtitle.isNotBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.72f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    if (progress != null && progress > 0f) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .fillMaxWidth()
          .height(3.dp)
          .background(Color.White.copy(alpha = 0.22f)),
      ) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(progress.coerceIn(0.04f, 1f))
            .background(accent.primary),
        )
      }
    }
  }
}

private fun fetchScaledBitmap(urlStr: String, reqWidth: Int, reqHeight: Int): ImageBitmap? {
  return runCatching {
    val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
      connectTimeout = 4_000
      readTimeout = 5_000
      instanceFollowRedirects = true
      setRequestProperty("User-Agent", "HorizonTVLauncher/2.7")
    }
    try {
      if (conn.responseCode !in 200..299) return null
      val bytes = conn.inputStream.use { it.readBytes() }
      if (bytes.isEmpty()) return null
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
      var inSample = 1
      if (bounds.outWidth > reqWidth || bounds.outHeight > reqHeight) {
        val halfW = bounds.outWidth / 2
        val halfH = bounds.outHeight / 2
        while (halfW / inSample >= reqWidth && halfH / inSample >= reqHeight) {
          inSample *= 2
        }
      }
      val opts = BitmapFactory.Options().apply { inSampleSize = inSample }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
    } finally {
      conn.disconnect()
    }
  }.getOrNull()
}
