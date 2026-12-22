package br.com.marinato.mesadesom.download

import java.net.URI
import java.util.Locale

object YouTubeLinks {
    private val urlPattern = Regex("https://[^\\s<>\"']+", RegexOption.IGNORE_CASE)
    private val idPattern = Regex("[A-Za-z0-9_-]{11}")

    fun extract(text: String): List<String> = urlPattern.findAll(text.take(16000)).mapNotNull {
        canonical(it.value.trimEnd('.', ',', ')', ']', ';'))
    }.distinct().take(30).toList()

    fun canonical(raw: String): String? {
        val uri = runCatching { URI(raw) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", true) || uri.userInfo != null || uri.port != -1) return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        val path = uri.path.orEmpty().split('/').filter { it.isNotEmpty() }
        val id = when (host) {
            "youtu.be" -> path.singleOrNull()
            "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com" -> when {
                path == listOf("watch") -> uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("v=") }?.substringAfter('=')
                path.size == 2 && path[0] in listOf("shorts", "live") -> path[1]
                else -> null
            }
            else -> null
        }
        return id?.takeIf { idPattern.matches(it) }?.let { "https://www.youtube.com/watch?v=$it" }
    }
}
