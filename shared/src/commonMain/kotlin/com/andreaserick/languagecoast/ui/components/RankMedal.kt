package com.andreaserick.languagecoast.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.andreaserick.languagecoast.data.Rank
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The medal of [rank]: a forged badge that gains material and detail up the ladder. Iron, copper and bronze
 * coins at first; silver hexagons with enamel and gems; gold and rose-gold stars with wings; then platinum,
 * aurora steel, white gold and the iridescent Polyglot with a sunburst, an orbiting moon and a crown.
 *
 * Drawn in a 180 by 164 design space (the medal's centre at 90, 88), scaled to [size]. The higher ranks move
 * (sparkles, the turning sunburst, the moon), unless [animated] is off or the phone asks for less motion.
 *
 * @param locked Not earned yet: drawn in greys, dimmed, and still.
 */
@Composable
fun RankMedal(rank: Rank, size: Dp, modifier: Modifier = Modifier, locked: Boolean = false, animated: Boolean = true) {
    val look = remember(rank, locked) { MedalLook.of(rank).let { if (locked) it.greyed() else it } }
    val shapes = remember(rank) { MedalShapes(rank) }
    val textMeasurer = rememberTextMeasurer()
    val moving = animated && !locked && rank.tier >= 7 && !LocalReducedMotion.current
    var sparkle = 0f
    var turn = 0f
    var orbit = 0f
    if (moving) {
        val transition = rememberInfiniteTransition(label = "medal")
        sparkle = transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2_600, easing = LinearEasing)), label = "sparkle").value
        turn = transition.animateFloat(0f, 360f, infiniteRepeatable(tween(80_000, easing = LinearEasing)), label = "turn").value
        orbit = transition.animateFloat(0f, 1f, infiniteRepeatable(tween(10_000, easing = LinearEasing)), label = "orbit").value
    }
    val description = "Rank ${rank.tier}, ${rank.title}" + if (locked) ", not earned yet" else ""
    // A medal not earned yet is a faded grey, which sits back on Snow and Polar night alike.
    Canvas(modifier = modifier.size(size).graphicsLayer { alpha = if (locked) 0.55f else 1f }.semantics { contentDescription = description }) {
        val s = this.size.width / VIEW_WIDTH
        translate(left = VIEW_LEFT * s, top = VIEW_TOP * s) {
            scale(scale = s, pivot = Offset.Zero) {
                drawMedal(rank, look, shapes, if (moving) turn else 0f, orbit, sparkle, moving, locked)
                // The numeral on the ribbon.
                val numeral = textMeasurer.measure(
                    rank.numeral,
                    TextStyle(color = Color.White, fontSize = (11f / density / fontScale).sp, fontWeight = FontWeight.Bold, letterSpacing = (1.2f / density / fontScale).sp)
                )
                drawText(numeral, topLeft = Offset(80f - numeral.size.width / 2f, 131f - numeral.size.height / 2f))
            }
        }
    }
}

/** [rank]'s own colour, from its medal: for a glow or a label that goes with it. */
fun rankAccent(rank: Rank): Color = MedalLook.of(rank).accent

// The design space: content reaches from x -10 to 170 and y -14 to 150 around a medal centred at (80, 74).
private const val VIEW_WIDTH = 180f
private const val VIEW_LEFT = 10f
private const val VIEW_TOP = 14f
private val CENTER = Offset(80f, 74f)

