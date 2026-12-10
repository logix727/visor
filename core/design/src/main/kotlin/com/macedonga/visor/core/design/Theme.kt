package com.macedonga.visor.core.design

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The one theme. Black and white, or with [PhoneColors] on, the wallpaper's colours (Material You). Dark either way:
 * the screens, the glasses' renders and the photo viewer are drawn for a dark canvas.
 */
@Composable
fun VisorTheme(
    colors: VisorColors? = null,
    typography: VisorTypography = VisorTypography(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val phone by PhoneColors.state(context).collectAsState()
    // The configuration changes with the wallpaper, so the scheme is read again then.
    val configuration = LocalConfiguration.current
    val dynamic = remember(phone, configuration) { if (phone) dynamicDarkColorScheme(context) else null }
    val resolved = colors ?: dynamic?.toVisorColors() ?: VisorColors()
    CompositionLocalProvider(
        LocalVisorColors provides resolved,
        LocalVisorTypography provides typography,
    ) {
        MaterialExpressiveTheme(
            colorScheme = dynamic?.copy(background = resolved.canvas) ?: resolved.toMaterialScheme(),
            motionScheme = MotionScheme.expressive(),
            typography = typography.toMaterialTypography(),
        ) {
            // No Surface at the root: without this, ripples take Material's black.
            CompositionLocalProvider(LocalContentColor provides resolved.textPrimary, content = content)
        }
    }
}

/** Whether Visor takes the phone's wallpaper colours; off keeps Visor's own black and white. Kept on the phone. */
object PhoneColors {
    private const val PREFS = "appearance"
    private const val KEY = "phone_colors"
    private val on = MutableStateFlow(false)

    @Volatile
    private var read = false

    fun state(context: Context): StateFlow<Boolean> {
        if (!read) synchronized(this) {
            if (!read) {
                on.value = prefs(context).getBoolean(KEY, false)
                read = true
            }
        }
        return on
    }

    fun set(context: Context, value: Boolean) {
        state(context)
        on.value = value
        prefs(context).edit().putBoolean(KEY, value).apply()
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

/** Visor's tokens from a Material You scheme: tonal surfaces for the greys, primary for the action colour. */
private fun ColorScheme.toVisorColors() = VisorColors(
    canvas = surfaceContainerLowest,
    surface = surfaceContainerLow,
    raised = surfaceContainer,
    control = surfaceContainerHighest,
    hairline = onSurface.copy(alpha = 0.08f),
    textPrimary = onSurface,
    textSecondary = onSurfaceVariant,
    textTertiary = outline,
    accent = primary,
    onAccent = onPrimary,
)

/** Read the tokens as `Visor.colors`, `Visor.type` and so on. */
object Visor {
    val colors: VisorColors
        @Composable @ReadOnlyComposable get() = LocalVisorColors.current

    val type: VisorTypography
        @Composable @ReadOnlyComposable get() = LocalVisorTypography.current
}

/** Feeds Visor's values to the M3 components that read a colour scheme: white is the action colour. */
private fun VisorColors.toMaterialScheme() = darkColorScheme(
    primary = textPrimary,
    onPrimary = canvas,
    primaryContainer = textPrimary,
    onPrimaryContainer = canvas,
    inversePrimary = canvas,
    secondary = control,
    onSecondary = textPrimary,
    secondaryContainer = textPrimary,
    onSecondaryContainer = canvas,
    tertiary = lightNeutral,
    onTertiary = canvas,
    tertiaryContainer = control,
    onTertiaryContainer = textPrimary,
    background = canvas,
    onBackground = textPrimary,
    surface = surface,
    onSurface = textPrimary,
    surfaceVariant = raised,
    onSurfaceVariant = textSecondary,
    surfaceTint = surface,
    inverseSurface = textPrimary,
    inverseOnSurface = canvas,
    error = signal,
    onError = canvas,
    errorContainer = control,
    onErrorContainer = signal,
    outline = textTertiary,
    outlineVariant = hairline,
    surfaceBright = control,
    surfaceDim = canvas,
    surfaceContainerLowest = canvas,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = raised,
    surfaceContainerHighest = control,
)

private fun VisorTypography.toMaterialTypography(): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = display.mergedOnto(base.displayLarge),
        displayMedium = display.mergedOnto(base.displayMedium),
        displaySmall = title.mergedOnto(base.displaySmall),
        headlineLarge = title.mergedOnto(base.headlineLarge),
        headlineMedium = title.mergedOnto(base.headlineMedium),
        headlineSmall = heading.mergedOnto(base.headlineSmall),
        titleLarge = title.mergedOnto(base.titleLarge),
        titleMedium = heading.mergedOnto(base.titleMedium),
        titleSmall = heading.mergedOnto(base.titleSmall),
        bodyLarge = body.mergedOnto(base.bodyLarge),
        bodyMedium = body.mergedOnto(base.bodyMedium),
        bodySmall = label.mergedOnto(base.bodySmall),
        labelLarge = label.mergedOnto(base.labelLarge),
        labelMedium = label.mergedOnto(base.labelMedium),
        labelSmall = label.mergedOnto(base.labelSmall),
    )
}

/** Keeps the M3 role's own size and spacing where Visor does not override it. */
private fun TextStyle.mergedOnto(role: TextStyle): TextStyle = role.merge(this)
