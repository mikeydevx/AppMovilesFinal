package org.utl.cloishop.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color

private val MonochromeLight = lightColorScheme(
    primary = Color(0xFF171717), onPrimary = Color.White,
    primaryContainer = Color(0xFFECEBE8), onPrimaryContainer = Color(0xFF171717),
    secondary = Color(0xFF565656), onSecondary = Color.White,
    secondaryContainer = Color(0xFFECEBE8), onSecondaryContainer = Color(0xFF171717),
    tertiary = Color(0xFF565656), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFECEBE8), onTertiaryContainer = Color(0xFF171717),
    error = Color(0xFF333333), onError = Color.White,
    errorContainer = Color(0xFFECEBE8), onErrorContainer = Color(0xFF171717),
    background = Color.White, onBackground = Color(0xFF171717),
    surface = Color.White, onSurface = Color(0xFF171717),
    surfaceVariant = Color(0xFFF3F2F0), onSurfaceVariant = Color(0xFF666666),
    outline = Color(0xFF888888), outlineVariant = Color(0xFFE3E2DF),
    surfaceContainer = Color(0xFFF6F5F3), surfaceContainerHigh = Color(0xFFF0EFED),
    surfaceContainerHighest = Color(0xFFEAE9E7)
)

private val MonochromeDark = darkColorScheme(
    primary = Color(0xFFF3F2F0), onPrimary = Color(0xFF171717),
    primaryContainer = Color(0xFF383838), onPrimaryContainer = Color(0xFFF3F2F0),
    secondary = Color(0xFFD0D0D0), onSecondary = Color(0xFF171717),
    secondaryContainer = Color(0xFF333333), onSecondaryContainer = Color(0xFFF3F2F0),
    tertiary = Color(0xFFD0D0D0), onTertiary = Color(0xFF171717),
    tertiaryContainer = Color(0xFF333333), onTertiaryContainer = Color(0xFFF3F2F0),
    error = Color(0xFFF0C9C9), onError = Color(0xFF3D2323),
    errorContainer = Color(0xFF452D2D), onErrorContainer = Color(0xFFFFDADA),
    background = Color(0xFF121212), onBackground = Color(0xFFF3F2F0),
    surface = Color(0xFF161616), onSurface = Color(0xFFF3F2F0),
    surfaceVariant = Color(0xFF303030), onSurfaceVariant = Color(0xFFC5C3C0),
    outline = Color(0xFF93918F), outlineVariant = Color(0xFF454545),
    surfaceDim = Color(0xFF121212), surfaceBright = Color(0xFF383838),
    surfaceContainerLowest = Color(0xFF0D0D0D), surfaceContainerLow = Color(0xFF1D1D1D),
    surfaceContainer = Color(0xFF222222), surfaceContainerHigh = Color(0xFF292929),
    surfaceContainerHighest = Color(0xFF343434),
    inverseSurface = Color(0xFFE6E4E1), inverseOnSurface = Color(0xFF202020),
    inversePrimary = Color(0xFF3B3B3B), surfaceTint = Color(0xFFF3F2F0)
)

@Composable
fun CloiShopTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) MonochromeDark else MonochromeLight,
        typography = Typography, content = content)
}
