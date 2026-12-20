package app.marlboroadvance.mpvex.ui.browser.networkstreaming

import app.marlboroadvance.mpvex.utils.storage.FileTypeUtils
import java.net.URI
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/** Screen orientation lock options for the embedded web stream player. */
internal enum class WebOrientationMode {
  AUTO,
  LANDSCAPE,
  PORTRAIT,
}

/**
 * Thread-safe counter of blocked requests grouped by host for the Web Shield dialog.
 */
internal class BlockedHostTracker(private val maxTrackedHosts: Int = 50) {
  private val total = AtomicInteger(0)
  private val perHost = ConcurrentHashMap<String, AtomicInteger>()

  fun record(urlOrHost: String?): Int {
    val count = total.incrementAndGet()
    val host = WebStreamBlocker.extractHost(urlOrHost)
      ?: urlOrHost?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() && !it.contains(' ') }
      ?: return count
    val cleanHost = host.take(120)
    val existing = perHost[cleanHost]
    if (existing != null) {
      existing.incrementAndGet()
    } else if (perHost.size < maxTrackedHosts) {
      perHost.putIfAbsent(cleanHost, AtomicInteger(1))?.incrementAndGet()
    }
    return count
  }

  fun totalCount(): Int = total.get()

  fun topHosts(limit: Int = 20): List<Pair<String, Int>> =
    perHost.entries
      .map { it.key to it.value.get() }
      .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
      .take(limit)

  fun clear() {
    total.set(0)
    perHost.clear()
  }
}

/**
 * Pure-Kotlin ad, tracker, pop-up, Telegram-redirect, and cross-site navigation blocker
 * for the embedded [WebStreamActivity] live stream player.
 */
internal object WebStreamBlocker {
  const val DESKTOP_USER_AGENT: String =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
  private val streamChunkExtensions = setOf(
    "m3u", "m3u8", "mpd", "ts", "m4s", "m2ts", "mts", "fmp4", "vtt", "srt", "ass", "ssa",
    "mp4", "webm", "mkv", "mov", "flv", "aac", "mp3", "m4a", "opus", "ogg", "wav", "flac",
    "key", "init",
  )

  private val blockedDomains: Set<String> = setOf(
    // Messaging / "Join Telegram" / app-store / shortener redirect traps
    "t.me",
    "telegram.me",
    "telegram.dog",
    "telegram.org",
    "web.telegram.org",
    "wa.me",
    "chat.whatsapp.com",
    "api.whatsapp.com",
    "whatsapp.com",
    "discord.gg",
    "play.google.com",
    "apps.apple.com",
    "adf.ly",
    "adfly.com",
    "ouo.io",
    "ouo.press",
    "linkvertise.com",
    "shrinkme.io",
    "gplinks.co",
    "gplinks.in",
    "droplink.co",
    "mdiskshortner.link",
    "bit.ly",
    "tinyurl.com",
    "cutt.ly",
    "rb.gy",
    "shorturl.at",
    // Ad, pop-under, redirect & tracker networks
    "doubleclick.net",
    "googlesyndication.com",
    "googleadservices.com",
    "adservice.google.com",
    "google-analytics.com",
    "googletagmanager.com",
    "popads.net",
    "popcash.net",
    "propellerads.com",
    "propellerclick.com",
    "adsterra.com",
    "highperformanceformat.com",
    "effectivegatecpm.com",
    "profitablegatecpm.com",
    "profitabledisplaynetwork.com",
    "onclickads.net",
    "onclickalgo.com",
    "exoclick.com",
    "exosrv.com",
    "realsrv.com",
    "juicyads.com",
    "trafficjunky.net",
    "trafficfactory.biz",
    "adcash.com",
    "hilltopads.com",
    "hilltopads.net",
    "monetag.com",
    "alwingulla.com",
    "inpagepush.com",
    "pushengage.com",
    "onesignal.com",
    "mgid.com",
    "taboola.com",
    "outbrain.com",
    "revcontent.com",
    "zergnet.com",
    "adnxs.com",
    "criteo.com",
    "criteo.net",
    "pubmatic.com",
    "rubiconproject.com",
    "openx.net",
    "casalemedia.com",
    "smartadserver.com",
    "advertising.com",
    "scorecardresearch.com",
    "quantserve.com",
    "histats.com",
    "statcounter.com",
    "an.yandex.ru",
    "mc.yandex.ru",
    "adcolony.com",
    "applovin.com",
    "unityads.unity3d.com",
    "chartboost.com",
    "vungle.com",
    "inmobi.com",
    "ironsrc.com",
    "a-ads.com",
    "coinzilla.com",
    "bidgear.com",
    "galaksion.com",
    "richads.com",
    "evadav.com",
    "pushground.com",
    "clickadu.com",
    "clickaine.com",
    "tsyndicate.com",
    "magsrv.com",
    "pemsrv.com",
    "acint.net",
    "dolohen.com",
    "wpadmngr.com",
    "otnolatrnup.com",
    "bauptit.com",
    "tzegilo.com",
    "whoursie.com",
    "glizauvo.net",
    "bet365.com",
    "1xbet.com",
    "mostbet.com",
    "parimatch.com",
    "melbet.com",
  )

