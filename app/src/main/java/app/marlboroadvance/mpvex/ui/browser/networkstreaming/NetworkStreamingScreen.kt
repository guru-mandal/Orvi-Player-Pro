package app.marlboroadvance.mpvex.ui.browser.networkstreaming

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalWifiConnectedNoInternet4
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.rounded.SignalWifiStatusbarConnectedNoInternet4
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.marlboroadvance.mpvex.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.marlboroadvance.mpvex.database.entities.PlaylistEntity
import app.marlboroadvance.mpvex.database.repository.PlaylistRepository
import app.marlboroadvance.mpvex.preferences.AdvancedPreferences
import app.marlboroadvance.mpvex.utils.media.IptvMetadataStore
import app.marlboroadvance.mpvex.utils.media.M3UParseResult
import app.marlboroadvance.mpvex.utils.media.M3UParser
import app.marlboroadvance.mpvex.utils.media.XtreamCodesHelper
import app.marlboroadvance.mpvex.domain.network.NetworkConnection
import app.marlboroadvance.mpvex.presentation.Screen
import app.marlboroadvance.mpvex.ui.browser.components.BrowserTopBar
import app.marlboroadvance.mpvex.ui.browser.cards.NetworkConnectionCard
import app.marlboroadvance.mpvex.ui.browser.dialogs.AddConnectionSheet
import app.marlboroadvance.mpvex.ui.browser.dialogs.EditConnectionSheet
import app.marlboroadvance.mpvex.ui.browser.playlist.PlaylistDetailScreen
import app.marlboroadvance.mpvex.ui.browser.states.EmptyState
import app.marlboroadvance.mpvex.ui.preferences.PreferencesScreen
import app.marlboroadvance.mpvex.ui.utils.LocalBackStack
import app.marlboroadvance.mpvex.utils.media.MediaUtils
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import app.marlboroadvance.mpvex.preferences.FolderViewMode

