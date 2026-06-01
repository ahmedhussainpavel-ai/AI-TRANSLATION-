package com.example.ui.theme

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

private val DarkColorScheme = darkColorScheme(
    primary = TealOcean,
    onPrimary = Color.White,
    secondary = VividSapphire,
    onSecondary = Color.White,
    background = SlateCanvas,
    onBackground = CleanSilver,
    surface = CardCanvas,
    onSurface = CleanSilver,
    surfaceVariant = CardCanvas,
    onSurfaceVariant = SlateTint,
    outline = ImmersiveBorder,
    tertiary = AmberSpark
)

private val LightColorScheme = lightColorScheme(
    primary = TealOcean,
    onPrimary = Color.White,
    secondary = VividSapphire,
    onSecondary = Color.White,
    background = SlateCanvas, // Force immersive dark experience
    onBackground = CleanSilver,
    surface = CardCanvas,
    onSurface = CleanSilver,
    surfaceVariant = CardCanvas,
    onSurfaceVariant = SlateTint,
    outline = ImmersiveBorder,
    tertiary = AmberSpark
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false, // Set to false to force our gorgeous custom Slate palette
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
        typography = Typography,
        content = content
    )
}
