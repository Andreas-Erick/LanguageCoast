package com.andreaserick.languagecoast.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.andreaserick.languagecoast.data.Rank
import com.andreaserick.languagecoast.ui.theme.SunlitText
import com.andreaserick.languagecoast.ui.theme.TextPrimary
import com.andreaserick.languagecoast.ui.theme.TextSecondary

/**
 * The moment a streak reaches a new rank: its medal rising in a glow of the rank's colour, its name and motto,
 * and the next one to aim for, until [onDismiss]. Shown in place of the end of the session that reached it.
 */
@Composable
fun RankUpView(rank: Rank, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val reducedMotion = LocalReducedMotion.current
    val rise = remember(rank) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(rank, reducedMotion) {
        if (reducedMotion) rise.snapTo(1f)
        else rise.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessVeryLow))
    }
    val accent = rankAccent(rank)
    PlatformBackHandler(onBack = onDismiss)
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val center = Offset(size.width / 2f, size.height * 0.34f)
                val radius = size.width * 0.9f
                drawCircle(
                    Brush.radialGradient(
                        0f to accent.copy(alpha = 0.38f * rise.value), 0.45f to accent.copy(alpha = 0.10f * rise.value), 1f to Color.Transparent,
                        center = center, radius = radius
                    ),
                    radius = radius, center = center
                )
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(ScreenMargin)
                .semantics { liveRegion = LiveRegionMode.Polite }
        ) {
            Text("RANK UP", style = MaterialTheme.typography.labelLarge, color = SunlitText)
            Spacer(modifier = Modifier.height(20.dp))
            RankMedal(
                rank = rank,
                size = 240.dp,
                modifier = Modifier.graphicsLayer {
                    val scale = 0.6f + 0.4f * rise.value
                    scaleX = scale
                    scaleY = scale
                    alpha = rise.value.coerceIn(0f, 1f)
                    translationY = (1f - rise.value) * 60.dp.toPx()
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("RANK ${rank.numeral} · ${rank.span.uppercase()}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(
                rank.title,
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                rank.motto,
                style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
            rank.next?.let { next ->
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    "Next: ${next.title}, at ${next.days} days in a row.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
            CoastButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = ButtonHeight)) {
                Text("Keep going")
            }
        }
    }
}
