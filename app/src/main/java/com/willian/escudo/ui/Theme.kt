package com.willian.escudo.ui

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.willian.escudo.data.Action
import com.willian.escudo.data.AppSettings

class Accent(
    val nome: String,
    val claroPrimaria: Color,
    val claroContainer: Color,
    val claroSobreContainer: Color,
    val escuroPrimaria: Color,
    val escuroContainer: Color,
    val escuroSobreContainer: Color
)

val Accents = listOf(
    Accent("Oceano", Color(0xFF0B6BCB), Color(0xFFD7E7FB), Color(0xFF052F5C), Color(0xFF8FBDF5), Color(0xFF16477C), Color(0xFFD7E7FB)),
    Accent("Esmeralda", Color(0xFF12805C), Color(0xFFD1F1E3), Color(0xFF07382A), Color(0xFF7FD6B3), Color(0xFF0F4D38), Color(0xFFD1F1E3)),
    Accent("Violeta", Color(0xFF6B4FD6), Color(0xFFE5DEFB), Color(0xFF2B1A6B), Color(0xFFBDAEF5), Color(0xFF3F2E85), Color(0xFFE5DEFB)),
    Accent("Rubi", Color(0xFFC2304F), Color(0xFFFADCE2), Color(0xFF5E0F22), Color(0xFFF2A0B0), Color(0xFF7A1C33), Color(0xFFFADCE2)),
    Accent("Âmbar", Color(0xFFB36B00), Color(0xFFFBE6C2), Color(0xFF4D2D00), Color(0xFFF0BD66), Color(0xFF6B4300), Color(0xFFFBE6C2)),
    Accent("Grafite", Color(0xFF3E4C5E), Color(0xFFDDE3EB), Color(0xFF1A222D), Color(0xFFB2BFD0), Color(0xFF2F3A49), Color(0xFFDDE3EB))
)

val Verde = Color(0xFF2E9E5B)
val Ambar = Color(0xFFD99A00)

fun Action.cor(cs: ColorScheme): Color = when (this) {
    Action.BLOCK -> cs.error
    Action.SILENCE -> Ambar
    Action.ALLOW -> Verde
}

private fun esquemaClaro(a: Accent): ColorScheme = lightColorScheme(
    primary = a.claroPrimaria,
    onPrimary = Color.White,
    primaryContainer = a.claroContainer,
    onPrimaryContainer = a.claroSobreContainer,
    secondary = a.claroPrimaria,
    onSecondary = Color.White,
    secondaryContainer = a.claroContainer,
    onSecondaryContainer = a.claroSobreContainer,
    tertiary = a.claroPrimaria,
    background = Color(0xFFF5F6F9),
    onBackground = Color(0xFF1B1E24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1E24),
    surfaceVariant = Color(0xFFE9ECF1),
    onSurfaceVariant = Color(0xFF4A515C),
    outline = Color(0xFF7B8390),
    outlineVariant = Color(0xFFDADEE5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFBFC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEEF0F4),
    surfaceContainerHighest = Color(0xFFE6E9EE),
    error = Color(0xFFC0332B),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

private fun esquemaEscuro(a: Accent, amoled: Boolean): ColorScheme = darkColorScheme(
    primary = a.escuroPrimaria,
    onPrimary = Color(0xFF0E1014),
    primaryContainer = a.escuroContainer,
    onPrimaryContainer = a.escuroSobreContainer,
    secondary = a.escuroPrimaria,
    onSecondary = Color(0xFF0E1014),
    secondaryContainer = a.escuroContainer,
    onSecondaryContainer = a.escuroSobreContainer,
    tertiary = a.escuroPrimaria,
    background = if (amoled) Color.Black else Color(0xFF0F1115),
    onBackground = Color(0xFFE3E6EB),
    surface = if (amoled) Color(0xFF050607) else Color(0xFF14171C),
    onSurface = Color(0xFFE3E6EB),
    surfaceVariant = if (amoled) Color(0xFF1A1D22) else Color(0xFF232830),
    onSurfaceVariant = Color(0xFFA9B0BB),
    outline = Color(0xFF6F7783),
    outlineVariant = if (amoled) Color(0xFF23272D) else Color(0xFF2E343D),
    surfaceContainerLowest = if (amoled) Color.Black else Color(0xFF0B0D10),
    surfaceContainerLow = if (amoled) Color(0xFF08090B) else Color(0xFF171A1F),
    surfaceContainer = if (amoled) Color(0xFF0E1013) else Color(0xFF1B1F25),
    surfaceContainerHigh = if (amoled) Color(0xFF15181C) else Color(0xFF22262D),
    surfaceContainerHighest = if (amoled) Color(0xFF1C2025) else Color(0xFF2A2F37),
    error = Color(0xFFF2B8B5),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

private fun esquemaCyber(): ColorScheme = darkColorScheme(
    primary = Color(0xFF00E5FF),
    onPrimary = Color(0xFF041019),
    primaryContainer = Color(0xFF0E3A44),
    onPrimaryContainer = Color(0xFFB8F4FF),
    secondary = Color(0xFF00E5FF),
    onSecondary = Color(0xFF041019),
    secondaryContainer = Color(0xFF0E3A44),
    onSecondaryContainer = Color(0xFFB8F4FF),
    tertiary = Color(0xFF00E5FF),
    background = Color(0xFF0B0E14),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF131822),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1C2333),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFF242C3D),
    surfaceContainerLowest = Color(0xFF080A10),
    surfaceContainerLow = Color(0xFF0F131B),
    surfaceContainer = Color(0xFF131822),
    surfaceContainerHigh = Color(0xFF1C2333),
    surfaceContainerHighest = Color(0xFF242C3D),
    error = Color(0xFFFF2A5F),
    errorContainer = Color(0xFF4A1020),
    onErrorContainer = Color(0xFFFFD9E2)
)

@Composable
fun EscudoTheme(s: AppSettings, content: @Composable () -> Unit) {
    val sistemaEscuro = isSystemInDarkTheme()
    val escuro = when (s.themeMode) {
        0 -> sistemaEscuro
        1 -> false
        else -> true
    }
    val amoled = s.themeMode == 3
    val ctx = LocalContext.current
    val accent = Accents[s.accent.coerceIn(0, Accents.lastIndex)]

    var scheme: ColorScheme =
        if (s.themeMode == 4) {
            esquemaCyber()
        } else if (s.dynamicColor && Build.VERSION.SDK_INT >= 31) {
            if (escuro) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        } else if (escuro) {
            esquemaEscuro(accent, amoled)
        } else {
            esquemaClaro(accent)
        }
    if (escuro && amoled && s.dynamicColor) {
        scheme = scheme.copy(background = Color.Black, surface = Color.Black)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val ctrl = WindowCompat.getInsetsController(window, view)
            ctrl.isAppearanceLightStatusBars = !escuro
            ctrl.isAppearanceLightNavigationBars = !escuro
        }
    }

    MaterialTheme(
        colorScheme = scheme,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp)
        ),
        content = content
    )
}