/** The colours and emblem of one rank's medal. */
private data class MedalLook(
    /** Five stops of the metal, light to dark and back, for its sheen. */
    val metal: List<Color>,
    val enamelLight: Color,
    val enamelDark: Color,
    /** The rank's own colour: emblem, ticks, aura. */
    val accent: Color,
    val gemLight: Color,
    val gemDark: Color,
    val ribbonTop: Color,
    val ribbonBottom: Color,
    val emblem: String,
    val emblemFill: Color
) {
    /** The same medal in greys, for a rank not earned yet. */
    fun greyed(): MedalLook {
        fun Color.grey(): Color { val l = luminance() * 0.45f + 0.3f; return Color(l, l, l, alpha) }
        return copy(
            metal = metal.map { it.grey() }, enamelLight = enamelLight.grey(), enamelDark = enamelDark.grey(),
            accent = accent.grey(), gemLight = gemLight.grey(), gemDark = gemDark.grey(),
            ribbonTop = ribbonTop.grey(), ribbonBottom = ribbonBottom.grey(), emblemFill = emblemFill.grey()
        )
    }

    companion object {
        private val SILVER = listOf(Color(0xFFFFFFFF), Color(0xFFBAC6D0), Color(0xFF545F6A), Color(0xFF9AA7B3), Color(0xFFF2F6F9))
        private val GOLD = listOf(Color(0xFFFFF6D6), Color(0xFFE3B54E), Color(0xFF7A5414), Color(0xFFC9962E), Color(0xFFFFE9A8))

        fun of(rank: Rank): MedalLook = when (rank) {
            Rank.Spark -> MedalLook(listOf(Color(0xFFECEFF3), Color(0xFFA3AAB3), Color(0xFF474D55), Color(0xFF8A919A), Color(0xFFDCE1E7)),
                Color(0xFF2C323B), Color(0xFF101318), Color(0xFFD6DCE4), Color(0xFFFFFFFF), Color(0xFF9AA3AD), Color(0xFF7D848D), Color(0xFF3E444C),
                "M12 2L14 10L22 12L14 14L12 22L10 14L2 12L10 10Z", Color(0x33D6DCE4))
            Rank.Ember -> MedalLook(listOf(Color(0xFFFFE2CC), Color(0xFFE08A55), Color(0xFF6E2E10), Color(0xFFC4662E), Color(0xFFFFCBA6)),
                Color(0xFF3E1C0C), Color(0xFF160803), Color(0xFFFF9A5C), Color(0xFFFFD8B4), Color(0xFFE0551C), Color(0xFFC9582A), Color(0xFF64240C),
                "M12 2c0 4 6 6 6 12a6 6 0 01-12 0c0-3 1.5-5 3-6 0 2 1 3 2.5 3.5C11 9 10.5 5 12 2z", Color(0x4DFF9A5C))
            Rank.Lantern -> MedalLook(listOf(Color(0xFFFFF2CC), Color(0xFFD8A64E), Color(0xFF664410), Color(0xFFB8873A), Color(0xFFFFE6A6)),
                Color(0xFF382809), Color(0xFF130C02), Color(0xFFFFC94D), Color(0xFFFFF2B8), Color(0xFFE0A21A), Color(0xFFBC8A2C), Color(0xFF56390A),
                "M10 3h4M12 3V1.5M7.5 7c0-2 2-3 4.5-3s4.5 1 4.5 3M7 7h10l-1.2 11H8.2zM12 10.5c1.2 1.2 1.2 3 0 4.5-1.2-1.5-1.2-3.3 0-4.5zM9 21h6", Color(0x38FFC94D))
            Rank.Compass -> MedalLook(SILVER, Color(0xFF1B3D5A), Color(0xFF07121C), Color(0xFF9ED0F0), Color(0xFFE6F6FF), Color(0xFF5FA8DA), Color(0xFF3E6F94), Color(0xFF16304A),
                "M3 12a9 9 0 1018 0 9 9 0 10-18 0M15.5 8.5l-2 5-5 2 2-5zM12 1.5v2M12 20.5v2", Color(0x269ED0F0))
            Rank.Wayfarer -> MedalLook(SILVER, Color(0xFF124434), Color(0xFF03120C), Color(0xFF6EE0B0), Color(0xFFCCFFEA), Color(0xFF1F9E6E), Color(0xFF2E8A62), Color(0xFF0C3E2A),
                "M2 20l7-12 4 6 3-4 6 10zM7.5 10.5l1.5 1 1.5-1", Color(0x386EE0B0))
            Rank.Navigator -> MedalLook(SILVER, Color(0xFF16307A), Color(0xFF040A22), Color(0xFF8FB0FF), Color(0xFFDCE6FF), Color(0xFF3A63E8), Color(0xFF3456C4), Color(0xFF121F56),
                "M5 12a7 7 0 1014 0 7 7 0 10-14 0M9.5 12a2.5 2.5 0 105 0 2.5 2.5 0 10-5 0M12 2v7.5M12 14.5V22M2 12h7.5M14.5 12H22M4.9 4.9l5.3 5.3M13.8 13.8l5.3 5.3M19.1 4.9l-5.3 5.3M10.2 13.8l-5.3 5.3", Color.Transparent)
            Rank.Voyager -> MedalLook(GOLD, Color(0xFF331C5E), Color(0xFF0D061E), Color(0xFFC4A5FF), Color(0xFFEEE2FF), Color(0xFF7A45E8), Color(0xFF6A3CC8), Color(0xFF26105A),
                "M12 3v14M12 3l7 12h-7M11 6l-6 9h6M3 18h18l-2.5 3.5h-13z", Color(0x38C4A5FF))
            Rank.Cartographer -> MedalLook(listOf(Color(0xFFFFEFE8), Color(0xFFE7A08E), Color(0xFF74352C), Color(0xFFC97A68), Color(0xFFFFDBCF)),
                Color(0xFF44102A), Color(0xFF13030A), Color(0xFFFF8FA3), Color(0xFFFFD6DF), Color(0xFFE0244E), Color(0xFFC42A4A), Color(0xFF580C1E),
                "M3 6l6-3 6 3 6-3v15l-6 3-6-3-6 3zM9 3v15M15 6v15M5.5 12.5l2-1M16.5 10.5l2-1", Color(0x29FF8FA3))
            Rank.Luminary -> MedalLook(GOLD, Color(0xFF422C04), Color(0xFF130B00), Color(0xFFFFD06A), Color(0xFFFFF5CC), Color(0xFFF0A000), Color(0xFFD08A00), Color(0xFF5E3C00),
                "M7 12a5 5 0 1010 0 5 5 0 10-10 0M12 1v3M12 20v3M1 12h3M20 12h3M4.2 4.2l2.1 2.1M17.7 17.7l2.1 2.1M4.2 19.8l2.1-2.1M17.7 6.3l2.1-2.1", Color(0x59FFD06A))
            Rank.Lodestar -> MedalLook(listOf(Color(0xFFFFFFFF), Color(0xFFD4E0EE), Color(0xFF647792), Color(0xFFAFC0D6), Color(0xFFF4F8FF)),
                Color(0xFF123060), Color(0xFF030916), Color(0xFFBFE3FF), Color(0xFFFFFFFF), Color(0xFF7EC2FF), Color(0xFF3D74C4), Color(0xFF122A58),
                "M12 1.5L13.6 10.4L22.5 12L13.6 13.6L12 22.5L10.4 13.6L1.5 12L10.4 10.4ZM12 6.5L12.9 11.1L17.5 12L12.9 12.9L12 17.5L11.1 12.9L6.5 12L11.1 11.1Z", Color(0x4DBFE3FF))
            Rank.Meridian -> MedalLook(listOf(Color(0xFFF0FFFA), Color(0xFF8FE0D0), Color(0xFF275860), Color(0xFF6FB8B0), Color(0xFFE0FFF6)),
                Color(0xFF0C3640), Color(0xFF02080C), Color(0xFF7FF0CE), Color(0xFFD6FFF2), Color(0xFF2FC79A), Color(0xFF2FA88A), Color(0xFF4E30B0),
                "M3 12a9 9 0 1018 0 9 9 0 10-18 0M12 3c-3.2 2.5-3.2 15.5 0 18M12 3c3.2 2.5 3.2 15.5 0 18M3.6 8.5h16.8M3.6 15.5h16.8", Color(0x1F7FF0CE))
            Rank.Zenith -> MedalLook(listOf(Color(0xFFFFFDF2), Color(0xFFEED9A8), Color(0xFF86693A), Color(0xFFD4BC85), Color(0xFFFFF8E0)),
                Color(0xFF261A54), Color(0xFF070314), Color(0xFFFFE08A), Color(0xFFFFF8D8), Color(0xFFE8B530), Color(0xFF5A3FB8), Color(0xFF201258),
                "M2 19h20M5 19a7 7 0 0114 0M12 3l1 3 3 1-3 1-1 3-1-3-3-1 3-1z", Color(0x40FFE08A))
            Rank.Polyglot -> MedalLook(listOf(Color(0xFFFFE3A3), Color(0xFFFB7185), Color(0xFF7C4DEB), Color(0xFF45D4C0), Color(0xFFFFF1D6)),
                Color(0xFF2A0E3A), Color(0xFF06020C), Color(0xFFFFB3C4), Color(0xFFFFFFFF), Color(0xFFFB7185), Color(0xFFFB7185), Color(0xFF7C4DEB),
                "M12 21V9M12 13L7 8M12 13l5-5M12 17l-3.5-2.5M12 17l3.5-2.5M12 4v.1M7 7.9v.1M17 7.9v.1M5 13v.1M19 13v.1", Color.Transparent)
        }
    }
}