@Serializable
object NetworkStreamingScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val context = LocalContext.current
    val viewModel: NetworkStreamingViewModel =
      viewModel(factory = NetworkStreamingViewModel.factory(context.applicationContext as android.app.Application))

    val connections by viewModel.connections.collectAsState()
    val connectionStatuses by viewModel.connectionStatuses.collectAsState()
    val browserPreferences = koinInject<app.marlboroadvance.mpvex.preferences.BrowserPreferences>()
    val advancedPreferences = koinInject<AdvancedPreferences>()
    val playlistRepository = koinInject<PlaylistRepository>()
    val allPlaylists by playlistRepository.observeAllPlaylists().collectAsState(initial = emptyList())
    var showNetworkSearch by rememberSaveable { mutableStateOf(false) }
    var networkQuery by rememberSaveable { mutableStateOf("") }
    var showEpgGuide by remember { mutableStateOf(false) }
    val indiaPlaylist = allPlaylists.firstOrNull { it.isM3uPlaylist && it.m3uSourceUrl == PlaylistRepository.INDIA_LIVE_TV_URL }
    val showIndiaPreset = networkQuery.isBlank() || PlaylistRepository.INDIA_LIVE_TV_NAME.contains(networkQuery.trim(), ignoreCase = true) ||
      "IPTV India free channels".contains(networkQuery.trim(), ignoreCase = true)
    val iptvPlaylists = remember(allPlaylists, networkQuery) {
      allPlaylists.filter {
        it.isM3uPlaylist && it.m3uSourceUrl != PlaylistRepository.INDIA_LIVE_TV_URL && it.name.contains(networkQuery, ignoreCase = true)
      }
    }
    val visibleConnections = remember(connections, networkQuery) { connections.filter { it.name.contains(networkQuery, true) || it.host.contains(networkQuery, true) || it.protocol.displayName.contains(networkQuery, true) } }
    var showAddSheet by remember { mutableStateOf(false) }
    var showAddIptvDialog by remember { mutableStateOf(false) }
    var showXtreamDialog by remember { mutableStateOf(false) }
    var showStreamSettingsDialog by remember { mutableStateOf(false) }
    var isIptvBusy by remember { mutableStateOf(false) }
    var isLoadingIndia by remember { mutableStateOf(false) }
    var isStreamChecking by remember { mutableStateOf(false) }
    var refreshingIptvId by remember { mutableStateOf<Int?>(null) }
    var editingConnection by remember { mutableStateOf<NetworkConnection?>(null) }
    val navigationBarHeight = app.marlboroadvance.mpvex.ui.browser.LocalNavigationBarHeight.current

    // LazyList state for scroll tracking
    val listState = rememberLazyListState()

    // Track scroll direction to show/hide FAB
    var previousFirstVisibleItemIndex by remember { mutableIntStateOf(0) }
    var previousFirstVisibleItemScrollOffset by remember { mutableIntStateOf(0) }
    
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    val m3uFilePicker = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
      if (uri != null) {
        coroutineScope.launch {
          isIptvBusy = true
          val result = playlistRepository.createM3UPlaylistFromFile(context, uri)
          isIptvBusy = false
          result.onSuccess {
            Toast.makeText(context, "IPTV playlist imported", Toast.LENGTH_SHORT).show()
          }.onFailure { err ->
            Toast.makeText(context, "Failed to import IPTV file: ${err.message}", Toast.LENGTH_LONG).show()
          }
        }
      }
    }
    
    val isFabVisible by remember {
      derivedStateOf {
        val currentIndex = listState.firstVisibleItemIndex
        val currentOffset = listState.firstVisibleItemScrollOffset

        // Show FAB when at the top
        if (currentIndex == 0 && currentOffset == 0) {
          true
        } else {
          // Show when scrolling up, hide when scrolling down
          val isScrollingUp = currentIndex < previousFirstVisibleItemIndex ||
            (currentIndex == previousFirstVisibleItemIndex && currentOffset < previousFirstVisibleItemScrollOffset)

          previousFirstVisibleItemIndex = currentIndex
          previousFirstVisibleItemScrollOffset = currentOffset

          isScrollingUp
        }
      }
    }

    if (showEpgGuide) EpgGuideDialog(onDismiss = { showEpgGuide = false })

    Scaffold(
        topBar = {
          BrowserTopBar(
            title = "Network",
            isInSelectionMode = false,
            selectedCount = 0,
            totalCount = 0,
            onBackClick = null, // No back button for network screen (root tab)
            onCancelSelection = { },
          onSortClick = null,
          onSearchClick = { showNetworkSearch = !showNetworkSearch; if (!showNetworkSearch) networkQuery = "" },
          onSettingsClick = {
            backstack.add(app.marlboroadvance.mpvex.ui.preferences.PreferencesScreen)
          },
          onDeleteClick = null,
          onRenameClick = null,
          isSingleSelection = false,
          onInfoClick = null,
          onShareClick = null,
          onPlayClick = null,
          onSelectAll = null,
          onInvertSelection = null,
          onDeselectAll = null,
        )
      },
      floatingActionButton = {
        val navigationBarHeight = app.marlboroadvance.mpvex.ui.browser.LocalNavigationBarHeight.current
        if (isFabVisible) {
          ExtendedFloatingActionButton(
            onClick = { showAddSheet = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Add Connection") },
            modifier = Modifier.padding(bottom = navigationBarHeight)
          )
        }
      },
    ) { padding ->
      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
        contentPadding = PaddingValues(
          start = 16.dp, 
          end = 16.dp, 
          top = 16.dp, 
          bottom = navigationBarHeight
        ),
      ) {
          if (showNetworkSearch) item {
            OutlinedTextField(value = networkQuery, onValueChange = { networkQuery = it }, label = { Text("Search network, playlists or saved streams") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          }
          // Section 1: Stream Link
          item {
            var webBookmarks by remember { mutableStateOf(WebStreamHistoryStore.getAll(context)) }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
              val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                  webBookmarks = WebStreamHistoryStore.getAll(context)
                }
              }
              lifecycleOwner.lifecycle.addObserver(observer)
              onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            StreamLinkSection(
              isChecking = isStreamChecking,
              savedWebStreams = webBookmarks.filter { it.title.contains(networkQuery, true) || it.url.contains(networkQuery, true) },
              onPlayLink = { url ->
                if (!isStreamChecking) {
                  isStreamChecking = true
                  coroutineScope.launch {
                    try {
                      val useWeb = StreamLinkRouter.shouldUseWebPlayer(
                        url = url,
                        userAgent = advancedPreferences.streamUserAgent.get(),
                        referer = advancedPreferences.streamReferer.get(),
                      )
                      if (useWeb) {
                        WebStreamActivity.open(context, url)
                      } else {
                        MediaUtils.playFile(url, context, "network_stream")
                      }
                    } finally {
                      isStreamChecking = false
                    }
                  }
                }
              },
              onOpenWebLink = { url ->
                if (StreamLinkRouter.isHttpUrl(url)) {
                  WebStreamActivity.open(context, url)
                } else {
                  Toast.makeText(context, R.string.web_stream_invalid_url, Toast.LENGTH_SHORT).show()
                }
              },
              onToggleFavoriteWebLink = { entry ->
                WebStreamHistoryStore.toggleFavorite(context, entry.url, entry.title)
                webBookmarks = WebStreamHistoryStore.getAll(context)
              },
              onRemoveWebLink = { entry ->
                WebStreamHistoryStore.remove(context, entry.url)
                webBookmarks = WebStreamHistoryStore.getAll(context)
              },
            )
          }

          // Section 2: IPTV / Live TV (M3U / M3U8 playlists)
          item {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "IPTV / Live TV",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (isIptvBusy) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                  Spacer(modifier = Modifier.width(8.dp))
                }
                TextButton(onClick = { showEpgGuide = true }) { Text("EPG") }
                IconButton(onClick = { showStreamSettingsDialog = true }) {
                  Icon(Icons.Filled.Settings, contentDescription = "Stream settings")
                }
              }
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = { showAddIptvDialog = true },
                enabled = !isIptvBusy,
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("M3U URL", maxLines = 1)
              }
              OutlinedButton(
                onClick = { showXtreamDialog = true },
                enabled = !isIptvBusy,
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Filled.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Xtream", maxLines = 1)
              }
              OutlinedButton(
                onClick = { m3uFilePicker.launch(arrayOf("*/*")) },
                enabled = !isIptvBusy,
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("File", maxLines = 1)
              }
            }
          }

          if (showIndiaPreset) {
            item(key = "built_in_india_live_tv") {
              val preset = indiaPlaylist
              if (preset != null) {
                val channelCount by playlistRepository.observePlaylistItemCount(preset.id).collectAsState(initial = 0)
                IptvPlaylistCard(
                  playlist = preset,
                  channelCount = channelCount,
                  isRefreshing = refreshingIptvId == preset.id,
                  onClick = { backstack.add(PlaylistDetailScreen(preset.id)) },
                  onRefresh = {
                    coroutineScope.launch {
                      refreshingIptvId = preset.id
                      try {
                        playlistRepository.refreshM3UPlaylist(preset.id, context).onSuccess {
                          Toast.makeText(context, "Live TV India refreshed", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                          Toast.makeText(context, "Refresh failed: ${err.message}", Toast.LENGTH_LONG).show()
                        }
                      } finally { refreshingIptvId = null }
                    }
                  },
                  onDelete = {},
                  modifier = Modifier.padding(bottom = 10.dp),
                  isIndiaPreset = true,
                )
              } else {
                IndiaLiveTvPresetCard(
                  loading = isLoadingIndia,
                  enabled = !isIptvBusy,
                  onClick = {
                    coroutineScope.launch {
                      isLoadingIndia = true
                      isIptvBusy = true
                      try {
                        playlistRepository.getOrCreateIndiaLiveTv(context).onSuccess { id ->
                          backstack.add(PlaylistDetailScreen(id.toInt()))
                        }.onFailure { err ->
                          Toast.makeText(context, "Unable to load Live TV India. ${err.message.orEmpty()}", Toast.LENGTH_LONG).show()
                        }
                      } finally {
                        isLoadingIndia = false
                        isIptvBusy = false
                      }
                    }
                  },
                )
              }
            }
          }

          if (iptvPlaylists.isEmpty() && !showIndiaPreset) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Icon(
                    imageVector = Icons.Filled.LiveTv,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                  )
                  Spacer(modifier = Modifier.height(10.dp))
                  Text(
                    text = "No IPTV playlists added",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "Add an M3U/M3U8 URL or import a local playlist file to watch live TV channels.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          } else {
            items(iptvPlaylists, key = { "iptv_${it.id}" }) { playlist ->
              val channelCount by playlistRepository.observePlaylistItemCount(playlist.id).collectAsState(initial = 0)
              IptvPlaylistCard(
                playlist = playlist,
                channelCount = channelCount,
                isRefreshing = refreshingIptvId == playlist.id,
                onClick = { backstack.add(PlaylistDetailScreen(playlist.id)) },
                onRefresh = {
                  if (playlist.m3uSourceUrl != null) {
                    coroutineScope.launch {
                      refreshingIptvId = playlist.id
                      val res = playlistRepository.refreshM3UPlaylist(playlist.id)
                      refreshingIptvId = null
                      res.onSuccess {
                        Toast.makeText(context, "${playlist.name} refreshed", Toast.LENGTH_SHORT).show()
                      }.onFailure { err ->
                        Toast.makeText(context, "Refresh failed: ${err.message}", Toast.LENGTH_LONG).show()
                      }
                    }
                  }
                },
                onDelete = {
                  coroutineScope.launch {
                    playlistRepository.deletePlaylist(playlist)
                    Toast.makeText(context, "Removed ${playlist.name}", Toast.LENGTH_SHORT).show()
                  }
                },
                modifier = Modifier.padding(bottom = 10.dp),
              )
            }
          }

          // Section 3: Local Network header
          item {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
              text = "Local Network",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(vertical = 8.dp),
            )
          }

          // Show empty state or connection list
          if (visibleConnections.isEmpty()) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.SignalWifiStatusbarConnectedNoInternet4,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                  )
                  Spacer(modifier = Modifier.height(16.dp))
                  Text(
                    text = "No network connections",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, // a
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = "Add SMB, FTP, or WebDAV connections to browse network files",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          } else {
            items(visibleConnections, key = { it.id }) { connection ->
              val status = connectionStatuses[connection.id]
              NetworkConnectionCard(
                connection = connection,
                onConnect = { conn ->
                  viewModel.connect(conn)
                },
                onDisconnect = { conn -> viewModel.disconnect(conn) },
                onEdit = { conn -> editingConnection = conn },
                onDelete = { conn -> viewModel.deleteConnection(conn) },
                onBrowse = { conn ->
                  // Navigate to browser screen if connected
                  if (status?.isConnected == true) {
                    backstack.add(
                      NetworkBrowserScreen(
                        connectionId = conn.id,
                        connectionName = conn.name,
                        currentPath = "/",  // Always start at root - conn.path is already included in connection
                      ),
                    )
                  }
                },
                onAutoConnectChange = { conn, autoConnect ->
                  viewModel.updateConnection(conn.copy(autoConnect = autoConnect))
                },
                isConnected = status?.isConnected ?: false,
                isConnecting = status?.isConnecting ?: false,
                error = status?.error,
                modifier = Modifier.padding(bottom = 16.dp),
              )
            }
          }
        }

      // Add Connection Sheet
      AddConnectionSheet(
        isOpen = showAddSheet,
        onDismiss = { showAddSheet = false },
        onSave = { connection ->
          viewModel.addConnection(connection)
          showAddSheet = false
        },
      )

      // Edit Connection Sheet
      editingConnection?.let { connection ->
        EditConnectionSheet(
          connection = connection,
          isOpen = true,
          onDismiss = { editingConnection = null },
          onSave = { updatedConnection ->
            viewModel.updateConnection(updatedConnection)
            editingConnection = null
          },
        )
      }

      if (showAddIptvDialog) {
        AddIptvPlaylistDialog(
          onDismiss = { showAddIptvDialog = false },
          onAdd = { customName, url ->
            showAddIptvDialog = false
            coroutineScope.launch {
              isIptvBusy = true
              val result = playlistRepository.createM3UPlaylist(url)
              result.onSuccess { newId ->
                if (customName.isNotBlank()) {
                  val entity = playlistRepository.getPlaylistById(newId.toInt())
                  if (entity != null) {
                    playlistRepository.updatePlaylist(entity.copy(name = customName.trim()))
                  }
                }
                val parsed = M3UParser.parseFromUrl(url)
                if (parsed is M3UParseResult.Success) {
                  IptvMetadataStore.saveAll(context, parsed.items)
                }
                Toast.makeText(context, "IPTV playlist added", Toast.LENGTH_SHORT).show()
              }.onFailure { err ->
                Toast.makeText(context, "Failed to add IPTV URL: ${err.message}", Toast.LENGTH_LONG).show()
              }
              isIptvBusy = false
            }
          },
        )
      }

      if (showXtreamDialog) {
        XtreamLoginDialog(
          onDismiss = { showXtreamDialog = false },
          onConnect = { name, server, username, password ->
            showXtreamDialog = false
            val xtreamUrl = XtreamCodesHelper.buildM3uPlusUrl(server, username, password)
            if (xtreamUrl != null) {
              coroutineScope.launch {
                isIptvBusy = true
                val result = playlistRepository.createM3UPlaylist(xtreamUrl)
                result.onSuccess { newId ->
                  val entity = playlistRepository.getPlaylistById(newId.toInt())
                  if (entity != null) {
                    val label = name.trim().ifEmpty { "Xtream IPTV" }
                    playlistRepository.updatePlaylist(entity.copy(name = label))
                  }
                  Toast.makeText(context, "Xtream IPTV added", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                  Toast.makeText(context, "Xtream login failed: ${err.message}", Toast.LENGTH_LONG).show()
                }
                isIptvBusy = false
              }
            }
          },
        )
      }

      if (showStreamSettingsDialog) {
        StreamSettingsDialog(
          advancedPreferences = advancedPreferences,
          onDismiss = { showStreamSettingsDialog = false },
        )
      }
    }
  }
}

