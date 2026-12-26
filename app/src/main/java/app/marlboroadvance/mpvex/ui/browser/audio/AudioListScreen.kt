package app.marlboroadvance.mpvex.ui.browser.audio

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size as AndroidSize
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.marlboroadvance.mpvex.database.repository.PlaylistRepository
import app.marlboroadvance.mpvex.presentation.Screen
import app.marlboroadvance.mpvex.ui.browser.LocalNavigationBarHeight
import app.marlboroadvance.mpvex.ui.player.PlayerActivity
import app.marlboroadvance.mpvex.ui.player.MusicQueueStore
import app.marlboroadvance.mpvex.ui.player.MusicLibraryStore
import app.marlboroadvance.mpvex.ui.player.MusicPlaybackSession
import app.marlboroadvance.mpvex.preferences.AudioPreferences
import app.marlboroadvance.mpvex.preferences.preference.collectAsState as collectPrefAsState
import app.marlboroadvance.mpvex.utils.media.MediaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import java.util.Locale

data class AudioTrackItem(
  val id: Long,
  val title: String,
  val artist: String,
  val album: String,
  val durationMs: Long,
  val sizeBytes: Long,
  val uri: Uri,
  val path: String,
  val dateModified: Long,
)

private enum class AudioSort(val label: String) {
  Title("Name"),
  Recent("Recent"),
  Duration("Duration"),
}

private enum class MusicLibraryTab(val label: String) {
  Songs("Songs"),
  Artists("Artists"),
  Albums("Albums"),
  Folders("Folders"),
  Favorites("Favorites"),
  Recent("Recently played"),
  MostPlayed("Most played"),
  Online("Online"),
}

private data class AudioGroupItem(
  val key: String,
  val subtitle: String,
  val tracks: List<AudioTrackItem>,
) {
  val totalDurationMs: Long = tracks.sumOf { it.durationMs }
}

