package app.marlboroadvance.mpvex.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.marlboroadvance.mpvex.MainActivity
import app.marlboroadvance.mpvex.ui.player.MusicPlaybackSession
import app.marlboroadvance.mpvex.R
import `is`.xyz.mpv.MPVLib

class OrviMiniWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val views = buildViews(context, lastTitle, lastArtist, lastPaused)
    appWidgetIds.forEach { id ->
      appWidgetManager.updateAppWidget(id, views)
    }
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    when (intent.action) {
      ACTION_PLAY_PAUSE -> {
        if (MusicPlaybackSession.state.value != null) { MusicPlaybackSession.toggle(); return }
        runCatching {
          val paused = MPVLib.getPropertyBoolean("pause") == true
          MPVLib.setPropertyBoolean("pause", !paused)
          updateAll(context, lastTitle, lastArtist, !paused)
        }.onFailure {
          openApp(context)
        }
      }
      ACTION_NEXT -> {
        if (MusicPlaybackSession.next()) return
        runCatching {
          MPVLib.command("seek", "5", "relative")
        }.onFailure {
          openApp(context)
        }
      }
      ACTION_PREV -> {
        if (MusicPlaybackSession.previous()) return
        runCatching {
          MPVLib.command("seek", "-5", "relative")
        }.onFailure {
          openApp(context)
        }
      }
      ACTION_REFRESH -> {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, OrviMiniWidgetProvider::class.java))
        onUpdate(context, manager, ids)
      }
    }
  }

  private fun openApp(context: Context) {
    val launch = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra("shortcut_tab", 1)
    }
    runCatching { context.startActivity(launch) }
  }

  companion object {
    const val ACTION_PLAY_PAUSE = "app.orvi.player.pro.widget.PLAY_PAUSE"
    const val ACTION_NEXT = "app.orvi.player.pro.widget.NEXT"
    const val ACTION_PREV = "app.orvi.player.pro.widget.PREV"
    const val ACTION_REFRESH = "app.orvi.player.pro.widget.REFRESH"

    @Volatile
    private var lastTitle: String = ""

    @Volatile
    private var lastArtist: String = ""

    @Volatile
    private var lastPaused: Boolean = true

    fun updateAll(
      context: Context,
      title: String,
      artist: String,
      paused: Boolean,
    ) {
      lastTitle = title
      lastArtist = artist
      lastPaused = paused
      runCatching {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, OrviMiniWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return
        val views = buildViews(context, title, artist, paused)
        ids.forEach { manager.updateAppWidget(it, views) }
      }
    }

    private fun buildViews(
      context: Context,
      title: String,
      artist: String,
      paused: Boolean,
    ): RemoteViews {
      val views = RemoteViews(context.packageName, R.layout.widget_orvi_mini)
      views.setTextViewText(R.id.widget_title, title.ifBlank { context.getString(R.string.app_name) })
      views.setTextViewText(
        R.id.widget_subtitle,
        artist.ifBlank {
          if (title.isBlank()) context.getString(R.string.widget_tap_to_open)
          else if (paused) "Paused" else "Playing"
        },
      )
      views.setImageViewResource(
        R.id.widget_play_pause,
        if (paused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
      )

      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("shortcut_tab", 1)
      }
      val openPending = PendingIntent.getActivity(
        context,
        10,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      views.setOnClickPendingIntent(R.id.widget_root, openPending)
      views.setOnClickPendingIntent(R.id.widget_prev, broadcastPending(context, ACTION_PREV, 11))
      views.setOnClickPendingIntent(R.id.widget_play_pause, broadcastPending(context, ACTION_PLAY_PAUSE, 12))
      views.setOnClickPendingIntent(R.id.widget_next, broadcastPending(context, ACTION_NEXT, 13))
      return views
    }

    private fun broadcastPending(context: Context, action: String, reqCode: Int): PendingIntent {
      val intent = Intent(context, OrviMiniWidgetProvider::class.java).apply {
        this.action = action
      }
      return PendingIntent.getBroadcast(
        context,
        reqCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    }
  }
}
