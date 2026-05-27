package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CleanMinimalLightColorScheme = lightColorScheme(
    primary = PurpleMinimal,
    onPrimary = OnPurpleMinimal,
    primaryContainer = PurpleContainerMinimal,
    onPrimaryContainer = OnPurpleContainerMinimal,
    secondary = SecondaryMinimal,
    onSecondary = OnSecondaryMinimal,
    secondaryContainer = SecondaryContainerMinimal,
    onSecondaryContainer = OnSecondaryContainerMinimal,
    background = BackgroundMinimal,
    onBackground = OnBackgroundMinimal,
    surface = SurfaceMinimal,
    onSurface = OnSurfaceMinimal,
    surfaceVariant = SecondaryContainerMinimal,
    onSurfaceVariant = Color(0xFF49454F),
    outline = OutlineMinimal,
    outlineVariant = OutlineVariantMinimal,
    error = ErrorMinimal,
    onError = OnErrorMinimal
)

private val CleanMinimalDarkColorScheme = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    background = Color(0xFF1C1B1F),
    onBackground = Color(0xFFE6E1E5),
    surface = Color(0xFF1C1B1F),
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set to false to prefer our custom Clean Minimalism theme
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        CleanMinimalDarkColorScheme
    } else {
        CleanMinimalLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
