package br.com.marinato.mesadesom.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.room.withTransaction
import br.com.marinato.mesadesom.audio.AudioEngine
import br.com.marinato.mesadesom.audio.PlaybackRules
import br.com.marinato.mesadesom.audio.WaveformReader
import br.com.marinato.mesadesom.data.*
import br.com.marinato.mesadesom.download.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MesaViewModel(app: Application) : AndroidViewModel(app) {
    private val db = Room.databaseBuilder(app, SoundDatabase::class.java, "mesa_de_som.db").build()
    private val repository = AudioRepository(app, db)
    private val waveforms = WaveformReader(app)
    private val downloader = AudioDownloader(app)
    private var downloadJob: Job? = null
    private val _download = MutableStateFlow(DownloadUi())
    val download = _download.asStateFlow()
    private val _sharedText = MutableStateFlow<String?>(null)
    val sharedText = _sharedText.asStateFlow()
    private val _sharedFiles = MutableStateFlow<List<Uri>>(emptyList())
    val sharedFiles = _sharedFiles.asStateFlow()
    fun receiveSharedText(text: String) { _sharedText.value = YouTubeLinks.extract(text).joinToString("\n").ifBlank { text.take(4000) } }
    fun receiveSharedFiles(uris: List<Uri>) { _sharedFiles.value = uris }
    fun clearSharedText() { _sharedText.value = null }
    fun clearSharedFiles() { _sharedFiles.value = emptyList() }
    fun downloadLinks(text: String, format: AudioFormat, quality: Int) {
        if (_busy.value || _locked.value || downloadJob?.isActive == true) return
        val board = active.value ?: return
        val links = YouTubeLinks.extract(text)
        if (links.isEmpty()) { _download.value = DownloadUi(message = "Informe um link válido de vídeo do YouTube."); return }
        _busy.value = true
        _download.value = DownloadUi(running = true, total = links.size, index = 1, message = "Preparando mecanismo de áudio…")
        downloadJob = viewModelScope.launch {
            var imported = 0
            var failures = 0
            var lastError = ""
            try {
                for ((i, link) in links.withIndex()) {
                    _download.value = DownloadUi(true, i+1, links.size, null, "Preparando áudio…")
                    try {
                        downloader.download(link, format, quality, onProgress = { progress, phase ->
                            _download.value = DownloadUi(true, i+1, links.size, progress, phase)
                        }) { file, name ->
                            _download.value = DownloadUi(true, i+1, links.size, null, "Importando à mesa…")
                            repository.importAudio(Uri.fromFile(file), board, name)
                        }
                        imported++
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { failures++; lastError = e.message.orEmpty().take(500) }
                }
                val summary = "$imported de ${links.size} áudios importados" + if (failures > 0) ". Falhas: $failures. $lastError" else "."
                _download.value = DownloadUi(message = summary, imported = imported)
            } catch (e: CancellationException) {
                _download.value = DownloadUi(message = "Download cancelado. $imported áudio(s) importado(s).", imported = imported)
                throw e
            } finally { _busy.value = false }
        }
    }
    fun cancelDownloads() { downloadJob?.cancel() }
    fun updateDownloadEngine() {
        if (_busy.value || _locked.value) return
        _busy.value = true
        _download.value = DownloadUi(running = true, message = "Atualizando mecanismo…")
        downloadJob = viewModelScope.launch {
            try {
                downloader.update()
                _download.value = DownloadUi(message = "Mecanismo atualizado ou já na versão mais recente.")
            } catch (e: CancellationException) {
                _download.value = DownloadUi(message = "Atualização cancelada.")
                throw e
            } catch (e: Exception) { _download.value = DownloadUi(message = "Não foi possível atualizar: ${e.message.orEmpty().take(400)}") }
            finally { _busy.value = false }
        }
    }
    private val prefs = app.getSharedPreferences("mesa", 0)
    private val _message = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _message.asSharedFlow()
    val engine = AudioEngine(app) { _message.tryEmit(it) }
    val boards = repository.dao.boards().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val _active = MutableStateFlow<String?>(prefs.getString("board", null))
    val active = _active.asStateFlow()
    val pads = combine(repository.dao.pads(), active) { all, id -> all.filter { it.pad.boardId == id } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val assets = repository.dao.assets().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _locked = MutableStateFlow(false)
    val locked = _locked.asStateFlow()
    private val _preferences = MutableStateFlow(UiPreferences(prefs.getString("theme", "system") ?: "system", prefs.getBoolean("dynamic", false), prefs.getInt("columns", 0), prefs.getBoolean("haptic", true)))
    val preferences = _preferences.asStateFlow()
    fun updatePreferences(value: UiPreferences) {
        _preferences.value = value
        prefs.edit().putString("theme", value.theme).putBoolean("dynamic", value.dynamic).putInt("columns", value.columns).putBoolean("haptic", value.haptic).apply()
    }
    fun move(id: String, delta: Int) = viewModelScope.launch {
        val board = active.value ?: return@launch
        db.withTransaction {
            val current = repository.dao.orderedPads(board).toMutableList()
            val from = current.indexOfFirst { it.id == id }
            if (from < 0) return@withTransaction
            val group = current.indices.filter { current[it].overlay == current[from].overlay }
            val target = group.getOrNull(group.indexOf(from) + delta) ?: return@withTransaction
            val item = current[from]
            current[from] = current[target]
            current[target] = item
            current.forEachIndexed { i, pad -> repository.dao.setOrder(pad.id, i.toLong()) }
        }
    }
    fun removeWithUndo(pad: SoundPad, onRemoved: suspend () -> Boolean) = viewModelScope.launch {
        engine.stop(pad.id)
        repository.dao.deletePad(pad)
        if (onRemoved()) {
            try { repository.dao.addPad(pad) } catch (_: Exception) { _message.emit("Não foi possível restaurar o botão") }
        }
    }
    init {
        engine.setMaster(prefs.getFloat("master", .8f))
        viewModelScope.launch {
            val first = repository.dao.firstBoard() ?: Board(name = "Minha mesa").also { repository.dao.addBoard(it) }
            val available = repository.dao.boards().first()
            if (available.none { it.id == _active.value }) select(first.id)
        }
    }
    fun select(id: String) { engine.stopAll(); _active.value = id; prefs.edit().putString("board", id).apply() }
    fun setMaster(value: Float) { engine.setMaster(value); prefs.edit().putFloat("master", value).apply() }
    fun toggleLock() { _locked.value = !_locked.value }
    fun createBoard(name: String) = viewModelScope.launch {
        if (name.isNotBlank()) { val board = Board(name = name.trim().take(80)); repository.dao.addBoard(board); select(board.id) }
    }
    fun renameBoard(board: Board, name: String) = viewModelScope.launch {
        if (name.isNotBlank()) repository.dao.updateBoard(board.copy(name = name.trim().take(80)))
    }
    fun deleteBoard(board: Board) = viewModelScope.launch {
        if (_busy.value) return@launch
        engine.stopAll(); repository.dao.deleteBoard(board)
        val next = repository.dao.firstBoard() ?: Board(name = "Minha mesa").also { repository.dao.addBoard(it) }
        select(next.id)
    }
    fun importFiles(uris: List<Uri>) {
        val board = active.value ?: return
        if (_busy.value || uris.isEmpty()) return
        _busy.value = true
        viewModelScope.launch {
            var success = 0
            try {
                for (uri in uris.distinct()) {
                    try { repository.importAudio(uri, board); success++ }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (e: Exception) { _message.emit("Um áudio não pôde ser importado: ${e.message ?: "arquivo inválido"}") }
                }
                _message.emit("$success de ${uris.distinct().size} áudios importados")
            } finally { _busy.value = false }
        }
    }
    suspend fun waveform(asset: AudioAsset) = waveforms.read(repository.file(asset), asset.sha256, asset.durationMs)
    fun toggle(item: PadWithAsset) = engine.toggle(item, repository.file(item.asset))
    fun preview(item: PadWithAsset) { engine.stopAll(); engine.play(item, repository.file(item.asset)) }
    fun save(pad: SoundPad, duration: Long) {
        if (!PlaybackRules.validClip(pad.startMs, pad.endMs, duration) || pad.name.isBlank()) { _message.tryEmit("Confira o nome e os limites do trecho"); return }
        engine.stop(pad.id); viewModelScope.launch { repository.dao.updatePad(pad) }
    }
    fun duplicate(pad: SoundPad) = viewModelScope.launch { repository.dao.addPad(pad.copy(id = newId(), name = "${pad.name} (cópia)", sortOrder = System.currentTimeMillis())) }
    fun addExisting(asset: AudioAsset) = viewModelScope.launch {
        val board = active.value ?: return@launch
        repository.dao.addPad(SoundPad(boardId = board, assetId = asset.id, name = asset.name.substringBeforeLast('.'), endMs = asset.durationMs))
    }
    fun remove(pad: SoundPad) = viewModelScope.launch { engine.stop(pad.id); repository.dao.deletePad(pad) }
    fun removeAsset(asset: AudioAsset) = viewModelScope.launch {
        if (!repository.removeUnused(asset)) _message.emit("O áudio ainda está em uso por um botão")
    }
    override fun onCleared() { downloadJob?.cancel(); engine.close(); db.close(); super.onCleared() }
}
