package com.wrtguard.android.ui.theme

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
import com.wrtguard.android.domain.model.AppThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF001B3E),
    secondary = Color(0xFF006A6A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF9CF1F0),
    onSecondaryContainer = Color(0xFF002020),
    tertiary = Color(0xFF6B538C),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8F9FC),
    surface = Color(0xFFF8F9FC),
    surfaceVariant = Color(0xFFE1E2EC),
    onSurfaceVariant = Color(0xFF44474F),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA9C7FF),
    onPrimary = Color(0xFF003063),
    primaryContainer = Color(0xFF00468C),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFF80D5D4),
    onSecondary = Color(0xFF003737),
    secondaryContainer = Color(0xFF004F4F),
    onSecondaryContainer = Color(0xFF9CF1F0),
    tertiary = Color(0xFFD7BAFB),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111318),
    surface = Color(0xFF111318),
    surfaceVariant = Color(0xFF44474F),
    onSurfaceVariant = Color(0xFFC4C6D0),
)

object StatusPalette {
    val AllowedBg = Color(0xFF1B5E20)
    val AllowedContainerLight = Color(0xFFDDF5DF)
    val AllowedContainerDark = Color(0xFF1B3A20)
    val AllowedTextLight = Color(0xFF1B5E20)
    val AllowedTextDark = Color(0xFF9BE7A1)

    val BlockedContainerLight = Color(0xFFFFDAD6)
    val BlockedContainerDark = Color(0xFF5C1515)
    val BlockedTextLight = Color(0xFFB3261E)
    val BlockedTextDark = Color(0xFFFFB4AB)

    val QuotaContainerLight = Color(0xFFFFE6CC)
    val QuotaContainerDark = Color(0xFF4F2B00)
    val QuotaTextLight = Color(0xFFB25000)
    val QuotaTextDark = Color(0xFFFFB870)

    val BonusContainerLight = Color(0xFFD6E4FF)
    val BonusContainerDark = Color(0xFF123764)
    val BonusTextLight = Color(0xFF0D47A1)
    val BonusTextDark = Color(0xFFA9C7FF)

    val PausedContainerLight = Color(0xFFFFF3CD)
    val PausedContainerDark = Color(0xFF4A3B00)
    val PausedTextLight = Color(0xFF7A5900)
    val PausedTextDark = Color(0xFFFFDF7E)
}

@Composable
fun WrtGuardTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (darkTheme) DarkColors else LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
