package com.pagewords.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Warm "paper and ink" palette.
private val LightColors = lightColorScheme(
    primary = Color(0xFF8A4B2A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBC8),
    onPrimaryContainer = Color(0xFF351000),
    secondary = Color(0xFF75584A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBC8),
    onSecondaryContainer = Color(0xFF2B170D),
    tertiary = Color(0xFF635E2F),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFF8F5),
    onBackground = Color(0xFF221A15),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF221A15),
    surfaceVariant = Color(0xFFF5DED3),
    onSurfaceVariant = Color(0xFF53433A),
    outline = Color(0xFF86746A),
    outlineVariant = Color(0xFFD8C2B7),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1EA),
    surfaceContainer = Color(0xFFFBEAE1),
    surfaceContainerHigh = Color(0xFFF5E4DB),
    surfaceContainerHighest = Color(0xFFEFDFD5),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB68F),
    onPrimary = Color(0xFF542106),
    primaryContainer = Color(0xFF6F3414),
    onPrimaryContainer = Color(0xFFFFDBC8),
    secondary = Color(0xFFE5BFAE),
    onSecondary = Color(0xFF432B20),
    secondaryContainer = Color(0xFF5C4135),
    onSecondaryContainer = Color(0xFFFFDBC8),
    tertiary = Color(0xFFCEC98F),
    onTertiary = Color(0xFF35310A),
    background = Color(0xFF1A110C),
    onBackground = Color(0xFFF0DFD7),
    surface = Color(0xFF1A110C),
    onSurface = Color(0xFFF0DFD7),
    surfaceVariant = Color(0xFF53433A),
    onSurfaceVariant = Color(0xFFD8C2B7),
    outline = Color(0xFFA08D83),
    outlineVariant = Color(0xFF53433A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xFF140C08),
    surfaceContainerLow = Color(0xFF221A15),
    surfaceContainer = Color(0xFF261E19),
    surfaceContainerHigh = Color(0xFF312823),
    surfaceContainerHighest = Color(0xFF3C332D),
)

@Composable
fun PageWordsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
