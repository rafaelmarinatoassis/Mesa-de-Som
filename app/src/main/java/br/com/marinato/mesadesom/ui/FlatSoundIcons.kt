package br.com.marinato.mesadesom.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.marinato.mesadesom.audio.StarterEffect

// Original 24 x 24 outline glyphs; no third-party icon pack or emoji font required.
private val paths = mapOf(
    "@music" to "M9 18V5L20 3V16 M9 18C9 20 7 21 5 21S2 20 2 18 4 15 6 15 9 16 9 18 M20 16C20 18 18 19 16 19S13 18 13 16 15 13 17 13 20 14 20 16 M9 9L20 7",
    "@clap" to "M7 13L5 9Q4 7 6 7L9 11V4Q9 2 11 3V10 M11 10V3Q13 1 14 4V10 M14 10V5Q16 3 17 6V13L19 10Q21 9 21 12L19 17Q17 22 12 22Q7 22 4 16L3 14Q2 12 4 12L7 15 M3 4L4 2 M19 4L21 2",
    "@laugh" to "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12 M6 10Q8 7 10 10 M14 10Q16 7 18 10 M7 14H17Q16 18 12 18Q8 18 7 14Z",
    "@drum" to "M3 11Q3 8 12 8Q21 8 21 11V18Q21 21 12 21Q3 21 3 18Z M3 11Q3 14 12 14Q21 14 21 11 M5 14L9 20L13 14L17 20L20 14 M5 2L15 7 M19 2L9 7",
    "@crick" to "M5 12Q5 8 11 8Q15 8 16 12L19 15H8Q5 15 5 12 M16 10L20 7L22 9 M4 14L2 18 M10 15L8 20H14 M13 8L11 3 M16 5L18 3 M3 7L2 5",
    "@win" to "M7 3H17V9Q17 14 12 15Q7 14 7 9Z M7 5H3V8Q3 12 8 12 M17 5H21V8Q21 12 16 12 M12 15V20 M7 21H17",
    "@fail" to "M3 7L8 9L18 3V21L8 15L3 17Z M8 9V15 M21 9V15 M5 20L7 22",
    "@wrong" to "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12 M8 8L16 16 M16 8L8 16",
    "@right" to "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12 M7 12L10 15L17 8",
    "@hit" to "M12 2L14 9L21 5L17 11L23 13L16 15L18 22L12 17L7 22L8 15L2 12L8 10L4 5L10 8Z",
    "@susp" to "M2 13H5L8 7L12 18L16 4L19 13H22 M3 21H21",
    "@bell" to "M5 17H19L17 14V9Q17 4 12 4Q7 4 7 9V14Z M10 20Q12 23 14 20 M12 2V4 M3 7L5 5 M21 7L19 5",
    "@party" to "M3 21L7 8L16 17Z M7 8L16 17 M9 5L12 2 M15 8L20 3 M19 12L22 10 M14 3L15 5 M21 6L22 7",
    "@scrat" to "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12 M15 12A3 3 0 1 1 9 12A3 3 0 1 1 15 12 M5 12Q5 6 11 5 M19 12Q19 18 13 19",
    "@quiet" to "M3 9H7L12 5V19L7 15H3Z M16 9L21 15 M21 9L16 15",
    "@count" to "M22 13A10 10 0 1 1 2 13A10 10 0 1 1 22 13 M12 7V13L16 15 M9 1H15",
    "@joke" to "M3 13Q3 10 12 10Q21 10 21 13V19Q21 22 12 22Q3 22 3 19Z M3 13Q3 16 12 16Q21 16 21 13 M4 3L14 9 M20 3L10 9 M13 2V5 M17 2L16 5",
    "@sweep" to "M3 6H13Q17 6 17 10Q17 14 13 14H4 M14 3L18 6L14 9 M3 18H19 M16 15L20 18L16 21",
    "@horn" to "M3 10H7L17 4V20L7 14H3Z M7 10V14 M19 9L22 7 M19 12H22 M19 15L22 17"
)

@Composable
internal fun FlatSoundIcon(key: String, tint: Color, modifier: Modifier = Modifier.size(27.dp)) {
    val path = remember(key) { PathParser().parsePathString(paths[key] ?: paths.getValue("@music")).toPath() }
    Canvas(modifier) {
        val s = size.minDimension / 24f
        scale(s, s, pivot = Offset.Zero) {
            drawPath(path, tint, style = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun FlatIconPicker(current: String, select: (String) -> Unit) {
    val choices = listOf("@music" to "Música") + StarterEffect.entries.map { it.key to it.title }
    Text("Ícone do botão", style = MaterialTheme.typography.titleSmall)
    choices.chunked(5).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { (key, label) ->
                val selected = current == key || (current == "♪" && key == "@music")
                Box(
                    Modifier.weight(1f).height(48.dp)
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
                        .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, MaterialTheme.shapes.medium)
                        .clickable { select(key) }.semantics { contentDescription = label + if (selected) ", selecionado" else "" },
                    contentAlignment = Alignment.Center
                ) { FlatSoundIcon(key, MaterialTheme.colorScheme.primary) }
            }
            repeat(5-row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BuiltInEffectsSheet(onClose: () -> Unit, enabled: Boolean, onAdd: (List<StarterEffect>) -> Unit) {
    var chosen by remember { mutableStateOf(setOf<StarterEffect>()) }
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 12.dp)) {
            Text("Efeitos sonoros", style = MaterialTheme.typography.headlineSmall)
            Text("Sons integrados e disponíveis offline.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${chosen.size} selecionado(s)", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = { chosen = if (chosen.size == StarterEffect.entries.size) emptySet() else StarterEffect.entries.toSet() }) { Text(if (chosen.size == StarterEffect.entries.size) "Desmarcar todos" else "Selecionar todos") }
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                items(StarterEffect.entries, key = { it.key }) { effect ->
                    fun toggle() { chosen = if (effect in chosen) chosen-effect else chosen+effect }
                    ListItem(
                        headlineContent = { Text(effect.title) },
                        supportingContent = { Text(String.format(java.util.Locale("pt","BR"), "%.1f s", effect.durationMs / 1000.0)) },
                        leadingContent = { FlatSoundIcon(effect.key, Color(effect.color)) },
                        trailingContent = { Checkbox(checked = effect in chosen, onCheckedChange = { toggle() }) },
                        modifier = Modifier.clickable { toggle() }
                    )
                }
            }
            Button(onClick = { onAdd(StarterEffect.entries.filter { it in chosen }) }, enabled = enabled && chosen.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Adicionar à mesa") }
        }
    }
}
