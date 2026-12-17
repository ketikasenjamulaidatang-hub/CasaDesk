package com.example

import com.example.data.model.CasaAppUi
import com.example.data.remote.CasaOsClientFactory
import com.example.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CasaOsLogicTest {

  @Test
  fun normalizeBaseUrl_addsDefaultHttpSchemeAndTrailingSlash() {
    assertEquals("http://192.168.1.50/", CasaOsClientFactory.normalizeBaseUrl("192.168.1.50"))
    assertEquals("https://casa.tailnet.ts.net/", CasaOsClientFactory.normalizeBaseUrl("https://casa.tailnet.ts.net/"))
    assertTrue(CasaOsClientFactory.isValidUrl("192.168.1.50:8080"))
    assertFalse(CasaOsClientFactory.isValidUrl("   "))
  }

  @Test
  fun casaApp_launchUrlBuildsExpectedEndpoint() {
    val app = CasaAppUi(
      id = "jellyfin",
      title = "Jellyfin",
      iconUrl = "",
      status = "running",
      scheme = "http",
      host = "",
      port = "8096",
      indexPath = "/web",
      appType = "compose",
      storeAppId = "jellyfin",
    )
    assertEquals("http://192.168.1.50:8096/web", app.launchUrl("http://192.168.1.50:81"))
  }

  @Test
  fun formatUtils_formatsBytesAndThroughputCleanly() {
    assertEquals("0 B", FormatUtils.formatBytes(0L))
    assertEquals("1.0 GB", FormatUtils.formatBytes(1024L * 1024L * 1024L))
    assertEquals("2.50 MB/s", FormatUtils.formatRate(2.5 * 1024.0 * 1024.0))
  }
}
