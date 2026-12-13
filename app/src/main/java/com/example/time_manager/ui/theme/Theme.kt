
package com.example.time_manager.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFBB9AF7),
    secondary = Color(0xFF7AA2F7),
    tertiary = Color(0xFF9ECE6A),

    background = Color(0xFF1A1B26),
    surface = Color(0xFF24283B),

    onPrimary = Color(0xFF1A1B26),
    onSecondary = Color(0xFF1A1B26),
    onTertiary = Color(0xFF1A1B26),
    onBackground = Color(0xFFC0CAF5),
    onSurface = Color(0xFFC0CAF5)
)

@Composable
fun Time_ManagerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
