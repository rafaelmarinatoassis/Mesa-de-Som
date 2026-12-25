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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.marinato.mesadesom.audio.StarterEffect

// Original 24 x 24 outline glyphs; no third-party icon pack or emoji font required.
internal val roundedIconPaths = mapOf(
    "@music" to "M9 18V5L20 3V16 M9 18C9 20 7 21 5 21S2 20 2 18 4 15 6 15 9 16 9 18 M20 16C20 18 18 19 16 19S13 18 13 16 15 13 17 13 20 14 20 16 M9 9L20 7",
    "@clap" to "M11 19C8 21 5 19 4 16L2.5 13Q2 11 4 11L7 14L5 8Q4.5 6 6 6Q7 6 8 8L10 12L9 5Q9 3 11 4L13 11L14 8Q15 6 16 8L16 13 M13 19Q16 22 19 19L22 13Q22.5 11 21 11L19 13L20 8Q20 6 18.5 7L16 11 M3 4L2 2 M12 2V1 M20 4L22 2",
    "@laugh" to "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12 M6 10Q8 7 10 10 M14 10Q16 7 18 10 M7 14H17Q16 18 12 18Q8 18 7 14Z",
    "@drum" to "M3 11C3 8 21 8 21 11C21 14 3 14 3 11Z M3 11V18C3 22 21 22 21 18V11 M5 14L9 20L13 14L17 20L19 14 M5 3L15 8 M19 3L9 8",
    "@crick" to "M5 13Q7 9 12 10L16 12L12 15H5Q2 15 5 13 M16 12Q15 8 18 7Q21 7 21 10Q21 12 18 12Z M17 7L15 3 M20 7L22 4 M6 15L3 20 M12 14L8 19H14 M16 14L20 19 M7 11L11 8",
    "@win" to "M7 3H17V9Q17 14 12 15Q7 14 7 9Z M7 5H3V8Q3 12 8 12 M17 5H21V8Q21 12 16 12 M12 15V20 M7 21H17",
    "@fail" to "M3 9H7L17 4V20L7 15H3Z M7 9V15 M20 9V15 M4 19L7 21",
    "@wrong" to "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12 M8 8L16 16 M16 8L8 16",
    "@right" to "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12 M7 12L10 15L17 8",
    "@hit" to "M12 2L14 8L20 5L17 11L22 14L15.5 15L17 22L12 18L7 22L8.5 15L2 13L8 10L5 4L10 8Z",
    "@susp" to "M2 13H5L8 7L12 18L16 4L19 13H22 M3 21H21",
    "@bell" to "M5 17H19L17 14V9Q17 4 12 4Q7 4 7 9V14Z M10 20Q12 23 14 20 M12 2V4 M3 7L5 5 M21 7L19 5",
    "@party" to "M3 21L7 8L16 17Z M7 8L16 17 M9 5L12 2 M15 8L20 3 M19 12L22 10 M14 3L15 5 M21 6L22 7",
    "@scrat" to "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12 M15 12A3 3 0 1 1 9 12A3 3 0 1 1 15 12 M5 12Q5 6 11 5 M19 12Q19 18 13 19",
    "@quiet" to "M3 9H7L12 5V19L7 15H3Z M16 9L21 15 M21 9L16 15",
    "@count" to "M22 13A10 10 0 1 1 2 13A10 10 0 1 1 22 13 M12 7V13L16 15 M9 1H15",
    "@joke" to "M3 12C3 9 21 9 21 12C21 15 3 15 3 12Z M3 12V18C3 22 21 22 21 18V12 M5 14L9 20L13 15 M4 3L14 9 M20 3L10 9 M15 2V4",
    "@sweep" to "M3 6H13Q17 6 17 10Q17 14 13 14H4 M14 3L18 6L14 9 M3 18H19 M16 15L20 18L16 21",
    "@horn" to "M3 10H7L16 4V20L7 14H3Z M7 10V14 M19 8L22 6 M19 12H22 M19 16L22 18" ,
    "#home" to "M3 10L12 3L21 10V20Q21 21 20 21H15V15H9V21H4Q3 21 3 20Z",
    "#library" to "M13 4H5Q3 4 3 6V19Q3 21 5 21H10 M3 9H13 M15 18V8L22 6V16 M15 18C15 20 10 21 10 18C10 16 15 15 15 18 M22 16C22 18 17 19 17 16C17 14 22 13 22 16",
    "#boards" to "M4 3H9Q10 3 10 4V9Q10 10 9 10H4Q3 10 3 9V4Q3 3 4 3Z M15 3H20Q21 3 21 4V9Q21 10 20 10H15Q14 10 14 9V4Q14 3 15 3Z M4 14H9Q10 14 10 15V20Q10 21 9 21H4Q3 21 3 20V15Q3 14 4 14Z M15 14H20Q21 14 21 15V20Q21 21 20 21H15Q14 21 14 20V15Q14 14 15 14Z",
    "#search" to "M16 10A6 6 0 1 1 4 10A6 6 0 1 1 16 10 M15 15L21 21",
    "#settings" to "M9 3H15L16 6L19 6L22 11L20 13L20 16L17 20L14 19L12 22L9 20L6 20L3 16L4 13L2 11L5 6L8 6Z M16 12A4 4 0 1 1 8 12A4 4 0 1 1 16 12"
)

