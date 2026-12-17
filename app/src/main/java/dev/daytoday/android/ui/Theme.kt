package dev.daytoday.android.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.daytoday.android.R
import dev.daytoday.android.engine.Rgb
import dev.daytoday.android.model.AppSettings
import dev.daytoday.android.model.Appearance
import java.time.LocalTime

data class DayPalette(
    val dark: Boolean,
    val background: Color,
    val card: Color,
    val ink: Color,
    val lead: Color,
    val meta: Color,
    val ghost: Color,
    val rule: Color,
    val quiet: Color,
    val quietFill: Color,
    val pill: Color,
    val pillPressed: Color,
    val strike: Color,
    val green: Color,
    val scrim: Color,
)

val DayLightPalette = DayPalette(
    dark = false,
    background = Color(0xFFFBF7F0),
    card = Color(0xFFFFFDFC),
    ink = Color(0xFF1F1B16),
    lead = Color(0x851F1B16),
    meta = Color(0xA81F1B16),
    ghost = Color(0x521F1B16),
    rule = Color(0x331F1B16),
    quiet = Color(0x291F1B16),
    quietFill = Color(0xFFECE7DF),
    pill = Color(0x121F1B16),
    pillPressed = Color(0x1C1F1B16),
    strike = Color(0xFF4B4742),
    green = Color(0xFF6DE49B),
    scrim = Color(0x661F1B16),
)

val DayDarkPalette = DayPalette(
    dark = true,
    background = Color(0xFF171513),
    card = Color(0xFF211E1B),
    ink = Color(0xFFF4EFE8),
    lead = Color(0x8CF4EFE8),
    meta = Color(0x9EF4EFE8),
    ghost = Color(0x4DF4EFE8),
    rule = Color(0x38F4EFE8),
    quiet = Color(0x33F4EFE8),
    quietFill = Color(0xFF282420),
    pill = Color(0x16F4EFE8),
    pillPressed = Color(0x24F4EFE8),
    strike = Color(0xFFB8B2AA),
    green = Color(0xFF67DE93),
    scrim = Color(0x99000000),
)

val Jakarta = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium, FontStyle.Normal),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold, FontStyle.Normal),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium, FontStyle.Italic),
)

val DayTypography = Typography(
    displayLarge = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 42.sp, lineHeight = 46.sp, letterSpacing = (-1.1).sp),
    headlineLarge = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.7).sp),
    headlineMedium = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 31.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 27.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontFamily = Jakarta, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp),
)

val LocalDayPalette = compositionLocalOf { DayLightPalette }
val LocalDayStrings = compositionLocalOf<UiStrings> { StringsEn }
val LocalDayLanguage = compositionLocalOf { "en" }
val LocalDaySettings = compositionLocalOf { AppSettings() }

fun Rgb.color(alpha: Float = 1f): Color = Color(red = this.r, green = this.g, blue = this.b, alpha = alpha)

fun resolveDark(settings: AppSettings, now: LocalTime = LocalTime.now()): Boolean =
    when (settings.appearance) {
        Appearance.LIGHT -> false
        Appearance.DARK -> true
        Appearance.AUTO -> {
            // Follow the user's own day/night boundaries: light from the
            // configured morning start, ink-dark from the configured night
            // start. Defaults are 06:00 and 19:00.
            dev.daytoday.android.engine.DayLogic.isDarkByClock(settings.autoLightTime, settings.autoDarkTime, now)
        }
    }

@Composable
fun DayTheme(
    dark: Boolean,
    language: String,
    settings: AppSettings,
    content: @Composable () -> Unit,
) {
    val palette = if (dark) DayDarkPalette else DayLightPalette
    val strings = stringsFor(language)
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.ink,
            onPrimary = palette.background,
            primaryContainer = palette.card,
            onPrimaryContainer = palette.ink,
            secondary = palette.ink,
            onSecondary = palette.background,
            secondaryContainer = palette.quietFill,
            onSecondaryContainer = palette.ink,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.card,
            onSurface = palette.ink,
            surfaceVariant = palette.quietFill,
            onSurfaceVariant = palette.meta,
            surfaceContainer = palette.card,
            surfaceContainerHigh = palette.quietFill,
            surfaceContainerHighest = palette.quietFill,
            outline = palette.rule,
            outlineVariant = palette.rule,
            scrim = palette.scrim,
        )
    } else {
        lightColorScheme(
            primary = palette.ink,
            onPrimary = Color.White,
            primaryContainer = palette.card,
            onPrimaryContainer = palette.ink,
            secondary = palette.ink,
            onSecondary = Color.White,
            secondaryContainer = palette.quietFill,
            onSecondaryContainer = palette.ink,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.card,
            onSurface = palette.ink,
            surfaceVariant = palette.quietFill,
            onSurfaceVariant = palette.meta,
            surfaceContainer = palette.card,
            surfaceContainerHigh = palette.quietFill,
            surfaceContainerHighest = palette.quietFill,
            outline = palette.rule,
            outlineVariant = palette.rule,
            scrim = palette.scrim,
        )
    }

    CompositionLocalProvider(
        LocalDayPalette provides palette,
        LocalDayStrings provides strings,
        LocalDayLanguage provides language,
        LocalDaySettings provides settings,
    ) {
        MaterialTheme(colorScheme = scheme, typography = DayTypography, content = content)
    }
}
