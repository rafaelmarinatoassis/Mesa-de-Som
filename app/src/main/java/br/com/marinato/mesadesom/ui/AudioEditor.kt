package br.com.marinato.mesadesom.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.marinato.mesadesom.audio.PlaybackRules
import br.com.marinato.mesadesom.data.*
import kotlinx.coroutines.CancellationException
import kotlin.math.abs
import kotlin.math.roundToLong
import java.util.Locale

private fun parseTime(raw: String): Long? {
    val parts = raw.trim().replace(',', '.').split(':')
    if (parts.size !in 1..2) return null
    val seconds = parts.last().toDoubleOrNull() ?: return null
    val minutes = if (parts.size == 2) parts[0].toLongOrNull() ?: return null else 0L
    val total = minutes * 60000.0 + seconds * 1000.0
    return if (total.isFinite() && total >= 0 && total <= Long.MAX_VALUE.toDouble() && minutes >= 0 && seconds >= 0 && (parts.size == 1 || seconds < 60)) total.roundToLong() else null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun AudioEditor(item: PadWithAsset, vm: MesaViewModel, onBack: () -> Unit, onSave: (SoundPad) -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit) {
    val pad = item.pad
    val duration = item.asset.durationMs.coerceAtLeast(1)
    val playing by vm.engine.playing.collectAsStateWithLifecycle()
    val state = playing[pad.id]
    var peaks by remember(item.asset.id) { mutableStateOf<FloatArray?>(null) }
    var waveError by remember(item.asset.id) { mutableStateOf(false) }
    LaunchedEffect(item.asset.id) {
        try { peaks = vm.waveform(item.asset) } catch (e: CancellationException) { throw e } catch (_: Exception) { waveError = true }
    }
    var name by rememberSaveable(pad.id) { mutableStateOf(pad.name) }
    var start by rememberSaveable(pad.id) { mutableStateOf(timeLabel(pad.startMs)) }
    var end by rememberSaveable(pad.id) { mutableStateOf(timeLabel(pad.endMs)) }
    var volume by rememberSaveable(pad.id) { mutableFloatStateOf(pad.volume) }
    var overlay by rememberSaveable(pad.id) { mutableStateOf(pad.overlay) }
    var loop by rememberSaveable(pad.id) { mutableStateOf(pad.loop) }
    var fadeIn by rememberSaveable(pad.id) { mutableFloatStateOf(pad.fadeInMs/1000f) }
    var fadeOut by rememberSaveable(pad.id) { mutableFloatStateOf(pad.fadeOutMs/1000f) }
    var color by rememberSaveable(pad.id) { mutableLongStateOf(pad.color) }
    var emoji by rememberSaveable(pad.id) { mutableStateOf(pad.emoji) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    var zoom by rememberSaveable { mutableIntStateOf(1) }
    var center by rememberSaveable(pad.id) { mutableLongStateOf((pad.startMs + (pad.endMs-pad.startMs)/2).coerceIn(0,duration)) }
    var previewStart by remember { mutableLongStateOf(pad.startMs) }
    var fullPreview by remember { mutableStateOf(false) }
    val s = parseTime(start)
    val e = parseTime(end)
    val left = (s ?: pad.startMs).coerceIn(0,duration-1)
    val right = (e ?: pad.endMs).coerceIn(left+1,duration)
    val valid = name.isNotBlank() && s != null && e != null && PlaybackRules.validClip(s,e,duration)
    fun edited() = pad.copy(name = name.trim(), startMs = s ?: pad.startMs, endMs = e ?: pad.endMs, volume = volume, overlay = overlay, loop = loop, fadeInMs = (fadeIn*1000).toLong(), fadeOutMs = (fadeOut*1000).toLong(), color = color, emoji = emoji.take(8))
    fun requestBack() { if (edited() != pad || !valid) confirmExit = true else onBack() }
    fun selectStart(ms: Long) { start = timeLabel(ms.coerceIn(0,right-1)) }
    fun selectEnd(ms: Long) { end = timeLabel(ms.coerceIn(left+1,duration)) }
    val span = (duration/zoom).coerceAtLeast(1)
    val viewStart = (center-span/2).coerceIn(0,duration-span)
    val viewEnd = viewStart+span
    val playhead = state?.let { (previewStart + it.positionMs).coerceIn(0,duration) }
    androidx.activity.compose.BackHandler { requestBack() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(Modifier.statusBarsPadding().fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { requestBack() }) { Icon(Icons.Default.ArrowBack, "Voltar") }
                Text("Editar áudio", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Button(enabled = valid, onClick = { onSave(edited()) }, modifier = Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth()) { Text("Salvar alterações") }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(item.asset.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
            Text("Arquivo original · ${shortTime(duration)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(name, { name = it.take(100) }, label = { Text("Nome do botão") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Trecho de reprodução", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Onda sonora", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                        OutlinedButton(onClick = { zoom = (zoom/2).coerceAtLeast(1) }, enabled = zoom > 1, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("−") }
                        Text("${zoom}×", Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.labelMedium)
                        OutlinedButton(onClick = { zoom = (zoom*2).coerceAtMost(16) }, enabled = zoom < 16, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("+") }
                    }
                    when {
                        peaks != null -> EditableWave(peaks!!, left, right, viewStart, viewEnd, duration, playhead, ::selectStart, ::selectEnd)
                        waveError -> Text("Forma de onda indisponível. Use os campos abaixo.", style = MaterialTheme.typography.bodySmall)
                        else -> { LinearProgressIndicator(Modifier.fillMaxWidth()); Text("Analisando o arquivo…", style = MaterialTheme.typography.bodySmall) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(timeLabel(viewStart), style = MaterialTheme.typography.labelSmall)
                        Text(timeLabel(viewEnd), style = MaterialTheme.typography.labelSmall)
                    }
                    if (zoom > 1) {
                        Text("Posição da janela", style = MaterialTheme.typography.labelSmall)
                        Slider(value = center.toFloat(), onValueChange = { center = it.toLong() }, valueRange = 0f..duration.toFloat())
                        Row { TextButton(onClick = { center = left }) { Text("Ir ao início") }; TextButton(onClick = { center = right }) { Text("Ir ao fim") } }
                    }
                    Text("Arraste o marcador mais próximo para selecionar o trecho.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            RangeSlider(value = left.toFloat()..right.toFloat(), onValueChange = { range -> start = timeLabel(range.start.toLong()); end = timeLabel(range.endInclusive.toLong()) }, valueRange = 0f..duration.toFloat())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(start, { start = it }, label = { Text("Início") }, singleLine = true, isError = s == null, modifier = Modifier.weight(1f))
                OutlinedTextField(end, { end = it }, label = { Text("Fim") }, singleLine = true, isError = e == null, modifier = Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (valid) "Duração: ${timeLabel(right-left)}" else "Confira os limites do trecho.", modifier = Modifier.weight(1f), color = if (valid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = { start = timeLabel(0); end = timeLabel(duration); zoom = 1; center = duration/2 }) { Text("Faixa inteira") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = valid, onClick = { previewStart = left; fullPreview = false; vm.preview(item.copy(pad = edited().copy(loop = false))) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.PlayArrow, null); Text("Trecho") }
                OutlinedButton(onClick = { previewStart = 0; fullPreview = true; vm.preview(item.copy(pad = edited().copy(startMs = 0, endMs = duration, loop = false, fadeInMs = 0, fadeOutMs = 0))) }, modifier = Modifier.weight(1f)) { Text("Faixa inteira") }
                IconButton(onClick = { vm.engine.stopAll() }) { Icon(Icons.Default.Close, "Parar prévia") }
            }
            if (state != null) {
                LinearProgressIndicator(progress = { (state.positionMs.toFloat()/state.durationMs.coerceAtLeast(1)).coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(timeLabel(playhead ?: 0), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { vm.engine.pauseOrResume(pad.id) }) { Text(if (state.paused) "Retomar" else "Pausar") }
                }
                if (fullPreview && playhead != null) Row {
                    TextButton(onClick = { selectStart(playhead) }) { Text("Marcar início") }
                    TextButton(onClick = { selectEnd(playhead) }) { Text("Marcar fim") }
                }
            }
            HorizontalDivider()
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(horizontal = 12.dp)) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) { Text("Efeito (sobrepor músicas)", Modifier.weight(1f)); Switch(overlay, { overlay = it }) }
                }
            }
            Surface(onClick = { expanded = !expanded }, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Text("Opções avançadas", Modifier.weight(1f), fontWeight = FontWeight.Medium); Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null) }
            }
            if (expanded) {
                Text("Volume · ${(volume*100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                Slider(volume, { volume = it })
                Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) { Text("Repetir trecho", Modifier.weight(1f)); Switch(loop, { loop = it }) }
                Text("Fade-in · ${String.format(Locale.ROOT,"%.1f",fadeIn)} s")
                Slider(fadeIn, { fadeIn = it }, valueRange = 0f..5f, steps = 9)
                Text("Fade-out · ${String.format(Locale.ROOT,"%.1f",fadeOut)} s")
                Slider(fadeOut, { fadeOut = it }, valueRange = 0f..5f, steps = 9)
                Text("Cor do botão")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0xFF244637,0xFF293E65,0xFF643D43,0xFF4B3E66,0xFF624C26).forEach { c -> FilterChip(selected = color == c, onClick = { color = c }, label = { Text("●", color = Color(c)) }) }
                }
                OutlinedTextField(emoji, { emoji = it.take(8) }, label = { Text("Ícone ou emoji") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            Row { TextButton(onClick = onDuplicate) { Text("Duplicar botão") }; TextButton(onClick = { confirmDelete = true }) { Text("Excluir", color = MaterialTheme.colorScheme.error) } }
        }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Excluir botão?") }, text = { Text("O arquivo original permanece na biblioteca.") }, confirmButton = { TextButton(onClick = onDelete) { Text("Excluir") } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } })
    if (confirmExit) AlertDialog(onDismissRequest = { confirmExit = false }, title = { Text("Descartar alterações?") }, confirmButton = { TextButton(onClick = onBack) { Text("Descartar") } }, dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Continuar editando") } })
}

@Composable private fun EditableWave(peaks: FloatArray, start: Long, end: Long, viewStart: Long, viewEnd: Long, duration: Long, playhead: Long?, onStart: (Long) -> Unit, onEnd: (Long) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.outline
    val background = MaterialTheme.colorScheme.surface
    val currentStart by rememberUpdatedState(start)
    val currentEnd by rememberUpdatedState(end)
    val updateStart by rememberUpdatedState(onStart)
    val updateEnd by rememberUpdatedState(onEnd)
    val span = (viewEnd-viewStart).coerceAtLeast(1)
    fun position(x: Float, width: Int): Long = (viewStart + (x.toDouble()/width.coerceAtLeast(1)*span).roundToLong()).coerceIn(0,duration)
    Canvas(Modifier.fillMaxWidth().height(142.dp).clip(MaterialTheme.shapes.medium)
        .pointerInput(viewStart, viewEnd, duration) {
            detectTapGestures { point ->
                val ms = position(point.x, size.width)
                if (abs(ms-currentStart) <= abs(ms-currentEnd)) updateStart(ms) else updateEnd(ms)
            }
        }
        .pointerInput(viewStart, viewEnd, duration) {
            var moveStart = true
            detectDragGestures(onDragStart = { point ->
                val ms = position(point.x, size.width)
                moveStart = abs(ms-currentStart) <= abs(ms-currentEnd)
                if (moveStart) updateStart(ms) else updateEnd(ms)
            }) { change, _ ->
                change.consume()
                val ms = position(change.position.x, size.width)
                if (moveStart) updateStart(ms) else updateEnd(ms)
            }
        }) {
        drawRect(background)
        fun x(ms: Long): Float = ((ms-viewStart).toDouble()/span*size.width).toFloat()
        val a = x(start).coerceIn(0f,size.width)
        val b = x(end).coerceIn(0f,size.width)
        drawRect(accent.copy(alpha=.12f), topLeft=Offset(a,0f), size=Size((b-a).coerceAtLeast(0f),size.height))
        val count = (size.width/3.dp.toPx()).toInt().coerceIn(1,480)
        repeat(count) { index ->
            val fromTime = viewStart + span*index/count
            val toTime = viewStart + span*(index+1)/count
            val from = (fromTime.toDouble()/duration*peaks.size).toInt().coerceIn(0,peaks.lastIndex)
            val to = (toTime.toDouble()/duration*peaks.size).toInt().coerceIn(from,peaks.lastIndex)
            var peak = 0f
            for (i in from..to) peak = maxOf(peak,peaks[i])
            val px = size.width*(index+.5f)/count
            val h = (peak*size.height*.44f).coerceAtLeast(1f)
            drawLine(if (px in a..b) accent else muted, Offset(px,size.height/2-h),Offset(px,size.height/2+h),strokeWidth=(size.width/count*.65f).coerceAtLeast(1f),cap=StrokeCap.Round)
        }
        for (ms in listOf(start,end)) if (ms in viewStart..viewEnd) {
            val px = x(ms).coerceIn(1.dp.toPx(),(size.width-1.dp.toPx()).coerceAtLeast(1.dp.toPx()))
            drawLine(accent,Offset(px,0f),Offset(px,size.height),strokeWidth=2.dp.toPx())
            drawCircle(accent, radius=5.dp.toPx(), center=Offset(px,7.dp.toPx()))
        }
        if (playhead != null && playhead in viewStart..viewEnd) drawLine(Color(0xFFF59E0B),Offset(x(playhead),0f),Offset(x(playhead),size.height),strokeWidth=2.dp.toPx())
    }
}
