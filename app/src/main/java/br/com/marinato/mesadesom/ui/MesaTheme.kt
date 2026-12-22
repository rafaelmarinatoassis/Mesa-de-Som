package br.com.marinato.mesadesom.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

const val DEFAULT_ACCENT = 0xFF4285F4L
data class UiPreferences(val theme: String = "light", val dynamic: Boolean = false, val columns: Int = 0, val haptic: Boolean = true, val accent: Long = DEFAULT_ACCENT)

private fun contrast(a: Color, b: Color): Float {
    val x = a.luminance()
    val y = b.luminance()
    return (maxOf(x, y) + .05f) / (minOf(x, y) + .05f)
}

internal fun readableOn(background: Color): Color =
    if (contrast(Color.Black, background) >= contrast(Color.White, background)) Color.Black else Color.White

private fun accessibleAccent(seed: Color, surface: Color, dark: Boolean): Color {
    // Keep the selected hue and adapt its tone when necessary for text contrast.
    val target = if (dark) Color.White else Color.Black
    for (step in 0..100) {
        val candidate = lerp(seed, target, step / 100f)
        if (contrast(candidate, surface) >= 4.5f) return candidate
    }
    return target
}


private val Light = lightColorScheme(
    primary = Color(0xFF326BCB), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF), onPrimaryContainer = Color(0xFF132E58),
    background = Color(0xFFFFFFFF), onBackground = Color(0xFF191C20),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFE9EDF0), onSurfaceVariant = Color(0xFF515960),
    surfaceContainer = Color(0xFFF0F2F5), surfaceContainerHigh = Color(0xFFE7EBEF),
    outline = Color(0xFF79828A), outlineVariant = Color(0xFFCFD5D9)
)
private val Dark = darkColorScheme(
    primary = Color(0xFFA8C7FA), onPrimary = Color(0xFF142E56),
    primaryContainer = Color(0xFF25416B), onPrimaryContainer = Color(0xFFDCE8FF),
    background = Color(0xFF101214), onBackground = Color(0xFFF1F3F5),
    surface = Color(0xFF171A1D), onSurface = Color(0xFFF1F3F5),
    surfaceVariant = Color(0xFF292E32), onSurfaceVariant = Color(0xFFB8BFC5),
    surfaceContainer = Color(0xFF202428), surfaceContainerHigh = Color(0xFF2A2F34),
    outline = Color(0xFF8B969D), outlineVariant = Color(0xFF3A4248)
)

@Composable fun MesaTheme(preferences: UiPreferences, content: @Composable () -> Unit) {
    val dark = when (preferences.theme) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    val context = LocalContext.current
    val scheme = if (preferences.dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        val base = if (dark) Dark else Light
        val seed = Color(preferences.accent.toInt() or 0xFF000000.toInt())
        val primary = accessibleAccent(seed, base.surfaceContainer, dark)
        val container = lerp(base.surface, seed, if (dark) .25f else .14f)
        val secondary = accessibleAccent(lerp(seed, if (dark) Color.White else Color.Gray, .35f), base.surfaceContainer, dark)
        base.copy(
            primary = primary,
            onPrimary = readableOn(primary),
            primaryContainer = container,
            onPrimaryContainer = readableOn(container),
            secondary = secondary,
            onSecondary = readableOn(secondary),
            secondaryContainer = container,
            onSecondaryContainer = readableOn(container),
            tertiary = secondary,
            onTertiary = readableOn(secondary),
            tertiaryContainer = container,
            onTertiaryContainer = readableOn(container),
            surfaceTint = primary,
            inversePrimary = accessibleAccent(seed, base.inverseSurface, !dark)
        )
    }
    MaterialTheme(colorScheme = scheme, shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp), extraLarge = RoundedCornerShape(28.dp)
    ), content = content)
}
