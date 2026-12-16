package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class BirrTapExtendedColors(
    val gold: Color,
    val goldText: Color,
    val onGold: Color,
    val goldGlow: Color,
    val emerald: Color,
    val emeraldText: Color,
    val emeraldContainer: Color,
    val crimson: Color,
    val crimsonText: Color,
    val cardElevated: Color,
    val subtleBorder: Color,
    val medalGold: Color,
    val medalSilver: Color,
    val medalBronze: Color,
)

val LocalBirrTapColors = staticCompositionLocalOf {
    BirrTapExtendedColors(
        gold = EthiopianGold,
        goldText = EthiopianGoldTextDark,
        onGold = OnGoldInk,
        goldGlow = EthiopianGoldLight,
        emerald = HighlandEmerald,
        emeraldText = HighlandEmeraldTextDark,
        emeraldContainer = HighlandEmeraldContainer,
        crimson = AbyssinianCrimson,
        crimsonText = AbyssinianCrimsonTextDark,
        cardElevated = ObsidianSurfaceElevated,
        subtleBorder = ObsidianOutline,
        medalGold = MedalGold,
        medalSilver = MedalSilver,
        medalBronze = MedalBronze,
    )
}

private val BirrTapDarkColorScheme = darkColorScheme(
    primary = EthiopianGold,
    onPrimary = OnGoldInk,
    primaryContainer = Color(0xFF423000),
    onPrimaryContainer = Color(0xFFFFE58F),
    secondary = HighlandEmerald,
    onSecondary = Color(0xFF002114),
    secondaryContainer = HighlandEmeraldContainer,
    onSecondaryContainer = Color(0xFFA8FFE0),
    tertiary = AbyssinianCrimson,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4D1519),
    onTertiaryContainer = Color(0xFFFFD2D4),
    background = ObsidianBackground,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHighest,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = AbyssinianCrimson,
    onError = Color.White,
    errorContainer = Color(0xFF4D1519),
    onErrorContainer = Color(0xFFFFD2D4),
)

private val BirrTapLightColorScheme = lightColorScheme(
    primary = EthiopianGoldDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF0BF),
    onPrimaryContainer = Color(0xFF2E1B00),
    secondary = HighlandEmeraldDark,
    onSecondary = Color.White,
    secondaryContainer = HighlandEmeraldLightContainer,
    onSecondaryContainer = Color(0xFF002E1C),
    tertiary = AbyssinianCrimsonDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE0E1),
    onTertiaryContainer = Color(0xFF450508),
    background = PearlBackground,
    onBackground = PearlTextPrimary,
    surface = PearlSurface,
    onSurface = PearlTextPrimary,
    surfaceVariant = PearlSurfaceHighest,
    onSurfaceVariant = PearlTextSecondary,
    surfaceContainer = PearlSurface,
    surfaceContainerHigh = PearlSurfaceElevated,
    surfaceContainerHighest = PearlSurfaceHighest,
    outline = PearlOutline,
    outlineVariant = PearlOutlineSubtle,
    error = AbyssinianCrimsonDark,
    onError = Color.White,
    errorContainer = Color(0xFFFFE0E1),
    onErrorContainer = Color(0xFF450508),
)

private val BirrTapShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BirrTapTheme(
    darkTheme: Boolean = true,
    isAmharic: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) BirrTapDarkColorScheme else BirrTapLightColorScheme
    val extendedColors = if (darkTheme) {
        BirrTapExtendedColors(
            gold = EthiopianGold,
            goldText = EthiopianGoldTextDark,
            onGold = OnGoldInk,
            goldGlow = EthiopianGoldLight,
            emerald = HighlandEmerald,
            emeraldText = HighlandEmeraldTextDark,
            emeraldContainer = HighlandEmeraldContainer,
            crimson = AbyssinianCrimson,
            crimsonText = AbyssinianCrimsonTextDark,
            cardElevated = ObsidianSurfaceElevated,
            subtleBorder = ObsidianOutline,
            medalGold = MedalGold,
            medalSilver = MedalSilver,
            medalBronze = MedalBronze,
        )
    } else {
        BirrTapExtendedColors(
            gold = EthiopianGoldBrightFill,
            goldText = EthiopianGoldTextLight,
            onGold = OnGoldInk,
            goldGlow = EthiopianGold,
            emerald = HighlandEmeraldDark,
            emeraldText = HighlandEmeraldTextLight,
            emeraldContainer = HighlandEmeraldLightContainer,
            crimson = AbyssinianCrimsonDark,
            crimsonText = AbyssinianCrimsonTextLight,
            cardElevated = PearlSurfaceElevated,
            subtleBorder = PearlOutline,
            medalGold = Color(0xFFC48800),
            medalSilver = Color(0xFF606F7E),
            medalBronze = Color(0xFF9A571A),
        )
    }

    CompositionLocalProvider(LocalBirrTapColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = birrTapTypography(isAmharic = isAmharic),
            shapes = BirrTapShapes,
            content = content,
        )
    }
}
