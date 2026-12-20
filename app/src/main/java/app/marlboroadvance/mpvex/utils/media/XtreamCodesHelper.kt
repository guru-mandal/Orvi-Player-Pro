package app.marlboroadvance.mpvex.utils.media

import java.net.URLEncoder

object XtreamCodesHelper {
  fun normalizeServerUrl(rawServer: String): String {
    val trimmed = rawServer.trim().trimEnd('/')
    if (trimmed.isEmpty()) return ""
    return if (trimmed.startsWith("http://", ignoreCase = true) ||
      trimmed.startsWith("https://", ignoreCase = true)
    ) {
      trimmed
    } else {
      "http://$trimmed"
    }
  }

  fun buildM3uPlusUrl(
    serverUrl: String,
    username: String,
    password: String,
    output: String = "ts",
  ): String? {
    val base = normalizeServerUrl(serverUrl)
    val user = username.trim()
    val pass = password.trim()
    if (base.isEmpty() || user.isEmpty() || pass.isEmpty()) return null
    val encUser = URLEncoder.encode(user, Charsets.UTF_8.name())
    val encPass = URLEncoder.encode(pass, Charsets.UTF_8.name())
    val encOutput = URLEncoder.encode(output.ifBlank { "ts" }, Charsets.UTF_8.name())
    return "$base/get.php?username=$encUser&password=$encPass&type=m3u_plus&output=$encOutput"
  }
}
