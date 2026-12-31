package app.marlboroadvance.mpvex.ui.browser

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.marlboroadvance.mpvex.BuildConfig
import app.marlboroadvance.mpvex.preferences.AppearancePreferences
import app.marlboroadvance.mpvex.presentation.Screen
import app.marlboroadvance.mpvex.presentation.components.WhatsNewDialog
import org.koin.compose.koinInject
import app.marlboroadvance.mpvex.ui.browser.audio.AudioListScreen
import app.marlboroadvance.mpvex.ui.player.MusicPlaybackSession
import app.marlboroadvance.mpvex.ui.player.MiniMusicState
import app.marlboroadvance.mpvex.ui.browser.folderlist.FolderListScreen
import app.marlboroadvance.mpvex.ui.browser.networkstreaming.NetworkStreamingScreen
import app.marlboroadvance.mpvex.ui.browser.playlist.PlaylistScreen
import app.marlboroadvance.mpvex.ui.browser.recentlyplayed.RecentlyPlayedScreen
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

@Serializable
object MainScreen : Screen {
  // Use a companion object to store state more persistently
  private var persistentSelectedTab: Int = 0
  private val _pendingShortcutTab = MutableStateFlow<Int?>(null)

  fun requestTab(tabIndex: Int) {
    if (tabIndex in 0..4) {
      persistentSelectedTab = tabIndex
      _pendingShortcutTab.value = tabIndex
    }
  }

  // Reactive shared state that can be updated by FileSystemBrowserScreen / selection handlers
  private val _isInSelectionMode = MutableStateFlow(false)
  val isInSelectionMode: StateFlow<Boolean> = _isInSelectionMode.asStateFlow()

  private val _shouldHideNavigationBar = MutableStateFlow(false)
  val shouldHideNavigationBar: StateFlow<Boolean> = _shouldHideNavigationBar.asStateFlow()

  private val _sharedVideoSelectionManager = MutableStateFlow<Any?>(null)
  val sharedVideoSelectionManager: StateFlow<Any?> = _sharedVideoSelectionManager.asStateFlow()

  private val _isPermissionDenied = MutableStateFlow(false)

  /**
   * Update selection state and navigation bar visibility
   * This method should be called whenever selection changes
   */
  fun updateSelectionState(
    isInSelectionMode: Boolean,
    isOnlyVideosSelected: Boolean,
    selectionManager: Any?
  ) {
    _isInSelectionMode.value = isInSelectionMode
    _sharedVideoSelectionManager.value = selectionManager
    // Only hide navigation bar when videos are selected AND in selection mode
    _shouldHideNavigationBar.value = isInSelectionMode && isOnlyVideosSelected
  }

  /**
   * Update permission state to control FAB visibility
   */
  fun updatePermissionState(isDenied: Boolean) {
    _isPermissionDenied.value = isDenied
  }

  /**
   * Get current permission denied state
   */
  fun getPermissionDeniedState(): Boolean = _isPermissionDenied.value

  /**
   * Update bottom navigation bar visibility based on floating bottom bar state
   */
  fun updateBottomBarVisibility(shouldShow: Boolean) {
    _shouldHideNavigationBar.value = !shouldShow
  }

