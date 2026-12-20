package app.marlboroadvance.mpvex.ui.browser.networkstreaming

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.os.Message
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import app.marlboroadvance.mpvex.R
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicInteger

/** A sandboxed, in-app web surface for sites that provide their own HTML video player. */
class WebStreamActivity : ComponentActivity() {
  private lateinit var root: FrameLayout
  private lateinit var normalContent: LinearLayout
  private lateinit var webView: WebView
  private lateinit var titleView: TextView
  private lateinit var status: TextView
  private var fullScreenView: View? = null
  private var fullScreenCallback: WebChromeClient.CustomViewCallback? = null
  private var rendererGone = false
  private var pageFailed = false
  private var initialUrl: String = ""
  private val blockedCount = AtomicInteger(0)

  @SuppressLint("SetJavaScriptEnabled")
  @Suppress("DEPRECATION")
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val url = intent.getStringExtra(EXTRA_URL).orEmpty()
    if (!StreamLinkRouter.isHttpUrl(url)) {
      Toast.makeText(this, R.string.web_stream_invalid_url, Toast.LENGTH_SHORT).show()
      finish()
      return
    }
    initialUrl = url.trim()
    val player = try {
      WebView(this)
    } catch (_: Exception) {
      Toast.makeText(this, R.string.web_stream_unavailable, Toast.LENGTH_LONG).show()
      finish()
      return
    }
    webView = player
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
    normalContent = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setBackgroundColor(Color.BLACK)
    }
    val toolbar = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setBackgroundColor(Color.rgb(18, 24, 38))
    }
    toolbar.addView(Button(this).apply {
      setText(R.string.web_stream_close)
      setOnClickListener { finish() }
    })
    titleView = TextView(this).apply {
      setText(R.string.web_stream_player)
      setTextColor(Color.WHITE)
      textSize = 16f
      gravity = Gravity.CENTER
    }
    toolbar.addView(titleView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    toolbar.addView(Button(this).apply {
      setText(R.string.web_stream_reload)
      setOnClickListener { if (!rendererGone) webView.reload() }
    })
    status = TextView(this).apply {
      setText(R.string.web_stream_loading)
      setTextColor(Color.WHITE)
      gravity = Gravity.CENTER
      setPadding(12, 12, 12, 12)
    }
    normalContent.addView(toolbar)
    normalContent.addView(status)
    normalContent.addView(webView, LinearLayout.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f,
    ))
    root.addView(normalContent, FrameLayout.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
    ))
    setContentView(root)
    ViewCompat.setOnApplyWindowInsetsListener(normalContent) { view, insets ->
      val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
      view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
      insets
    }
    ViewCompat.requestApplyInsets(normalContent)

    webView.settings.apply {
      javaScriptEnabled = true
      domStorageEnabled = true
      allowFileAccess = false
      allowContentAccess = false
      allowFileAccessFromFileURLs = false
      allowUniversalAccessFromFileURLs = false
      mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
      javaScriptCanOpenWindowsAutomatically = false
      setSupportMultipleWindows(false)
      mediaPlaybackRequiresUserGesture = true
      safeBrowsingEnabled = true
    }
    // No native JavaScript bridge, no external intents, no pop-ups, no ads, and no TLS-error bypass.
    webView.webViewClient = object : WebViewClient() {
      override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val target = request.url.toString()
        if (request.isForMainFrame) {
          val blocked = WebStreamBlocker.shouldBlockMainFrameNavigation(initialUrl, target)
          if (blocked) {
            recordBlocked()
            val msgRes = if (!StreamLinkRouter.isHttpUrl(target) || WebStreamBlocker.isBlockedUrl(target)) {
              R.string.web_stream_blocked
            } else {
              R.string.web_stream_redirect_blocked
            }
            Toast.makeText(this@WebStreamActivity, msgRes, Toast.LENGTH_SHORT).show()
          }
          return blocked
        }
        val blockedSub = WebStreamBlocker.shouldBlockSubresource(target)
        if (blockedSub) recordBlocked()
        return blockedSub
      }

      override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest,
      ): WebResourceResponse? {
        if (!request.isForMainFrame && WebStreamBlocker.shouldBlockSubresource(request.url.toString())) {
          recordBlocked()
          return emptyBlockedResponse()
        }
        return super.shouldInterceptRequest(view, request)
      }

      override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
        pageFailed = false
        status.setText(R.string.web_stream_loading)
        status.visibility = View.VISIBLE
        if (!rendererGone) {
          view.evaluateJavascript(WebStreamBlocker.POPUP_SHIELD_JS, null)
        }
      }

      override fun onPageFinished(view: WebView, url: String?) {
        if (!rendererGone) {
          view.evaluateJavascript(WebStreamBlocker.POPUP_SHIELD_JS, null)
        }
        if (!pageFailed) status.visibility = View.GONE
      }

      override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (request.isForMainFrame) showError()
      }

      override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
        if (request.isForMainFrame) showError()
      }

      override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        rendererGone = true
        fullScreenView?.let { root.removeView(it) }
        fullScreenView = null
        fullScreenCallback = null
        normalContent.removeView(view)
        view.destroy()
        Toast.makeText(this@WebStreamActivity, R.string.web_stream_error, Toast.LENGTH_LONG).show()
        finish()
        return true
      }
    }
    webView.webChromeClient = object : WebChromeClient() {
      override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?,
      ): Boolean {
        recordBlocked()
        return false
      }

      override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
        recordBlocked()
        result?.cancel()
        return true
      }

      override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
        recordBlocked()
        result?.cancel()
        return true
      }

      override fun onJsPrompt(
        view: WebView?,
        url: String?,
        message: String?,
        defaultValue: String?,
        result: JsPromptResult?,
      ): Boolean {
        recordBlocked()
        result?.cancel()
        return true
      }

      override fun onPermissionRequest(request: PermissionRequest) {
        request.deny()
      }
      override fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (fullScreenView != null) {
          callback.onCustomViewHidden()
          return
        }
        fullScreenView = view
        fullScreenCallback = callback
        normalContent.visibility = View.GONE
        root.addView(view, FrameLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
        ))
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        WindowCompat.getInsetsController(window, root).hide(WindowInsetsCompat.Type.systemBars())
      }
      override fun onHideCustomView() { exitFullScreen() }
    }
    onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
      override fun handleOnBackPressed() {
        when {
          fullScreenView != null -> exitFullScreen()
          !rendererGone && webView.canGoBack() -> webView.goBack()
          else -> finish()
        }
      }
    })

    if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
      webView.loadUrl(url)
    }
  }

  private fun recordBlocked() {
    val count = blockedCount.incrementAndGet()
    runOnUiThread {
      if (::titleView.isInitialized && !isDestroyed) {
        titleView.text = getString(R.string.web_stream_blocked_count, count)
      }
    }
  }

  private fun emptyBlockedResponse(): WebResourceResponse =
    WebResourceResponse("text/plain", "utf-8", 204, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))

  private fun showError() {
    pageFailed = true
    status.setText(R.string.web_stream_error)
    status.visibility = View.VISIBLE
  }

  private fun exitFullScreen() {
    val view = fullScreenView ?: return
    fullScreenView = null
    root.removeView(view)
    normalContent.visibility = View.VISIBLE
    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    WindowCompat.getInsetsController(window, root).show(WindowInsetsCompat.Type.systemBars())
    val callback = fullScreenCallback
    fullScreenCallback = null
    callback?.onCustomViewHidden()
  }

  override fun onSaveInstanceState(outState: Bundle) {
    if (::webView.isInitialized && !rendererGone) webView.saveState(outState)
    super.onSaveInstanceState(outState)
  }

  override fun onResume() {
    super.onResume()
    if (::webView.isInitialized && !rendererGone) webView.onResume()
  }

  override fun onPause() {
    if (::webView.isInitialized && !rendererGone) webView.onPause()
    super.onPause()
  }

  override fun onDestroy() {
    if (::webView.isInitialized && !rendererGone) {
      exitFullScreen()
      webView.stopLoading()
      normalContent.removeView(webView)
      webView.destroy()
    }
    super.onDestroy()
  }

  companion object {
    private const val EXTRA_URL = "web_stream_url"
    fun open(context: Context, url: String) {
      val intent = Intent(context, WebStreamActivity::class.java).putExtra(EXTRA_URL, url.trim())
      context.startActivity(intent)
    }
  }
}