@Composable
private fun IndiaLiveTvPresetCard(
  loading: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable(enabled = enabled && !loading, onClick = onClick),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text("🇮🇳", style = MaterialTheme.typography.headlineMedium)
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(PlaylistRepository.INDIA_LIVE_TV_NAME, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(if (loading) "Loading channels…" else "Free IPTV • Tap to open", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (loading) CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
      else Icon(Icons.Filled.PlayArrow, contentDescription = "Open Live TV India", tint = MaterialTheme.colorScheme.primary)
    }
  }
}

@Composable
private fun IptvPlaylistCard(
  playlist: PlaylistEntity,
  channelCount: Int,
  isRefreshing: Boolean,
  onClick: () -> Unit,
  onRefresh: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
  isIndiaPreset: Boolean = false,
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          if (isIndiaPreset) Text("🇮🇳", style = MaterialTheme.typography.headlineMedium) else Icon(
            imageVector = Icons.Filled.LiveTv,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (isIndiaPreset) PlaylistRepository.INDIA_LIVE_TV_NAME else playlist.name,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
        )
        Text(
          text = "$channelCount channel${if (channelCount == 1) "" else "s"}" +
            if (isIndiaPreset) " • Free IPTV" else if (playlist.m3uSourceUrl != null) " • M3U URL" else " • Local M3U",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
      if (playlist.m3uSourceUrl != null) {
        IconButton(onClick = onRefresh, enabled = !isRefreshing) {
          if (isRefreshing) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          } else {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh IPTV playlist")
          }
        }
      }
      if (!isIndiaPreset) IconButton(onClick = onDelete) {
        Icon(Icons.Filled.Delete, contentDescription = "Delete IPTV playlist")
      }
    }
  }
}