  @Composable
  @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
  override fun Content() {
    var selectedTab by remember {
      mutableIntStateOf(persistentSelectedTab)
    }

    val context = LocalContext.current
    val tabStateHolder = rememberSaveableStateHolder()
    val isTabletLayout = LocalConfiguration.current.screenWidthDp >= 600

    val miniMusic by MusicPlaybackSession.state.collectAsState()
    val hideNavigationBar by _shouldHideNavigationBar.collectAsState()
    val pendingShortcutTab by _pendingShortcutTab.collectAsState()
    val appearancePreferences = koinInject<AppearancePreferences>()
    var showWhatsNew by remember {
      mutableStateOf(appearancePreferences.lastSeenVersionCode.get() < BuildConfig.VERSION_CODE)
    }

    if (showWhatsNew) {
      WhatsNewDialog(
        onDismiss = {
          appearancePreferences.lastSeenVersionCode.set(BuildConfig.VERSION_CODE)
          showWhatsNew = false
        },
      )
    }

    LaunchedEffect(pendingShortcutTab) {
      val requested = pendingShortcutTab ?: return@LaunchedEffect
      selectedTab = requested
      persistentSelectedTab = requested
      _pendingShortcutTab.value = null
    }

    // Update persistent state whenever tab changes
    LaunchedEffect(selectedTab) {
      persistentSelectedTab = selectedTab
    }

    // Scaffold with adaptive NavigationRail (tablet/wide) or floating pill dock (phone)
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      bottomBar = {
        Column {
          miniMusic?.let { session ->
            MiniMusicBar(session, Modifier
              .then(if (isTabletLayout || hideNavigationBar) Modifier.navigationBarsPadding() else Modifier)
              .padding(horizontal = 14.dp, vertical = 4.dp))
          }
        if (!isTabletLayout) {
          // Animated bottom navigation bar with slide animations
          AnimatedVisibility(
            visible = !hideNavigationBar,
            enter = slideInVertically(
              animationSpec = tween(durationMillis = 300),
              initialOffsetY = { fullHeight -> fullHeight }
            ),
            exit = slideOutVertically(
              animationSpec = tween(durationMillis = 300),
              targetOffsetY = { fullHeight -> fullHeight }
            )
          ) {
            Surface(
              modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              shape = RoundedCornerShape(32.dp),
              color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
              shadowElevation = 14.dp,
              tonalElevation = 4.dp,
            ) {
              val navColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              NavigationBar(
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
                modifier = Modifier.clip(RoundedCornerShape(32.dp)),
              ) {
                NavigationBarItem(
                  icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                  label = { Text("Home") },
                  selected = selectedTab == 0,
                  onClick = { selectedTab = 0 },
                  colors = navColors,
                )
                NavigationBarItem(
                  icon = { Icon(Icons.Filled.MusicNote, contentDescription = "Music") },
                  label = { Text("Music") },
                  selected = selectedTab == 1,
                  onClick = { selectedTab = 1 },
                  colors = navColors,
                )
                NavigationBarItem(
                  icon = { Icon(Icons.Filled.History, contentDescription = "Recents") },
                  label = { Text("Recents") },
                  selected = selectedTab == 2,
                  onClick = { selectedTab = 2 },
                  colors = navColors,
                )
                NavigationBarItem(
                  icon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = "Playlists") },
                  label = { Text("Playlists") },
                  selected = selectedTab == 3,
                  onClick = { selectedTab = 3 },
                  colors = navColors,
                )
                NavigationBarItem(
                  icon = { Icon(Icons.Filled.Language, contentDescription = "Network") },
                  label = { Text("Network") },
                  selected = selectedTab == 4,
                  onClick = { selectedTab = 4 },
                  colors = navColors,
                )
              }
            }
          }
        }
        }
      }
    ) { paddingValues ->
      Row(modifier = Modifier.fillMaxSize()) {
        if (isTabletLayout && !hideNavigationBar) {
          val railColors = NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            Spacer(modifier = Modifier.weight(1f))
            NavigationRailItem(
              icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
              label = { Text("Home") },
              selected = selectedTab == 0,
              onClick = { selectedTab = 0 },
              colors = railColors,
            )
            NavigationRailItem(
              icon = { Icon(Icons.Filled.MusicNote, contentDescription = "Music") },
              label = { Text("Music") },
              selected = selectedTab == 1,
              onClick = { selectedTab = 1 },
              colors = railColors,
            )
            NavigationRailItem(
              icon = { Icon(Icons.Filled.History, contentDescription = "Recents") },
              label = { Text("Recents") },
              selected = selectedTab == 2,
              onClick = { selectedTab = 2 },
              colors = railColors,
            )
            NavigationRailItem(
              icon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = "Playlists") },
              label = { Text("Playlists") },
              selected = selectedTab == 3,
              onClick = { selectedTab = 3 },
              colors = railColors,
            )
            NavigationRailItem(
              icon = { Icon(Icons.Filled.Language, contentDescription = "Network") },
              label = { Text("Network") },
              selected = selectedTab == 4,
              onClick = { selectedTab = 4 },
              colors = railColors,
            )
            Spacer(modifier = Modifier.weight(1f))
          }
        }
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
        // Use 96dp bottom padding for floating pill dock on phone, compact on tablet rail
        val fabBottomPadding = (if (isTabletLayout) 16.dp else 96.dp) + if (miniMusic != null) 64.dp else 0.dp

        // Only the selected destination may be composed. AnimatedContent kept outgoing
        // tabs (and their lifecycle observers) alive during rapid navigation.
        tabStateHolder.SaveableStateProvider(selectedTab) {
          CompositionLocalProvider(
            LocalNavigationBarHeight provides fabBottomPadding,
          ) {
            when (selectedTab) {
              0 -> FolderListScreen.Content()
              1 -> AudioListScreen.Content()
              2 -> RecentlyPlayedScreen.Content()
              3 -> PlaylistScreen.Content()
              4 -> NetworkStreamingScreen.Content()
            }
          }
        }
        }
      }
    }
  }
}

