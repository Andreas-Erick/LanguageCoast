package com.andreaserick.languagecoast.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.andreaserick.languagecoast.resources.Res
import com.andreaserick.languagecoast.resources.onest
import org.jetbrains.compose.resources.Font

/** Onest (SIL Open Font License, see docs/licenses); a single variable font file covers every weight. */
@Composable
private fun onest() = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(Res.font.onest, weight = weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    }
)

/**
 * The app's type scale, all in Onest: headlines in a calm medium weight, text regular or medium, labels medium
 * to semibold. Scripts Onest doesn't cover (Arabic, Chinese and so on) fall back to the platform's font, so a
 * card in any language still shows.
 *
 * Screens should use these styles rather than their own font sizes, which is what keeps the app consistent.
 */
@Composable
fun coastTypography(): Typography {
    val family = onest()

    fun style(size: Int, lineHeight: Int, weight: FontWeight, letterSpacing: TextUnit = 0.sp) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = letterSpacing
    )

    return Typography(
        displayLarge = style(52, 56, FontWeight.Medium, (-1).sp),
        displayMedium = style(44, 48, FontWeight.Medium, (-0.8).sp),
        displaySmall = style(36, 40, FontWeight.Medium, (-0.6).sp),
        headlineLarge = style(32, 36, FontWeight.Medium, (-0.5).sp),
        headlineMedium = style(27, 32, FontWeight.Medium, (-0.4).sp),
        headlineSmall = style(23, 28, FontWeight.Medium, (-0.2).sp),
        titleLarge = style(20, 26, FontWeight.Medium, (-0.1).sp),
        titleMedium = style(17, 23, FontWeight.Medium),
        titleSmall = style(15, 20, FontWeight.Medium),
        bodyLarge = style(16, 24, FontWeight.Normal),
        bodyMedium = style(14, 20, FontWeight.Normal),
        bodySmall = style(13, 18, FontWeight.Normal),
        labelLarge = style(16, 22, FontWeight.SemiBold),
        labelMedium = style(14, 20, FontWeight.Medium),
        labelSmall = style(12, 16, FontWeight.Medium)
    )
}

/** Enables tabular numerals (`tnum`) so counters, timers, download progress, and stats never jitter horizontally. */
val TextStyle.tabular: TextStyle
    get() = copy(fontFeatureSettings = "tnum")
