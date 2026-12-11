package com.njust.warmcard.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.njust.warmcard.core.settings.AppThemePalette

private val PurpleLightColorScheme = lightColorScheme(
    primary = NjustPurpleLightPrimary,
    onPrimary = NjustPurpleLightOnPrimary,
    primaryContainer = NjustPurpleLightPrimaryContainer,
    onPrimaryContainer = NjustPurpleLightOnPrimaryContainer,
    secondary = NjustPurpleLightSecondary,
    onSecondary = NjustPurpleLightOnSecondary,
    secondaryContainer = NjustPurpleLightSecondaryContainer,
    onSecondaryContainer = NjustPurpleLightOnSecondaryContainer,
    background = NjustPurpleLightBackground,
    onBackground = NjustPurpleLightOnBackground,
    surface = NjustPurpleLightSurface,
    onSurface = NjustPurpleLightOnSurface,
    surfaceVariant = NjustPurpleLightSurfaceVariant,
    onSurfaceVariant = NjustPurpleLightOnSurfaceVariant,
    surfaceContainerLow = NjustPurpleLightSurfaceContainerLow,
    surfaceContainerHigh = NjustPurpleLightSurfaceContainerHigh,
    outline = NjustPurpleLightOutline,
    error = NjustPurpleLightError,
    errorContainer = NjustPurpleLightErrorContainer
)

private val PurpleDarkColorScheme = darkColorScheme(
    primary = NjustPurpleDarkPrimary,
    onPrimary = NjustPurpleDarkOnPrimary,
    primaryContainer = NjustPurpleDarkPrimaryContainer,
    onPrimaryContainer = NjustPurpleDarkOnPrimaryContainer,
    secondary = NjustPurpleDarkSecondary,
    onSecondary = NjustPurpleDarkOnSecondary,
    secondaryContainer = NjustPurpleDarkSecondaryContainer,
    onSecondaryContainer = NjustPurpleDarkOnSecondaryContainer,
    background = NjustPurpleDarkBackground,
    onBackground = NjustPurpleDarkOnBackground,
    surface = NjustPurpleDarkSurface,
    onSurface = NjustPurpleDarkOnSurface,
    surfaceVariant = NjustPurpleDarkSurfaceVariant,
    onSurfaceVariant = NjustPurpleDarkOnSurfaceVariant,
    surfaceContainerLow = NjustPurpleDarkSurfaceContainerLow,
    surfaceContainerHigh = NjustPurpleDarkSurfaceContainerHigh,
    outline = NjustPurpleDarkOutline,
    error = NjustPurpleDarkError,
    errorContainer = NjustPurpleDarkErrorContainer
)

private val AmberLightColorScheme = lightColorScheme(
    primary = WarmAmberLightPrimary,
    onPrimary = WarmAmberLightOnPrimary,
    primaryContainer = WarmAmberLightPrimaryContainer,
    onPrimaryContainer = WarmAmberLightOnPrimaryContainer,
    secondary = NjustPurpleLightSecondary,
    onSecondary = NjustPurpleLightOnSecondary,
    secondaryContainer = NjustPurpleLightSecondaryContainer,
    onSecondaryContainer = NjustPurpleLightOnSecondaryContainer,
    background = WarmAmberLightBackground,
    onBackground = WarmAmberLightOnBackground,
    surface = WarmAmberLightSurface,
    onSurface = WarmAmberLightOnSurface,
    surfaceVariant = WarmAmberLightSurfaceVariant,
    onSurfaceVariant = WarmAmberLightOnSurfaceVariant,
    surfaceContainerLow = WarmAmberLightSurfaceContainerLow,
    surfaceContainerHigh = WarmAmberLightSurfaceContainerHigh,
    outline = WarmAmberLightOutline,
    error = NjustPurpleLightError,
    errorContainer = NjustPurpleLightErrorContainer
)

private val AmberDarkColorScheme = darkColorScheme(
    primary = WarmAmberDarkPrimary,
    onPrimary = WarmAmberDarkOnPrimary,
    primaryContainer = WarmAmberDarkPrimaryContainer,
    onPrimaryContainer = WarmAmberDarkOnPrimaryContainer,
    secondary = NjustPurpleDarkSecondary,
    onSecondary = NjustPurpleDarkOnSecondary,
    secondaryContainer = NjustPurpleDarkSecondaryContainer,
    onSecondaryContainer = NjustPurpleDarkOnSecondaryContainer,
    background = WarmAmberDarkBackground,
    onBackground = WarmAmberDarkOnBackground,
    surface = WarmAmberDarkSurface,
    onSurface = WarmAmberDarkOnSurface,
    surfaceVariant = WarmAmberDarkSurfaceVariant,
    onSurfaceVariant = WarmAmberDarkOnSurfaceVariant,
    surfaceContainerLow = WarmAmberDarkSurfaceContainerLow,
    surfaceContainerHigh = WarmAmberDarkSurfaceContainerHigh,
    outline = WarmAmberDarkOutline,
    error = NjustPurpleDarkError,
    errorContainer = NjustPurpleDarkErrorContainer
)

@Composable
fun WarmCardTheme(
    palette: AppThemePalette = AppThemePalette.NJUST_PURPLE,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when (palette) {
        AppThemePalette.NJUST_PURPLE -> if (darkTheme) PurpleDarkColorScheme else PurpleLightColorScheme
        AppThemePalette.WARM_AMBER -> if (darkTheme) AmberDarkColorScheme else AmberLightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = WarmCardTypography,
        content = content
    )
}
