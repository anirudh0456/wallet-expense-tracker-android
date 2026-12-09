package com.wallet.expensetracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Wallet design tokens, light and dark. */
data class WalletExtraColors(
    val income: Color,
    val expense: Color,
    val warn: Color,
    val mint: Color,
    val mintStrong: Color,
    val glass: Color,
    val glassLine: Color
)

val LocalWalletColors = staticCompositionLocalOf {
    WalletExtraColors(
        income = Color(0xFF0B7A5B),
        expense = Color(0xFFA64B33),
        warn = Color(0xFF996314),
        mint = Color(0xFFDCEEE6),
        mintStrong = Color(0xFFBFE3D4),
        glass = Color(0xF2FFFFFF),
        glassLine = Color(0x33FFFFFF)
    )
}

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0E6B54),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCEEE6),
    onPrimaryContainer = Color(0xFF07231B),
    secondary = Color(0xFF0B7A5B),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F5F2),
    onBackground = Color(0xFF131715),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF131715),
    surfaceVariant = Color(0xFFEFEEE8),
    onSurfaceVariant = Color(0xFF616B66),
    outline = Color(0xFFE3E1DA),
    outlineVariant = Color(0xFFEFEEE8),
    error = Color(0xFFA64B33),
    onError = Color(0xFFFFFFFF)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF4FD1A5),
    onPrimary = Color(0xFF06231A),
    primaryContainer = Color(0xFF17332A),
    onPrimaryContainer = Color(0xFFBFF3DF),
    secondary = Color(0xFF5FD6A9),
    onSecondary = Color(0xFF06231A),
    background = Color(0xFF0E1311),
    onBackground = Color(0xFFF1F4F2),
    surface = Color(0xFF161C19),
    onSurface = Color(0xFFF1F4F2),
    surfaceVariant = Color(0xFF1E2521),
    onSurfaceVariant = Color(0xFF9AA69F),
    outline = Color(0xFF28322D),
    outlineVariant = Color(0xFF28322D),
    error = Color(0xFFE39A80),
    onError = Color(0xFF2A0F08)
)

private val WalletTypography = Typography(
    displaySmall = TextStyle(fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp),
    headlineLarge = TextStyle(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
)

@Composable
fun WalletTheme(themePreference: String, content: @Composable () -> Unit) {
    val dark = when (themePreference) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val scheme = if (dark) DarkScheme else LightScheme
    val extras = if (dark) {
        WalletExtraColors(
            income = Color(0xFF5FD6A9),
            expense = Color(0xFFE39A80),
            warn = Color(0xFFE0B45F),
            mint = Color(0xFF17332A),
            mintStrong = Color(0xFF1F4A3B),
            glass = Color(0xF2161C19),
            glassLine = Color(0x24FFFFFF)
        )
    } else {
        WalletExtraColors(
            income = Color(0xFF0B7A5B),
            expense = Color(0xFFA64B33),
            warn = Color(0xFF996314),
            mint = Color(0xFFDCEEE6),
            mintStrong = Color(0xFFBFE3D4),
            glass = Color(0xF2FFFFFF),
            glassLine = Color(0x33FFFFFF)
        )
    }
    CompositionLocalProvider(LocalWalletColors provides extras) {
        MaterialTheme(
            colorScheme = scheme,
            typography = WalletTypography,
            shapes = androidx.compose.material3.Shapes(
                extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                large = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
            ),
            content = content
        )
    }
}