@Serializable
object AudioListScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val bottomPadding = LocalNavigationBarHeight.current
    val playlistRepository = koinInject<PlaylistRepository>()
    val audioPreferences = koinInject<AudioPreferences>()
    val favorites by audioPreferences.favoriteTracks.collectPrefAsState()
    val history by MusicLibraryStore.stats.collectAsState()
    val onlineLinks by MusicLibraryStore.streams.collectAsState()
    val activeMusic by MusicPlaybackSession.state.collectAsState()
    var savedQueue by remember { mutableStateOf(MusicQueueStore.last(context)) }
    LaunchedEffect(Unit) { MusicLibraryStore.initialize(context) }
    val allPlaylists by playlistRepository.observeAllPlaylists().collectAsState(initial = emptyList())
    val customPlaylists = remember(allPlaylists) { allPlaylists.filter { !it.isM3uPlaylist } }
    var trackForPlaylist by remember { mutableStateOf<AudioTrackItem?>(null) }

    val requiredPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      Manifest.permission.READ_MEDIA_AUDIO
    } else {
      Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasPermission by remember {
      mutableStateOf(
        ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED,
      )
    }
    var tracks by remember { mutableStateOf<List<AudioTrackItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(AudioSort.Recent) }
    var selectedTab by remember { mutableStateOf(MusicLibraryTab.Songs) }
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }

    val loadTracks: () -> Unit = {
      if (hasPermission) {
        scope.launch {
          isLoading = true
          tracks = queryDeviceAudio(context)
          savedQueue = MusicQueueStore.last(context)
          isLoading = false
        }
      }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      hasPermission = granted
      if (granted) {
        loadTracks()
      }
    }

    LaunchedEffect(hasPermission) {
      if (hasPermission) {
        loadTracks()
      }
    }

    DisposableEffect(lifecycleOwner, hasPermission) {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME && hasPermission) {
          loadTracks()
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val visibleTracks = remember(tracks, searchQuery, sortMode, selectedGroupKey, selectedTab, favorites, history) {
      val q = searchQuery.trim().lowercase(Locale.US)
      fun keys(track: AudioTrackItem) = listOf(track.uri.toString(), track.path).filter { it.isNotBlank() }
      fun lastPlayed(track: AudioTrackItem) = keys(track).maxOfOrNull { history[it]?.lastPlayed ?: 0L } ?: 0L
      fun count(track: AudioTrackItem) = keys(track).sumOf { history[it]?.count ?: 0 }
      val baseTracks = when (selectedTab) {
        MusicLibraryTab.Artists -> tracks.filter { selectedGroupKey == null || cleanArtist(it.artist) == selectedGroupKey }
        MusicLibraryTab.Albums -> tracks.filter { selectedGroupKey == null || cleanAlbum(it.album) == selectedGroupKey }
        MusicLibraryTab.Folders -> tracks.filter { selectedGroupKey == null || audioFolder(it) == selectedGroupKey }
        MusicLibraryTab.Favorites -> tracks.filter { item -> keys(item).any { it in favorites } }
        MusicLibraryTab.Recent, MusicLibraryTab.MostPlayed -> tracks.filter { count(it) > 0 }
        else -> tracks
      }
      val filtered = if (q.isEmpty()) {
        baseTracks
      } else {
        baseTracks.filter {
          it.title.lowercase(Locale.US).contains(q) ||
            it.artist.lowercase(Locale.US).contains(q) ||
            it.album.lowercase(Locale.US).contains(q)
        }
      }
      when (selectedTab) {
        MusicLibraryTab.Recent -> filtered.sortedByDescending { lastPlayed(it) }
        MusicLibraryTab.MostPlayed -> filtered.sortedWith(compareByDescending<AudioTrackItem> { count(it) }.thenByDescending { lastPlayed(it) })
        else -> when (sortMode) {
          AudioSort.Title -> filtered.sortedBy { it.title.lowercase(Locale.US) }
          AudioSort.Recent -> filtered.sortedByDescending { it.dateModified }
          AudioSort.Duration -> filtered.sortedByDescending { it.durationMs }
        }
      }
    }

    val artistGroups = remember(tracks, searchQuery) {
      val q = searchQuery.trim().lowercase(Locale.US)
      tracks
        .groupBy { cleanArtist(it.artist) }
        .map { (artist, group) ->
          AudioGroupItem(
            key = artist,
            subtitle = "${group.size} track${if (group.size == 1) "" else "s"} • ${formatDuration(group.sumOf { it.durationMs })}",
            tracks = group,
          )
        }
        .filter { q.isEmpty() || it.key.lowercase(Locale.US).contains(q) }
        .sortedBy { it.key.lowercase(Locale.US) }
    }

    val albumGroups = remember(tracks, searchQuery) {
      val q = searchQuery.trim().lowercase(Locale.US)
      tracks
        .groupBy { cleanAlbum(it.album) }
        .map { (album, group) ->
          val artistLabel = group.map { cleanArtist(it.artist) }.distinct().take(2).joinToString(", ")
          AudioGroupItem(
            key = album,
            subtitle = "$artistLabel • ${group.size} track${if (group.size == 1) "" else "s"}",
            tracks = group,
          )
        }
        .filter { q.isEmpty() || it.key.lowercase(Locale.US).contains(q) }
        .sortedBy { it.key.lowercase(Locale.US) }
    }

    val folderGroups = remember(tracks, searchQuery) {
      tracks.groupBy(::audioFolder).map { (folder, group) ->
        AudioGroupItem(folder, "${group.size} tracks", group)
      }.filter { it.key.contains(searchQuery.trim(), ignoreCase = true) }.sortedBy { it.key.lowercase(Locale.US) }
    }
    var showOnlineDialog by remember { mutableStateOf(false) }
    if (showOnlineDialog) {
      var url by remember { mutableStateOf("") }
      var name by remember { mutableStateOf("") }
      val parsed = remember(url) { runCatching { Uri.parse(url.trim()) }.getOrNull() }
      val valid = parsed?.scheme?.lowercase(Locale.ROOT) in setOf("http", "https") && !parsed?.host.isNullOrBlank()
      AlertDialog(
        onDismissRequest = { showOnlineDialog = false },
        title = { Text("Add online audio stream") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Direct audio URL") }, singleLine = true)
            Text("Use a stream URL you are authorized to play.", style = MaterialTheme.typography.bodySmall)
          }
        },
        confirmButton = {
          TextButton(enabled = valid, onClick = {
            MusicLibraryStore.addStream(context, name.trim().ifBlank { parsed?.host ?: "Online audio" }, url.trim())
            showOnlineDialog = false
            selectedTab = MusicLibraryTab.Online
          }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = { showOnlineDialog = false }) { Text("Cancel") } },
      )
    }

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            if (isSearchOpen) {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search songs, artists...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            } else {
              Text(
                text = "Music",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          },
          actions = {
            IconButton(onClick = { showOnlineDialog = true }) {
              Icon(Icons.Filled.Link, contentDescription = "Add online audio")
            }
            if (hasPermission) {
              IconButton(
                onClick = {
                  if (isSearchOpen) {
                    isSearchOpen = false
                    searchQuery = ""
                  } else {
                    isSearchOpen = true
                  }
                },
              ) {
                Icon(
                  imageVector = if (isSearchOpen) Icons.Filled.Close else Icons.Filled.Search,
                  contentDescription = if (isSearchOpen) "Close search" else "Search audio",
                )
              }
              IconButton(onClick = loadTracks) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh audio")
              }
            }
          },
        )
      },
    ) { padding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
      ) {
        ScrollableTabRow(selectedTabIndex = selectedTab.ordinal, edgePadding = 12.dp) {
          MusicLibraryTab.entries.forEach { tab ->
            Tab(selected = selectedTab == tab, onClick = {
              selectedTab = tab
              selectedGroupKey = null
            }, text = { Text(tab.label, maxLines = 1) })
          }
        }
        if (selectedTab == MusicLibraryTab.Online) {
          val visible = onlineLinks.filter { it.title.contains(searchQuery, true) || it.url.contains(searchQuery, true) }
          LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, bottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              Button(onClick = { showOnlineDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Add direct audio stream") }
            }
            if (visible.isEmpty()) item {
              Text("Save your own online audio links here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            itemsIndexed(visible, key = { _, item -> item.url }) { idx, item ->
              Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  IconButton(onClick = {
                    MusicQueueStore.open(context, visible.map { Uri.parse(it.url) }, idx, item.title, titles = visible.associate { it.url to it.title })
                  }) { Icon(Icons.Filled.PlayArrow, contentDescription = "Play") }
                  Text(item.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                  IconButton(onClick = { MusicLibraryStore.removeStream(context, item.url) }) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove stream")
                  }
                }
              }
            }
          }
        } else if (!hasPermission) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.MusicNote,
              contentDescription = null,
              modifier = Modifier.size(64.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
              text = "Music & Audio Library",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Allow audio access to browse and play MP3, FLAC, M4A, Opus, WAV and more with full equalizer & background playback.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = { permissionLauncher.launch(requiredPermission) }) {
              Text("Grant Audio Access")
            }
          }
        } else {
          if (selectedGroupKey != null) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AssistChip(
                onClick = { selectedGroupKey = null },
                label = { Text(selectedGroupKey.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Clear filter",
                    modifier = Modifier.size(16.dp),
                  )
                },
              )
            }
          }

          val showingGroups = selectedGroupKey == null && selectedTab in setOf(MusicLibraryTab.Artists, MusicLibraryTab.Albums, MusicLibraryTab.Folders)
          val restore = savedQueue
          if (selectedTab == MusicLibraryTab.Songs && activeMusic == null && restore != null) {
            TextButton(onClick = { MusicQueueStore.restore(context) }, modifier = Modifier.padding(horizontal = 12.dp)) {
              Text("Resume queue · ${restore.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
          if (!showingGroups && selectedTab !in setOf(MusicLibraryTab.Recent, MusicLibraryTab.MostPlayed)) {
            // Sort chips & quick queue controls
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AudioSort.entries.forEach { mode ->
                FilterChip(
                  selected = sortMode == mode,
                  onClick = { sortMode = mode },
                  label = { Text(mode.label) },
                )
              }
            }
          }

          if (!showingGroups && visibleTracks.isNotEmpty()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(46.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(
                    Brush.horizontalGradient(
                      listOf(Color(0xFF38BDF8), Color(0xFF818CF8)),
                    ),
                  )
                  .clickable { launchAudioQueue(context, visibleTracks, 0) },
                contentAlignment = Alignment.Center,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                  Text(
                    "Play All (${visibleTracks.size})",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              }
              Surface(
                modifier = Modifier
                  .weight(1f)
                  .height(46.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .clickable {
                    val shuffled = visibleTracks.shuffled()
                    launchAudioQueue(context, shuffled, 0)
                  },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
              ) {
                Row(
                  modifier = Modifier.fillMaxSize(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(Icons.Filled.Shuffle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    "Shuffle",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              }
            }
          }

          when {
            isLoading && tracks.isEmpty() -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
              }
            }
            showingGroups -> {
              val groups = when (selectedTab) {
                MusicLibraryTab.Artists -> artistGroups
                MusicLibraryTab.Folders -> folderGroups
                else -> albumGroups
              }
              val groupIcon = when (selectedTab) {
                MusicLibraryTab.Artists -> Icons.Filled.Person
                MusicLibraryTab.Folders -> Icons.Filled.FolderOpen
                else -> Icons.Filled.Album
              }
              if (groups.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Text(
                    text = "No matching ${selectedTab.label.lowercase(Locale.US)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              } else {
                LazyColumn(
                  modifier = Modifier.fillMaxSize(),
                  contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomPadding + 24.dp,
                  ),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  itemsIndexed(groups, key = { _, g -> g.key }) { _, group ->
                    Surface(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { selectedGroupKey = group.key },
                      shape = RoundedCornerShape(18.dp),
                      color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
                      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    ) {
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                      ) {
                        Box(
                          modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                              Brush.linearGradient(
                                listOf(Color(0xFF0EA5E9), Color(0xFF6366F1)),
                              ),
                            ),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(groupIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = group.key,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = group.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        IconButton(onClick = { launchAudioQueue(context, group.tracks, 0) }) {
                          Icon(Icons.Filled.PlayArrow, contentDescription = "Play ${group.key}", tint = MaterialTheme.colorScheme.primary)
                        }
                      }
                    }
                  }
                }
              }
            }
            visibleTracks.isEmpty() -> {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.MusicNote,
                  contentDescription = null,
                  modifier = Modifier.size(56.dp),
                  tint = MaterialTheme.colorScheme.outline,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                  text = if (selectedTab == MusicLibraryTab.Favorites) "No favorite songs yet" else if (searchQuery.isBlank()) "No audio files found" else "No matching tracks",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            else -> {
              val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600
              if (isWideScreen) {
                LazyVerticalGrid(
                  columns = GridCells.Fixed(2),
                  modifier = Modifier.fillMaxSize(),
                  contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomPadding + 24.dp,
                  ),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  gridItemsIndexed(visibleTracks, key = { _, item -> item.id }) { index, track ->
                    AudioTrackCard(
                      track = track,
                      onClick = { launchAudioQueue(context, visibleTracks, index) },
                      onShare = { shareAudioTrack(context, track) },
                      onAddToPlaylist = { trackForPlaylist = track },
                    )
                  }
                }
              } else {
                LazyColumn(
                  modifier = Modifier.fillMaxSize(),
                  contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomPadding + 24.dp,
                  ),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  itemsIndexed(visibleTracks, key = { _, item -> item.id }) { index, track ->
                    AudioTrackCard(
                      track = track,
                      onClick = { launchAudioQueue(context, visibleTracks, index) },
                      onShare = { shareAudioTrack(context, track) },
                      onAddToPlaylist = { trackForPlaylist = track },
                    )
                  }
                }
              }
            }
          }
        }
      }

      trackForPlaylist?.let { targetTrack ->
        var newName by remember { mutableStateOf("") }
        AlertDialog(
          onDismissRequest = { trackForPlaylist = null },
          title = { Text("Add to Playlist") },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              if (customPlaylists.isNotEmpty()) {
                customPlaylists.forEach { pl ->
                  Surface(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .clickable {
                        trackForPlaylist = null
                        scope.launch {
                          playlistRepository.addItemToPlaylist(
                            pl.id,
                            targetTrack.path.ifBlank { targetTrack.uri.toString() },
                            targetTrack.title,
                          )
                          Toast.makeText(context, "Added to ${pl.name}", Toast.LENGTH_SHORT).show()
                        }
                      },
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text(
                      text = pl.name,
                      style = MaterialTheme.typography.bodyLarge,
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                  }
                }
              }
              OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("New playlist name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          },
          confirmButton = {
            Button(
              enabled = newName.isNotBlank(),
              onClick = {
                val createdName = newName.trim()
                trackForPlaylist = null
                scope.launch {
                  val id = playlistRepository.createPlaylist(createdName)
                  playlistRepository.addItemToPlaylist(
                    id.toInt(),
                    targetTrack.path.ifBlank { targetTrack.uri.toString() },
                    targetTrack.title,
                  )
                  Toast.makeText(context, "Added to $createdName", Toast.LENGTH_SHORT).show()
                }
              },
            ) {
              Text("Create & Add")
            }
          },
          dismissButton = {
            TextButton(onClick = { trackForPlaylist = null }) {
              Text("Cancel")
            }
          },
        )
      }
    }
  }
}

