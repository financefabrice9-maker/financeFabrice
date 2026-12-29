package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PinePrimary,
    onPrimary = Color.White,
    primaryContainer = MintContainer,
    onPrimaryContainer = PinePrimaryDark,
    secondary = SavingsTeal,
    onSecondary = Color.White,
    secondaryContainer = SavingsTealContainer,
    onSecondaryContainer = Color(0xFF073B4C),
    tertiary = ChampagneGold,
    onTertiary = InkPrimary,
    tertiaryContainer = WarningAmberContainer,
    onTertiaryContainer = Color(0xFF4A2504),
    error = ExpenseTerracotta,
    onError = Color.White,
    errorContainer = ExpenseTerracottaContainer,
    onErrorContainer = Color(0xFF5D1D06),
    background = PorcelainBackground,
    onBackground = InkPrimary,
    surface = PorcelainSurface,
    onSurface = InkPrimary,
    surfaceVariant = PorcelainSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = PorcelainOutline,
    outlineVariant = PorcelainOutlineSubtle,
)

private val DarkColorScheme = darkColorScheme(
    primary = MintAccent,
    onPrimary = PinePrimaryDark,
    primaryContainer = PinePrimary,
    onPrimaryContainer = MintContainer,
    secondary = Color(0xFF67C6DB),
    onSecondary = Color(0xFF062C36),
    secondaryContainer = Color(0xFF0E4452),
    onSecondaryContainer = SavingsTealContainer,
    tertiary = ChampagneGold,
    onTertiary = ObsidianBackground,
    tertiaryContainer = Color(0xFF523915),
    onTertiaryContainer = WarningAmberContainer,
    error = Color(0xFFFF8A65),
    onError = Color(0xFF4D1405),
    errorContainer = Color(0xFF63210E),
    onErrorContainer = ExpenseTerracottaContainer,
    background = ObsidianBackground,
    onBackground = DarkInkPrimary,
    surface = ObsidianSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF25342F),
)

val ClairBudgetShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ClairBudgetTheme(
    darkTheme: Boolean = false,
    // Keep our intentional Alpine Finance palette by default for cohesive brand identity
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ClairBudgetTypography,
        shapes = ClairBudgetShapes,
        content = content,
    )
}
