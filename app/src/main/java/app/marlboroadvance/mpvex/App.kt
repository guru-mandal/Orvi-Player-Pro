package app.marlboroadvance.mpvex

import android.app.Application
import app.marlboroadvance.mpvex.database.repository.VideoMetadataCacheRepository
import app.marlboroadvance.mpvex.di.DatabaseModule
import app.marlboroadvance.mpvex.di.FileManagerModule
import app.marlboroadvance.mpvex.di.PreferencesModule
import app.marlboroadvance.mpvex.presentation.crash.CrashActivity
import app.marlboroadvance.mpvex.presentation.crash.GlobalExceptionHandler
import app.marlboroadvance.mpvex.utils.media.MediaLibraryEvents
import `is`.xyz.mpv.FastThumbnails
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.annotation.KoinExperimentalAPI

@OptIn(KoinExperimentalAPI::class)
class App : Application() {
  private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val metadataCache: VideoMetadataCacheRepository by inject()

  override fun onCreate() {
    super.onCreate()

    // Initialize Koin
    startKoin {
      androidContext(this@App)
      modules(
        PreferencesModule,
        DatabaseModule,
        FileManagerModule,
        app.marlboroadvance.mpvex.di.domainModule,
      )
    }

    // Avoid launching heavy media services / native thumbnail init in the isolated crash-reporter process.
    val procName = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
      android.app.Application.getProcessName()
    } else {
      ""
    }
    if (procName.endsWith(":crash")) return

    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler(
      GlobalExceptionHandler(applicationContext, CrashActivity::class.java, previousHandler),
    )

    // Guard native libmpv thumbnail initializer so low-RAM / Go Edition / ABI issues cannot crash launch.
    try {
      FastThumbnails.initialize(this)
    } catch (t: Throwable) {
      android.util.Log.e("App", "FastThumbnails failed to initialize; continuing with MediaStore fallback", t)
    }

    // Perform cache maintenance on app startup (non-blocking)
    applicationScope.launch {
      try {
        metadataCache.performMaintenance()
      } catch (t: Throwable) {
        android.util.Log.e("App", "Metadata cache maintenance failed", t)
      }
    }

    // Skip heavy full-storage launch scan on Android Go / low-RAM devices to prevent OOM/ANR at startup.
    val am = getSystemService(ACTIVITY_SERVICE) as? android.app.ActivityManager
    if (am?.isLowRamDevice != true) {
      applicationScope.launch {
        try {
          triggerMediaScanOnLaunch()
        } catch (t: Throwable) {
          android.util.Log.e("App", "Launch media scan failed", t)
        }
      }
    }
  }
  
  /**
   * Trigger a media scan on app launch to ensure MediaStore is up-to-date
   * This helps detect videos added by external apps while the app was closed
   */
  private fun triggerMediaScanOnLaunch() {
    try {
      val externalStorage = android.os.Environment.getExternalStorageDirectory()
      
      android.media.MediaScannerConnection.scanFile(
        this,
        arrayOf(externalStorage.absolutePath),
        null, // Let MediaScanner detect all media types
      ) { path, uri ->
        android.util.Log.d("App", "Launch media scan completed for: $path")
        // Notify the app that media library may have changed
        MediaLibraryEvents.notifyChanged()
      }
      
      android.util.Log.d("App", "Triggered media scan on app launch")
    } catch (e: Exception) {
      android.util.Log.e("App", "Failed to trigger media scan on launch", e)
    }
  }
}