private val audioThumbCache = LruCache<Long, Bitmap>(12 * 1024 * 1024)

@Composable
private fun AudioTrackCard(
  track: AudioTrackItem,
  onClick: () -> Unit,
  onShare: () -> Unit,
  onAddToPlaylist: () -> Unit,
) {
  val context = LocalContext.current
  var thumbBitmap by remember(track.id) { mutableStateOf(audioThumbCache.get(track.id)) }
  LaunchedEffect(track.id) {
    if (thumbBitmap != null) return@LaunchedEffect
    thumbBitmap = withContext(Dispatchers.IO) {
      loadAudioThumbnail(context.applicationContext, track)?.also {
        audioThumbCache.put(track.id, it)
      }
    }
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(
            Brush.linearGradient(
              listOf(Color(0xFF0EA5E9), Color(0xFF6366F1), Color(0xFFA855F7)),
            ),
          ),
        contentAlignment = Alignment.Center,
      ) {
        val bmp = thumbBitmap
        if (bmp != null) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = listOfNotNull(
            track.artist.takeIf { it.isNotBlank() && it != "<unknown>" },
            track.album.takeIf { it.isNotBlank() && it != "<unknown>" },
          ).joinToString(" • ").ifBlank { "Audio" },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${formatDuration(track.durationMs)} • ${formatSize(track.sizeBytes)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.outline,
        )
      }
      IconButton(onClick = onAddToPlaylist, modifier = Modifier.size(34.dp)) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
          contentDescription = "Add to playlist",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(19.dp),
        )
      }
      IconButton(onClick = onShare, modifier = Modifier.size(34.dp)) {
        Icon(
          imageVector = Icons.Filled.Share,
          contentDescription = "Share track",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
      Icon(
        imageVector = Icons.Filled.PlayArrow,
        contentDescription = "Play",
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

private fun loadAudioThumbnail(context: Context, track: AudioTrackItem): Bitmap? {
  if (Build.VERSION.SDK_INT >= 29) {
    val thumb = runCatching {
      context.contentResolver.loadThumbnail(track.uri, AndroidSize(144, 144), null)
    }.getOrNull()
    if (thumb != null) return thumb
  }
  val retriever = MediaMetadataRetriever()
  return try {
    if (track.path.isNotBlank()) {
      retriever.setDataSource(track.path)
    } else {
      retriever.setDataSource(context, track.uri)
    }
    retriever.embeddedPicture?.let { bytes ->
      val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }
  } catch (_: Exception) {
    null
  } finally {
    runCatching { retriever.release() }
  }
}

private fun audioFolder(track: AudioTrackItem): String =
  track.path.substringBeforeLast('/', "").ifBlank { "Unknown folder" }

private fun cleanArtist(raw: String): String =
  raw.trim().takeIf { it.isNotEmpty() && !it.equals("<unknown>", ignoreCase = true) } ?: "Unknown Artist"

private fun cleanAlbum(raw: String): String =
  raw.trim().takeIf { it.isNotEmpty() && !it.equals("<unknown>", ignoreCase = true) } ?: "Unknown Album"

private fun shareAudioTrack(context: Context, track: AudioTrackItem) {
  runCatching {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "audio/*"
      putExtra(Intent.EXTRA_STREAM, track.uri)
      putExtra(Intent.EXTRA_TITLE, track.title)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, track.title))
  }
}

private fun launchAudioQueue(
  context: Context,
  tracks: List<AudioTrackItem>,
  startIndex: Int,
) {
  if (tracks.isEmpty() || startIndex !in tracks.indices) return
  val selected = tracks[startIndex]
  MusicQueueStore.open(context, tracks.map { it.uri }, startIndex, selected.title, selected.path, tracks.associate { it.uri.toString() to it.title })
}

private suspend fun queryDeviceAudio(context: Context): List<AudioTrackItem> =
  withContext(Dispatchers.IO) {
    val result = mutableListOf<AudioTrackItem>()
    val projection = arrayOf(
      MediaStore.Audio.Media._ID,
      MediaStore.Audio.Media.TITLE,
      MediaStore.Audio.Media.DISPLAY_NAME,
      MediaStore.Audio.Media.ARTIST,
      MediaStore.Audio.Media.ALBUM,
      MediaStore.Audio.Media.DURATION,
      MediaStore.Audio.Media.SIZE,
      MediaStore.Audio.Media.DATA,
      MediaStore.Audio.Media.DATE_MODIFIED,
    )
    val selection = "${MediaStore.Audio.Media.DURATION} > 0"
    val sortOrder = "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"

    runCatching {
      context.contentResolver.query(
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        projection,
        selection,
        null,
        sortOrder,
      )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
        val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
        val modCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)

        while (cursor.moveToNext()) {
          val id = cursor.getLong(idCol)
          val displayName = cursor.getString(nameCol).orEmpty()
          val rawTitle = cursor.getString(titleCol).orEmpty()
          val title = rawTitle.ifBlank { displayName.substringBeforeLast('.') }.ifBlank { "Audio" }
          val artist = cursor.getString(artistCol).orEmpty()
          val album = cursor.getString(albumCol).orEmpty()
          val dur = cursor.getLong(durCol)
          val size = cursor.getLong(sizeCol)
          val path = cursor.getString(dataCol).orEmpty()
          val dateMod = cursor.getLong(modCol)
          val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

          result.add(
            AudioTrackItem(
              id = id,
              title = title,
              artist = artist,
              album = album,
              durationMs = dur,
              sizeBytes = size,
              uri = contentUri,
              path = path,
              dateModified = dateMod,
            ),
          )
        }
      }
    }
    result
  }

private fun formatDuration(durationMs: Long): String {
  val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
  val h = totalSec / 3600
  val m = (totalSec % 3600) / 60
  val s = totalSec % 60
  return if (h > 0) {
    String.format(Locale.US, "%d:%02d:%02d", h, m, s)
  } else {
    String.format(Locale.US, "%d:%02d", m, s)
  }
}

private fun formatSize(bytes: Long): String {
  if (bytes <= 0L) return "0 B"
  val kb = bytes / 1024.0
  val mb = kb / 1024.0
  return when {
    mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
    kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
    else -> "$bytes B"
  }
}
