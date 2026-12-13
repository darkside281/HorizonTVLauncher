package com.horizontv.launcher.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.horizontv.launcher.data.JustWatchClient
import com.horizontv.launcher.model.AccentPreset
import com.horizontv.launcher.model.AppInfo
import com.horizontv.launcher.model.ExternalSearchProvider
import com.horizontv.launcher.model.JellyfinSearchItem
import com.horizontv.launcher.model.SearchProviderFilter
import com.horizontv.launcher.model.StreamingArtworkSource
import com.horizontv.launcher.model.StreamingOffer
import com.horizontv.launcher.model.StreamingSearchItem
import com.horizontv.launcher.model.SurpriseTypeFilter
import java.util.Locale
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun UniversalSearchDialog(
  query: String,
  selectedProvider: SearchProviderFilter,
  mediaTypeFilter: SurpriseTypeFilter = SurpriseTypeFilter.ANY,
  matchingApps: List<AppInfo>,
  isJellyfinConfigured: Boolean,
  isSearchingJellyfin: Boolean,
  jellyfinResults: List<JellyfinSearchItem>,
  jellyfinError: String?,
  isSearchingStreaming: Boolean,
  isLoadingMoreStreaming: Boolean = false,
  streamingResults: List<StreamingSearchItem>,
  streamingHasMore: Boolean = false,
  streamingError: String?,
  isServiceFilterActive: Boolean = false,
  justWatchRegionCode: String = "GB",
  showRottenTomatoes: Boolean = true,
  showAgeRating: Boolean = true,
  artworkSource: StreamingArtworkSource = StreamingArtworkSource.METAHUB,
  tmdbApiKey: String = "",
  openDetailsPopup: Boolean = true,
  recentSearches: List<String> = emptyList(),
  externalSearchProviders: List<ExternalSearchProvider>,
  appsProviderEnabled: Boolean,
  jellyfinProviderEnabled: Boolean,
  streamingProviderEnabled: Boolean,
  youtubeProviderEnabled: Boolean,
  webProviderEnabled: Boolean,
  accent: AccentPreset,
  onQueryChange: (String) -> Unit,
  onCommitRecentSearch: (String) -> Unit = {},
  onClearRecentSearches: () -> Unit = {},
  onVoiceSearch: () -> Unit = {},
  onSelectProvider: (SearchProviderFilter) -> Unit,
  onSelectMediaTypeFilter: (SurpriseTypeFilter) -> Unit = {},
  onLaunchApp: (AppInfo) -> Unit,
  onOpenJellyfinItem: (JellyfinSearchItem) -> Unit,
  onOpenStreamingOffer: (StreamingOffer) -> Unit,
  onLoadMoreStreaming: () -> Unit = {},
  onSearchExternalProvider: (ExternalSearchProvider, String) -> Unit,
  onSearchYouTube: (String) -> Unit,
  onSearchWeb: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val inputRequester = remember { FocusRequester() }
  val voiceButtonRequester = remember { FocusRequester() }
  val closeButtonRequester = remember { FocusRequester() }
  val firstFilterRequester = remember { FocusRequester() }
  val scrollState = rememberScrollState()
  val coroutineScope = rememberCoroutineScope()
  var detailsItemId by remember { mutableStateOf<String?>(null) }
  LaunchedEffect(query) {
    detailsItemId = null
  }
  val displayedStreamingResults = remember(streamingResults, mediaTypeFilter) {
    when (mediaTypeFilter) {
      SurpriseTypeFilter.ANY -> streamingResults
      SurpriseTypeFilter.MOVIES -> streamingResults.filter { !it.objectType.equals("SHOW", ignoreCase = true) }
      SurpriseTypeFilter.SHOWS -> streamingResults.filter { it.objectType.equals("SHOW", ignoreCase = true) }
    }
  }
  val displayedJellyfinResults = remember(jellyfinResults, mediaTypeFilter) {
    when (mediaTypeFilter) {
      SurpriseTypeFilter.ANY -> jellyfinResults
      SurpriseTypeFilter.MOVIES -> jellyfinResults.filter { !it.itemType.equals("Series", ignoreCase = true) }
      SurpriseTypeFilter.SHOWS -> jellyfinResults.filter { it.itemType.equals("Series", ignoreCase = true) }
    }
  }
  val hostView = LocalView.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val focusManager = LocalFocusManager.current

  fun findActivity(ctx: Context): Activity? {
    var current: Context? = ctx
    while (current is ContextWrapper) {
      if (current is Activity) return current
      current = current.baseContext
    }
    return null
  }

  fun hideDialogKeyboard() {
    keyboardController?.hide()
    val imm = hostView.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.hideSoftInputFromWindow(hostView.windowToken, 0)
    findActivity(hostView.context)?.window?.let { win ->
      WindowCompat.getInsetsController(win, hostView).hide(WindowInsetsCompat.Type.ime())
    }
    hostView.post {
      keyboardController?.hide()
      imm?.hideSoftInputFromWindow(hostView.windowToken, 0)
      findActivity(hostView.context)?.window?.let { win ->
        WindowCompat.getInsetsController(win, hostView).hide(WindowInsetsCompat.Type.ime())
      }
    }
  }

  fun dismissKeyboardAndMoveToResults() {
    if (query.trim().length >= 2) {
      onCommitRecentSearch(query)
    }
    focusManager.clearFocus(force = true)
    hideDialogKeyboard()
    val moved = runCatching { firstFilterRequester.requestFocus() }.isSuccess
    if (!moved) {
      focusManager.moveFocus(FocusDirection.Down)
    }
  }

  LaunchedEffect(Unit) {
    runCatching { inputRequester.requestFocus() }
  }

  DisposableEffect(Unit) {
    onDispose { hideDialogKeyboard() }
  }

  // Rendered as an in-window full-screen overlay (not a separate Android Dialog window)
  // so Android TV 11 / Nvidia Shield Gboard IME hide animations never get stuck on a Dialog leash.
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.66f))
      .pointerInput(Unit) {
        detectTapGestures {
          hideDialogKeyboard()
          onDismiss()
        }
      }
      .padding(horizontal = 36.dp, vertical = 28.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .width(860.dp)
        .height(540.dp)
        .pointerInput(Unit) { detectTapGestures { /* consume */ } },
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF0E1525),
      border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.16f)),
      shadowElevation = 28.dp,
    ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Header + Search Input
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            OutlinedTextField(
              value = query,
              onValueChange = onQueryChange,
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions = KeyboardActions(
                onSearch = { dismissKeyboardAndMoveToResults() },
                onDone = { dismissKeyboardAndMoveToResults() },
                onGo = { dismissKeyboardAndMoveToResults() },
                onNext = { dismissKeyboardAndMoveToResults() },
                onSend = { dismissKeyboardAndMoveToResults() },
              ),
              modifier = Modifier
                .weight(1f)
                .focusRequester(inputRequester)
                .focusProperties {
                  up = FocusRequester.Cancel
                  left = FocusRequester.Cancel
                  down = firstFilterRequester
                  right = voiceButtonRequester
                }
                .onFocusChanged { focusState ->
                  if (focusState.isFocused) {
                    coroutineScope.launch { scrollState.animateScrollTo(0) }
                  } else {
                    hideDialogKeyboard()
                  }
                }
                .onPreviewKeyEvent { keyEvent ->
                  val native = keyEvent.nativeKeyEvent
                  if (native.action == KeyEvent.ACTION_DOWN) {
                    when (native.keyCode) {
                      KeyEvent.KEYCODE_DPAD_DOWN,
                      KeyEvent.KEYCODE_ENTER,
                      KeyEvent.KEYCODE_NUMPAD_ENTER,
                      -> {
                        dismissKeyboardAndMoveToResults()
                        return@onPreviewKeyEvent true
                      }
                      KeyEvent.KEYCODE_DPAD_RIGHT -> if (query.isEmpty()) {
                        focusManager.clearFocus(force = true)
                        hideDialogKeyboard()
                        runCatching { voiceButtonRequester.requestFocus() }
                        return@onPreviewKeyEvent true
                      }
                    }
                  }
                  false
                },
              placeholder = {
                Text(
                  text = if (isJellyfinConfigured) {
                    "Search apps, Jellyfin movies & TV shows, YouTube, or web…"
                  } else {
                    "Search apps, YouTube, or web…"
                  },
                  color = Color.White.copy(alpha = 0.54f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Search,
                  contentDescription = null,
                  tint = accent.primary,
                )
              },
              trailingIcon = if (query.isNotEmpty()) {
                {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear Search",
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.clickable { onQueryChange("") },
                  )
                }
              } else {
                null
              },
              shape = RoundedCornerShape(16.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = accent.primary,
                unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                focusedContainerColor = Color.Black.copy(alpha = 0.36f),
                unfocusedContainerColor = Color.Black.copy(alpha = 0.26f),
                cursorColor = accent.primary,
              ),
            )

            QuickActionIcon(
              icon = Icons.Rounded.Mic,
              contentDescription = "Voice Search",
              accent = accent,
              onClick = {
                hideDialogKeyboard()
                onVoiceSearch()
              },
              modifier = Modifier
                .focusRequester(voiceButtonRequester)
                .focusProperties {
                  up = FocusRequester.Cancel
                  left = inputRequester
                  right = closeButtonRequester
                  down = firstFilterRequester
                },
            )

            QuickActionIcon(
              icon = Icons.Rounded.Close,
              contentDescription = "Close Search",
              accent = accent,
              onClick = onDismiss,
              modifier = Modifier
                .focusRequester(closeButtonRequester)
                .focusProperties {
                  up = FocusRequester.Cancel
                  right = FocusRequester.Cancel
                  left = voiceButtonRequester
                  down = firstFilterRequester
                },
            )
          }

          // Provider Filter Pills
          val jellyfinActive = isJellyfinConfigured && jellyfinProviderEnabled
          val effectiveProvider = when {
            selectedProvider == SearchProviderFilter.APPS && !appsProviderEnabled -> SearchProviderFilter.ALL
            selectedProvider == SearchProviderFilter.JELLYFIN && !jellyfinActive -> SearchProviderFilter.ALL
            selectedProvider == SearchProviderFilter.STREAMING && !streamingProviderEnabled -> SearchProviderFilter.ALL
            else -> selectedProvider
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val providers = buildList {
              add(SearchProviderFilter.ALL)
              if (streamingProviderEnabled) add(SearchProviderFilter.STREAMING)
              if (jellyfinActive) add(SearchProviderFilter.JELLYFIN)
              if (appsProviderEnabled) add(SearchProviderFilter.APPS)
            }
            providers.forEachIndexed { idx, provider ->
              val label = when (provider) {
                SearchProviderFilter.ALL -> "All Providers"
                SearchProviderFilter.APPS -> if (query.isNotBlank()) {
                  "Apps (${matchingApps.size})"
                } else {
                  "Apps"
                }
                SearchProviderFilter.JELLYFIN -> if (query.trim().length >= 2) {
                  "Jellyfin (${jellyfinResults.size})"
                } else {
                  "Jellyfin"
                }
                SearchProviderFilter.STREAMING -> if (query.trim().length >= 2) {
                  "Where to Watch (${streamingResults.size})"
                } else {
                  "Where to Watch"
                }
              }
              // Fixed chip widths so changing result counts never nudges neighbouring chips sideways
              val chipMinWidth = when (provider) {
                SearchProviderFilter.ALL -> 132.dp
                SearchProviderFilter.STREAMING -> 176.dp
                SearchProviderFilter.JELLYFIN -> 132.dp
                SearchProviderFilter.APPS -> 104.dp
              }
              ProviderFilterChip(
                label = label,
                selected = effectiveProvider == provider,
                accent = accent,
                onClick = { onSelectProvider(provider) },
                modifier = Modifier
                  .width(chipMinWidth)
                  .then(if (idx == 0) Modifier.focusRequester(firstFilterRequester) else Modifier)
                  .focusProperties {
                    up = inputRequester
                    if (idx == 0) {
                      left = FocusRequester.Cancel
                    }
                    if (idx == providers.lastIndex) {
                      right = closeButtonRequester
                    }
                  }
                  .onPreviewKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    if (native.action == KeyEvent.ACTION_DOWN) {
                      when (native.keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP -> {
                          runCatching { inputRequester.requestFocus() }
                          return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> if (idx == providers.lastIndex) {
                          runCatching { closeButtonRequester.requestFocus() }
                          return@onPreviewKeyEvent true
                        }
                      }
                    }
                    false
                  }
                  .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                      coroutineScope.launch { scrollState.animateScrollTo(0) }
                    }
                  },
              )
            }
          }

          // Movies / TV Shows Media Type Filter Pills
          if ((streamingProviderEnabled || jellyfinActive) && query.trim().length >= 2) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Type:",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.58f),
              )
              SurpriseTypeFilter.entries.forEachIndexed { idx, tf ->
                val label = when (tf) {
                  SurpriseTypeFilter.ANY -> "All Titles"
                  SurpriseTypeFilter.MOVIES -> "Movies Only"
                  SurpriseTypeFilter.SHOWS -> "TV Shows Only"
                }
                ProviderFilterChip(
                  label = label,
                  selected = mediaTypeFilter == tf,
                  accent = accent,
                  onClick = { onSelectMediaTypeFilter(tf) },
                  modifier = Modifier
                    .width(126.dp)
                    .focusProperties {
                      up = firstFilterRequester
                      if (idx == 0) left = FocusRequester.Cancel
                      if (idx == SurpriseTypeFilter.entries.lastIndex) right = FocusRequester.Cancel
                    },
                )
              }
            }
          }

          // Scrollable Results Body
          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(18.dp),
          ) {
            val showApps = appsProviderEnabled &&
              (effectiveProvider == SearchProviderFilter.ALL ||
                effectiveProvider == SearchProviderFilter.APPS)
            val showJellyfin = jellyfinActive &&
              (effectiveProvider == SearchProviderFilter.ALL ||
                effectiveProvider == SearchProviderFilter.JELLYFIN)
            val showStreaming = streamingProviderEnabled &&
              (effectiveProvider == SearchProviderFilter.ALL ||
                effectiveProvider == SearchProviderFilter.STREAMING)

            val hasStreamingItems = showStreaming && query.trim().length >= 2 && displayedStreamingResults.isNotEmpty()
            val hasJellyfinItems = showJellyfin && query.trim().length >= 2 && displayedJellyfinResults.isNotEmpty()
            val hasAppItems = showApps && query.isNotBlank() && matchingApps.isNotEmpty()

            fun moveFocusUpToFilters() {
              coroutineScope.launch { scrollState.animateScrollTo(0) }
              runCatching { firstFilterRequester.requestFocus() }
            }

            fun Modifier.topResultUpModifier(isTopRow: Boolean): Modifier = if (isTopRow) {
              this
                .focusProperties { up = firstFilterRequester }
                .onPreviewKeyEvent { keyEvent ->
                  if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                    keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                  ) {
                    moveFocusUpToFilters()
                    true
                  } else {
                    false
                  }
                }
            } else {
              this
            }

            // 0. Recent Searches (shown before typing so Search is immediately useful)
            if (query.isBlank()) {
              if (recentSearches.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = "RECENT SEARCHES",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.65f),
                      )
                      Text(
                        text = "• ${recentSearches.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.45f),
                      )
                    }
                    var isClearFocused by remember { mutableStateOf(false) }
                    Surface(
                      modifier = Modifier
                        .topResultUpModifier(true)
                        .onFocusChanged { isClearFocused = it.isFocused }
                        .clickable(onClick = onClearRecentSearches),
                      shape = RoundedCornerShape(50),
                      color = if (isClearFocused) accent.primary else Color.White.copy(alpha = 0.08f),
                      border = if (isClearFocused) {
                        BorderStroke(2.dp, Color.White)
                      } else {
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                      },
                    ) {
                      Text(
                        text = "Clear All",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isClearFocused) accent.onPrimary else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                      )
                    }
                  }

                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentSearches.chunked(2).forEachIndexed { rowIdx, pair ->
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        pair.forEach { term ->
                          ExternalProviderButton(
                            icon = Icons.Rounded.History,
                            label = term,
                            accent = accent,
                            onClick = {
                              onQueryChange(term)
                              onCommitRecentSearch(term)
                              hideDialogKeyboard()
                              runCatching { firstFilterRequester.requestFocus() }
                            },
                            modifier = Modifier
                              .weight(1f)
                              .topResultUpModifier(rowIdx == 0),
                          )
                        }
                        if (pair.size == 1) {
                          Spacer(modifier = Modifier.weight(1f))
                        }
                      }
                    }
                  }
                }
              } else {
                Text(
                  text = "Type a movie, TV show, or app name—or press the microphone button for voice search.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White.copy(alpha = 0.56f),
                )
              }
            }

            // 1. Where to Watch (JustWatch UK) — live streaming availability across Netflix, Prime, Disney+, etc.
            if (showStreaming && query.trim().length >= 2) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchSectionHeader(
                  icon = Icons.Rounded.Tv,
                  title = "Where to Watch (JustWatch $justWatchRegionCode)",
                  trailing = if (isSearchingStreaming) "Searching…" else "${displayedStreamingResults.size}",
                  accent = accent,
                )

                when {
                  isSearchingStreaming && streamingResults.isEmpty() -> {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      modifier = Modifier.padding(vertical = 6.dp),
                    ) {
                      CircularProgressIndicator(
                        color = accent.primary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp),
                      )
                      Text(
                        text = "Checking Netflix, Prime Video, Disney+ & more for \"${query.trim()}\"…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f),
                      )
                    }
                  }
                  streamingError != null -> {
                    Text(
                      text = streamingError,
                      style = MaterialTheme.typography.bodyMedium,
                      color = Color(0xFFFCA5A5),
                    )
                  }
                  displayedStreamingResults.isEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                      Text(
                        text = if (isServiceFilterActive) {
                          "No streaming matches found on your selected services for \"${query.trim()}\"."
                        } else {
                          "No streaming matches found on JustWatch for \"${query.trim()}\"."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.60f),
                      )
                      if (streamingHasMore || isLoadingMoreStreaming) {
                        ShowMoreStreamingButton(
                          isLoading = isLoadingMoreStreaming,
                          accent = accent,
                          onClick = onLoadMoreStreaming,
                          modifier = Modifier.topResultUpModifier(true),
                        )
                      }
                    }
                  }
                  else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                      displayedStreamingResults.forEachIndexed { idx, item ->
                        key(item.id) {
                          StreamingSearchResultCard(
                            item = item,
                            accent = accent,
                            isServiceFilterActive = isServiceFilterActive,
                            showRottenTomatoes = showRottenTomatoes,
                            showAgeRating = showAgeRating,
                            openDetailsPopup = openDetailsPopup,
                            onOpenDetails = {
                              onCommitRecentSearch(query)
                              hideDialogKeyboard()
                              detailsItemId = item.id
                            },
                            onOpenOffer = { offer ->
                              onCommitRecentSearch(query)
                              onOpenStreamingOffer(offer)
                            },
                            upTarget = if (idx == 0) firstFilterRequester else null,
                            onNavigateUp = if (idx == 0) ({ moveFocusUpToFilters() }) else null,
                          )
                        }
                      }
                      if (streamingHasMore || isLoadingMoreStreaming) {
                        ShowMoreStreamingButton(
                          isLoading = isLoadingMoreStreaming,
                          accent = accent,
                          onClick = onLoadMoreStreaming,
                        )
                      }
                    }
                  }
                }
              }
            }

            // 1. Jellyfin Movies & Shows Section (prioritized when user typed a query!)
            if (showJellyfin) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchSectionHeader(
                  icon = Icons.Rounded.Movie,
                  title = "Jellyfin Movies & TV Shows",
                  trailing = if (isSearchingJellyfin) "Searching…" else null,
                  accent = accent,
                )

                when {
                  query.trim().length < 2 -> {
                    Text(
                      text = "Type at least 2 letters to search your Jellyfin server and jump straight to any movie or TV show.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = Color.White.copy(alpha = 0.56f),
                    )
                  }
                  isSearchingJellyfin && jellyfinResults.isEmpty() -> {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      modifier = Modifier.padding(vertical = 6.dp),
                    ) {
                      CircularProgressIndicator(
                        color = accent.primary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp),
                      )
                      Text(
                        text = "Searching Jellyfin for \"${query.trim()}\"…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f),
                      )
                    }
                  }
                  jellyfinError != null -> {
                    Text(
                      text = jellyfinError,
                      style = MaterialTheme.typography.bodyMedium,
                      color = Color(0xFFFCA5A5),
                    )
                  }
                  displayedJellyfinResults.isEmpty() -> {
                    Text(
                      text = "No matching movies or TV shows found in Jellyfin for \"${query.trim()}\".",
                      style = MaterialTheme.typography.bodyMedium,
                      color = Color.White.copy(alpha = 0.60f),
                    )
                  }
                  else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                      displayedJellyfinResults.chunked(2).forEachIndexed { rowIdx, pair ->
                        val isTopRow = !hasStreamingItems && rowIdx == 0
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                          pair.forEach { item ->
                            JellyfinSearchResultCard(
                              item = item,
                              accent = accent,
                              onClick = { onOpenJellyfinItem(item) },
                              modifier = Modifier
                                .weight(1f)
                                .topResultUpModifier(isTopRow),
                            )
                          }
                          if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            // 2. Matching Apps Section (only shown once the user types a query, or as a hint on the Apps tab)
            if (showApps && (query.isNotBlank() || effectiveProvider == SearchProviderFilter.APPS)) {
              val showEmptyAppsNotice = effectiveProvider == SearchProviderFilter.APPS
              if (query.isBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  SearchSectionHeader(
                    icon = Icons.Rounded.Apps,
                    title = "Installed Apps",
                    trailing = null,
                    accent = accent,
                  )
                  Text(
                    text = "Type a name to search your installed apps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.56f),
                  )
                }
              } else if (matchingApps.isNotEmpty() || showEmptyAppsNotice) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  SearchSectionHeader(
                    icon = Icons.Rounded.Apps,
                    title = "Matching Apps",
                    trailing = "${matchingApps.size}",
                    accent = accent,
                  )

                  if (matchingApps.isEmpty()) {
                    Text(
                      text = "No installed apps match \"${query.trim()}\".",
                      style = MaterialTheme.typography.bodyMedium,
                      color = Color.White.copy(alpha = 0.56f),
                    )
                  } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      matchingApps.chunked(3).forEachIndexed { rowIdx, rowApps ->
                        val isTopRow = !hasStreamingItems && !hasJellyfinItems && rowIdx == 0
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                          rowApps.forEach { app ->
                            SearchAppChip(
                              app = app,
                              accent = accent,
                              onClick = {
                                onLaunchApp(app)
                                onDismiss()
                              },
                              modifier = Modifier
                                .weight(1f)
                                .topResultUpModifier(isTopRow),
                            )
                          }
                          repeat(3 - rowApps.size) {
                            Spacer(modifier = Modifier.weight(1f))
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            // 3. External Search Providers (Enabled Streaming Apps + YouTube & Web)
            if (query.trim().isNotEmpty()) {
              val trimmed = query.trim()
              val providerButtons: List<Triple<ImageVector, String, () -> Unit>> = buildList {
                externalSearchProviders.forEach { provider ->
                  add(
                    Triple(
                      Icons.Rounded.Tv,
                      "Search ${provider.label} for \"$trimmed\"",
                      { onSearchExternalProvider(provider, trimmed) },
                    ),
                  )
                }
                if (youtubeProviderEnabled) {
                  add(Triple(Icons.Rounded.PlayCircleOutline, "Search YouTube for \"$trimmed\"", { onSearchYouTube(trimmed) }))
                }
                if (webProviderEnabled) {
                  add(Triple(Icons.Rounded.Language, "Search Web for \"$trimmed\"", { onSearchWeb(trimmed) }))
                }
              }
              if (providerButtons.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  SearchSectionHeader(
                    icon = Icons.Rounded.Language,
                    title = "Search In Streaming Apps & Web",
                    trailing = null,
                    accent = accent,
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    providerButtons.chunked(2).forEachIndexed { rowIdx, pair ->
                      val isTopRow = !hasStreamingItems && !hasJellyfinItems && !hasAppItems && rowIdx == 0
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        pair.forEach { (icon, label, action) ->
                          ExternalProviderButton(
                            icon = icon,
                            label = label,
                            accent = accent,
                            onClick = action,
                            modifier = Modifier
                              .weight(1f)
                              .topResultUpModifier(isTopRow),
                          )
                        }
                        if (pair.size == 1) {
                          Spacer(modifier = Modifier.weight(1f))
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
    }

    val detailsItem = detailsItemId?.let { id -> streamingResults.firstOrNull { it.id == id } }
    if (detailsItem != null) {
      StreamingTitleDetailsDialog(
        item = detailsItem,
        accent = accent,
        isServiceFilterActive = isServiceFilterActive,
        showRottenTomatoes = showRottenTomatoes,
        showAgeRating = showAgeRating,
        artworkSource = artworkSource,
        tmdbApiKey = tmdbApiKey,
        onOpenOffer = { offer ->
          detailsItemId = null
          onOpenStreamingOffer(offer)
        },
        onDismiss = { detailsItemId = null },
      )
    }
  }

@Composable
private fun SearchSectionHeader(
  icon: ImageVector,
  title: String,
  trailing: String?,
  accent: AccentPreset,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = accent.primary,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = title.uppercase(),
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
      color = Color.White.copy(alpha = 0.65f),
    )
    if (!trailing.isNullOrBlank()) {
      Text(
        text = "• $trailing",
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.45f),
      )
    }
  }
}

@Composable
private fun ProviderFilterChip(
  label: String,
  selected: Boolean,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val bg by animateColorAsState(
    targetValue = when {
      isFocused -> accent.primary
      selected -> accent.primary.copy(alpha = 0.28f)
      else -> Color.White.copy(alpha = 0.08f)
    },
    label = "searchProviderBg",
  )
  val fg = if (isFocused) accent.onPrimary else Color.White

  Surface(
    modifier = modifier
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(50),
    color = bg,
    border = when {
      isFocused -> BorderStroke(2.dp, Color.White)
      selected -> BorderStroke(1.5.dp, accent.primary)
      else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    },
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
      color = fg,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 7.dp),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun JellyfinSearchResultCard(
  item: JellyfinSearchItem,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val bg by animateColorAsState(
    targetValue = if (isFocused) accent.primary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
    label = "jfSearchCardBg",
  )

  Surface(
    modifier = modifier
      .height(102.dp)
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    color = bg,
    border = if (isFocused) {
      BorderStroke(2.dp, Color.White)
    } else {
      BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    },
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Poster thumbnail
      Box(
        modifier = Modifier
          .width(56.dp)
          .height(82.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(
            Brush.linearGradient(
              listOf(accent.primary.copy(alpha = 0.22f), Color(0xFF1E293B)),
            ),
          ),
        contentAlignment = Alignment.Center,
      ) {
        if (item.thumbnail != null) {
          Image(
            bitmap = item.thumbnail,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            imageVector = if (item.itemType.equals("Series", ignoreCase = true)) {
              Icons.Rounded.Tv
            } else {
              Icons.Rounded.Movie
            },
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.size(26.dp),
          )
        }
      }

      // Metadata
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = accent.primary.copy(alpha = 0.24f),
          ) {
            Text(
              text = item.typeLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = Color.White,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
          if (item.year != null) {
            Text(
              text = "${item.year}",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.68f),
            )
          }
          if (item.communityRating != null) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = Color(0xFFFBBF24),
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = String.format(Locale.US, "%.1f", item.communityRating),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
              )
            }
          }
        }
        Text(
          text = "Open in Jellyfin",
          style = MaterialTheme.typography.labelSmall,
          color = if (isFocused) accent.primary else Color.White.copy(alpha = 0.45f),
        )
      }
    }
  }
}

