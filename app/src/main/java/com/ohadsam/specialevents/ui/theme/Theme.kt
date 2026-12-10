package com.ohadsam.specialevents.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Colours come from the PresentSimple design system (tokens.json). Text uses the "primaryText" tone, solid controls the "primaryFill" tone;
// in the dark theme `primary` is the readable lavender, and the solid purple is `primaryContainer`. Amber is the "special" colour of
// milestone chips ([SpecialAmber], not a scheme role, so selected chips and the tab indicator stay tonal), magenta the accent (tertiary),
// and `tertiaryContainer` is the solid fill of "today" pills.
internal val SpecialAmber = Color(0xFFFFB300)
internal val SpecialAmberDark = Color(0xFFFFCA28)
internal val OnSpecialAmber = Color(0xFF1B1B1F)

internal val LightColors = lightColorScheme(
    primary = Color(0xFF4527A0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF0EAF8),
    onPrimaryContainer = Color(0xFF4527A0),
    secondary = Color(0xFF625B70),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6DDFA),
    onSecondaryContainer = Color(0xFF4527A0),
    tertiary = Color(0xFFC2185B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF4527A0),
    onTertiaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFFFCF9FF),
    onBackground = Color(0xFF1B1B1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1B1F),
    surfaceVariant = Color(0xFFF0EAF8),
    onSurfaceVariant = Color(0xFF625B70),
    outline = Color(0xFF80768C),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFC5ACFF),
    onPrimary = Color(0xFF1B0F42),
    primaryContainer = Color(0xFF5E35B1),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFC9BED7),
    onSecondary = Color(0xFF1B1B1F),
    secondaryContainer = Color(0xFF3A2F52),
    onSecondaryContainer = Color(0xFFC5ACFF),
    tertiary = Color(0xFFF06292),
    onTertiary = Color(0xFF1B1B1F),
    tertiaryContainer = Color(0xFF5E35B1),
    onTertiaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF14121A),
    onBackground = Color(0xFFF8F2FC),
    surface = Color(0xFF211D2B),
    onSurface = Color(0xFFF8F2FC),
    surfaceVariant = Color(0xFF30283E),
    onSurfaceVariant = Color(0xFFC9BED7),
    outline = Color(0xFFA69AB8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF1B1B1F),
)

@Composable
fun SpecialEventsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, content = content)
}
