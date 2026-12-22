package br.com.marinato.mesadesom.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

data class UiPreferences(val theme: String = "system", val dynamic: Boolean = false, val columns: Int = 0, val haptic: Boolean = true)

private val Light = lightColorScheme(
    primary = Color(0xFF23694B), onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F3E3), onPrimaryContainer = Color(0xFF123B2A),
    background = Color(0xFFF7F8FA), onBackground = Color(0xFF191C20),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFE9EDF0), onSurfaceVariant = Color(0xFF515960),
    surfaceContainer = Color(0xFFF0F2F5), surfaceContainerHigh = Color(0xFFE7EBEF),
    outline = Color(0xFF79828A), outlineVariant = Color(0xFFCFD5D9)
)
private val Dark = darkColorScheme(
    primary = Color(0xFF8CE3B0), onPrimary = Color(0xFF123B2A),
    primaryContainer = Color(0xFF203D30), onPrimaryContainer = Color(0xFFC2F2D4),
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
    } else if (dark) Dark else Light
    MaterialTheme(colorScheme = scheme, shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp), extraLarge = RoundedCornerShape(28.dp)
    ), content = content)
}
