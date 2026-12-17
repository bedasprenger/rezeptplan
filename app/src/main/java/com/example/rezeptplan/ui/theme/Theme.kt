package com.example.rezeptplan.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Sage40,
    onPrimary = Color.White,
    primaryContainer = SageContainerLight,
    onPrimaryContainer = Color(0xFF002201),
    secondary = Carrot40,
    onSecondary = Color.White,
    secondaryContainer = CarrotContainerLight,
    onSecondaryContainer = Color(0xFF351000),
    tertiary = Herb40,
    onTertiary = Color.White,
    tertiaryContainer = HerbContainerLight,
    onTertiaryContainer = Color(0xFF00201F),
    background = CreamBackground,
    surface = CreamBackground,
)

private val DarkColors = darkColorScheme(
    primary = Sage80,
    onPrimary = Color(0xFF0E3A0D),
    primaryContainer = SageContainerDark,
    onPrimaryContainer = SageContainerLight,
    secondary = Carrot80,
    onSecondary = Color(0xFF552000),
    secondaryContainer = CarrotContainerDark,
    onSecondaryContainer = CarrotContainerLight,
    tertiary = Herb80,
    onTertiary = Color(0xFF003735),
    tertiaryContainer = HerbContainerDark,
    onTertiaryContainer = HerbContainerLight,
    background = CharcoalBackground,
    surface = CharcoalBackground,
)

/**
 * App-Theme mit eigener Salbei-/Karotten-Palette (hell und dunkel).
 * Mit [dynamicColor] = true werden auf Android 12+ stattdessen die Systemfarben verwendet.
 */
@Composable
fun RezeptplanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = RezeptplanTypography,
        content = content,
    )
}
