package br.com.marinato.mesadesom.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.marinato.mesadesom.data.*
import br.com.marinato.mesadesom.audio.AudioEngine
import kotlinx.coroutines.launch
import java.util.Locale

internal fun timeLabel(ms: Long): String = String.format(Locale.ROOT, "%02d:%02d.%03d", ms / 60000, (ms / 1000) % 60, ms % 1000)
internal fun shortTime(ms: Long): String = String.format(Locale.ROOT, "%02d:%02d", ms / 60000, (ms / 1000) % 60)

private enum class Page(val title: String, val icon: String) {
    MESA("Mesa", "#home"), LIBRARY("Biblioteca", "#library"), BOARDS("Painéis", "#boards")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun MesaScreen(vm: MesaViewModel) {
    val boards by vm.boards.collectAsStateWithLifecycle()
    val active by vm.active.collectAsStateWithLifecycle()
    val pads by vm.pads.collectAsStateWithLifecycle()
    val assets by vm.assets.collectAsStateWithLifecycle()
    val playing by vm.engine.playing.collectAsStateWithLifecycle()
    val master by vm.engine.master.collectAsStateWithLifecycle()
    val output by vm.engine.output.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val download by vm.download.collectAsStateWithLifecycle()
    val sharedText by vm.sharedText.collectAsStateWithLifecycle()
    val sharedFiles by vm.sharedFiles.collectAsStateWithLifecycle()
    var importSheet by rememberSaveable { mutableStateOf(false) }
    var builtInSheet by rememberSaveable { mutableStateOf(false) }
    var downloadDialog by rememberSaveable { mutableStateOf(false) }
    var downloadText by rememberSaveable { mutableStateOf("") }
    val locked by vm.locked.collectAsStateWithLifecycle()
    val preferences by vm.preferences.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val snackbar = remember { SnackbarHostState() }
    var page by rememberSaveable { mutableStateOf(Page.MESA) }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var arranging by rememberSaveable { mutableStateOf(false) }
    var mixer by rememberSaveable { mutableStateOf(false) }
    var chooseBoard by rememberSaveable { mutableStateOf(false) }
    var boardDialog by remember { mutableStateOf(false) }
    var renameBoard by remember { mutableStateOf<Board?>(null) }
    var deleteBoard by remember { mutableStateOf<Board?>(null) }
    var deleteAsset by remember { mutableStateOf<AudioAsset?>(null) }
    var contextPad by remember { mutableStateOf<PadWithAsset?>(null) }
    var editId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = boards.firstOrNull { it.id == active }
    val editor = pads.firstOrNull { it.pad.id == editId }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.importFiles(it) }
    val importFiles: () -> Unit = { importSheet = true }
    LaunchedEffect(sharedText, locked, busy, editId) {
        val text = sharedText
        if (text != null && !locked && !busy && editId == null) {
            downloadText = text
            downloadDialog = true
            vm.clearSharedText()
        }
    }
    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }
    fun navigate(next: Page) { page = next; query = ""; searching = false; arranging = false }
    fun trigger(item: PadWithAsset) {
        if (preferences.haptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        vm.toggle(item)
    }
    fun deletePad(pad: SoundPad) {
        vm.removeWithUndo(pad) {
            snackbar.showSnackbar("Botão excluído", actionLabel = "Desfazer", duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed
        }
    }
    BackHandler(locked || settings || searching || arranging || page != Page.MESA || editId != null) {
        when {
            editId != null -> { vm.engine.stopAll(); editId = null }
            locked -> vm.toggleLock()
            settings -> settings = false
            searching -> { searching = false; query = "" }
            arranging -> arranging = false
            else -> navigate(Page.MESA)
        }
    }
    if (editor != null) {
        AudioEditor(item = editor, vm = vm, onBack = { vm.engine.stopAll(); editId = null },
            onSave = { vm.engine.stopAll(); vm.save(it, editor.asset.durationMs); editId = null },
            onDuplicate = { vm.engine.stopAll(); vm.duplicate(editor.pad); editId = null },
            onDelete = { vm.engine.stopAll(); deletePad(editor.pad); editId = null })
        return
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 52.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(if (locked) "Apresentação" else if (settings) "Ajustes" else if (page == Page.MESA) "Mesa de Som" else page.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        if (locked) Text(selected?.name.orEmpty() + " · " + output, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (locked) TextButton(onClick = vm::toggleLock) { Text("Sair") }
                    else if (settings) IconButton(onClick = { settings = false }) { Icon(Icons.Rounded.Close, "Fechar ajustes") }
                    else {
                        if (page != Page.BOARDS) IconButton(onClick = { searching = !searching; if (!searching) query = "" }) { FlatSoundIcon("#search", LocalContentColor.current, Modifier.size(24.dp), "Pesquisar") }
                        IconButton(onClick = { settings = true }) { FlatSoundIcon("#settings", LocalContentColor.current, Modifier.size(24.dp), "Ajustes") }
                    }
                }
                if (!locked && !settings && searching) OutlinedTextField(query, { query = it }, placeholder = { Text("Pesquisar sons") },
                    leadingIcon = { FlatSoundIcon("#search", LocalContentColor.current, Modifier.size(24.dp)) }, trailingIcon = { IconButton(onClick = { query = ""; searching = false }) { Icon(Icons.Rounded.Close, "Limpar pesquisa") } },
                    singleLine = true, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth())
                if (download.running) {
                    TextButton(onClick = { downloadDialog = true }) { Text("Download em andamento · ${download.index}/${download.total}") }
                    if (download.progress != null) LinearProgressIndicator(progress = { download.progress ?: 0f }, modifier = Modifier.fillMaxWidth())
                    else LinearProgressIndicator(Modifier.fillMaxWidth())
                } else if (busy) { LinearProgressIndicator(Modifier.fillMaxWidth()); Text("Importando áudios…", style = MaterialTheme.typography.labelSmall) }
            }
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).navigationBarsPadding().padding(bottom = 4.dp)) {
                PlaybackBar(pads, playing, master, vm, locked, onMixer = { mixer = true })
                if (!locked && !settings) NavigationBar(containerColor = MaterialTheme.colorScheme.surface, windowInsets = WindowInsets(0,0,0,0)) {
                    Page.entries.forEach { item -> NavigationBarItem(selected = page == item, onClick = { navigate(item) }, icon = { FlatSoundIcon(item.icon, LocalContentColor.current, Modifier.size(24.dp)) }, label = { Text(item.title) }) }
                }
            }
        }
    ) { inset ->
        val content = Modifier.fillMaxSize().padding(inset)
        when {
            settings && !locked -> SettingsPage(preferences, vm::updatePreferences, content)
            locked || page == Page.MESA -> {
                val visible = pads.filter { locked || query.isBlank() || it.pad.name.contains(query, true) }
                Column(content) {
                    if (!locked) {
                        Surface(onClick = { chooseBoard = true }, enabled = !busy, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                FlatSoundIcon("#boards", MaterialTheme.colorScheme.primary, Modifier.size(24.dp))
                                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                    Text(selected?.name ?: "Minha mesa", fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${pads.size} sons", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Rounded.KeyboardArrowDown, "Escolher painel")
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = importFiles, enabled = selected != null && !busy, modifier = Modifier.weight(1f)) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("Importar") }
                            OutlinedButton(onClick = { arranging = !arranging; searching = false; query = "" }, enabled = pads.isNotEmpty()) { Text(if (arranging) "Concluir" else "Organizar") }
                            IconButton(onClick = { arranging = false; searching = false; query = ""; vm.toggleLock() }, enabled = !busy) { Icon(Icons.Rounded.Check, "Modo apresentação") }
                        }
                        if (arranging) Text("Segure e arraste a alça para mover. Use o menu do botão para ajuste fino.", Modifier.padding(horizontal = 20.dp, vertical = 5.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (visible.isEmpty()) EmptyMessage(if (pads.isEmpty()) "Sua mesa está vazia" else "Nenhum som encontrado", if (pads.isEmpty()) "Importe músicas e efeitos para começar." else "Tente outro termo.", Modifier.weight(1f))
                    else {
                        val cells = if (preferences.columns in 2..4) GridCells.Fixed(preferences.columns) else GridCells.Adaptive(if (locked) 110.dp else 104.dp)
                        LazyVerticalGrid(columns = cells, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(true, false).forEach { overlay ->
                                val group = visible.filter { it.pad.overlay == overlay }
                                if (group.isNotEmpty()) {
                                    item(key = "group-$overlay", span = { GridItemSpan(maxLineSpan) }) {
                                        Text(if (overlay) "Efeitos" else "Músicas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 4.dp))
                                    }
                                    items(group, key = { it.pad.id }) { item ->
                                        SoundTile(item, playing[item.pad.id], locked, arranging,
                                            onPlay = { if (!arranging) trigger(item) },
                                            onMenu = { contextPad = item },
                                            onMove = { delta -> vm.move(item.pad.id, delta) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
            page == Page.LIBRARY -> {
                val filtered = assets.filter { query.isBlank() || it.name.contains(query, true) }
                Column(content.padding(horizontal = 20.dp)) {
                    Button(onClick = importFiles, enabled = selected != null && !busy, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Importar áudios") }
                    Text("Adicionar à mesa: ${selected?.name.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
                    if (filtered.isEmpty()) EmptyMessage("Nenhum áudio", "Os arquivos importados aparecerão aqui.", Modifier.weight(1f))
                    else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { it.id }) { asset ->
                            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.primary)
                                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                        Text(asset.name, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                                        Text("${shortTime(asset.durationMs)} · ${String.format(Locale("pt","BR"), "%.1f", asset.sizeBytes / 1048576.0)} MB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { vm.addExisting(asset) }, enabled = selected != null && !busy) { Icon(Icons.Rounded.Add, "Adicionar à mesa") }
                                    IconButton(onClick = { deleteAsset = asset }, enabled = !busy) { Icon(Icons.Rounded.Delete, "Excluir arquivo") }
                                }
                            }
                        }
                    }
                }
            }
            else -> Column(content.padding(horizontal = 20.dp)) {
                Button(onClick = { renameBoard = null; boardDialog = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Novo painel") }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(boards, key = { it.id }) { board ->
                        Surface(onClick = { vm.select(board.id); navigate(Page.MESA) }, enabled = !busy, color = if (active == board.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                FlatSoundIcon("#boards", LocalContentColor.current, Modifier.size(24.dp))
                                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(board.name, fontWeight = FontWeight.Medium); if (active == board.id) Text("Painel atual", style = MaterialTheme.typography.labelSmall) }
                                IconButton(onClick = { renameBoard = board; boardDialog = true }, enabled = !busy) { Icon(Icons.Rounded.Edit, "Renomear painel") }
                                IconButton(onClick = { deleteBoard = board }, enabled = !busy) { Icon(Icons.Rounded.Delete, "Excluir painel") }
                            }
                        }
                    }
                }
            }
        }
    }
    if (importSheet && !locked) ModalBottomSheet(onDismissRequest = { importSheet = false }) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text("Adicionar áudio", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 12.dp))
            ListItem(headlineContent = { Text("Do dispositivo") }, supportingContent = { Text("MP3, WAV, M4A, FLAC e outros") },
                leadingContent = { Icon(Icons.Rounded.List, null) }, modifier = Modifier.clickable {
                    importSheet = false
                    picker.launch(arrayOf("audio/*"))
                })
            ListItem(headlineContent = { Text("Por link do YouTube") }, supportingContent = { Text("Baixar e converter conteúdo autorizado") },
                leadingContent = { Icon(Icons.Rounded.PlayArrow, null) }, modifier = Modifier.clickable {
                    importSheet = false
                    downloadDialog = true
                })
            ListItem(headlineContent = { Text("Efeitos sonoros") }, supportingContent = { Text("18 efeitos integrados · disponíveis offline") },
                leadingContent = { FlatSoundIcon("@drum", MaterialTheme.colorScheme.primary) }, modifier = Modifier.clickable {
                    importSheet = false
                    builtInSheet = true
                })
        }
    }
    if (builtInSheet && !locked) BuiltInEffectsSheet(onClose = { builtInSheet = false }, enabled = !busy && selected != null, onAdd = { effects -> builtInSheet = false; vm.addBuiltInEffects(effects) })
    if (downloadDialog && !locked) DownloadDialog(vm, downloadText, { downloadText = it }, selected?.name.orEmpty(), selected != null && !busy, { downloadDialog = false })
    if (sharedFiles.isNotEmpty() && !locked && !busy && selected != null && !downloadDialog && editId == null) {
        AlertDialog(onDismissRequest = vm::clearSharedFiles, title = { Text("Importar arquivos compartilhados?") },
            text = { Text("${sharedFiles.size} áudio(s) serão adicionados a ${selected.name}.") },
            confirmButton = { TextButton(onClick = { val files = sharedFiles; vm.clearSharedFiles(); vm.importFiles(files) }) { Text("Importar") } },
            dismissButton = { TextButton(onClick = vm::clearSharedFiles) { Text("Cancelar") } })
    }
    if (chooseBoard) ModalBottomSheet(onDismissRequest = { chooseBoard = false }) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text("Escolher painel", style = MaterialTheme.typography.titleLarge)
            boards.forEach { board -> ListItem(headlineContent = { Text(board.name) }, leadingContent = { FlatSoundIcon("#boards", LocalContentColor.current, Modifier.size(24.dp)) }, trailingContent = { if (active == board.id) Icon(Icons.Rounded.Check, "Selecionado") }, modifier = Modifier.clickable { vm.select(board.id); chooseBoard = false }) }
            TextButton(onClick = { chooseBoard = false; renameBoard = null; boardDialog = true }) { Text("Criar painel") }
        }
    }
    contextPad?.let { item ->
        ModalBottomSheet(onDismissRequest = { contextPad = null }) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
                Text(item.pad.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 12.dp))
                ListItem(headlineContent = { Text("Editar áudio") }, leadingContent = { Icon(Icons.Rounded.Edit, null) }, modifier = Modifier.clickable { editId = item.pad.id; contextPad = null })
                ListItem(headlineContent = { Text("Duplicar botão") }, leadingContent = { Icon(Icons.Rounded.Add, null) }, modifier = Modifier.clickable { vm.duplicate(item.pad); contextPad = null })
                ListItem(headlineContent = { Text("Mover para trás") }, leadingContent = { Icon(Icons.Rounded.KeyboardArrowUp, null) }, modifier = Modifier.clickable { vm.move(item.pad.id, -1); contextPad = null })
                ListItem(headlineContent = { Text("Mover para frente") }, leadingContent = { Icon(Icons.Rounded.KeyboardArrowDown, null) }, modifier = Modifier.clickable { vm.move(item.pad.id, 1); contextPad = null })
                ListItem(headlineContent = { Text("Excluir botão", color = MaterialTheme.colorScheme.error) }, leadingContent = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) }, modifier = Modifier.clickable { contextPad = null; deletePad(item.pad) })
            }
        }
    }
    if (boardDialog) NameDialog(if (renameBoard == null) "Novo painel" else "Renomear painel", renameBoard?.name.orEmpty(), { boardDialog = false }) {
        val board = renameBoard
        if (board == null) { vm.createBoard(it); navigate(Page.MESA) } else vm.renameBoard(board, it)
        boardDialog = false
    }
    deleteBoard?.let { board -> AlertDialog(onDismissRequest = { deleteBoard = null }, title = { Text("Excluir painel?") }, text = { Text("Os botões serão removidos, mas os arquivos continuarão na biblioteca.") }, confirmButton = { TextButton(onClick = { vm.deleteBoard(board); deleteBoard = null }) { Text("Excluir") } }, dismissButton = { TextButton(onClick = { deleteBoard = null }) { Text("Cancelar") } }) }
    deleteAsset?.let { asset -> AlertDialog(onDismissRequest = { deleteAsset = null }, title = { Text("Excluir arquivo?") }, text = { Text(asset.name) }, confirmButton = { TextButton(onClick = { vm.removeAsset(asset); deleteAsset = null }) { Text("Excluir") } }, dismissButton = { TextButton(onClick = { deleteAsset = null }) { Text("Cancelar") } }) }
    if (mixer) ModalBottomSheet(onDismissRequest = { mixer = false }) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text("Mixer", style = MaterialTheme.typography.titleLarge)
            Text("Volume dos sons em execução", style = MaterialTheme.typography.bodySmall)
            Text(output, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            if (playing.isEmpty()) Text("Nenhum som em execução", Modifier.padding(vertical = 20.dp))
            playing.forEach { (id, state) ->
                val pad = pads.firstOrNull { it.pad.id == id }?.pad
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(pad?.name ?: "Áudio", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = { vm.engine.pauseOrResume(id) }) { Text(if (state.paused) "Retomar" else "Pausar") }
                    IconButton(onClick = { vm.engine.stop(id) }) { Icon(Icons.Rounded.Close, "Parar áudio") }
                }
                Slider(value = state.volume, onValueChange = { vm.engine.setChannelVolume(id, it) })
                HorizontalDivider()
            }
            TextButton(onClick = { vm.engine.stopAll() }) { Text("Parar todos", color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable private fun EmptyMessage(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(52.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable private fun SoundTile(item: PadWithAsset, playing: AudioEngine.Playing?, locked: Boolean, arranging: Boolean, onPlay: () -> Unit, onMenu: () -> Unit, onMove: (Int) -> Unit) {
    val pad = item.pad
    val palette = MaterialTheme.colorScheme
    val tint = Color(pad.color)
    val tileColor by animateColorAsState(if (playing != null) palette.primaryContainer else palette.surfaceContainer, animationSpec = tween(140), label = "padColor")
    val currentMove by rememberUpdatedState(onMove)
    Surface(shape = MaterialTheme.shapes.large, color = tileColor,
        border = if (playing != null) BorderStroke(2.dp, palette.primary) else null,
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onPlay, onLongClick = if (locked) null else onMenu)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // All tiles reserve the same header, two text lines, duration and
            // progress slot. Narrow 4-column layouts use a compact header.
            val compact = maxWidth < 100.dp
            val inset = if (compact) 6.dp else 8.dp
            Column(Modifier.fillMaxWidth().padding(inset), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    SoundIconBadge(
                        if (playing != null && !playing.paused) palette.primary else tint,
                        Modifier.size(if (compact) 34.dp else 40.dp)
                    ) { foreground ->
                        if (playing != null && !playing.paused) Icon(Icons.Rounded.Close, "Parar", modifier = Modifier.size(28.dp), tint = foreground)
                        else if (pad.emoji.startsWith("@")) FlatSoundIcon(pad.emoji, foreground)
                        else if (pad.emoji != "♪" && pad.emoji.isNotBlank()) Text(pad.emoji, maxLines = 1, overflow = TextOverflow.Clip)
                        else FlatSoundIcon(if (pad.overlay) "@hit" else "@music", foreground)
                    }
                    Spacer(Modifier.weight(1f))
                    val actionWidth = if (compact) 24.dp else 44.dp
                    if (!locked && arranging) {
                        Box(Modifier.width(actionWidth).fillMaxHeight().pointerInput(pad.id) {
                            var dx = 0f; var dy = 0f
                            detectDragGesturesAfterLongPress(onDragStart = { dx = 0f; dy = 0f }, onDragEnd = {
                                val d = if (kotlin.math.abs(dy) > kotlin.math.abs(dx)) dy else dx
                                if (kotlin.math.abs(d) > 20.dp.toPx()) currentMove(if (d > 0) 1 else -1)
                            }) { change, amount -> change.consume(); dx += amount.x; dy += amount.y }
                        }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Menu, "Alça de reorganização", Modifier.size(20.dp)) }
                    } else if (!locked) IconButton(onClick = onMenu, modifier = Modifier.width(actionWidth).fillMaxHeight()) {
                        Icon(Icons.Rounded.MoreVert, "Opções do botão", modifier = Modifier.size(20.dp))
                    }
                }
                Text(pad.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val duration = pad.endMs - pad.startMs
                val durationLabel = if (duration in 1L..999L) String.format(Locale("pt","BR"), "%.1f s", duration / 1000.0) else shortTime(duration)
                Text(when { playing == null -> durationLabel; playing.loading -> "Carregando…"; playing.paused -> "Pausado"; else -> shortTime(playing.positionMs) + " / " + shortTime(playing.durationMs) },
                    style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.fillMaxWidth().height(4.dp)) {
                    if (playing != null) LinearProgressIndicator(progress = { (playing.positionMs.toFloat() / playing.durationMs.coerceAtLeast(1)).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable private fun PlaybackBar(pads: List<PadWithAsset>, playing: Map<String, AudioEngine.Playing>, master: Float, vm: MesaViewModel, locked: Boolean, onMixer: () -> Unit) {
    val current = pads.firstOrNull { !it.pad.overlay && playing.containsKey(it.pad.id) } ?: pads.firstOrNull { playing.containsKey(it.pad.id) }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            if (current != null) {
                val state = playing[current.pad.id]
                if (state != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable(onClick = onMixer).padding(vertical = 8.dp)) {
                            Text(current.pad.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                            Text(if (state.paused) "Pausado" else if (state.loading) "Carregando…" else "Reproduzindo · ${playing.size} ativo(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { vm.engine.pauseOrResume(current.pad.id) }) { Text(if (state.paused) "Retomar" else "Pausar") }
                        IconButton(onClick = { vm.engine.stop(current.pad.id) }) { Icon(Icons.Rounded.Close, "Parar áudio") }
                    }
                    LinearProgressIndicator(progress = { (state.positionMs.toFloat()/state.durationMs.coerceAtLeast(1)).coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth())
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${(master*100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(master, vm::setMaster, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                if (playing.isNotEmpty() && !locked) IconButton(onClick = onMixer) { FlatSoundIcon("#settings", LocalContentColor.current, Modifier.size(24.dp), "Mixer") }
                FilledTonalButton(onClick = vm.engine::stopAll, colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)) { Text("■ Parar") }
            }
        }
    }
}

@Composable private fun NameDialog(title: String, initial: String, dismiss: () -> Unit, confirm: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = dismiss, title = { Text(title) }, text = { OutlinedTextField(name, { name = it.take(80) }, label = { Text("Nome") }, singleLine = true) }, confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { confirm(name) }) { Text("Salvar") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
}

@Composable private fun SettingsPage(prefs: UiPreferences, update: (UiPreferences) -> Unit, modifier: Modifier) {
    var advanced by rememberSaveable { mutableStateOf(false) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tudo pronto para usar. Personalize apenas se quiser.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Aparência", style = MaterialTheme.typography.titleMedium)
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(12.dp)) {
                listOf("light" to "Claro (padrão)", "dark" to "Escuro", "system" to "Automático").forEach { (value, title) ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { update(prefs.copy(theme = value)) }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(prefs.theme == value, onClick = null, modifier = Modifier.padding(end = 12.dp))
                        Text(title)
                    }
                }
                if (advanced && android.os.Build.VERSION.SDK_INT >= 31) {
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text("Cores do sistema (Material You)", Modifier.weight(1f)); Switch(prefs.dynamic, { update(prefs.copy(dynamic = it)) }) }
                }
            }
        }
        AccentSettings(prefs, update)
        TextButton(onClick = { advanced = !advanced }, modifier = Modifier.fillMaxWidth()) { Text(if (advanced) "Ocultar opções avançadas" else "Opções avançadas") }
        if (advanced) {
        Text("Mesa", style = MaterialTheme.typography.titleMedium)
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(12.dp)) {
                Text("Colunas")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0,2,3,4).forEach { number -> FilterChip(selected = prefs.columns == number, onClick = { update(prefs.copy(columns = number)) }, label = { Text(if (number == 0) "Auto" else number.toString()) }) }
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Feedback tátil", Modifier.weight(1f)); Switch(prefs.haptic, { update(prefs.copy(haptic = it)) }) }
            }
        }
        TextButton(onClick = { update(UiPreferences()); advanced = false }, modifier = Modifier.fillMaxWidth()) { Text("Restaurar preferências padrão") }
        }
        Text("Mesa de Som · 0.3.8", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