/** The geometry of one rank's medal, worked out once. */
private class MedalShapes(rank: Rank) {
    val tier = rank.tier
    val round = tier <= 3
    val hex = tier in 4..6
    val outerRadius = when { round -> 44f; hex -> 47f; tier <= 9 -> 51f; else -> 53f }
    val innerRadius = when { round -> 35f; hex -> 37f; tier <= 9 -> 35f; else -> 37f }
    val outer: Path = when {
        round -> circle(outerRadius)
        hex -> polygon(6, 47f, 0f)
        tier <= 9 -> polygon(16, 51f, 42f)
        else -> polygon(24, 53f, 45f)
    }
    val inner: Path = if (hex) polygon(6, 37f, 0f) else circle(innerRadius)
    val emblem: Path = PathParser().parsePathString(MedalLook.of(rank).emblem).toPath()
    val ticks: Path = Path().apply {
        for (k in 0 until 48) {
            val a = at(innerRadius - if (k % 4 == 0) 6f else 4.5f, k * 7.5f)
            val b = at(innerRadius - 2.5f, k * 7.5f)
            moveTo(a.x, a.y); lineTo(b.x, b.y)
        }
    }
    val rose: Path = Path().apply {
        for (k in 0 until 8) { val p = at(innerRadius - 7f, k * 45f - 90f); moveTo(CENTER.x, CENTER.y); lineTo(p.x, p.y) }
    }
    /** Where gems sit, with their size: the corners of a hexagon, the points of a star. */
    val gems: List<Pair<Offset, Float>> = when {
        tier == 5 -> listOf(0, 2, 4).map { at(47f, -90f + it * 60f) to 4.2f }
        tier == 6 -> (0 until 6).map { at(47f, -90f + it * 60f) to 4.2f }
        tier in 7..9 -> (0 until 8).map { at(51f, -90f + it * 45f) to if (it == 0) 4.4f else 3.2f }
        tier >= 10 -> (0 until 12).map { at(53f, -90f + it * 30f) to if (it == 0) 4.6f else 3f }
        else -> emptyList()
    }.filter { it.first.y < 118f }
    val rays: Path? = if (tier < 9) null else Path().apply {
        val n = if (tier >= 11) 24 else 16
        val half = if (n == 24) 3.2f else 4.2f
        for (k in 0 until n) {
            val deg = -90f + k * 360f / n
            val tip = if (k % 2 == 1) (if (tier >= 11) 64f else 62f) else (if (tier >= 11) 78f else 72f)
            val a = at(46f, deg - half); val b = at(tip, deg); val c = at(46f, deg + half)
            moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close()
        }
    }
    /** Feathers of one wing, lowest last so it lies on top: (angle, length). */
    val feathers: List<Pair<Float, Float>> = if (tier < 7) emptyList() else {
        val n = if (tier >= 11) 5 else if (tier >= 9) 4 else 3
        (n - 1 downTo 0).map { k -> (-8f + k * (66f / (n - 1))) to (30f + k * (26f / (n - 1))) }
    }
    val sparkles: List<Offset> = listOf(Offset(24f, 26f), Offset(138f, 34f), Offset(146f, 104f), Offset(14f, 100f), Offset(80f, -10f))
        .take(if (tier >= 11) 5 else if (tier >= 9) 3 else if (tier >= 7) 2 else 0)

