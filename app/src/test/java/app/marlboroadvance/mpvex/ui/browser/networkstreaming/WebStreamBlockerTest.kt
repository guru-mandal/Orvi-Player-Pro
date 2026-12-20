package app.marlboroadvance.mpvex.ui.browser.networkstreaming

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebStreamBlockerTest {
  @Test
  fun blocksTelegramWhatsappAndShortenerRedirects() {
    listOf(
      "https://t.me/somechannel",
      "https://telegram.me/joinchat/abc",
      "tg://resolve?domain=somechannel",
      "https://chat.whatsapp.com/ABC123",
      "https://wa.me/919999999999",
      "https://discord.gg/invitecode",
      "https://discord.com/invite/abc",
      "https://play.google.com/store/apps/details?id=com.example",
      "intent://example.com#Intent;end",
      "https://bit.ly/3xyz",
    ).forEach { url ->
      assertTrue("Expected blocked: $url", WebStreamBlocker.shouldBlockMainFrameNavigation("https://live.example.com/watch", url))
    }
  }

  @Test
  fun blocksAdAndPopupNetworksButAllowsLiveStreamChunks() {
    listOf(
      "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
      "https://www.popads.net/pop.js",
      "https://cdn.adsterra.com/script.js",
      "https://example.org/js/popunder.js",
      "https://tracker.histats.com/counter.js",
    ).forEach { url ->
      assertTrue("Expected subresource blocked: $url", WebStreamBlocker.shouldBlockSubresource(url))
    }

    listOf(
      "https://cdn.streamhost.net/live/channel1/index.m3u8",
      "https://cdn.streamhost.net/live/channel1/seg_001.ts",
      "https://cdn.streamhost.net/ads/segment_001.ts",
      "blob:https://live.example.com/1234-5678",
    ).forEach { url ->
      assertFalse("Expected stream resource allowed: $url", WebStreamBlocker.shouldBlockSubresource(url))
    }
  }

  @Test
  fun allowsSameSiteNavigationAndBlocksOffSiteHijacks() {
    val origin = "https://live.example.com/channel/1"
    assertFalse(WebStreamBlocker.shouldBlockMainFrameNavigation(origin, "https://live.example.com/channel/2"))
    assertFalse(WebStreamBlocker.shouldBlockMainFrameNavigation(origin, "https://player.example.com/embed"))
    assertTrue(WebStreamBlocker.shouldBlockMainFrameNavigation(origin, "https://evil-redirect.net/offer"))
    assertEquals("example.co.in", WebStreamBlocker.registrableDomain("live.example.co.in"))
  }

  @Test
  fun respectsShieldAndSameSiteTogglesWhileAlwaysBlockingUnsafeSchemes() {
    val origin = "https://live.example.com/channel/1"
    assertFalse(
      WebStreamBlocker.shouldBlockMainFrameNavigation(
        origin,
        "https://other-site.org/login",
        shieldEnabled = true,
        sameSiteLock = false,
      ),
    )
    assertTrue(
      WebStreamBlocker.shouldBlockMainFrameNavigation(
        origin,
        "https://t.me/somechannel",
        shieldEnabled = true,
        sameSiteLock = false,
      ),
    )
    assertFalse(
      WebStreamBlocker.shouldBlockMainFrameNavigation(
        origin,
        "https://t.me/somechannel",
        shieldEnabled = false,
        sameSiteLock = false,
      ),
    )
    // Non-HTTP(S) schemes must remain blocked even when both toggles are disabled.
    assertTrue(
      WebStreamBlocker.shouldBlockMainFrameNavigation(
        origin,
        "intent://example.com#Intent;end",
        shieldEnabled = false,
        sameSiteLock = false,
      ),
    )
    assertFalse(
      WebStreamBlocker.shouldBlockSubresource(
        "https://www.popads.net/pop.js",
        shieldEnabled = false,
      ),
    )
  }

  @Test
  fun resolvesUserAgentAndValidatedRefererHeaders() {
    assertEquals("DefaultUA", WebStreamBlocker.resolveUserAgent("", desktopMode = false, "DefaultUA"))
    assertEquals("CustomUA", WebStreamBlocker.resolveUserAgent("  CustomUA  ", desktopMode = false, "DefaultUA"))
    assertEquals(
      WebStreamBlocker.DESKTOP_USER_AGENT,
      WebStreamBlocker.resolveUserAgent("CustomUA", desktopMode = true, "DefaultUA"),
    )
    assertEquals(
      mapOf("Referer" to "https://origin.example.com/"),
      WebStreamBlocker.buildExtraHeaders(" https://origin.example.com/ "),
    )
    assertTrue(WebStreamBlocker.buildExtraHeaders("javascript:alert(1)").isEmpty())
    assertTrue(WebStreamBlocker.buildExtraHeaders("").isEmpty())
  }

  @Test
  fun tracksBlockedHostsAndOrdersByCount() {
    val tracker = BlockedHostTracker()
    tracker.record("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js")
    tracker.record("https://pagead2.googlesyndication.com/other.js")
    tracker.record("https://t.me/channel")
    assertEquals(3, tracker.totalCount())
    val top = tracker.topHosts()
    assertEquals("pagead2.googlesyndication.com" to 2, top[0])
    assertEquals("t.me" to 1, top[1])
    tracker.clear()
    assertEquals(0, tracker.totalCount())
    assertTrue(tracker.topHosts().isEmpty())
  }

  @Test
  fun upsertsWebBookmarksFavoritesFirstAndRejectsUnsafeUrls() {
    val initial = listOf(
      WebStreamBookmark("https://a.example.com/1", "A", isFavorite = false, lastOpenedAt = 100L),
      WebStreamBookmark("https://b.example.com/2", "B", isFavorite = true, lastOpenedAt = 50L),
    )
    val updated = WebStreamHistoryStore.upsertEntry(
      existing = initial,
      url = "https://c.example.com/3",
      title = "Live Sports",
      nowMs = 200L,
    )
    assertEquals("https://b.example.com/2", updated[0].url) // favorite stays on top
    assertEquals("https://c.example.com/3", updated[1].url)
    assertEquals("https://a.example.com/1", updated[2].url)
    assertEquals(updated, WebStreamHistoryStore.upsertEntry(updated, "javascript:alert(1)"))
    assertEquals("live.example.com", WebStreamHistoryStore.displayLabel("https://live.example.com/watch", "about:blank"))
  }
}
