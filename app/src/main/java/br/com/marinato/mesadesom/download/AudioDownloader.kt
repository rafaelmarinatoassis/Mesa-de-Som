package br.com.marinato.mesadesom.download

import android.content.Context
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.UUID

enum class AudioFormat(val extension: String, val label: String) { MP3("mp3","MP3"), M4A("m4a","M4A"), OPUS("opus","Opus") }
data class DownloadUi(val running: Boolean = false, val index: Int = 0, val total: Int = 0, val progress: Float? = null, val message: String = "", val imported: Int = 0)

class AudioDownloader(private val context: Context) {
    private val mutex = Mutex()
    private var initialized = false
    private val updatePrefs = context.getSharedPreferences("download_engine_update", Context.MODE_PRIVATE)
    private fun prepare() {
        if (!initialized) {
            YoutubeDL.init(context.applicationContext)
            FFmpeg.init(context.applicationContext)
            initialized = true
        }
    }

    // Check only on demand; never initialize or update during offline playback.
    suspend fun updateIfNeeded(onChecking: () -> Unit): Boolean = mutex.withLock {
        val now = System.currentTimeMillis()
        if (!EngineUpdatePolicy.shouldCheck(now,
                updatePrefs.getLong("last_success", 0L),
                updatePrefs.getLong("last_attempt", 0L))) return@withLock true
        onChecking()
        updatePrefs.edit().putLong("last_attempt", now).apply()
        try {
            runInterruptible(Dispatchers.IO) {
                prepare()
                val result = YoutubeDL.updateYoutubeDL(context.applicationContext, YoutubeDL.UpdateChannel.STABLE)
                checkNotNull(result) { "Não foi possível verificar a versão" }
            }
            updatePrefs.edit().putLong("last_success", System.currentTimeMillis()).apply()
            true
        } catch (e: CancellationException) {
            // A canceled check is not a successful check.
            updatePrefs.edit().remove("last_attempt").apply()
            throw e
        } catch (_: Exception) {
            // A network/update failure must not prevent an attempt with the local engine.
            false
        }
    }

    suspend fun download(url: String, format: AudioFormat, quality: Int, onProgress: (Float?, String) -> Unit, consume: suspend (File, String) -> Unit) = mutex.withLock {
        val canonical = requireNotNull(YouTubeLinks.canonical(url)) { "Link inválido" }
        val folder = withContext(Dispatchers.IO) { File(context.cacheDir, "download-" + UUID.randomUUID()).apply { check(mkdirs()) } }
        val processId = UUID.randomUUID().toString()
        try {
            val file = runInterruptible(Dispatchers.IO) {
                prepare()
                val request = YoutubeDLRequest(canonical).apply {
                    addOption("--no-playlist")
                    addOption("--no-live-from-start")
                    addOption("--no-mtime")
                    addOption("--restrict-filenames")
                    addOption("--match-filter", "!is_live & duration <= 3600")
                    addOption("--max-filesize", "250M")
                    addOption("--socket-timeout", "25")
                    addOption("--retries", "2")
                    addOption("-f", "bestaudio/best")
                    addOption("--extract-audio")
                    addOption("--audio-format", format.extension)
                    addOption("--audio-quality", if (format == AudioFormat.MP3) "${quality.coerceIn(128,320)}K" else "0")
                    addOption("--output", File(folder, "%(title).120B [%(id)s].%(ext)s").absolutePath)
                }
                YoutubeDL.execute(request, processId = processId, redirectErrorStream = false) { percent, _, line ->
                    val converting = line.contains("[ExtractAudio]") || line.contains("[ffmpeg]")
                    onProgress(if (converting || !percent.isFinite() || percent < 0f) null else (percent/100f).coerceIn(0f,1f), if (converting) "Convertendo áudio…" else "Baixando áudio…")
                }
                folder.listFiles()?.firstOrNull { it.isFile && it.extension.equals(format.extension,true) && it.length() > 0 }
                    ?: error("O mecanismo não gerou um arquivo de áudio. Confira o link e tente novamente.")
            }
            consume(file, file.name)
        } finally {
            withContext(NonCancellable + Dispatchers.IO) {
                runCatching { YoutubeDL.destroyProcessById(processId) }
                folder.deleteRecursively()
            }
        }
    }
}