@Composable
internal fun FlatSoundIcon(
    key: String,
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp),
    description: String? = null
) {
    val path = remember(key) {
        PathParser().parsePathString(roundedIconPaths[key] ?: roundedIconPaths.getValue("@music")).toPath()
    }
    val bounds = remember(path) { path.getBounds() }
    Canvas(if (description == null) modifier else modifier.semantics { contentDescription = description }) {
        // Fit the actual geometry, not the nominal SVG viewport. Center every
        // symbol and keep the same 2dp stroke regardless of the path's bounds.
        val stroke = 2.dp.toPx()
        val fit = (size.minDimension - 2 * stroke).coerceAtLeast(1f) /
            maxOf(bounds.width, bounds.height).coerceAtLeast(1f)
        translate(size.width / 2f, size.height / 2f) {
            scale(fit, fit, pivot = Offset.Zero) {
                translate(-bounds.center.x, -bounds.center.y) {
                    drawPath(path, tint, style = Stroke(width = stroke / fit, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}

@Composable
internal fun SoundIconBadge(
    tint: Color,
    modifier: Modifier = Modifier.size(40.dp),
    content: @Composable (Color) -> Unit
) {
    val surface = MaterialTheme.colorScheme.surface
    val dark = surface.luminance() < .35f
    val background = lerp(surface, tint, if (dark) .23f else .14f)
    // Preserve the hue chosen by the user and ensure the glyph is legible
    // on its badge in both light and dark themes.
    val target = readableOn(background)
    val foreground = remember(tint, background, target) {
        (0..100).asSequence().map { lerp(tint, target, it / 100f) }.firstOrNull {
            val x = it.luminance()
            val y = background.luminance()
            (maxOf(x, y) + .05f) / (minOf(x, y) + .05f) >= 4.5f
        } ?: target
    }
    Box(modifier.background(background, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
        content(foreground)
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
                ) { SoundIconBadge(MaterialTheme.colorScheme.primary) { FlatSoundIcon(key, it) } }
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
                        leadingContent = { SoundIconBadge(Color(effect.color)) { FlatSoundIcon(effect.key, it) } },
                        trailingContent = { Checkbox(checked = effect in chosen, onCheckedChange = { toggle() }) },
                        modifier = Modifier.clickable { toggle() }
                    )
                }
            }
            Button(onClick = { onAdd(StarterEffect.entries.filter { it in chosen }) }, enabled = enabled && chosen.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Adicionar à mesa") }
        }
    }
}
