package br.com.marinato.mesadesom.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.util.Locale

private val presets = listOf(
    "Azul padrão" to DEFAULT_ACCENT,
    "Verde" to 0xFF34A853L,
    "Roxo" to 0xFF805AD5L,
    "Vermelho" to 0xFFEA4335L,
    "Âmbar" to 0xFFFBBC05L,
    "Grafite" to 0xFF5F6368L
)

private fun hex(value: Long): String = String.format(Locale.ROOT, "%06X", value and 0xFFFFFFL)
private fun parseHex(text: String): Long? {
    val clean = text.trim().removePrefix("#")
    if (!clean.matches(Regex("[0-9A-Fa-f]{6}"))) return null
    return clean.toLong(16) or 0xFF000000L
}

@Composable
internal fun AccentSettings(prefs: UiPreferences, update: (UiPreferences) -> Unit) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    Text("Cor principal", style = MaterialTheme.typography.titleMedium)
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                presets.forEach { (name, value) ->
                    val selected = !prefs.dynamic && prefs.accent == value
                    val color = Color(value.toInt())
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(color)
                            .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .clickable { update(prefs.copy(accent = value, dynamic = false)) }
                            .semantics { contentDescription = name + if (selected) ", selecionada" else "" },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) Icon(Icons.Rounded.Check, null, tint = readableOn(color))
                    }
                }
            }
            TextButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) { Text("Escolher outra cor") }
            if (prefs.dynamic) Text("Usando as cores do sistema.", style = MaterialTheme.typography.bodySmall)
        }
    }
    if (showPicker) CustomAccentDialog(prefs.accent, onDismiss = { showPicker = false }) { color ->
        update(prefs.copy(accent = color, dynamic = false))
        showPicker = false
    }
}

@Composable
private fun CustomAccentDialog(initial: Long, onDismiss: () -> Unit, onApply: (Long) -> Unit) {
    var code by rememberSaveable { mutableStateOf(hex(initial)) }
    val parsed = parseHex(code)
    val value = parsed ?: initial
    val color = Color(value.toInt())
    fun changeChannel(shift: Int, channel: Float) {
        val mask = 255L shl shift
        val next = (value and mask.inv()) or (channel.toInt().coerceIn(0,255).toLong() shl shift)
        code = hex(next)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cor personalizada") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().height(48.dp).clip(MaterialTheme.shapes.medium).background(color), contentAlignment = Alignment.Center) {
                    Text("#" + hex(value), color = readableOn(color))
                }
                listOf("Vermelho" to 16, "Verde" to 8, "Azul" to 0).forEach { (name, shift) ->
                    Text(name, style = MaterialTheme.typography.labelMedium)
                    Slider(value = ((value shr shift) and 255L).toFloat(), onValueChange = { changeChannel(shift,it) }, valueRange = 0f..255f)
                }
                OutlinedTextField(code, { code = it.take(7) }, singleLine = true, label = { Text("HEX (opcional)") }, isError = parsed == null, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(enabled = parsed != null, onClick = { parsed?.let(onApply) }) { Text("Aplicar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
