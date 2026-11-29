package com.andreaserick.languagecoast.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.andreaserick.languagecoast.data.SunLocation
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.andreaserick.languagecoast.ui.components.LocalReducedMotion
import com.andreaserick.languagecoast.ui.components.rememberSystemReducedMotion

/**
 * How the app is lit: following the sun through the day (sunrise, midday, evening, sunset, night), as the
 * device is set (dark or light, or switching by itself), the original navy-and-gold look, always dark, or
 * always light.
 */
enum class ThemeMode(val key: String, val label: String) {
    Sun("sun", "Follow the sun"),
    System("system", "Like the phone"),
    Classic("classic", "Classic"),
    Dark("dark", "Dark"),
    Light("light", "Light");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: Sun
    }
}

/**
 * The palette [this] mode shows at [now] in [zone] (and at [location], if the user lets the app use it), on a
 * phone that is itself set dark or not ([systemDark]). Dark is the night look and Light the midday one.
 */
fun ThemeMode.paletteAt(
    systemDark: Boolean,
    now: Instant = Clock.System.now(),
    zone: TimeZone = TimeZone.currentSystemDefault(),
    location: SunLocation? = null
): CoastPalette = when (this) {
    ThemeMode.Sun -> SkyClock.skyAt(now, zone, location).palette
    ThemeMode.System -> if (systemDark) NightPalette else MiddayPalette
    ThemeMode.Classic -> ClassicPalette
    ThemeMode.Dark -> NightPalette
    ThemeMode.Light -> MiddayPalette
}

/**
 * The "Language Coast" color scheme for [p]. Material components pick their colors from here, so dialogs,
 * sheets, menus and pickers match the app without setting colors on each one.
 */
private fun colorScheme(p: CoastPalette): ColorScheme {
    val base = if (p.isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = p.sunlit,
        onPrimary = p.onSunlit,

        primaryContainer = p.surfaceSelected,
        onPrimaryContainer = p.textPrimary,

        secondary = p.surfBlue,
        onSecondary = p.onColored,

        secondaryContainer = p.surfaceSelected,
        onSecondaryContainer = p.textPrimary,

        tertiary = p.coralText,
        onTertiary = p.onColored,

        tertiaryContainer = p.surfaceSelected,
        onTertiaryContainer = p.textPrimary,

        background = p.oceanGround,
        onBackground = p.textPrimary,

        surface = p.oceanGround,
        onSurface = p.textPrimary,

        surfaceVariant = p.surfaceRaised,
        onSurfaceVariant = p.textSecondary,

        // Bottom sheets use Low, menus plain, dialogs High, and the time picker's dial Highest.
        // Sheets, menus and dialogs sit on top of everything, so they get the glass tones made solid.
        surfaceContainerLowest = p.navGround,
        surfaceContainerLow = p.surfaceCard.compositeOver(p.oceanGround),
        surfaceContainer = p.surfaceRaised.compositeOver(p.oceanGround),
        surfaceContainerHigh = p.surfaceCard.compositeOver(p.oceanGround),
        surfaceContainerHighest = p.surfaceRaised.compositeOver(p.oceanGround),

        outline = p.textSecondary,
        outlineVariant = p.surfaceSelected,

        error = p.coralText,
        onError = p.onColored
    )
}

// Aurora's "rounder" corners: groups and cards 32dp like One UI's, sheets and dialogs the same, and every
// button, chip and field a full pill.
private val CoastShapes = Shapes(
    // Material's menus use this one.
    extraSmall = RoundedCornerShape(16.dp),
    // Chips, small tiles and fields that aren't pills.
    small = RoundedCornerShape(18.dp),
    // Buttons and text fields: pills.
    medium = RoundedCornerShape(percent = 50),
    // Cards and groups.
    large = RoundedCornerShape(32.dp),
    // The flashcard, sheets and dialogs.
    extraLarge = RoundedCornerShape(32.dp)
)

/** Translucent, so a chip reads as a step lighter on both the background and a card. */
internal val ChipContainer: Color get() = palette.chipContainer

/**
 * The main theme wrapper for the Language Coast application.
 * Configures the Material 3 color system, rounded shapes, and typography for [mode].
 *
 * @param content The Composable content to be themed.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun LanguageCoastTheme(mode: ThemeMode = ThemeMode.Sun, location: SunLocation? = null, content: @Composable () -> Unit) {
    // Polyglot Studio has one look for now, Aurora, whatever the theme setting says. The setting, the
    // time-of-day palettes and [paletteAt] stay as they are, so they can come back as variants of Aurora.
    val chosen = AuroraPalette
    // The tokens in Color.kt read this. It is set before anything below composes, so the first frame
    // is already in the right palette; a change recomposes whatever read a token.
    if (palette != chosen) palette = chosen
    val reducedMotion = rememberSystemReducedMotion()
    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = colorScheme(chosen),
            shapes = CoastShapes,
            typography = coastTypography(),
            content = content
        )
    }
}

/** Whether the theme currently showing is dark, for platform chrome such as status bar icons. */
val isDarkPalette: Boolean get() = palette.isDark