  private val adPathRegex = Regex(
    """(/(popunder|popads|adserver|adservice|pagead|banner_ad|vast\.xml|vpaid|interstitial|clickunder|prebid|ads\.js|pop\.js|popup\.js|tg_redirect)(/|\?|$|\.)|discord\.com/invite/)""",
    RegexOption.IGNORE_CASE,
  )

  private val multiPartTlds = setOf(
    "co.uk", "org.uk", "ac.uk", "gov.uk",
    "co.in", "org.in", "net.in", "gov.in",
    "com.au", "net.au", "org.au",
    "com.br", "com.mx", "com.tr", "co.jp", "co.kr", "co.nz", "co.za",
  )

  private fun parseHost(url: String?): String? {
    if (url.isNullOrBlank()) return null
    return runCatching {
      URI(url.trim()).host?.lowercase(Locale.ROOT)?.trimEnd('.')
    }.getOrNull()?.takeIf { it.isNotEmpty() }
  }

  private fun isMediaSegmentOrStream(url: String): Boolean {
    val path = runCatching { URI(url.trim()).path }.getOrNull().orEmpty()
    val ext = path.substringAfterLast('/').substringAfterLast('.', "").lowercase(Locale.ROOT)
    return ext in streamChunkExtensions ||
      FileTypeUtils.isVideoExtension(ext) ||
      FileTypeUtils.isAudioExtension(ext)
  }

  fun registrableDomain(host: String): String {
    val clean = host.lowercase(Locale.ROOT).trimEnd('.')
    if (clean.all { it.isDigit() || it == '.' } || clean.contains(':')) return clean
    val parts = clean.split('.').filter { it.isNotEmpty() }
    if (parts.size <= 2) return clean
    val tail2 = "${parts[parts.size - 2]}.${parts.last()}"
    return if (tail2 in multiPartTlds && parts.size >= 3) {
      "${parts[parts.size - 3]}.$tail2"
    } else {
      tail2
    }
  }

  fun isSameSite(originUrl: String, targetUrl: String): Boolean {
    val originHost = parseHost(originUrl) ?: return false
    val targetHost = parseHost(targetUrl) ?: return false
    if (originHost == targetHost) return true
    return registrableDomain(originHost) == registrableDomain(targetHost)
  }

  fun isBlockedHost(host: String?): Boolean {
    val clean = host?.lowercase(Locale.ROOT)?.trimEnd('.')?.takeIf { it.isNotEmpty() } ?: return false
    var candidate = clean
    while (true) {
      if (candidate in blockedDomains) return true
      val dot = candidate.indexOf('.')
      if (dot < 0 || dot == candidate.lastIndex) return false
      candidate = candidate.substring(dot + 1)
    }
  }

