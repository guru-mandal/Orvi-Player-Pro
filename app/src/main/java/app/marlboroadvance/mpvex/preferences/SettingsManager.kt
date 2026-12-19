package app.marlboroadvance.mpvex.preferences

import android.content.Context
import android.net.Uri
import android.util.Xml
import app.marlboroadvance.mpvex.database.MpvExDatabase
import app.marlboroadvance.mpvex.database.entities.PlaylistEntity
import app.marlboroadvance.mpvex.database.entities.PlaylistItemEntity
import app.marlboroadvance.mpvex.database.entities.RecentlyPlayedEntity
import app.marlboroadvance.mpvex.domain.network.NetworkConnection
import app.marlboroadvance.mpvex.domain.network.NetworkProtocol
import app.marlboroadvance.mpvex.preferences.preference.PreferenceStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlSerializer
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


class SettingsManager(
  private val context: Context,
  private val preferenceStore: PreferenceStore,
  private val database: MpvExDatabase,
) {
  companion object {
    private const val TAG_ROOT = "orviPlayerProSettings"
    private const val TAG_PREFERENCES = "preferences"
    private const val TAG_PREFERENCE = "preference"
    private const val TAG_DATABASE = "database"
    private const val TAG_NETWORK_CONNECTIONS = "networkConnections"
    private const val TAG_NETWORK_CONNECTION = "networkConnection"
    private const val TAG_PLAYLISTS = "playlists"
    private const val TAG_PLAYLIST = "playlist"
    private const val TAG_PLAYLIST_ITEMS = "playlistItems"
    private const val TAG_PLAYLIST_ITEM = "playlistItem"
    private const val TAG_RECENTLY_PLAYED = "recentlyPlayed"
    private const val TAG_RECENTLY_PLAYED_ITEM = "recentlyPlayedItem"
    
    private const val ATTR_KEY = "key"
    private const val ATTR_TYPE = "type"
    private const val ATTR_VALUE = "value"
    private const val ATTR_EXPORT_DATE = "exportDate"
    private const val ATTR_VERSION = "version"

    private const val TYPE_STRING = "string"
    private const val TYPE_INT = "int"
    private const val TYPE_LONG = "long"
    private const val TYPE_FLOAT = "float"
    private const val TYPE_BOOLEAN = "boolean"
    private const val TYPE_STRING_SET = "stringSet"
    private const val STRING_SET_SEPARATOR = "|||"
  }


  suspend fun exportSettings(outputUri: Uri): Result<ExportStats> =
    withContext(Dispatchers.IO) {
      try {
        context.contentResolver.openOutputStream(outputUri)?.use { outputStream ->
          val stats = writeSettingsToXml(outputStream)
          Result.success(stats)
        } ?: Result.failure(Exception("Failed to open output stream"))
      } catch (e: Exception) {
        Result.failure(e)
      }
    }


  suspend fun importSettings(inputUri: Uri): Result<ImportStats> =
    withContext(Dispatchers.IO) {
      try {
        context.contentResolver.openInputStream(inputUri)?.use { inputStream ->
          val stats = readSettingsFromXml(inputStream)
          Result.success(stats)
        } ?: Result.failure(Exception("Failed to open input stream"))
      } catch (e: Exception) {
        Result.failure(e)
      }
    }


  private suspend fun writeSettingsToXml(outputStream: OutputStream): ExportStats {
    val serializer: XmlSerializer = Xml.newSerializer()
    serializer.setOutput(outputStream, "UTF-8")
    serializer.startDocument("UTF-8", true)
    serializer.setFeature("http://xmlpull.org/v1/doc/features.html#indent-output", true)

    serializer.startTag(null, TAG_ROOT)
    serializer.attribute(
      null,
      ATTR_EXPORT_DATE,
      SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()),
    )

    var exportedCount = 0
    val exportedKeys = mutableListOf<String>()

    serializer.startTag(null, TAG_PREFERENCES)
    val allPreferences = preferenceStore.getAll()
    for ((key, value) in allPreferences) {
      if (value != null) {
        writePreference(serializer, key, value)
        exportedCount++
        exportedKeys.add("pref:$key")
      }
    }
    serializer.endTag(null, TAG_PREFERENCES)

    serializer.startTag(null, TAG_DATABASE)

    val networkConnections = database.networkConnectionDao().getAllConnectionsList()
    serializer.startTag(null, TAG_NETWORK_CONNECTIONS)
    networkConnections.forEach { connection ->
      writeNetworkConnection(serializer, connection)
      exportedCount++
      exportedKeys.add("network:${connection.name}")
    }
    serializer.endTag(null, TAG_NETWORK_CONNECTIONS)

    val playlists = database.playlistDao().getAllPlaylists()
    serializer.startTag(null, TAG_PLAYLISTS)
    playlists.forEach { playlist ->
      writePlaylist(serializer, playlist)
      exportedCount++
      exportedKeys.add("playlist:${playlist.name}")
    }
    serializer.endTag(null, TAG_PLAYLISTS)

    serializer.startTag(null, TAG_PLAYLIST_ITEMS)
    playlists.forEach { playlist ->
      val items = database.playlistDao().getPlaylistItems(playlist.id)
      items.forEach { item ->
        writePlaylistItem(serializer, item)
        exportedCount++
      }
    }
    serializer.endTag(null, TAG_PLAYLIST_ITEMS)

    val recentlyPlayed = database.recentlyPlayedDao().getAllRecentlyPlayed()
    serializer.startTag(null, TAG_RECENTLY_PLAYED)
    recentlyPlayed.forEach { entry ->
      writeRecentlyPlayed(serializer, entry)
      exportedCount++
    }
    serializer.endTag(null, TAG_RECENTLY_PLAYED)

    serializer.endTag(null, TAG_DATABASE)

    serializer.endTag(null, TAG_ROOT)
    serializer.endDocument()
    serializer.flush()

    return ExportStats(
      totalExported = exportedCount,
      exportedKeys = exportedKeys,
    )
  }


  private fun writePreference(
    serializer: XmlSerializer,
    key: String,
    value: Any,
  ) {
    serializer.startTag(null, TAG_PREFERENCE)
    serializer.attribute(null, ATTR_KEY, key)

    when (value) {
      is String -> {
        serializer.attribute(null, ATTR_TYPE, TYPE_STRING)
        serializer.attribute(null, ATTR_VALUE, value)
      }
      is Int -> {
        serializer.attribute(null, ATTR_TYPE, TYPE_INT)
        serializer.attribute(null, ATTR_VALUE, value.toString())
      }
      is Long -> {
        serializer.attribute(null, ATTR_TYPE, TYPE_LONG)
        serializer.attribute(null, ATTR_VALUE, value.toString())
      }
      is Float -> {
        serializer.attribute(null, ATTR_TYPE, TYPE_FLOAT)
        serializer.attribute(null, ATTR_VALUE, value.toString())
      }
      is Boolean -> {
        serializer.attribute(null, ATTR_TYPE, TYPE_BOOLEAN)
        serializer.attribute(null, ATTR_VALUE, value.toString())
      }
      is Set<*> -> {
        @Suppress("UNCHECKED_CAST")
        val stringSet = value as? Set<String>
        if (stringSet != null) {
          serializer.attribute(null, ATTR_TYPE, TYPE_STRING_SET)
          // Encode string set by joining with separator
          serializer.attribute(null, ATTR_VALUE, stringSet.joinToString(STRING_SET_SEPARATOR))
        }
      }
    }

    serializer.endTag(null, TAG_PREFERENCE)
  }


  private fun writeNetworkConnection(
    serializer: XmlSerializer,
    connection: NetworkConnection,
  ) {
    serializer.startTag(null, TAG_NETWORK_CONNECTION)
    serializer.attribute(null, "id", connection.id.toString())
    serializer.attribute(null, "name", connection.name)
    serializer.attribute(null, "protocol", connection.protocol.name)
    serializer.attribute(null, "host", connection.host)
    serializer.attribute(null, "port", connection.port.toString())
    serializer.attribute(null, "username", connection.username)
    serializer.attribute(null, "password", connection.password)
    serializer.attribute(null, "path", connection.path)
    serializer.attribute(null, "isAnonymous", connection.isAnonymous.toString())
    serializer.attribute(null, "lastConnected", connection.lastConnected.toString())
    serializer.attribute(null, "autoConnect", connection.autoConnect.toString())
    serializer.endTag(null, TAG_NETWORK_CONNECTION)
  }

  private fun writePlaylist(
    serializer: XmlSerializer,
    playlist: PlaylistEntity,
  ) {
    serializer.startTag(null, TAG_PLAYLIST)
    serializer.attribute(null, "id", playlist.id.toString())
    serializer.attribute(null, "name", playlist.name)
    serializer.attribute(null, "createdAt", playlist.createdAt.toString())
    serializer.attribute(null, "updatedAt", playlist.updatedAt.toString())
    playlist.m3uSourceUrl?.let { serializer.attribute(null, "m3uSourceUrl", it) }
    serializer.attribute(null, "isM3uPlaylist", playlist.isM3uPlaylist.toString())
    serializer.endTag(null, TAG_PLAYLIST)
  }

  private fun writePlaylistItem(
    serializer: XmlSerializer,
    item: PlaylistItemEntity,
  ) {
    serializer.startTag(null, TAG_PLAYLIST_ITEM)
    serializer.attribute(null, "playlistId", item.playlistId.toString())
    serializer.attribute(null, "filePath", item.filePath)
    serializer.attribute(null, "fileName", item.fileName)
    serializer.attribute(null, "position", item.position.toString())
    serializer.attribute(null, "addedAt", item.addedAt.toString())
    serializer.attribute(null, "lastPlayedAt", item.lastPlayedAt.toString())
    serializer.attribute(null, "playCount", item.playCount.toString())
    serializer.attribute(null, "lastPosition", item.lastPosition.toString())
    serializer.endTag(null, TAG_PLAYLIST_ITEM)
  }

  private fun writeRecentlyPlayed(
    serializer: XmlSerializer,
    entry: RecentlyPlayedEntity,
  ) {
    serializer.startTag(null, TAG_RECENTLY_PLAYED_ITEM)
    serializer.attribute(null, "filePath", entry.filePath)
    serializer.attribute(null, "fileName", entry.fileName)
    entry.videoTitle?.let { serializer.attribute(null, "videoTitle", it) }
    serializer.attribute(null, "duration", entry.duration.toString())
    serializer.attribute(null, "fileSize", entry.fileSize.toString())
    serializer.attribute(null, "width", entry.width.toString())
    serializer.attribute(null, "height", entry.height.toString())
    serializer.attribute(null, "timestamp", entry.timestamp.toString())
    entry.launchSource?.let { serializer.attribute(null, "launchSource", it) }
    entry.playlistId?.let { serializer.attribute(null, "playlistId", it.toString()) }
    serializer.endTag(null, TAG_RECENTLY_PLAYED_ITEM)
  }

  private suspend fun readSettingsFromXml(inputStream: InputStream): ImportStats {
    val parser: XmlPullParser = Xml.newPullParser()
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
    parser.setInput(inputStream, "UTF-8")

    val stats = ImportStats()
    var eventType = parser.eventType

    val networkConnections = mutableListOf<NetworkConnection>()
    val importedPlaylists = mutableListOf<Pair<Int, PlaylistEntity>>()
    val importedPlaylistItems = mutableListOf<PlaylistItemEntity>()
    val importedHistory = mutableListOf<RecentlyPlayedEntity>()

    while (eventType != XmlPullParser.END_DOCUMENT) {
      when (eventType) {
        XmlPullParser.START_TAG -> {
          when (parser.name) {
            TAG_ROOT -> {
              val version = parser.getAttributeValue(null, ATTR_VERSION)
              stats.version = version ?: "unknown"
            }
            TAG_PREFERENCE -> {
              try {
                readPreference(parser)
                stats.imported++
              } catch (e: Exception) {
                stats.failed++
                stats.errors.add("Failed to import preference: ${e.message}")
              }
            }
            TAG_NETWORK_CONNECTION -> {
              try {
                networkConnections.add(readNetworkConnection(parser))
                stats.imported++
              } catch (e: Exception) {
                stats.failed++
                stats.errors.add("Failed to import network connection: ${e.message}")
              }
            }
            TAG_PLAYLIST -> {
              try {
                importedPlaylists.add(readPlaylist(parser))
                stats.imported++
              } catch (e: Exception) {
                stats.failed++
                stats.errors.add("Failed to import playlist: ${e.message}")
              }
            }
            TAG_PLAYLIST_ITEM -> {
              try {
                importedPlaylistItems.add(readPlaylistItem(parser))
                stats.imported++
              } catch (e: Exception) {
                stats.failed++
                stats.errors.add("Failed to import playlist item: ${e.message}")
              }
            }
            TAG_RECENTLY_PLAYED_ITEM -> {
              try {
                importedHistory.add(readRecentlyPlayed(parser))
                stats.imported++
              } catch (e: Exception) {
                stats.failed++
                stats.errors.add("Failed to import watch history entry: ${e.message}")
              }
            }
          }
        }
      }
      eventType = parser.next()
    }

    // Insert all database data
    try {
      if (networkConnections.isNotEmpty()) {
        database.networkConnectionDao().insertAll(networkConnections)
      }

      val playlistDao = database.playlistDao()
      val playlistIdMap = mutableMapOf<Int, Int>()
      if (importedPlaylists.isNotEmpty()) {
        val existingByName = playlistDao.getAllPlaylists().associateBy { it.name }
        for ((oldId, playlist) in importedPlaylists) {
          val existing = existingByName[playlist.name]
          val newId = existing?.id ?: playlistDao.insertPlaylist(playlist.copy(id = 0)).toInt()
          playlistIdMap[oldId] = newId
        }
      }

      if (importedPlaylistItems.isNotEmpty()) {
        val groupedByTarget = importedPlaylistItems.mapNotNull { item ->
          val targetPlaylistId = playlistIdMap[item.playlistId] ?: return@mapNotNull null
          item.copy(id = 0, playlistId = targetPlaylistId)
        }.groupBy { it.playlistId }

        for ((targetPlaylistId, items) in groupedByTarget) {
          val existingPaths = playlistDao.getPlaylistItems(targetPlaylistId).map { it.filePath }.toSet()
          val toInsert = items.filter { it.filePath !in existingPaths }
          if (toInsert.isNotEmpty()) {
            playlistDao.insertPlaylistItems(toInsert)
          }
        }
      }

      if (importedHistory.isNotEmpty()) {
        val historyDao = database.recentlyPlayedDao()
        val existingPaths = historyDao.getAllRecentlyPlayed().map { it.filePath }.toSet()
        val toInsert = importedHistory
          .filter { it.filePath !in existingPaths }
          .map { entry ->
            entry.copy(
              id = 0,
              playlistId = entry.playlistId?.let { playlistIdMap[it] },
            )
          }
        if (toInsert.isNotEmpty()) {
          historyDao.insertAll(toInsert)
        }
      }
    } catch (e: Exception) {
      stats.failed++
      stats.errors.add("Failed to insert database data: ${e.message}")
    }

    return stats
  }


  private fun readPreference(parser: XmlPullParser) {
    val key = parser.getAttributeValue(null, ATTR_KEY) ?: return
    val type = parser.getAttributeValue(null, ATTR_TYPE) ?: return
    val valueStr = parser.getAttributeValue(null, ATTR_VALUE) ?: return

    // Get the SharedPreferences editor from the Android context
    val sharedPrefs =
      androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
    val editor = sharedPrefs.edit()

    when (type) {
      TYPE_STRING -> editor.putString(key, valueStr)
      TYPE_INT -> editor.putInt(key, valueStr.toIntOrNull() ?: 0)
      TYPE_LONG -> editor.putLong(key, valueStr.toLongOrNull() ?: 0L)
      TYPE_FLOAT -> editor.putFloat(key, valueStr.toFloatOrNull() ?: 0f)
      TYPE_BOOLEAN -> editor.putBoolean(key, valueStr.toBoolean())
      TYPE_STRING_SET -> {
        val stringSet =
          if (valueStr.isEmpty()) {
            emptySet()
          } else {
            valueStr.split(STRING_SET_SEPARATOR).toSet()
          }
        editor.putStringSet(key, stringSet)
      }
    }

    editor.apply()
  }


  private fun readNetworkConnection(parser: XmlPullParser): NetworkConnection {
    return NetworkConnection(
      id = 0, // Will be auto-generated
      name = parser.getAttributeValue(null, "name") ?: "",
      protocol =
        NetworkProtocol.valueOf(
          parser.getAttributeValue(null, "protocol") ?: "SMB",
        ),
      host = parser.getAttributeValue(null, "host") ?: "",
      port = parser.getAttributeValue(null, "port")?.toIntOrNull() ?: 445,
      username = parser.getAttributeValue(null, "username") ?: "",
      password = parser.getAttributeValue(null, "password") ?: "",
      path = parser.getAttributeValue(null, "path") ?: "/",
      isAnonymous = parser.getAttributeValue(null, "isAnonymous")?.toBoolean() ?: false,
      lastConnected = parser.getAttributeValue(null, "lastConnected")?.toLongOrNull() ?: 0L,
      autoConnect = parser.getAttributeValue(null, "autoConnect")?.toBoolean() ?: false,
    )
  }

  private fun readPlaylist(parser: XmlPullParser): Pair<Int, PlaylistEntity> {
    val oldId = parser.getAttributeValue(null, "id")?.toIntOrNull() ?: 0
    val entity = PlaylistEntity(
      id = 0,
      name = parser.getAttributeValue(null, "name") ?: "Playlist",
      createdAt = parser.getAttributeValue(null, "createdAt")?.toLongOrNull() ?: System.currentTimeMillis(),
      updatedAt = parser.getAttributeValue(null, "updatedAt")?.toLongOrNull() ?: System.currentTimeMillis(),
      m3uSourceUrl = parser.getAttributeValue(null, "m3uSourceUrl"),
      isM3uPlaylist = parser.getAttributeValue(null, "isM3uPlaylist")?.toBoolean() ?: false,
    )
    return oldId to entity
  }

  private fun readPlaylistItem(parser: XmlPullParser): PlaylistItemEntity {
    return PlaylistItemEntity(
      id = 0,
      playlistId = parser.getAttributeValue(null, "playlistId")?.toIntOrNull() ?: 0,
      filePath = parser.getAttributeValue(null, "filePath") ?: "",
      fileName = parser.getAttributeValue(null, "fileName") ?: "",
      position = parser.getAttributeValue(null, "position")?.toIntOrNull() ?: 0,
      addedAt = parser.getAttributeValue(null, "addedAt")?.toLongOrNull() ?: System.currentTimeMillis(),
      lastPlayedAt = parser.getAttributeValue(null, "lastPlayedAt")?.toLongOrNull() ?: 0L,
      playCount = parser.getAttributeValue(null, "playCount")?.toIntOrNull() ?: 0,
      lastPosition = parser.getAttributeValue(null, "lastPosition")?.toLongOrNull() ?: 0L,
    )
  }

  private fun readRecentlyPlayed(parser: XmlPullParser): RecentlyPlayedEntity {
    return RecentlyPlayedEntity(
      id = 0,
      filePath = parser.getAttributeValue(null, "filePath") ?: "",
      fileName = parser.getAttributeValue(null, "fileName") ?: "",
      videoTitle = parser.getAttributeValue(null, "videoTitle"),
      duration = parser.getAttributeValue(null, "duration")?.toLongOrNull() ?: 0L,
      fileSize = parser.getAttributeValue(null, "fileSize")?.toLongOrNull() ?: 0L,
      width = parser.getAttributeValue(null, "width")?.toIntOrNull() ?: 0,
      height = parser.getAttributeValue(null, "height")?.toIntOrNull() ?: 0,
      timestamp = parser.getAttributeValue(null, "timestamp")?.toLongOrNull() ?: System.currentTimeMillis(),
      launchSource = parser.getAttributeValue(null, "launchSource"),
      playlistId = parser.getAttributeValue(null, "playlistId")?.toIntOrNull(),
    )
  }

  fun getDefaultExportFilename(): String {
    val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
    return "orvi_player_pro_backup_${dateFormat.format(Date())}.xml"
  }

  data class ImportStats(
    var imported: Int = 0,
    var failed: Int = 0,
    var version: String = "unknown",
    val errors: MutableList<String> = mutableListOf(),
  )

  data class ExportStats(
    val totalExported: Int,
    val exportedKeys: List<String>,
  )
}
