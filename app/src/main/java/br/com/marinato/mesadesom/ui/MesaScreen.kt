package br.com.marinato.mesadesom.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToLong
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.marinato.mesadesom.data.*
import br.com.marinato.mesadesom.audio.AudioEngine
import br.com.marinato.mesadesom.audio.PlaybackRules
import java.util.Locale

fun timeLabel(ms: Long): String = String.format(Locale.ROOT, "%02d:%02d.%03d", ms / 60000, (ms / 1000) % 60, ms % 1000)
private fun parseTime(raw: String): Long? {
    val parts = raw.trim().replace(',', '.').split(':')
    if (parts.size !in 1..2) return null
    val seconds = parts.last().toDoubleOrNull() ?: return null
    val minutes = if (parts.size == 2) parts[0].toLongOrNull() ?: return null else 0L
    val total = minutes * 60000.0 + seconds * 1000.0
    return if (total.isFinite() && total >= 0 && total <= Long.MAX_VALUE.toDouble() && minutes >= 0 && seconds >= 0 && (parts.size == 1 || seconds < 60)) total.roundToLong() else null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun MesaScreen(vm: MesaViewModel) {
    val boards by vm.boards.collectAsStateWithLifecycle()
    val active by vm.active.collectAsStateWithLifecycle()
    val pads by vm.pads.collectAsStateWithLifecycle()
    val assets by vm.assets.collectAsStateWithLifecycle()
    val playing by vm.engine.playing.collectAsStateWithLifecycle()
    val master by vm.engine.master.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val locked by vm.locked.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var menu by remember { mutableStateOf(false) }
    var boardDialog by remember { mutableStateOf(false) }
    var rename by remember { mutableStateOf(false) }
    var deleteBoard by remember { mutableStateOf(false) }
    var library by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf<PadWithAsset?>(null) }
    val selected = boards.firstOrNull { it.id == active }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.importFiles(it) }
    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }
    Scaffold(modifier = Modifier.safeDrawingPadding(), snackbarHost = { SnackbarHost(snackbar) }, topBar = {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("MESA DE SOM", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("O som certo, na hora certa.", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = vm::toggleLock) { Text(if (locked) "Desbloquear" else "Apresentação") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    OutlinedButton(onClick = { menu = true }, enabled = !locked && !busy, modifier = Modifier.fillMaxWidth()) {
                        Text(selected?.name ?: "Carregando…", maxLines = 1, overflow = TextOverflow.Ellipsis); Spacer(Modifier.width(6.dp)); Text("▾")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        boards.forEach { b -> DropdownMenuItem(text = { Text(b.name) }, onClick = { vm.select(b.id); menu = false }) }
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text("+ Novo painel") }, onClick = { rename = false; boardDialog = true; menu = false })
                        if (selected != null) {
                            DropdownMenuItem(text = { Text("Renomear painel") }, onClick = { rename = true; boardDialog = true; menu = false })
                            DropdownMenuItem(text = { Text("Excluir painel") }, onClick = { deleteBoard = true; menu = false })
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                if (!locked) TextButton(onClick = { library = true }, enabled = !busy) { Text("Biblioteca") }
            }
            if (busy) { LinearProgressIndicator(Modifier.fillMaxWidth()); Text("Importando áudios…", style = MaterialTheme.typography.bodySmall) }
            else if (!locked) Button(onClick = { picker.launch(arrayOf("audio/*")) }, enabled = selected != null, modifier = Modifier.fillMaxWidth()) { Text("+ Importar áudios") }
            Text("${pads.size} botões  •  ${playing.size} reproduzindo", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
        }
    }, bottomBar = {
        Surface(tonalElevation = 4.dp) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Volume", style = MaterialTheme.typography.labelMedium)
                    Slider(value = master, onValueChange = vm::setMaster, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                    Text("${(master * 100).toInt()}%")
                }
                Button(onClick = vm.engine::stopAll, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer), modifier = Modifier.fillMaxWidth()) { Text("■  PARAR TODOS OS SONS") }
            }
        }
    }) { padding ->
        if (pads.isEmpty()) Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Sua mesa está vazia", style = MaterialTheme.typography.titleLarge)
                Text("Importe músicas e efeitos para começar.", style = MaterialTheme.typography.bodyMedium)
            }
        } else LazyVerticalGrid(columns = GridCells.Adaptive(150.dp), modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(pads, key = { it.pad.id }) { item -> PadCard(item, playing[item.pad.id], locked, onPlay = { vm.toggle(item) }, onEdit = { editor = item }) }
        }
    }
    if (boardDialog) NameDialog(if (rename) "Renomear painel" else "Novo painel", if (rename) selected?.name.orEmpty() else "", { boardDialog = false }) { name ->
        if (rename) selected?.let { vm.renameBoard(it, name) } else vm.createBoard(name)
        boardDialog = false
    }
    if (deleteBoard && selected != null) AlertDialog(onDismissRequest = { deleteBoard = false }, title = { Text("Excluir painel?") }, text = { Text("Os botões serão removidos. Os arquivos continuarão na biblioteca.") }, confirmButton = { TextButton(onClick = { vm.deleteBoard(selected); deleteBoard = false }) { Text("Excluir") } }, dismissButton = { TextButton(onClick = { deleteBoard = false }) { Text("Cancelar") } })
    if (library) Dialog(onDismissRequest = { library = false }) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().heightIn(max = 500.dp).padding(16.dp)) {
                Text("Biblioteca de áudios", style = MaterialTheme.typography.titleLarge)
                Text("Toque em adicionar para criar outro botão com o mesmo arquivo.")
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(assets, key = { it.id }) { asset ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text(asset.name, maxLines = 2); Text(timeLabel(asset.durationMs), style = MaterialTheme.typography.labelSmall) }
                            TextButton(onClick = { vm.addExisting(asset) }) { Text("+") }
                            TextButton(onClick = { vm.removeAsset(asset) }) { Text("Excluir") }
                        }
                        HorizontalDivider()
                    }
                }
                TextButton(onClick = { library = false }, modifier = Modifier.align(Alignment.End)) { Text("Fechar") }
            }
        }
    }
    editor?.let { item -> PadEditor(item, waveform = { vm.waveform(item.asset) }, onDismiss = { vm.engine.stopAll(); editor = null }, onSave = { vm.save(it, item.asset.durationMs); editor = null }, onPreview = { vm.preview(item.copy(pad = it)) }, onStop = vm.engine::stopAll, onDuplicate = { vm.engine.stopAll(); vm.duplicate(item.pad); editor = null }, onDelete = { vm.remove(item.pad); editor = null }) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable private fun PadCard(item: PadWithAsset, playing: AudioEngine.Playing?, locked: Boolean, onPlay: () -> Unit, onEdit: () -> Unit) {
    val pad = item.pad
    Surface(shape = MaterialTheme.shapes.large, color = Color(pad.color), contentColor = Color.White, border = BorderStroke(if (playing != null) 2.dp else 1.dp, if (playing != null) Color(0xFF66E6A6) else Color.White.copy(alpha = .12f)), modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp).combinedClickable(onClick = onPlay, onLongClick = if (locked) null else onEdit)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (playing != null) "■" else "▶", color = Color(0xFFB2F6D1))
                Spacer(Modifier.width(8.dp)); Text(pad.emoji)
                Spacer(Modifier.weight(1f))
                if (!locked) TextButton(onClick = onEdit, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(40.dp)) { Text("⋮", color = Color.White) }
            }
            Text(pad.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(if (pad.overlay) "Efeito · ${timeLabel(pad.endMs - pad.startMs)}" else timeLabel(pad.endMs - pad.startMs), style = MaterialTheme.typography.labelSmall)
            if (playing != null) LinearProgressIndicator(progress = { (playing.positionMs.toFloat() / playing.durationMs.coerceAtLeast(1)).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = Color(0xFF66E6A6))
        }
    }
}

