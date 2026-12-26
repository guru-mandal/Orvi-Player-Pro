package app.marlboroadvance.mpvex.presentation.crash

import android.content.Context
import android.content.Intent
import android.util.Log
import kotlin.system.exitProcess

class GlobalExceptionHandler(
  private val context: Context,
  private val activity: Class<*>,
  private val defaultHandler: Thread.UncaughtExceptionHandler? = null,
) : Thread.UncaughtExceptionHandler {
  override fun uncaughtException(
    t: Thread,
    e: Throwable,
  ) {
    Log.e("GlobalExceptionHandler", "Uncaught exception on thread ${t.name}", e)
    try {
      val trace = e.stackTraceToString().take(24_000)
      val intent = Intent(context, activity).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        putExtra("exception", trace)
      }
      context.startActivity(intent)
      // Give ActivityManager a brief moment to enqueue the crash screen before terminating.
      try {
        Thread.sleep(150L)
      } catch (_: InterruptedException) {
      }
      exitProcess(1)
    } catch (launchError: Throwable) {
      Log.e("GlobalExceptionHandler", "Failed to start CrashActivity", launchError)
      if (defaultHandler != null) {
        defaultHandler.uncaughtException(t, e)
      } else {
        exitProcess(1)
      }
    }
  }
}
