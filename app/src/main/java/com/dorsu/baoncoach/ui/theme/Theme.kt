package com.dorsu.baoncoach.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * BaonCoach palette: deep teal (campus/DOrSU-green family) + warm amber for
 * savings accents. Body text always uses onSurface/onSurfaceVariant pairs
 * chosen for WCAG 2.2 contrast on their containers (Guidelines §1, §5.1) —
 * amber is used for large icons/fills, never for small body text on white.
 */
private val TealPrimary = Color(0xFF0F766E)
private val TealDark = Color(0xFF115E59)
private val TealContainer = Color(0xFFCCFBF1)
private val AmberAccent = Color(0xFFF59E0B)
private val AmberDark = Color(0xFF92400E)

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = AmberDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF0369A1),
    onTertiary = Color.White,
    background = Color(0xFFF7FAF9),
    onBackground = Color(0xFF10201D),
    surface = Color.White,
    onSurface = Color(0xFF10201D),
    surfaceVariant = Color(0xFFE6F2EF),
    onSurfaceVariant = Color(0xFF3F5A55),
    outline = Color(0xFF6B8A84),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFDECEA),
    onErrorContainer = Color(0xFF410E0B)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFF99F6E4),
    secondary = AmberAccent,
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = Color(0xFF7DD3FC),
    onTertiary = Color(0xFF082F49),
    background = Color(0xFF0B1715),
    onBackground = Color(0xFFE0F2EF),
    surface = Color(0xFF12211E),
    onSurface = Color(0xFFE0F2EF),
    surfaceVariant = Color(0xFF1D322E),
    onSurfaceVariant = Color(0xFFB7CFC9),
    outline = Color(0xFF5F7A74),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

/** Clear type hierarchy: big peso numerals, medium titles, readable body. */
private val BaonTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold
    ),
    headlineSmall = TextStyle(
        fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(
        fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold
    )
)

@Composable
fun BaonCoachTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = BaonTypography,
        content = content
    )
}