@Composable
private fun AddIptvPlaylistDialog(
  onDismiss: () -> Unit,
  onAdd: (name: String, url: String) -> Unit,
) {
  val context = LocalContext.current
  var name by remember { mutableStateOf("") }
  var url by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Filled.LiveTv, contentDescription = null) },
    title = { Text("Add IPTV Playlist") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Name (optional)") },
          placeholder = { Text("Live TV") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = url,
          onValueChange = { url = it },
          label = { Text("M3U / M3U8 URL") },
          placeholder = { Text("https://example.com/playlist.m3u8") },
          singleLine = true,
          trailingIcon = {
            IconButton(
              onClick = {
                val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                val clip = cm?.primaryClip
                if (clip != null && clip.itemCount > 0) {
                  clip.getItemAt(0).text?.toString()?.takeIf { it.isNotBlank() }?.let { url = it.trim() }
                }
              },
            ) {
              Icon(Icons.Filled.ContentPaste, contentDescription = "Paste URL")
            }
          },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onAdd(name, url.trim()) },
        enabled = url.trim().let { it.startsWith("http://", true) || it.startsWith("https://", true) },
      ) {
        Text("Add")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun XtreamLoginDialog(
  onDismiss: () -> Unit,
  onConnect: (name: String, server: String, username: String, password: String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var server by remember { mutableStateOf("") }
  var username by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Filled.VpnKey, contentDescription = null) },
    title = { Text("Xtream Codes Login") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Playlist name (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = server,
          onValueChange = { server = it },
          label = { Text("Server URL") },
          placeholder = { Text("http://provider.com:8080") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text("Username") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text("Password") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConnect(name, server, username, password) },
        enabled = server.isNotBlank() && username.isNotBlank() && password.isNotBlank(),
      ) {
        Text("Connect")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun StreamSettingsDialog(
  advancedPreferences: AdvancedPreferences,
  onDismiss: () -> Unit,
) {
  var userAgent by remember { mutableStateOf(advancedPreferences.streamUserAgent.get()) }
  var referer by remember { mutableStateOf(advancedPreferences.streamReferer.get()) }
  var autoReconnect by remember { mutableStateOf(advancedPreferences.streamAutoReconnect.get()) }
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
    title = { Text("IPTV & Stream Settings") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Auto-reconnect", style = MaterialTheme.typography.titleSmall)
            Text(
              "Reconnect live streams automatically on drop",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = autoReconnect, onCheckedChange = { autoReconnect = it })
        }
        OutlinedTextField(
          value = userAgent,
          onValueChange = { userAgent = it },
          label = { Text("Custom User-Agent (optional)") },
          placeholder = { Text("Mozilla/5.0 ...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = referer,
          onValueChange = { referer = it },
          label = { Text("HTTP Referer (optional)") },
          placeholder = { Text("https://example.com/") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          advancedPreferences.streamAutoReconnect.set(autoReconnect)
          advancedPreferences.streamUserAgent.set(userAgent.trim())
          advancedPreferences.streamReferer.set(referer.trim())
          onDismiss()
        },
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun StreamLinkSection(
  isChecking: Boolean,
  savedWebStreams: List<WebStreamBookmark>,
  onPlayLink: (String) -> Unit,
  onOpenWebLink: (String) -> Unit,
  onToggleFavoriteWebLink: (WebStreamBookmark) -> Unit,
  onRemoveWebLink: (WebStreamBookmark) -> Unit,
) {
  val context = LocalContext.current
  var linkUrl by rememberSaveable { mutableStateOf("") }

  Column(
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = "Stream Link",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(vertical = 8.dp),
    )
    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
      ),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
      ) {
        OutlinedTextField(
          value = linkUrl,
          onValueChange = { linkUrl = it },
          label = { Text("Video URL") },
          placeholder = {
            Text(
              text = "https://example.com/video.mp4",
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Link,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          modifier = Modifier.fillMaxWidth(),
          singleLine = true,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
          FilledTonalButton(
            onClick = {
              val clipboardManager =
                context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
              val clipData = clipboardManager?.primaryClip
              if (clipData != null && clipData.itemCount > 0) {
                val text = clipData.getItemAt(0).text?.toString() ?: ""
                if (text.isNotBlank()) {
                  linkUrl = text
                }
              }
            },
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
          ) {
            Icon(
              imageVector = Icons.Filled.ContentPaste,
              contentDescription = null,
              modifier = Modifier.padding(end = 8.dp),
            )
            Text(
              text = "Paste",
              fontWeight = FontWeight.Bold,
            )
          }

          FilledTonalButton(
            onClick = {
              if (linkUrl.isNotBlank()) {
                onPlayLink(linkUrl.trim())
              }
            },
            enabled = linkUrl.isNotBlank() && !isChecking,
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
          ) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = null,
              modifier = Modifier.padding(end = 8.dp),
            )
            Text(
              text = if (isChecking) stringResource(R.string.web_stream_checking) else "Play",
              fontWeight = FontWeight.Bold,
            )
          }
        }
        OutlinedButton(
          onClick = { onOpenWebLink(linkUrl.trim()) },
          enabled = StreamLinkRouter.isHttpUrl(linkUrl.trim()) && !isChecking,
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
          Text(stringResource(R.string.web_stream_player))
        }
        Text(
          text = stringResource(R.string.web_stream_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 8.dp),
        )
        if (savedWebStreams.isNotEmpty()) {
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = stringResource(R.string.web_stream_saved_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp),
          )
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            savedWebStreams.take(6).forEach { entry ->
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onOpenWebLink(entry.url) },
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  IconButton(
                    onClick = { onToggleFavoriteWebLink(entry) },
                    modifier = Modifier.size(32.dp),
                  ) {
                    Icon(
                      imageVector = if (entry.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                      contentDescription = null,
                      tint = if (entry.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  Column(
                    modifier = Modifier
                      .weight(1f)
                      .padding(horizontal = 6.dp),
                  ) {
                    Text(
                      text = WebStreamHistoryStore.displayLabel(entry.url, entry.title),
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = WebStreamBlocker.extractHost(entry.url) ?: entry.url,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  IconButton(
                    onClick = { onRemoveWebLink(entry) },
                    modifier = Modifier.size(32.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp),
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
