package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = BrassSecondary,
    onSecondary = EmeraldOnPrimary,
    secondaryContainer = SandGoldContainer,
    onSecondaryContainer = OnSandGoldContainer,
    tertiary = TerracottaTertiary,
    onTertiary = EmeraldOnPrimary,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = ParchmentBackground,
    onBackground = InkOnSurface,
    surface = IvorySurface,
    onSurface = InkOnSurface,
    surfaceVariant = LinenSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = IvorySurface,
    surfaceContainerLow = LinenContainerLow,
    surfaceContainer = LinenSurfaceVariant,
    surfaceContainerHigh = LinenContainerHigh,
    outline = WarmOutline,
    outlineVariant = WarmOutlineSubtle,
    error = ErrorCrimson,
    onError = EmeraldOnPrimary
)

private val DarkColorScheme = darkColorScheme(
    primary = ForestDarkPrimary,
    onPrimary = ForestDarkOnPrimary,
    primaryContainer = ForestDarkPrimaryContainer,
    onPrimaryContainer = ForestDarkOnPrimaryContainer,
    secondary = ForestDarkSecondary,
    onSecondary = ForestDarkOnSecondary,
    secondaryContainer = ForestDarkSecondaryContainer,
    onSecondaryContainer = ForestDarkOnSecondaryContainer,
    tertiary = TerracottaContainer,
    onTertiary = OnTerracottaContainer,
    background = ForestDarkBackground,
    onBackground = ForestDarkOnSurface,
    surface = ForestDarkSurface,
    onSurface = ForestDarkOnSurface,
    surfaceVariant = ForestDarkSurfaceHigh,
    onSurfaceVariant = ForestDarkMuted,
    surfaceContainerLowest = ForestDarkBackground,
    surfaceContainerLow = ForestDarkSurface,
    surfaceContainer = ForestDarkSurfaceHigh,
    surfaceContainerHigh = ForestDarkSurfaceHigh,
    outline = ForestDarkOutline,
    outlineVariant = ForestDarkOutline
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FultonUmmahTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
