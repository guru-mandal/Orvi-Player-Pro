package app.marlboroadvance.mpvex.ui.browser.networkstreaming

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.PictureInPictureParams
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.text.TextUtils
import android.util.Rational
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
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
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import app.marlboroadvance.mpvex.R
import app.marlboroadvance.mpvex.preferences.AdvancedPreferences
import org.koin.android.ext.android.inject
import java.io.ByteArrayInputStream
import kotlin.math.abs

/** A sandboxed, in-app web surface for sites that provide their own HTML video player. */
class WebStreamActivity : ComponentActivity() {
  private val advancedPreferences: AdvancedPreferences by inject()

  private lateinit var root: FrameLayout
  private lateinit var normalContent: LinearLayout
  private lateinit var toolbar: LinearLayout
  private lateinit var progressBar: ProgressBar
  private lateinit var statusContainer: LinearLayout
  private lateinit var statusText: TextView
  private lateinit var retryButton: Button
  private lateinit var webView: WebView
  private lateinit var backButton: TextView
  private lateinit var forwardButton: TextView
  private lateinit var hostView: TextView
  private lateinit var pageTitleView: TextView
  private lateinit var shieldPill: TextView
  private lateinit var pipButton: TextView
  private lateinit var gestureHud: TextView

  private var fullScreenContainer: FrameLayout? = null
  private var fullScreenView: View? = null
  private var fullScreenCallback: WebChromeClient.CustomViewCallback? = null

  private var rendererGone = false
  private var pageFailed = false
  private var initialUrl: String = ""
  private var currentUrl: String = ""
  private var currentTitle: String = ""
  private var defaultUserAgent: String = ""
  private var shieldEnabled: Boolean = true
  private var sameSiteLock: Boolean = true
  private var desktopMode: Boolean = false
  private var orientationMode: WebOrientationMode = WebOrientationMode.AUTO

  private val blockedTracker = BlockedHostTracker()
  private val uiHandler = Handler(Looper.getMainLooper())
  private val hideGestureHud = Runnable {
    if (::gestureHud.isInitialized) gestureHud.visibility = View.GONE
  }

  private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

  private fun supportsPip(): Boolean =
    packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

  private fun roundedBackground(fillColor: Int, radiusDp: Int, strokeColor: Int = Color.TRANSPARENT, strokeDp: Int = 0): GradientDrawable =
    GradientDrawable().apply {
      setColor(fillColor)
      cornerRadius = dp(radiusDp).toFloat()
      if (strokeDp > 0) setStroke(dp(strokeDp), strokeColor)
    }

  private fun makeToolbarIcon(label: String, descRes: Int, onClick: () -> Unit): TextView =
    TextView(this).apply {
      text = label
      contentDescription = getString(descRes)
      setTextColor(Color.WHITE)
      textSize = 17f
      gravity = Gravity.CENTER
      typeface = Typeface.DEFAULT_BOLD
      background = roundedBackground(Color.TRANSPARENT, 8)
      setPadding(dp(4), dp(4), dp(4), dp(4))
      setOnClickListener { onClick() }
    }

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
    currentUrl = initialUrl
    val player = try {
      WebView(this)
    } catch (_: Exception) {
      Toast.makeText(this, R.string.web_stream_unavailable, Toast.LENGTH_LONG).show()
      finish()
      return
    }
    webView = player
    defaultUserAgent = webView.settings.userAgentString.orEmpty()
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    // Restore lightweight UI toggles on configuration changes / recreation.
    savedInstanceState?.let { state ->
      shieldEnabled = state.getBoolean(STATE_SHIELD, true)
      sameSiteLock = state.getBoolean(STATE_SAME_SITE, true)
      desktopMode = state.getBoolean(STATE_DESKTOP, false)
      val modeName = state.getString(STATE_ORIENTATION)
      orientationMode = WebOrientationMode.entries.firstOrNull { it.name == modeName } ?: WebOrientationMode.AUTO
      currentUrl = state.getString(STATE_CURRENT_URL).takeUnless { it.isNullOrBlank() } ?: initialUrl
      currentTitle = state.getString(STATE_CURRENT_TITLE).orEmpty()
    }

    buildUi()
    applyUserAgent()
    configureWebView()
    updateNavButtons()
    updateHeaderInfo(currentUrl, currentTitle)
    updateShieldPill()
    applyOrientationMode()