@Composable private fun NameDialog(title: String, initial: String, dismiss: () -> Unit, confirm: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = dismiss, title = { Text(title) }, text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome") }, singleLine = true) }, confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { confirm(name) }) { Text("Salvar") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun PadEditor(item: PadWithAsset, waveform: suspend () -> FloatArray, onDismiss: () -> Unit, onSave: (SoundPad) -> Unit, onPreview: (SoundPad) -> Unit, onStop: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit) {
    val pad = item.pad
    val duration = item.asset.durationMs
    var peaks by remember(item.asset.id) { mutableStateOf<FloatArray?>(null) }
    var waveError by remember(item.asset.id) { mutableStateOf(false) }
    LaunchedEffect(item.asset.id) {
        try { peaks = waveform() } catch (e: CancellationException) { throw e } catch (_: Exception) { waveError = true }
    }
    var name by remember(pad.id) { mutableStateOf(pad.name) }
    var start by remember(pad.id) { mutableStateOf(timeLabel(pad.startMs)) }
    var end by remember(pad.id) { mutableStateOf(timeLabel(pad.endMs)) }
    var volume by remember(pad.id) { mutableFloatStateOf(pad.volume) }
    var overlay by remember(pad.id) { mutableStateOf(pad.overlay) }
    var loop by remember(pad.id) { mutableStateOf(pad.loop) }
    var fadeIn by remember(pad.id) { mutableFloatStateOf(pad.fadeInMs / 1000f) }
    var fadeOut by remember(pad.id) { mutableFloatStateOf(pad.fadeOutMs / 1000f) }
    var color by remember(pad.id) { mutableLongStateOf(pad.color) }
    var emoji by remember(pad.id) { mutableStateOf(pad.emoji) }
    var confirmDelete by remember { mutableStateOf(false) }
    val s = parseTime(start)
    val e = parseTime(end)
    val valid = name.isNotBlank() && s != null && e != null && PlaybackRules.validClip(s, e, duration)
    fun edited() = pad.copy(name = name.trim(), startMs = s ?: pad.startMs, endMs = e ?: pad.endMs, volume = volume, overlay = overlay, loop = loop, fadeInMs = (fadeIn * 1000).toLong(), fadeOutMs = (fadeOut * 1000).toLong(), color = color, emoji = emoji.take(8))
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().heightIn(max = 680.dp).padding(16.dp)) {
                Text("Editar botão", style = MaterialTheme.typography.titleLarge)
                Text(item.asset.name, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(100) }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Duração do arquivo: ${timeLabel(duration)}")
                    when {
                        peaks != null -> Waveform(peaks!!, s ?: pad.startMs, e ?: pad.endMs, duration)
                        waveError -> Text("Forma de onda indisponível. Use o controle abaixo para editar o trecho.", style = MaterialTheme.typography.bodySmall)
                        else -> { LinearProgressIndicator(Modifier.fillMaxWidth()); Text("Analisando áudio…", style = MaterialTheme.typography.bodySmall) }
                    }
                    RangeSlider(value = (s ?: pad.startMs).coerceIn(0, duration).toFloat().coerceAtMost((e ?: pad.endMs).coerceIn(0, duration).toFloat())..(e ?: pad.endMs).coerceIn(0, duration).toFloat(), onValueChange = { range -> start = timeLabel(range.start.toLong()); end = timeLabel(range.endInclusive.toLong()) }, valueRange = 0f..duration.toFloat())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Início") }, modifier = Modifier.weight(1f), singleLine = true, isError = s == null)
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("Fim") }, modifier = Modifier.weight(1f), singleLine = true, isError = e == null)
                    }
                    Text("Formato: mm:ss.mmm ou segundos. ${if (valid) "Trecho: ${timeLabel(e!!-s!!)}" else "Confira os limites."}", style = MaterialTheme.typography.bodySmall)
                    Row { Button(onClick = { onPreview(edited()) }, enabled = valid) { Text("▶ Prévia") }; TextButton(onClick = onStop) { Text("■ Parar") } }
                    Text("Volume: ${(volume * 100).toInt()}%")
                    Slider(value = volume, onValueChange = { volume = it })
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Sobrepor outros sons", Modifier.weight(1f)); Switch(checked = overlay, onCheckedChange = { overlay = it }) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Repetir trecho", Modifier.weight(1f)); Switch(checked = loop, onCheckedChange = { loop = it }) }
                    Text("Fade-in: ${String.format(Locale.ROOT, "%.1f", fadeIn)} s")
                    Slider(value = fadeIn, onValueChange = { fadeIn = it }, valueRange = 0f..5f, steps = 9)
                    Text("Fade-out: ${String.format(Locale.ROOT, "%.1f", fadeOut)} s")
                    Slider(value = fadeOut, onValueChange = { fadeOut = it }, valueRange = 0f..5f, steps = 9)
                    Text("Cor do botão")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0xFF244637, 0xFF293E65, 0xFF643D43, 0xFF4B3E66, 0xFF624C26).forEach { c ->
                            FilterChip(selected = color == c, onClick = { color = c }, label = { Text("●", color = Color(c)) })
                        }
                    }
                    OutlinedTextField(value = emoji, onValueChange = { emoji = it.take(8) }, label = { Text("Ícone ou emoji") }, singleLine = true)
                    Row { TextButton(onClick = onDuplicate) { Text("Duplicar") }; TextButton(onClick = { confirmDelete = true }) { Text("Excluir botão", color = MaterialTheme.colorScheme.error) } }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TextButton(onClick = onDismiss) { Text("Cancelar") }; Button(enabled = valid, onClick = { onStop(); onSave(edited()) }) { Text("Salvar") } }
            }
        }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Excluir botão?") }, text = { Text("O áudio original permanecerá na biblioteca.") }, confirmButton = { TextButton(onClick = { onStop(); onDelete() }) { Text("Excluir") } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } })
}

@Composable private fun Waveform(peaks: FloatArray, start: Long, end: Long, duration: Long) {
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.outline
    val surface = MaterialTheme.colorScheme.surfaceVariant
    Canvas(Modifier.fillMaxWidth().height(100.dp)) {
        drawRect(surface)
        val a = (start.toDouble()/duration).coerceIn(0.0, 1.0).toFloat() * size.width
        val b = (end.toDouble()/duration).coerceIn(0.0, 1.0).toFloat() * size.width
        drawRect(accent.copy(alpha = .12f), topLeft = Offset(minOf(a,b),0f), size = Size(kotlin.math.abs(b-a),size.height))
        peaks.forEachIndexed { i, peak ->
            val x = (i + .5f) / peaks.size * size.width
            val h = (peak * .47f * size.height).coerceAtLeast(1f)
            drawLine(if (x in a..b) accent else muted, Offset(x, size.height/2-h), Offset(x,size.height/2+h), strokeWidth = (size.width/peaks.size*.7f).coerceAtLeast(1f), cap = StrokeCap.Round)
        }
        drawLine(accent, Offset(a,0f), Offset(a,size.height), 2.dp.toPx())
        drawLine(accent, Offset(b,0f), Offset(b,size.height), 2.dp.toPx())
    }
}
