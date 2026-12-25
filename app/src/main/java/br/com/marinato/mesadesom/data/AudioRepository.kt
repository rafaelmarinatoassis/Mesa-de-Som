package br.com.marinato.mesadesom.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import br.com.marinato.mesadesom.audio.StarterEffect
import br.com.marinato.mesadesom.audio.LegacyStarterEffects

class AudioRepository(private val context: Context, private val db: SoundDatabase) {
    val dao = db.sounds()
    private val directory = File(context.filesDir, "audio").apply { mkdirs() }
    private val mutex = Mutex()
    fun file(asset: AudioAsset) = File(directory, asset.fileName)

    suspend fun importAudio(uri: Uri, boardId: String, providedName: String? = null): SoundPad = mutex.withLock {
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val displayName = providedName ?: if (uri.scheme == "file") (uri.lastPathSegment ?: "Áudio") else
                (resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "Áudio")
            val temporary = File.createTempFile("import_", ".tmp", directory)
            var createdFile: File? = null
            try {
                val digest = MessageDigest.getInstance("SHA-256")
                resolver.openInputStream(uri)?.use { input ->
                    temporary.outputStream().buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            digest.update(buffer, 0, n)
                            output.write(buffer, 0, n)
                        }
                    }
                } ?: error("Não foi possível abrir o arquivo")
                val hash = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xFF) }
                val existing = dao.findAsset(hash)
                val asset = existing ?: run {
                    val retriever = MediaMetadataRetriever()
                    val duration = try {
                        retriever.setDataSource(temporary.absolutePath)
                        val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
                        require(hasAudio == "yes") { "O arquivo não possui áudio reconhecido" }
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                    } finally { retriever.release() }
                    require(duration != null && duration > 0) { "Duração inválida ou formato não suportado" }
                    val suffix = displayName.substringAfterLast('.', "audio").lowercase().takeIf { it.matches(Regex("[a-z0-9]{1,8}")) } ?: "audio"
                    val dest = File(directory, "$hash.$suffix")
                    require(temporary.renameTo(dest)) { "Não foi possível armazenar o áudio" }
                    createdFile = dest
                    AudioAsset(name = displayName, fileName = dest.name, sha256 = hash, durationMs = duration, sizeBytes = dest.length())
                }
                val pad = SoundPad(boardId = boardId, assetId = asset.id, name = displayName.substringBeforeLast('.').take(100), endMs = asset.durationMs)
                db.withTransaction {
                    if (existing == null) dao.addAsset(asset)
                    dao.addPad(pad)
                }
                createdFile = null
                pad
            } finally {
                temporary.delete()
                createdFile?.delete()
            }
        }
    }

    private fun hash(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }

    /** Reads checked-in audio from the APK, never from the network. */
    private suspend fun builtInAsset(effect: StarterEffect, created: MutableList<File>): AudioAsset {
        val bytes = context.assets.open(effect.assetPath).use { it.readBytes() }
        val hash = hash(bytes)
        val dest = File(directory, "$hash.ogg")
        val existing = dao.findAsset(hash)
        if (!dest.exists()) {
            val tmp = File.createTempFile("starter_", ".tmp", directory)
            try {
                tmp.writeBytes(bytes)
                check(tmp.renameTo(dest)) { "Não foi possível gravar o efeito" }
                if (existing == null) created.add(dest)
            } finally { tmp.delete() }
        }
        return existing ?: AudioAsset(
            name = effect.title + ".ogg", fileName = dest.name, sha256 = hash,
            durationMs = effect.durationMs, sizeBytes = bytes.size.toLong()
        ).also { dao.addAsset(it) }
    }

    /** Upgrade only exact legacy built-ins. Preserve board, pad metadata and old files. */
    suspend fun upgradeLegacyBuiltIns(): Int = mutex.withLock {
        withContext(Dispatchers.IO) {
            val created = mutableListOf<File>()
            try {
                var updated = 0
                db.withTransaction {
                    for (effect in StarterEffect.entries) {
                        val legacy = dao.findAsset(hash(LegacyStarterEffects.wav(effect))) ?: continue
                        val pads = dao.padsForAsset(legacy.id)
                        if (pads.isEmpty()) continue
                        val replacement = builtInAsset(effect, created)
                        for (pad in pads) {
                            dao.updatePad(pad.withUpdatedBuiltIn(legacy.durationMs, replacement))
                            updated++
                        }
                    }
                }
                created.clear()
                updated
            } finally { created.forEach { it.delete() } }
        }
    }

    /** Seed a new board atomically, or add missing built-ins to an existing board. */
    suspend fun addBuiltIns(board: Board, effects: List<StarterEffect>, createBoard: Boolean = false): Int = mutex.withLock {
        withContext(Dispatchers.IO) {
            val created = mutableListOf<File>()
            try {
                var added = 0
                db.withTransaction {
                    if (createBoard) dao.addBoard(board)
                    val existingPads = dao.orderedPads(board.id).map { it.assetId }.toMutableSet()
                    for (effect in effects.distinct()) {
                        val asset = builtInAsset(effect, created)
                        if (existingPads.add(asset.id)) {
                            dao.addPad(SoundPad(boardId = board.id, assetId = asset.id, name = effect.title, endMs = asset.durationMs, color = effect.color, emoji = effect.key, overlay = true, sortOrder = System.currentTimeMillis()+added))
                            added++
                        }
                    }
                }
                created.clear()
                added
            } finally { created.forEach { it.delete() } }
        }
    }

    suspend fun removeUnused(asset: AudioAsset): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val deleted = db.withTransaction {
                if (dao.assetUsage(asset.id) != 0) false else { dao.deleteAsset(asset); true }
            }
            if (deleted) file(asset).delete()
            deleted
        }
    }
}
