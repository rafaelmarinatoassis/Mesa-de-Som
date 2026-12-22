package br.com.marinato.mesadesom.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.marinato.mesadesom.download.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun DownloadDialog(vm: MesaViewModel, text: String, onText: (String) -> Unit, board: String, canStart: Boolean, onClose: () -> Unit) {
    val state by vm.download.collectAsStateWithLifecycle()
    var formatName by rememberSaveable { mutableStateOf("MP3") }
    val format = AudioFormat.valueOf(formatName)
    var quality by rememberSaveable { mutableIntStateOf(192) }
    var advanced by rememberSaveable { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val count = remember(text) { YouTubeLinks.extract(text).size }
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Importar por link", style = MaterialTheme.typography.headlineSmall)
            Text("Destino: ${board.ifBlank { "Escolha um painel" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(text, { onText(it.take(16000)) }, enabled = !state.running, label = { Text("Links do YouTube") }, placeholder = { Text("Cole um ou mais links") }, minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth(), trailingIcon = { TextButton(enabled = !state.running, onClick = { clipboard.getText()?.text?.let { onText(it.take(16000)) } }) { Text("Colar") } })
            Text("$count vídeo(s) identificado(s) · até 30 por lote", style = MaterialTheme.typography.labelSmall)
            if (!state.running) {
                TextButton(onClick = { advanced = !advanced }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (advanced) "Ocultar opções avançadas" else "Opções avançadas · ${format.label}" + if (format == AudioFormat.MP3) " · $quality kbps" else "")
                }
                if (advanced) {
                    Text("Formato", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioFormat.entries.forEach { value -> FilterChip(selected = format == value, onClick = { formatName = value.name }, label = { Text(value.label) }) }
                    }
                    if (format == AudioFormat.MP3) {
                        Text("Qualidade MP3", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(128,192,256,320).forEach { value -> FilterChip(selected = quality == value, onClick = { quality = value }, label = { Text(value.toString()) }) }
                        }
                        Text("kbps · converter não melhora a qualidade da fonte.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { formatName = "MP3"; quality = 192; advanced = false }) { Text("Usar padrão recomendado") }
                }
            }
            if (state.message.isNotBlank()) Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.message, style = MaterialTheme.typography.bodyMedium)
                    if (state.running) {
                        if (state.total > 0) Text("Arquivo ${state.index} de ${state.total}", style = MaterialTheme.typography.labelMedium)
                        val progress = state.progress
                        if (progress != null) { LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth()); Text("${(progress*100).toInt()}%") }
                        else LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            }
            if (state.running) {
                OutlinedButton(onClick = vm::cancelDownloads, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
                TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Voltar à mesa") }
            } else {
                Text("Ao baixar, você confirma que tem autorização da plataforma e do titular para este conteúdo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { vm.downloadLinks(text, format, quality) }, enabled = canStart && count > 0, modifier = Modifier.fillMaxWidth()) { Text("Baixar e importar") }
            }
            Text("Disponível offline após importar. Mantenha o app aberto durante o download.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
