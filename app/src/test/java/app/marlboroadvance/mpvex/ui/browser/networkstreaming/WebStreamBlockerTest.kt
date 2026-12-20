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
}
