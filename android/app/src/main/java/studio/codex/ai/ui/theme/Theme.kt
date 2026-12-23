package studio.codex.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkScheme = darkColorScheme(
    primary = Accent,
    onPrimary = Bg,
    secondary = Teal,
    background = Bg,
    onBackground = TextPrimary,
    surface = PhoneBg,
    onSurface = TextPrimary,
    surfaceVariant = Surface2,
    error = Danger,
)

private val LightScheme = lightColorScheme(
    primary = AccentDeep,
    secondary = Teal,
)

@Composable
fun CodeXTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = CodeXTypography,
        content = content,
    )
}