    // Track recently opened link in lightweight SharedPreferences store.
    WebStreamHistoryStore.recordRecent(this, initialUrl)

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
      loadWithHeaders(initialUrl)
    }
  }

  private fun buildUi() {
    root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
    normalContent = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setBackgroundColor(Color.BLACK)
    }

    toolbar = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setBackgroundColor(Color.rgb(16, 24, 40))
      setPadding(dp(6), dp(6), dp(6), dp(6))
    }

    val closeBtn = makeToolbarIcon("✕", R.string.web_stream_close) { finish() }
    backButton = makeToolbarIcon("←", R.string.web_stream_back) {
      if (!rendererGone && webView.canGoBack()) webView.goBack()
    }
    forwardButton = makeToolbarIcon("→", R.string.web_stream_forward) {
      if (!rendererGone && webView.canGoForward()) webView.goForward()
    }

    val titleColumn = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER_VERTICAL
      setPadding(dp(8), dp(2), dp(8), dp(2))
      background = roundedBackground(Color.rgb(29, 41, 57), 8)
      setOnClickListener { showControlsDialog() }
    }
    hostView = TextView(this).apply {
      setTextColor(Color.rgb(226, 232, 240))
      textSize = 12f
      typeface = Typeface.DEFAULT_BOLD
      maxLines = 1
      ellipsize = TextUtils.TruncateAt.END
    }
    pageTitleView = TextView(this).apply {
      setTextColor(Color.rgb(148, 163, 184))
      textSize = 10f
      maxLines = 1
      ellipsize = TextUtils.TruncateAt.END
      setText(R.string.web_stream_player)
    }
    titleColumn.addView(hostView)
    titleColumn.addView(pageTitleView)

    pipButton = makeToolbarIcon("⊡", R.string.web_stream_pip) { enterPipMode() }.apply {
      visibility = if (supportsPip()) View.VISIBLE else View.GONE
    }

    shieldPill = TextView(this).apply {
      setTextColor(Color.WHITE)
      textSize = 12f
      typeface = Typeface.DEFAULT_BOLD
      gravity = Gravity.CENTER
      setPadding(dp(10), dp(6), dp(10), dp(6))
      setOnClickListener { showControlsDialog() }
    }

    toolbar.addView(closeBtn, LinearLayout.LayoutParams(dp(34), dp(36)))
    toolbar.addView(backButton, LinearLayout.LayoutParams(dp(32), dp(36)))
    toolbar.addView(forwardButton, LinearLayout.LayoutParams(dp(32), dp(36)))
    toolbar.addView(
      titleColumn,
      LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
        setMargins(dp(4), 0, dp(4), 0)
      },
    )
    toolbar.addView(pipButton, LinearLayout.LayoutParams(dp(34), dp(36)))
    toolbar.addView(
      shieldPill,
      LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)).apply {
        marginStart = dp(2)
      },
    )

    progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
      max = 100
      progress = 0
      val bg = GradientDrawable().apply { setColor(Color.rgb(30, 41, 59)) }
      val fg = ClipDrawable(
        GradientDrawable().apply { setColor(Color.rgb(56, 189, 248)) },
        Gravity.START,
        ClipDrawable.HORIZONTAL,
      )
      progressDrawable = LayerDrawable(arrayOf(bg, fg)).apply {
        setId(0, android.R.id.background)
        setId(1, android.R.id.progress)
      }
    }

    statusContainer = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setBackgroundColor(Color.rgb(30, 41, 59))
      setPadding(dp(12), dp(8), dp(12), dp(8))
    }
    statusText = TextView(this).apply {
      setText(R.string.web_stream_loading)
      setTextColor(Color.WHITE)
      textSize = 12f
      maxLines = 2
      ellipsize = TextUtils.TruncateAt.END
    }
    retryButton = Button(this).apply {
      setText(R.string.web_stream_retry)
      textSize = 11f
      visibility = View.GONE
      setOnClickListener {
        if (!rendererGone) {
          pageFailed = false
          statusText.setText(R.string.web_stream_loading)
          visibility = View.GONE
          webView.reload()
        }
      }
    }
    statusContainer.addView(statusText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    statusContainer.addView(retryButton)

    normalContent.addView(toolbar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    normalContent.addView(progressBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)))
    normalContent.addView(statusContainer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    normalContent.addView(webView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

    gestureHud = TextView(this).apply {
      setTextColor(Color.WHITE)
      textSize = 14f
      typeface = Typeface.DEFAULT_BOLD
      gravity = Gravity.CENTER
      setPadding(dp(16), dp(10), dp(16), dp(10))
      background = roundedBackground(Color.argb(200, 15, 23, 42), 18, Color.argb(90, 255, 255, 255), 1)
      visibility = View.GONE
    }

    root.addView(normalContent, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    root.addView(
      gestureHud,
      FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER),
    )
    setContentView(root)

    ViewCompat.setOnApplyWindowInsetsListener(normalContent) { view, insets ->
      val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
      view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
      insets
    }
    ViewCompat.requestApplyInsets(normalContent)
  }

  @SuppressLint("SetJavaScriptEnabled")
  @Suppress("DEPRECATION")
  private fun configureWebView() {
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
      useWideViewPort = desktopMode
      loadWithOverviewMode = desktopMode
      builtInZoomControls = true
      displayZoomControls = false
    }

    // No native JavaScript bridge, no external intents, no pop-ups, no ads, and no TLS-error bypass.
    webView.webViewClient = object : WebViewClient() {
      override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val target = request.url.toString()
        if (request.isForMainFrame) {
          val blocked = WebStreamBlocker.shouldBlockMainFrameNavigation(
            initialUrl = initialUrl,
            targetUrl = target,
            shieldEnabled = shieldEnabled,
            sameSiteLock = sameSiteLock,
          )
          if (blocked) {
            recordBlocked(target)
            val msgRes = if (!StreamLinkRouter.isHttpUrl(target) || WebStreamBlocker.isBlockedUrl(target)) {
              R.string.web_stream_blocked
            } else {
              R.string.web_stream_redirect_blocked
            }
            Toast.makeText(this@WebStreamActivity, msgRes, Toast.LENGTH_SHORT).show()
          }
          return blocked
        }
        val blockedSub = WebStreamBlocker.shouldBlockSubresource(target, shieldEnabled = shieldEnabled)
        if (blockedSub) recordBlocked(target)
        return blockedSub
      }

      override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest,
      ): WebResourceResponse? {
        val target = request.url.toString()
        if (!request.isForMainFrame && WebStreamBlocker.shouldBlockSubresource(target, shieldEnabled = shieldEnabled)) {
          recordBlocked(target)
          return emptyBlockedResponse()
        }
        return super.shouldInterceptRequest(view, request)
      }

      override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
        pageFailed = false
        if (!url.isNullOrBlank()) currentUrl = url
        updateHeaderInfo(currentUrl, currentTitle)
        updateNavButtons()
        statusText.setText(R.string.web_stream_loading)
        retryButton.visibility = View.GONE
        if (!isInPictureInPictureMode) statusContainer.visibility = View.VISIBLE
        if (!rendererGone && shieldEnabled) {
          view.evaluateJavascript(WebStreamBlocker.POPUP_SHIELD_JS, null)
        }
      }

      override fun onPageFinished(view: WebView, url: String?) {
        if (!url.isNullOrBlank()) currentUrl = url
        if (!rendererGone && shieldEnabled) {
          view.evaluateJavascript(WebStreamBlocker.POPUP_SHIELD_JS, null)
        }
        updateHeaderInfo(currentUrl, currentTitle)
        updateNavButtons()
        if (!pageFailed) statusContainer.visibility = View.GONE
      }

      override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (request.isForMainFrame) showError(null)
      }

      override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
        if (request.isForMainFrame) showError(errorResponse.statusCode)
      }

      override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        rendererGone = true
        fullScreenContainer?.let { root.removeView(it) }
        fullScreenContainer = null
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
      override fun onProgressChanged(view: WebView?, newProgress: Int) {
        if (!::progressBar.isInitialized || isInPictureInPictureMode) return
        progressBar.progress = newProgress.coerceIn(0, 100)
        progressBar.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
      }

      override fun onReceivedTitle(view: WebView?, title: String?) {
        if (!title.isNullOrBlank()) {
          currentTitle = title.trim()
          updateHeaderInfo(currentUrl, currentTitle)
          if (StreamLinkRouter.isHttpUrl(currentUrl)) {
            WebStreamHistoryStore.recordRecent(this@WebStreamActivity, currentUrl, currentTitle)
          }
        }
      }

      override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?,
      ): Boolean {
        if (!shieldEnabled) return false
        recordBlocked("popup-window")
        return false
      }

      override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
        if (!shieldEnabled) return super.onJsAlert(view, url, message, result)
        recordBlocked(url ?: "js-alert")
        result?.cancel()
        return true
      }

      override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
        if (!shieldEnabled) return super.onJsConfirm(view, url, message, result)
        recordBlocked(url ?: "js-confirm")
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
        if (!shieldEnabled) return super.onJsPrompt(view, url, message, defaultValue, result)
        recordBlocked(url ?: "js-prompt")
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

        val container = EdgeGestureFrameLayout(this@WebStreamActivity).apply {
          setBackgroundColor(Color.BLACK)
          addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        fullScreenContainer = container
        root.addView(container, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        gestureHud.bringToFront()

        if (orientationMode == WebOrientationMode.AUTO) {
          requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        WindowCompat.getInsetsController(window, root).hide(WindowInsetsCompat.Type.systemBars())
      }

      override fun onHideCustomView() { exitFullScreen() }
    }
  }

  private fun applyUserAgent() {
    val customUa = advancedPreferences.streamUserAgent.get()
    val resolvedUa = WebStreamBlocker.resolveUserAgent(customUa, desktopMode, defaultUserAgent)
    if (resolvedUa.isNotBlank()) {
      webView.settings.userAgentString = resolvedUa
    }
    webView.settings.useWideViewPort = desktopMode
    webView.settings.loadWithOverviewMode = desktopMode
  }

  private fun loadWithHeaders(url: String) {
    val referer = advancedPreferences.streamReferer.get()
    val headers = WebStreamBlocker.buildExtraHeaders(referer)
    if (headers.isNotEmpty()) {
      webView.loadUrl(url, headers)
    } else {
      webView.loadUrl(url)
    }
  }

  private fun updateNavButtons() {
    if (!::backButton.isInitialized || rendererGone) return
    val canBack = webView.canGoBack()
    val canFwd = webView.canGoForward()
    backButton.isEnabled = canBack
    backButton.alpha = if (canBack) 1f else 0.35f
    forwardButton.isEnabled = canFwd
    forwardButton.alpha = if (canFwd) 1f else 0.35f
  }

  private fun updateHeaderInfo(url: String, title: String) {
    if (!::hostView.isInitialized) return
    val host = WebStreamBlocker.extractHost(url) ?: url
    val schemePrefix = if (url.startsWith("https://", ignoreCase = true)) "🔒 " else "⚠ "
    hostView.text = schemePrefix + host
    pageTitleView.text = title.ifBlank { getString(R.string.web_stream_player) }
  }

  private fun updateShieldPill() {
    if (!::shieldPill.isInitialized) return
    val count = blockedTracker.totalCount()
    if (shieldEnabled) {
      shieldPill.text = if (count > 0) "🛡 $count" else "🛡"
      shieldPill.background = roundedBackground(Color.rgb(20, 83, 45), 14, Color.rgb(34, 197, 94), 1)
    } else {
      shieldPill.text = getString(R.string.web_stream_shield_off_badge)
      shieldPill.background = roundedBackground(Color.rgb(51, 65, 85), 14, Color.rgb(100, 116, 139), 1)
    }
    shieldPill.contentDescription = getString(R.string.web_stream_blocked_count, count)
  }

  private fun applyOrientationMode() {
    requestedOrientation = when (orientationMode) {
      WebOrientationMode.AUTO -> if (fullScreenView != null) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
      } else {
        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
      }
      WebOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
      WebOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
  }

  private fun enterPipMode() {
    if (!supportsPip() || isInPictureInPictureMode) return
    val params = PictureInPictureParams.Builder()
      .setAspectRatio(Rational(16, 9))
      .build()
    runCatching { enterPictureInPictureMode(params) }
  }

  override fun onUserLeaveHint() {
    super.onUserLeaveHint()
    if (fullScreenView != null && supportsPip() && !isInPictureInPictureMode) {
      enterPipMode()
    }
  }

  override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
    super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
    if (!::toolbar.isInitialized) return
    if (isInPictureInPictureMode) {
      toolbar.visibility = View.GONE
      progressBar.visibility = View.GONE
      statusContainer.visibility = View.GONE
      gestureHud.visibility = View.GONE
    } else {
      toolbar.visibility = View.VISIBLE
      if (pageFailed) statusContainer.visibility = View.VISIBLE
    }
  }

  private fun showGestureHud(message: String) {
    if (!::gestureHud.isInitialized) return
    gestureHud.text = message
    gestureHud.visibility = View.VISIBLE
    gestureHud.bringToFront()
    uiHandler.removeCallbacks(hideGestureHud)
    uiHandler.postDelayed(hideGestureHud, 900L)
  }

  private inner class EdgeGestureFrameLayout(context: Context) : FrameLayout(context) {
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var startX = 0f
    private var startY = 0f
    private var activeSide = 0 // -1 brightness, +1 volume, 0 none
    private var startBrightness = 0.5f
    private var startVolume = 0
    private var maxVolume = 15
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
      if (width <= 0 || height <= 0) return super.dispatchTouchEvent(ev)
      when (ev.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          startX = ev.x
          startY = ev.y
          activeSide = 0
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = ev.x - startX
          val dy = startY - ev.y // swipe up = positive
          if (activeSide == 0 && abs(dy) > touchSlop && abs(dy) > abs(dx) * 1.4f) {
            val edgeWidth = width * 0.18f
            activeSide = when {
              startX <= edgeWidth -> -1
              startX >= width - edgeWidth -> 1
              else -> 0
            }
            if (activeSide == -1) {
              val current = window.attributes.screenBrightness
              startBrightness = if (current in 0f..1f) current else 0.5f
            } else if (activeSide == 1) {
              maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
              startVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            }
          }
          if (activeSide != 0) {
            val fraction = dy / (height * 0.65f)
            if (activeSide == -1) {
              val next = (startBrightness + fraction).coerceIn(0.02f, 1f)
              window.attributes = window.attributes.apply { screenBrightness = next }
              showGestureHud(getString(R.string.web_stream_brightness, (next * 100).toInt()))
            } else {
              val next = (startVolume + fraction * maxVolume).toInt().coerceIn(0, maxVolume)
              audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
              val pct = (next * 100) / maxVolume
              showGestureHud(getString(R.string.web_stream_volume, pct))
            }
            return true
          }
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
          val consumed = activeSide != 0
          activeSide = 0
          if (consumed) return true
        }
      }
      return super.dispatchTouchEvent(ev)
    }
  }

  private fun showControlsDialog() {
    val container = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(dp(20), dp(12), dp(20), dp(8))
    }

    fun addSwitchRow(titleRes: Int, subtitleRes: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
      val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(6), 0, dp(6))
      }
      val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
      texts.addView(TextView(this).apply {
        setText(titleRes)
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
      })
      texts.addView(TextView(this).apply {
        setText(subtitleRes)
        textSize = 12f
        alpha = 0.72f
      })
      val toggle = Switch(this).apply {
        isChecked = checked
        setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
      }
      row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
      row.addView(toggle)
      container.addView(row)
    }

    addSwitchRow(
      R.string.web_stream_shield_toggle,
      R.string.web_stream_shield_toggle_desc,
      shieldEnabled,
    ) { enabled ->
      shieldEnabled = enabled
      updateShieldPill()
      if (!rendererGone) webView.reload()
    }

    addSwitchRow(
      R.string.web_stream_samesite_toggle,
      R.string.web_stream_samesite_toggle_desc,
      sameSiteLock,
    ) { enabled ->
      sameSiteLock = enabled
    }

    addSwitchRow(
      R.string.web_stream_desktop_mode,
      R.string.web_stream_desktop_mode_desc,
      desktopMode,
    ) { enabled ->
      desktopMode = enabled
      applyUserAgent()
      if (!rendererGone) webView.reload()
    }

    val isFav = WebStreamHistoryStore.isFavorite(this, currentUrl)
    val orientationLabel = when (orientationMode) {
      WebOrientationMode.AUTO -> getString(R.string.web_stream_orientation_auto)
      WebOrientationMode.LANDSCAPE -> getString(R.string.web_stream_orientation_landscape)
      WebOrientationMode.PORTRAIT -> getString(R.string.web_stream_orientation_portrait)
    }

    val dialogRef = arrayOfNulls<AlertDialog>(1)
    fun addActionButton(label: String, onClick: () -> Unit) {
      val btn = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener {
          onClick()
          dialogRef[0]?.dismiss()
        }
      }
      container.addView(btn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    addActionButton(getString(R.string.web_stream_reload)) {
      if (!rendererGone) webView.reload()
    }
    addActionButton(
      getString(if (isFav) R.string.web_stream_remove_favorite else R.string.web_stream_add_favorite),
    ) {
      val added = WebStreamHistoryStore.toggleFavorite(this, currentUrl, currentTitle)
      Toast.makeText(
        this,
        if (added) R.string.web_stream_favorite_saved else R.string.web_stream_favorite_removed,
        Toast.LENGTH_SHORT,
      ).show()
    }
    addActionButton(getString(R.string.web_stream_orientation_btn, orientationLabel)) {
      orientationMode = when (orientationMode) {
        WebOrientationMode.AUTO -> WebOrientationMode.LANDSCAPE
        WebOrientationMode.LANDSCAPE -> WebOrientationMode.PORTRAIT
        WebOrientationMode.PORTRAIT -> WebOrientationMode.AUTO
      }
      applyOrientationMode()
    }
    if (supportsPip()) {
      addActionButton(getString(R.string.web_stream_pip)) { enterPipMode() }
    }
    addActionButton(getString(R.string.web_stream_copy_link)) {
      val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      cm?.setPrimaryClip(ClipData.newPlainText("Web Stream URL", currentUrl))
      Toast.makeText(this, R.string.web_stream_link_copied, Toast.LENGTH_SHORT).show()
    }
    addActionButton(getString(R.string.web_stream_open_browser)) {
      runCatching {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
      }.onFailure {
        Toast.makeText(this, R.string.web_stream_no_browser, Toast.LENGTH_SHORT).show()
      }
    }
    addActionButton(getString(R.string.web_stream_clear_data)) {
      if (!rendererGone) {
        webView.clearCache(true)
        webView.clearHistory()
      }
      CookieManager.getInstance().removeAllCookies(null)
      CookieManager.getInstance().flush()
      blockedTracker.clear()
      updateShieldPill()
      Toast.makeText(this, R.string.web_stream_data_cleared, Toast.LENGTH_SHORT).show()
    }

    val topHosts = blockedTracker.topHosts(15)
    container.addView(TextView(this).apply {
      text = getString(R.string.web_stream_blocked_hosts_title, blockedTracker.totalCount())
      textSize = 13f
      typeface = Typeface.DEFAULT_BOLD
      setPadding(0, dp(12), 0, dp(4))
    })
    container.addView(TextView(this).apply {
      text = if (topHosts.isEmpty()) {
        getString(R.string.web_stream_no_blocked_hosts)
      } else {
        topHosts.joinToString("\n") { (host, count) -> "• $host ($count)" }
      }
      textSize = 12f
      alpha = 0.8f
    })

    val scroll = ScrollView(this).apply { addView(container) }
    dialogRef[0] = AlertDialog.Builder(this)
      .setTitle(R.string.web_stream_controls_title)
      .setView(scroll)
      .setPositiveButton(R.string.web_stream_close, null)
      .show()
  }

  private fun recordBlocked(urlOrHost: String?) {
    blockedTracker.record(urlOrHost)
    runOnUiThread {
      if (!isDestroyed) updateShieldPill()
    }
  }

  private fun emptyBlockedResponse(): WebResourceResponse =
    WebResourceResponse("text/plain", "utf-8", 204, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))

  private fun showError(httpCode: Int?) {
    pageFailed = true
    statusText.text = if (httpCode != null) {
      getString(R.string.web_stream_error_http, httpCode)
    } else {
      getString(R.string.web_stream_error)
    }
    retryButton.visibility = View.VISIBLE
    if (!isInPictureInPictureMode) statusContainer.visibility = View.VISIBLE
  }

  private fun exitFullScreen() {
    val container = fullScreenContainer ?: return
    fullScreenContainer = null
    fullScreenView = null
    root.removeView(container)
    normalContent.visibility = View.VISIBLE
    gestureHud.visibility = View.GONE
    applyOrientationMode()
    WindowCompat.getInsetsController(window, root).show(WindowInsetsCompat.Type.systemBars())
    val callback = fullScreenCallback
    fullScreenCallback = null
    callback?.onCustomViewHidden()
  }

  override fun onSaveInstanceState(outState: Bundle) {
    outState.putBoolean(STATE_SHIELD, shieldEnabled)
    outState.putBoolean(STATE_SAME_SITE, sameSiteLock)
    outState.putBoolean(STATE_DESKTOP, desktopMode)
    outState.putString(STATE_ORIENTATION, orientationMode.name)
    outState.putString(STATE_CURRENT_URL, currentUrl)
    outState.putString(STATE_CURRENT_TITLE, currentTitle)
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
    uiHandler.removeCallbacks(hideGestureHud)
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
    private const val STATE_SHIELD = "state_shield"
    private const val STATE_SAME_SITE = "state_same_site"
    private const val STATE_DESKTOP = "state_desktop"
    private const val STATE_ORIENTATION = "state_orientation"
    private const val STATE_CURRENT_URL = "state_current_url"
    private const val STATE_CURRENT_TITLE = "state_current_title"

    fun open(context: Context, url: String) {
      val intent = Intent(context, WebStreamActivity::class.java).putExtra(EXTRA_URL, url.trim())
      context.startActivity(intent)
    }
  }
}