@Composable
private fun MiniMusicBar(session: MiniMusicState, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val swipeThresholdPx = remember(density) { with(density) { 64.dp.toPx() } }
  var rawDragX by remember { mutableFloatStateOf(0f) }
  var dragging by remember { mutableStateOf(false) }
  val dragOffsetX by animateFloatAsState(
    targetValue = rawDragX,
    animationSpec = if (dragging) snap() else tween(durationMillis = 160),
    label = "mini_music_swipe",
  )
  var progress by remember(session.key) { mutableFloatStateOf(MusicPlaybackSession.progressFraction() ?: 0f) }
  LaunchedEffect(session.key, session.paused) {
    while (true) {
      MusicPlaybackSession.progressFraction()?.let { progress = it.coerceIn(0f, 1f) }
      if (session.paused) break
      delay(1_000L)
    }
  }
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .graphicsLayer { translationX = dragOffsetX }
      .pointerInput(session.key) {
        detectHorizontalDragGestures(
          onDragStart = { dragging = true },
          onHorizontalDrag = { change, dragAmount ->
            change.consume()
            rawDragX = (rawDragX + dragAmount).coerceIn(-swipeThresholdPx * 1.4f, swipeThresholdPx * 1.4f)
          },
          onDragEnd = {
            val delta = rawDragX
            dragging = false
            rawDragX = 0f
            if (delta <= -swipeThresholdPx) {
              MusicPlaybackSession.next()
            } else if (delta >= swipeThresholdPx) {
              MusicPlaybackSession.previous()
            }
          },
          onDragCancel = {
            dragging = false
            rawDragX = 0f
          },
        )
      },
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)),
    shadowElevation = 4.dp,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier.weight(1f).clickable { MusicPlaybackSession.open(context) }.padding(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (session.artwork != null) {
            Image(
              session.artwork.asImageBitmap(),
              contentDescription = "Album art",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
            )
          } else {
            Icon(
              Icons.Filled.MusicNote,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
          }
          Text(
            session.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleSmall,
          )
        }
        IconButton(onClick = { MusicPlaybackSession.previous() }, modifier = Modifier.size(36.dp)) {
          Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous song")
        }
        IconButton(onClick = { MusicPlaybackSession.toggle() }, modifier = Modifier.size(40.dp)) {
          Icon(
            if (session.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
            contentDescription = if (session.paused) "Play" else "Pause",
          )
        }
        IconButton(onClick = { MusicPlaybackSession.next() }, modifier = Modifier.size(36.dp)) {
          Icon(Icons.Filled.SkipNext, contentDescription = "Next song")
        }
        IconButton(onClick = { MusicPlaybackSession.stop() }, modifier = Modifier.size(36.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close music player")
        }
      }
      if (progress > 0f) {
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .padding(horizontal = 16.dp),
          color = MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        )
      }
    }
  }
}

// CompositionLocal for navigation bar height
val LocalNavigationBarHeight = compositionLocalOf { 0.dp }