    companion object {
        fun at(r: Float, degrees: Float): Offset {
            val a = degrees * PI.toFloat() / 180f
            return Offset(CENTER.x + r * cos(a), CENTER.y + r * sin(a))
        }

        fun circle(r: Float) = Path().apply { addOval(androidx.compose.ui.geometry.Rect(CENTER, r)) }

        fun polygon(n: Int, rOut: Float, rIn: Float) = Path().apply {
            for (k in 0 until n) {
                val p = at(if (rIn > 0f && k % 2 == 1) rIn else rOut, -90f + k * 360f / n)
                if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
    }
}

private val FEATHER: Path = PathParser().parsePathString("M0 0C-10 -8 -32 -10 -46 0C-32 6 -10 6 0 0Z").toPath()
private val CROWN: Path = PathParser().parsePathString("M60 28L56 7L68 16L74 -2L80 11L86 -2L92 16L104 7L100 28Z").toPath()
private val RIBBON: Path = PathParser().parsePathString("M46 119H114L110 130.5L114 142H46L50 130.5Z").toPath()
private val TAIL_LEFT: Path = PathParser().parsePathString("M46 124H31L36.5 132L31 140H46Z").toPath()
private val TAIL_RIGHT: Path = PathParser().parsePathString("M114 124H129L123.5 132L129 140H114Z").toPath()

private fun DrawScope.drawMedal(rank: Rank, look: MedalLook, shapes: MedalShapes, turn: Float, orbit: Float, sparkle: Float, moving: Boolean, locked: Boolean) {
    val tier = rank.tier
    val m = look.metal
    val metal = Brush.linearGradient(
        0f to m[0], 0.3f to m[1], 0.55f to m[2], 0.8f to m[3], 1f to m[4],
        start = CENTER - Offset(56f, 56f), end = CENTER + Offset(56f, 56f)
    )
    val dark = m[2]

    // The aura behind everything, stronger up the ladder.
    if (tier >= 4) {
        val strength = minOf(1f, 0.35f + tier * 0.05f)
        drawCircle(
            Brush.radialGradient(
                0f to look.accent.copy(alpha = 0.55f * strength), 0.55f to look.accent.copy(alpha = 0.12f * strength), 1f to Color.Transparent,
                center = CENTER, radius = 80f
            ),
            radius = 80f, center = CENTER
        )
    }

    shapes.rays?.let { rays ->
        rotate(turn, pivot = CENTER) {
            drawPath(rays, metal)
            drawPath(rays, dark, style = Stroke(width = 0.5f, join = StrokeJoin.Round))
        }
    }

    if (tier >= 11 && !locked) {
        rotate(-18f, pivot = CENTER) {
            drawOval(look.accent.copy(alpha = 0.75f), topLeft = Offset(8f, 55f), size = Size(144f, 38f), style = Stroke(width = 1f))
            val a = orbit * 2 * PI.toFloat()
            drawCircle(Color.White, radius = 2.8f, center = Offset(80f + 72f * cos(a), 74f + 19f * sin(a)))
        }
    }

    if (shapes.feathers.isNotEmpty()) {
        val featherBrush = Brush.horizontalGradient(0f to look.accent, 0.4f to m[1], 1f to m[0], startX = -46f, endX = 0f)
        for (mirrored in listOf(false, true)) {
            withTransform({ if (mirrored) scale(-1f, 1f, pivot = Offset(80f, 0f)) }) {
                for ((angle, length) in shapes.feathers) {
                    withTransform({
                        translate(52f, 82f)
                        rotate(angle, pivot = Offset.Zero)
                        scale(length / 46f, 1f, pivot = Offset.Zero)
                    }) {
                        drawPath(FEATHER, featherBrush)
                        drawPath(FEATHER, dark, style = Stroke(width = 0.8f))
                        drawLine(dark.copy(alpha = 0.6f), Offset(-3f, 0f), Offset(-40f, -0.5f), strokeWidth = 0.6f)
                    }
                }
            }
        }
    }

    if (tier >= 12) {
        drawPath(CROWN, Brush.verticalGradient(0f to m[0], 0.5f to m[1], 1f to m[2], startY = -2f, endY = 28f))
        drawPath(CROWN, dark, style = Stroke(width = 1f, join = StrokeJoin.Round))
        drawLine(dark, Offset(60f, 24f), Offset(100f, 24f), strokeWidth = 1f)
        val gem = Brush.linearGradient(listOf(look.gemLight, look.gemDark), start = Offset(50f, -5f), end = Offset(110f, 25f))
        listOf(Offset(56f, 7f), Offset(74f, -2f), Offset(86f, -2f), Offset(104f, 7f)).forEach { drawCircle(gem, 2.6f, it) }
        drawGem(Offset(80f, 18f), 5f, look, dark)
    }

    // The frame, the rope ring of the early coins, the enamel, its ticks and the emblem.
    drawPath(shapes.outer, metal)
    drawPath(shapes.outer, dark, style = Stroke(width = 1.2f, join = StrokeJoin.Round))
    if (tier == 2 || tier == 3) {
        drawCircle(dark.copy(alpha = 0.8f), radius = 39.5f, center = CENTER, style = Stroke(width = 2.6f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(1.6f, 1.8f))))
    }
    drawPath(shapes.inner, Brush.radialGradient(listOf(look.enamelLight, look.enamelDark), center = CENTER - Offset(0f, 8f), radius = shapes.innerRadius * 1.4f))
    drawPath(shapes.inner, m[0], style = Stroke(width = 1f, join = StrokeJoin.Round))
    drawPath(shapes.rose, look.accent.copy(alpha = 0.12f), style = Stroke(width = 1f))
    drawPath(shapes.ticks, look.accent.copy(alpha = 0.45f), style = Stroke(width = 0.8f))

    withTransform({ translate(62f, 56f); scale(1.5f, 1.5f, pivot = Offset.Zero) }) {
        if (look.emblemFill.alpha > 0f) drawPath(shapes.emblem, look.emblemFill)
        drawPath(shapes.emblem, look.enamelDark, style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(
            shapes.emblem,
            Brush.linearGradient(listOf(Color.White, look.accent), start = Offset.Zero, end = Offset(24f, 24f)),
            style = Stroke(width = 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    shapes.gems.forEach { (at, size) -> drawGem(at, size, look, dark) }

    // A soft highlight on the upper left, as if lit from there.
    drawOval(
        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.38f), Color.Transparent), center = Offset(66f, 50f), radius = 26f),
        topLeft = Offset(40f, 39f), size = Size(52f, 22f)
    )

    // The ribbon with the numeral (drawn by the caller, which has the text measurer).
    drawPath(TAIL_LEFT, look.ribbonBottom); drawPath(TAIL_LEFT, dark, style = Stroke(width = 0.8f, join = StrokeJoin.Round))
    drawPath(TAIL_RIGHT, look.ribbonBottom); drawPath(TAIL_RIGHT, dark, style = Stroke(width = 0.8f, join = StrokeJoin.Round))
    drawPath(RIBBON, Brush.verticalGradient(listOf(look.ribbonTop, look.ribbonBottom), startY = 119f, endY = 142f))
    drawPath(RIBBON, m[0], style = Stroke(width = 1f, join = StrokeJoin.Round))
    drawLine(Color.White.copy(alpha = 0.35f), Offset(50f, 121.5f), Offset(110f, 121.5f), strokeWidth = 0.8f)

    // Sparkles, each twinkling in its own turn; a medal not earned yet has none.
    if (!locked) shapes.sparkles.forEachIndexed { i, p ->
        val phase = ((sparkle + i * 0.27f) % 1f)
        val alpha = if (moving) sin(phase * PI.toFloat()).let { it * it } else 0.7f
        drawSparkle(p, 6f, Color.White.copy(alpha = alpha))
    }
}

/** A cut gem: a diamond with a lit facet. */
private fun DrawScope.drawGem(at: Offset, size: Float, look: MedalLook, edge: Color) {
    val path = Path().apply {
        moveTo(at.x, at.y - size); lineTo(at.x + size * 0.75f, at.y); lineTo(at.x, at.y + size); lineTo(at.x - size * 0.75f, at.y); close()
    }
    drawPath(path, Brush.linearGradient(listOf(look.gemLight, look.gemDark), start = at - Offset(size, size), end = at + Offset(size, size)))
    drawPath(path, edge, style = Stroke(width = 0.6f))
    drawCircle(Color.White.copy(alpha = 0.85f), radius = size * 0.22f, center = at - Offset(size * 0.22f, size * 0.38f))
}

/** A four-pointed twinkle. */
private fun DrawScope.drawSparkle(at: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(at.x, at.y - size)
        quadraticTo(at.x, at.y, at.x + size, at.y)
        quadraticTo(at.x, at.y, at.x, at.y + size)
        quadraticTo(at.x, at.y, at.x - size, at.y)
        quadraticTo(at.x, at.y, at.x, at.y - size)
        close()
    }
    drawPath(path, color)
}