  fun isBlockedUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return true
    val trimmed = url.trim()
    if (!StreamLinkRouter.isHttpUrl(trimmed)) return true
    // Never block actual video/audio/HLS stream segments by path regex.
    val host = parseHost(trimmed) ?: return true
    if (isBlockedHost(host)) return true
    if (isMediaSegmentOrStream(trimmed)) return false
    return adPathRegex.containsMatchIn(trimmed)
  }

  internal fun extractHost(url: String?): String? = parseHost(url)

  fun resolveUserAgent(
    customUserAgent: String?,
    desktopMode: Boolean,
    defaultUserAgent: String,
  ): String {
    if (desktopMode) return DESKTOP_USER_AGENT
    val custom = customUserAgent?.trim().orEmpty()
    return custom.ifEmpty { defaultUserAgent }
  }

  fun buildExtraHeaders(referer: String?): Map<String, String> {
    val clean = referer?.trim().orEmpty()
    return if (clean.isNotEmpty() && StreamLinkRouter.isHttpUrl(clean)) {
      mapOf("Referer" to clean)
    } else {
      emptyMap()
    }
  }

  /**
   * Decides whether a top-level main-frame navigation should be blocked.
   * Non-HTTP(S) schemes are always blocked. When [shieldEnabled] is true, known
   * ad/Telegram/shortener URLs are blocked; when [sameSiteLock] is true, off-site redirects are blocked.
   */
  fun shouldBlockMainFrameNavigation(
    initialUrl: String,
    targetUrl: String,
    shieldEnabled: Boolean = true,
    sameSiteLock: Boolean = true,
  ): Boolean {
    if (!StreamLinkRouter.isHttpUrl(targetUrl)) return true
    if (shieldEnabled && isBlockedUrl(targetUrl)) return true
    if (sameSiteLock && !isSameSite(initialUrl, targetUrl)) return true
    return false
  }

  /**
   * Decides whether a subresource or iframe request should be blocked as an ad, tracker, or Telegram widget.
   */
  fun shouldBlockSubresource(url: String?, shieldEnabled: Boolean = true): Boolean {
    if (!shieldEnabled || url.isNullOrBlank()) return false
    val trimmed = url.trim()
    // Allow data:/blob: used by inline HLS/DASH players (MSE/MediaSource).
    val lower = trimmed.lowercase(Locale.ROOT)
    if (lower.startsWith("blob:") || lower.startsWith("data:")) return false
    return isBlockedUrl(trimmed)
  }

  /**
   * Minimal, non-destructive JS injected into the page to suppress popup windows
   * and hide floating Telegram / WhatsApp / Discord join overlays without touching video controls.
   */
  const val POPUP_SHIELD_JS: String = """
    (function() {
      try {
        window.open = function() { return null; };
        window.alert = function() {};
        window.confirm = function() { return false; };
        window.prompt = function() { return null; };
        var style = document.getElementById('__orvi_shield_style');
        if (!style) {
          style = document.createElement('style');
          style.id = '__orvi_shield_style';
          style.textContent =
            'a[href*="t.me/"],a[href*="telegram.me/"],a[href*="telegram.dog/"],' +
            'a[href^="tg://"],a[href*="wa.me/"],a[href*="chat.whatsapp.com"],a[href*="discord.gg/"],' +
            '[class*="telegram-popup"],[id*="telegram-popup"],' +
            '[class*="join-telegram"],[id*="join-telegram"],' +
            '[class*="tg-popup"],[id*="tg-popup"],' +
            '[class*="popup-overlay"],[id*="popup-overlay"],' +
            '.adsbygoogle,ins.adsbygoogle,[id^="google_ads_"]' +
            '{ display: none !important; visibility: hidden !important; pointer-events: none !important; }';
          (document.head || document.documentElement).appendChild(style);
        }
        var hideFloatingPrompts = function() {
          var nodes = document.querySelectorAll('a[href*="t.me/"],a[href*="telegram.me/"],a[href^="tg://"],a[href*="wa.me/"],a[href*="chat.whatsapp.com"],a[href*="discord.gg/"]');
          for (var i = 0; i < nodes.length; i++) {
            var el = nodes[i];
            for (var d = 0; d < 4 && el && el !== document.body && el !== document.documentElement; d++) {
              var cs = window.getComputedStyle(el);
              if ((cs.position === 'fixed' || cs.position === 'sticky') && !el.querySelector('video,iframe')) {
                el.style.setProperty('display', 'none', 'important');
                break;
              }
              el = el.parentElement;
            }
          }
        };
        hideFloatingPrompts();
        if (!window.__orviShieldTimer) {
          window.__orviShieldTimer = setInterval(hideFloatingPrompts, 1500);
        }
      } catch (e) {}
    })();
  """
}