@Composable
private fun SearchAppChip(
  app: AppInfo,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }

  Surface(
    modifier = modifier
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(14.dp),
    color = if (isFocused) accent.primary else Color.White.copy(alpha = 0.06f),
    border = if (isFocused) {
      BorderStroke(2.dp, Color.White)
    } else {
      BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    },
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      AppIconBadge(app = app, sizeDp = 32)
      Text(
        text = app.label,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = if (isFocused) accent.onPrimary else Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ExternalProviderButton(
  icon: ImageVector,
  label: String,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val fg = if (isFocused) accent.onPrimary else Color.White

  Surface(
    modifier = modifier
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(14.dp),
    color = if (isFocused) accent.primary else Color.White.copy(alpha = 0.08f),
    border = if (isFocused) {
      BorderStroke(2.dp, Color.White)
    } else {
      BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isFocused) accent.onPrimary else accent.primary,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun StreamingSearchResultCard(
  item: StreamingSearchItem,
  accent: AccentPreset,
  isServiceFilterActive: Boolean = false,
  showRottenTomatoes: Boolean = true,
  showAgeRating: Boolean = true,
  openDetailsPopup: Boolean = false,
  onOpenDetails: () -> Unit = {},
  onOpenOffer: (StreamingOffer) -> Unit,
  upTarget: FocusRequester? = null,
  onNavigateUp: (() -> Unit)? = null,
) {
  val pillUpModifier = if (upTarget != null && onNavigateUp != null) {
    Modifier
      .focusProperties { up = upTarget }
      .onPreviewKeyEvent { keyEvent ->
        if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
          keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
        ) {
          onNavigateUp()
          true
        } else {
          false
        }
      }
  } else {
    Modifier
  }

  var isCardFocused by remember { mutableStateOf(false) }
  val cardBg by animateColorAsState(
    targetValue = if (openDetailsPopup && isCardFocused) {
      accent.primary.copy(alpha = 0.22f)
    } else {
      Color.White.copy(alpha = 0.06f)
    },
    label = "jwCardBg",
  )

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .then(
        if (openDetailsPopup) {
          pillUpModifier
            .onFocusChanged { isCardFocused = it.isFocused }
            .clickable(onClick = onOpenDetails)
        } else {
          Modifier
        },
      ),
    shape = RoundedCornerShape(16.dp),
    color = cardBg,
    border = if (openDetailsPopup && isCardFocused) {
      BorderStroke(2.dp, Color.White)
    } else {
      BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    },
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Poster thumbnail
      Box(
        modifier = Modifier
          .width(64.dp)
          .height(94.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(
            Brush.linearGradient(
              listOf(accent.primary.copy(alpha = 0.30f), Color(0xFF1E293B)),
            ),
          ),
        contentAlignment = Alignment.Center,
      ) {
        if (item.poster != null) {
          Image(
            bitmap = item.poster,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            imageVector = if (item.typeLabel == "TV Show") Icons.Rounded.Tv else Icons.Rounded.Movie,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(24.dp),
          )
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = accent.primary.copy(alpha = 0.22f),
          ) {
            Text(
              text = item.typeLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = accent.primary,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
          if (item.year != null) {
            Text(
              text = item.year.toString(),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.65f),
            )
          }
          if (item.formattedRuntime != null) {
            Text(
              text = item.formattedRuntime!!,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.60f),
            )
          }
          if (showAgeRating && !item.ageCertification.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(5.dp),
              color = Color.White.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            ) {
              Text(
                text = item.ageCertification,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
              )
            }
          }
          if (item.imdbScore != null) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = Color(0xFFFBBF24),
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = String.format(Locale.US, "%.1f", item.imdbScore),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.80f),
              )
            }
          }
          if (showRottenTomatoes && item.tomatoMeter != null) {
            val isFresh = item.tomatoMeter >= 60
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = if (isFresh) Color(0xFFDC2626).copy(alpha = 0.24f) else Color(0xFF65A30D).copy(alpha = 0.22f),
              border = if (item.certifiedFresh) {
                BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.70f))
              } else {
                null
              },
            ) {
              Text(
                text = "🍅 ${item.tomatoMeter}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isFresh) Color(0xFFFCA5A5) else Color(0xFFBEF264),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }

        if (!item.shortDescription.isNullOrBlank()) {
          Text(
            text = item.shortDescription,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (openDetailsPopup) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              if (item.offers.isEmpty()) {
                Text(
                  text = if (isServiceFilterActive) {
                    "Not on your selected services"
                  } else {
                    "No streaming offers listed"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.50f),
                )
              } else {
                item.offers.take(4).forEach { offer ->
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (offer.isIncluded) accent.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(
                      1.dp,
                      if (offer.isIncluded) accent.primary.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f),
                    ),
                  ) {
                    Text(
                      text = offer.badgeLabel,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                      color = Color.White.copy(alpha = 0.90f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
                if (item.offers.size > 4) {
                  Text(
                    text = "+${item.offers.size - 4} more",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                  )
                }
              }
            }
            if (isCardFocused) {
              Text(
                text = "OK for details ›",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent.primary,
                modifier = Modifier.padding(start = 8.dp),
              )
            }
          }
        } else if (item.offers.isEmpty()) {
          var isEmptyPillFocused by remember { mutableStateOf(false) }
          Surface(
            modifier = pillUpModifier
              .onFocusChanged { isEmptyPillFocused = it.isFocused }
              .clickable { /* Focusable status badge for smooth D-pad scrolling */ },
            shape = RoundedCornerShape(10.dp),
            color = if (isEmptyPillFocused) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f),
            border = if (isEmptyPillFocused) {
              BorderStroke(1.5.dp, Color.White.copy(alpha = 0.70f))
            } else {
              BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            },
          ) {
            Text(
              text = if (isServiceFilterActive) {
                "Not currently on your selected streaming services"
              } else {
                "Not currently listed on streaming services"
              },
              style = MaterialTheme.typography.labelMedium,
              color = if (isEmptyPillFocused) Color.White else Color.White.copy(alpha = 0.50f),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            item.offers.take(4).forEach { offer ->
              StreamingOfferPill(
                offer = offer,
                accent = accent,
                onClick = { onOpenOffer(offer) },
                modifier = pillUpModifier,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun StreamingTitleDetailsDialog(
  item: StreamingSearchItem,
  accent: AccentPreset,
  isServiceFilterActive: Boolean,
  showRottenTomatoes: Boolean,
  showAgeRating: Boolean,
  artworkSource: StreamingArtworkSource = StreamingArtworkSource.METAHUB,
  tmdbApiKey: String = "",
  onOpenOffer: (StreamingOffer) -> Unit,
  onDismiss: () -> Unit,
) {
  val firstActionRequester = remember { FocusRequester() }
  val scrollState = rememberScrollState()
  val artworkClient = remember { JustWatchClient() }
  val artworkPair by produceState<Pair<ImageBitmap?, ImageBitmap?>>(
    initialValue = null to null,
    key1 = item.id,
    key2 = artworkSource,
  ) {
    value = coroutineScope {
      val bdDef = async {
        val bdUrl = item.backdropUrl
          ?: item.imdbId?.let { "https://images.metahub.space/background/medium/$it/img" }
        bdUrl?.let { artworkClient.downloadBackdrop(it) }
      }
      val logoDef = async {
        val isShow = item.objectType.equals("SHOW", ignoreCase = true)
        val tmdbLogoUrl = if (artworkSource == StreamingArtworkSource.TMDB &&
          tmdbApiKey.isNotBlank() &&
          !item.tmdbId.isNullOrBlank()
        ) {
          artworkClient.fetchTmdbLogoUrl(
            tmdbId = item.tmdbId,
            isShow = isShow,
            apiKey = tmdbApiKey,
          )
        } else {
          null
        }
        val metahubLogoUrl = item.imdbId?.let { "https://images.metahub.space/logo/medium/$it/img" }
        val resolvedUrl = tmdbLogoUrl ?: metahubLogoUrl
        resolvedUrl?.let { artworkClient.downloadClearLogo(it) }
      }
      bdDef.await() to logoDef.await()
    }
  }
  val backdropBitmap = artworkPair.first
  val clearLogoBitmap = artworkPair.second
  val backdropAlpha by animateFloatAsState(
    targetValue = if (backdropBitmap != null) 1f else 0f,
    animationSpec = tween(durationMillis = 380),
    label = "detailsBackdropAlpha",
  )
  val logoAlpha by animateFloatAsState(
    targetValue = if (clearLogoBitmap != null) 1f else 0f,
    animationSpec = tween(durationMillis = 320),
    label = "detailsLogoAlpha",
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = true,
    ),
  ) {
    LaunchedEffect(item.id) {
      runCatching { firstActionRequester.requestFocus() }
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.80f))
        .pointerInput(Unit) { detectTapGestures { onDismiss() } }
        .padding(horizontal = 36.dp, vertical = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier
          .width(980.dp)
          .heightIn(min = 460.dp, max = 568.dp)
          .pointerInput(Unit) { detectTapGestures { /* consume */ } },
        shape = RoundedCornerShape(28.dp),
        color = Color(0xF60E1525),
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.20f)),
        shadowElevation = 28.dp,
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 460.dp),
        ) {
          if (backdropBitmap != null) {
            Image(
              bitmap = backdropBitmap,
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = backdropAlpha },
            )
            Box(
              modifier = Modifier
                .matchParentSize()
                .background(
                  Brush.horizontalGradient(
                    0.0f to Color(0xFF0A101E).copy(alpha = 0.94f),
                    0.45f to Color(0xFF0A101E).copy(alpha = 0.82f),
                    1.0f to Color(0xFF0A101E).copy(alpha = 0.62f),
                  ),
                ),
            )
            Box(
              modifier = Modifier
                .matchParentSize()
                .background(
                  Brush.verticalGradient(
                    0.0f to Color(0xFF0A101E).copy(alpha = 0.35f),
                    0.55f to Color(0xFF0A101E).copy(alpha = 0.62f),
                    1.0f to Color(0xFF0A101E).copy(alpha = 0.95f),
                  ),
                ),
            )
          }

          Column(
            modifier = Modifier
              .padding(30.dp)
              .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(22.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(26.dp),
              verticalAlignment = Alignment.Top,
            ) {
              // Large Poster
              Box(
                modifier = Modifier
                  .width(196.dp)
                  .height(292.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(
                    Brush.linearGradient(
                      listOf(accent.primary.copy(alpha = 0.30f), Color(0xFF1E293B)),
                    ),
                  ),
                contentAlignment = Alignment.Center,
              ) {
                if (item.poster != null) {
                  Image(
                    bitmap = item.poster,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  Icon(
                    imageVector = if (item.typeLabel == "TV Show") Icons.Rounded.Tv else Icons.Rounded.Movie,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.70f),
                    modifier = Modifier.size(48.dp),
                  )
                }
              }

              // Metadata & Synopsis
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top,
                ) {
                  if (clearLogoBitmap != null) {
                    Image(
                      bitmap = clearLogoBitmap,
                      contentDescription = item.title,
                      contentScale = ContentScale.Fit,
                      alignment = Alignment.CenterStart,
                      modifier = Modifier
                        .weight(1f)
                        .height(68.dp)
                        .graphicsLayer { alpha = logoAlpha },
                    )
                  } else {
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                      color = Color.White,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  Spacer(modifier = Modifier.width(14.dp))
                  QuickActionIcon(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close Details",
                    accent = accent,
                    onClick = onDismiss,
                    modifier = Modifier
                      .padding(4.dp)
                      .then(if (item.offers.isEmpty()) Modifier.focusRequester(firstActionRequester) else Modifier),
                  )
                }

              // Badges row: Type • Year • Runtime • Age • IMDb • RT
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = accent.primary.copy(alpha = 0.24f),
                ) {
                  Text(
                    text = item.typeLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = accent.primary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                  )
                }
                if (item.year != null) {
                  Text(
                    text = item.year.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.80f),
                  )
                }
                if (item.formattedRuntime != null) {
                  Text(
                    text = "• ${item.formattedRuntime}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.76f),
                  )
                }
                if (showAgeRating && !item.ageCertification.isNullOrBlank()) {
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                  ) {
                    Text(
                      text = item.ageCertification,
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = Color.White.copy(alpha = 0.92f),
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                }
                if (item.imdbScore != null) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Star,
                      contentDescription = null,
                      tint = Color(0xFFFBBF24),
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = String.format(Locale.US, "%.1f", item.imdbScore),
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = Color.White.copy(alpha = 0.90f),
                    )
                  }
                }
                if (showRottenTomatoes && item.tomatoMeter != null) {
                  val isFresh = item.tomatoMeter >= 60
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isFresh) Color(0xFFDC2626).copy(alpha = 0.24f) else Color(0xFF65A30D).copy(alpha = 0.22f),
                    border = if (item.certifiedFresh) {
                      BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.70f))
                    } else {
                      null
                    },
                  ) {
                    Text(
                      text = "🍅 ${item.tomatoMeter}%",
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                      color = if (isFresh) Color(0xFFFCA5A5) else Color(0xFFBEF264),
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }

              // Genres
              if (item.genres.isNotEmpty()) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  item.genres.forEach { genre ->
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = Color.White.copy(alpha = 0.09f),
                    ) {
                      Text(
                        text = genre,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.84f),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                      )
                    }
                  }
                }
              }

              // Full Synopsis
              if (!item.shortDescription.isNullOrBlank()) {
                Text(
                  text = item.shortDescription,
                  style = MaterialTheme.typography.bodyLarge,
                  color = Color.White.copy(alpha = 0.90f),
                )
              }

              // Directors & Cast
              if (item.directors.isNotEmpty()) {
                Text(
                  text = "Director: ${item.directors.joinToString(", ")}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White.copy(alpha = 0.72f),
                )
              }
              if (item.cast.isNotEmpty()) {
                Text(
                  text = "Cast: ${item.cast.joinToString(", ")}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White.copy(alpha = 0.72f),
                )
              }
            }
          }

          // Where to Watch — all streaming options
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SearchSectionHeader(
              icon = Icons.Rounded.Tv,
              title = "Where to Watch",
              trailing = "${item.offers.size} option${if (item.offers.size == 1) "" else "s"}",
              accent = accent,
            )

            if (item.offers.isEmpty()) {
              Text(
                text = if (isServiceFilterActive) {
                  "Not currently available on your selected streaming services."
                } else {
                  "No streaming offers currently listed."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.65f),
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item.offers.chunked(4).forEachIndexed { rowIdx, rowOffers ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    rowOffers.forEachIndexed { colIdx, offer ->
                      StreamingOfferPill(
                        offer = offer,
                        accent = accent,
                        onClick = { onOpenOffer(offer) },
                        modifier = if (rowIdx == 0 && colIdx == 0) {
                          Modifier.focusRequester(firstActionRequester)
                        } else {
                          Modifier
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
  }
  }
}

@Composable
private fun StreamingOfferPill(
  offer: StreamingOffer,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val bg by animateColorAsState(
    targetValue = when {
      isFocused -> accent.primary
      offer.isIncluded -> accent.primary.copy(alpha = 0.24f)
      else -> Color.White.copy(alpha = 0.08f)
    },
    label = "streamingOfferBg",
  )
  val fg = if (isFocused) accent.onPrimary else Color.White

  Surface(
    modifier = modifier
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(10.dp),
    color = bg,
    border = when {
      isFocused -> BorderStroke(2.dp, Color.White)
      offer.isIncluded -> BorderStroke(1.dp, accent.primary.copy(alpha = 0.65f))
      else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.PlayCircleOutline,
        contentDescription = null,
        tint = if (isFocused) accent.onPrimary else if (offer.isIncluded) accent.primary else Color.White.copy(alpha = 0.72f),
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = offer.badgeLabel,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ShowMoreStreamingButton(
  isLoading: Boolean,
  accent: AccentPreset,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val bg by animateColorAsState(
    targetValue = when {
      isFocused -> accent.primary
      else -> accent.primary.copy(alpha = 0.16f)
    },
    label = "showMoreStreamingBg",
  )
  val fg = if (isFocused) accent.onPrimary else Color.White

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .onFocusChanged { isFocused = it.isFocused }
      .clickable(enabled = !isLoading, onClick = onClick),
    shape = RoundedCornerShape(14.dp),
    color = bg,
    border = if (isFocused) {
      BorderStroke(2.dp, Color.White)
    } else {
      BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f))
    },
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          color = fg,
          strokeWidth = 2.dp,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "Loading more results…",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = fg,
        )
      } else {
        Text(
          text = "Show More Results",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = fg,
        )
      }
    }
  }
}
