package com.example.prayeralarm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.NavyBorder
import com.example.prayeralarm.ui.theme.NavyCard
import com.example.prayeralarm.ui.theme.NavyDark
import com.example.prayeralarm.ui.theme.OnGold
import com.example.prayeralarm.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val UNITS_WIDE = 200f
private const val UNITS_TALL = 92f

/**
 * Tunisian-style mosque standing on the bottom edge: battlements and an arcade along the wall,
 * tile bands on the hall and minarets, a framed double door. It keeps its proportions; the wall
 * and the distance between the minarets stretch to the full width. The finest lines are left
 * out where it is drawn small.
 */
@Composable
fun MosqueSkyline(modifier: Modifier = Modifier) {
    val fill = NavyCard
    val outline = NavyBorder
    val gold = GoldPrimary
    val sky = NavyDark
    val faint = TextSecondary.copy(alpha = 0.45f)
    val onDoor = OnGold
    Canvas(modifier) {
        val u = min(size.width / UNITS_WIDE, size.height / UNITS_TALL)
        val mid = size.width / 2
        val base = size.height
        val fine = u >= 1.dp.toPx()
        val hairline = 1.dp.toPx()
        fun y(units: Float) = base - (UNITS_TALL - units) * u
        val minarets = listOf(size.width * 0.135f, size.width * 0.865f)

        val shape = Path().apply {
            moveTo(0f, base)
            lineTo(0f, y(69f))
            var wallFrom = 0f
            minarets.forEachIndexed { index, x ->
                if (index == 1) {
                    battlements(wallFrom, mid - 44 * u, y(69f), u)
                    lineTo(mid - 44 * u, y(53f))
                    lineTo(mid - 34 * u, y(53f))
                    dome(mid, u, 1f, ::y)
                    lineTo(mid + 44 * u, y(53f))
                    lineTo(mid + 44 * u, y(69f))
                    wallFrom = mid + 44 * u
                }
                battlements(wallFrom, x - 5 * u, y(69f), u)
                lineTo(x - 5 * u, y(23f))
                lineTo(x, y(11f))
                lineTo(x + 5 * u, y(23f))
                lineTo(x + 5 * u, y(69f))
                wallFrom = x + 5 * u
            }
            battlements(wallFrom, size.width, y(69f), u)
            lineTo(size.width, base)
        }
        drawPath(shape, fill)
        // Left open at the bottom, so there is no line under the ground.
        drawPath(shape, outline, style = Stroke(hairline))

        // Arcade, from the door outwards to both edges; plain and wider apart when small.
        var offset = 29 * u
        while (offset + 5 * u <= mid) {
            listOf(mid - offset, mid + offset).forEach { x ->
                val opening = archPath(x, base, 5 * u, 16.5f * u)
                drawPath(opening, sky)
                if (fine) drawPath(opening, gold.copy(alpha = 0.7f), style = Stroke(hairline))
            }
            offset += (if (fine) 16.4f else 24f) * u
        }

        if (fine) {
            val rib = Path().apply {
                moveTo(mid - 17 * u, y(53f))
                dome(mid, u, 0.5f, ::y)
            }
            drawPath(rib, faint, style = Stroke(hairline))

            // Tile band under the dome.
            drawLine(gold, Offset(mid - 41 * u, y(54.5f)), Offset(mid + 41 * u, y(54.5f)), hairline)
            drawLine(gold, Offset(mid - 41 * u, y(59.5f)), Offset(mid + 41 * u, y(59.5f)), hairline)
            drawPath(zigzag(mid - 40 * u, mid + 40 * u, y(58.2f), y(55.8f), 40), gold, style = Stroke(hairline))
        }

        drawLine(gold, Offset(mid, y(9f)), Offset(mid, y(1f)), 1.6f * u, StrokeCap.Round)
        drawCircle(gold, 1.7f * u, Offset(mid, y(6f)))
        minarets.forEach { x ->
            drawRoundRect(gold, Offset(x - 1.8f * u, y(28f)), Size(3.6f * u, 8 * u), CornerRadius(1.8f * u))
            val balcony = Offset(x - 7 * u, y(41f))
            val balconySize = Size(14 * u, 2.8f * u)
            drawRoundRect(fill, balcony, balconySize, CornerRadius(u))
            drawRoundRect(faint, balcony, balconySize, CornerRadius(u), style = Stroke(hairline))
            if (fine) {
                listOf(47f, 52f).forEach { row ->
                    drawPath(zigzag(x - 4.6f * u, x + 4.6f * u, y(row), y(row + 4), 2), gold, style = Stroke(hairline))
                }
            }
        }

        val frame = archPath(mid, base, 11.8f * u, 30.5f * u)
        drawPath(frame, fill)
        drawPath(frame, gold, style = Stroke(1.4.dp.toPx()))
        drawPath(archPath(mid, base, 8 * u, 26.5f * u), gold)
        if (fine) {
            drawLine(onDoor, Offset(mid, y(67.5f)), Offset(mid, base), 1.2.dp.toPx())
            listOf(-2f, 2f).forEach { drawCircle(onDoor, 0.9f * u, Offset(mid + it * u, y(81.5f))) }
        }
    }
}

/** Right-hand continuation of a path at the dome's left foot; [scale] narrows it for the ribs. */
private fun Path.dome(mid: Float, u: Float, scale: Float, y: (Float) -> Float) {
    val foot = 34 * u * scale
    val neck = 10 * u * scale
    cubicTo(mid - foot, y(31f), mid - neck, y(27f), mid, y(9f))
    cubicTo(mid + neck, y(27f), mid + foot, y(31f), mid + foot, y(53f))
}

/** Continues a path from [from] to [to] along the top of a wall with evenly spaced battlements. */
private fun Path.battlements(from: Float, to: Float, top: Float, u: Float) {
    val count = ((to - from) / (7.9f * u)).toInt()
    if (count > 0) {
        val step = (to - from) / count
        repeat(count) { i ->
            val centre = from + step * (i + 0.5f)
            lineTo(centre - 2.3f * u, top)
            lineTo(centre - 2.3f * u, top - 3.8f * u)
            lineTo(centre + 2.3f * u, top - 3.8f * u)
            lineTo(centre + 2.3f * u, top)
        }
    }
    lineTo(to, top)
}

/** Pointed arch standing on [bottom]. */
private fun archPath(centre: Float, bottom: Float, halfWidth: Float, height: Float) = Path().apply {
    val spring = bottom - height + halfWidth * 1.6f
    val bend = bottom - height + halfWidth * 0.6f
    moveTo(centre - halfWidth, bottom)
    lineTo(centre - halfWidth, spring)
    quadraticTo(centre - halfWidth, bend, centre, bottom - height)
    quadraticTo(centre + halfWidth, bend, centre + halfWidth, spring)
    lineTo(centre + halfWidth, bottom)
}

/** [strokes] straight lines between two heights, starting at [first]. */
private fun zigzag(from: Float, to: Float, first: Float, second: Float, strokes: Int) = Path().apply {
    moveTo(from, first)
    for (i in 1..strokes) {
        lineTo(from + (to - from) * i / strokes, if (i % 2 == 0) first else second)
    }
}

/**
 * Crescent and stars at night; by day the sun, crossing from left to right as [dayFraction]
 * goes from 0 (Fajr) to 1 (Maghrib). Null means night.
 */
@Composable
fun SkyLights(dayFraction: Float?, modifier: Modifier = Modifier) {
    val gold = GoldPrimary
    val star = TextSecondary
    Canvas(modifier) {
        if (dayFraction == null) {
            val r = 15.dp.toPx()
            val c = Offset(size.width * 0.84f, size.height * 0.5f)
            val full = Path().apply { addOval(Rect(c, r)) }
            val bite = Path().apply { addOval(Rect(c + Offset(r * 0.45f, -r * 0.3f), r * 0.88f)) }
            drawPath(Path.combine(PathOperation.Difference, full, bite), gold)
            STARS.forEach { (x, y, radius) ->
                drawCircle(star, radius.dp.toPx(), Offset(size.width * x, size.height * y))
            }
        } else {
            val margin = 24.dp.toPx()
            val f = dayFraction.coerceIn(0f, 1f)
            val c = Offset(
                margin + (size.width - 2 * margin) * f,
                size.height * (0.64f - 0.28f * sin(f * PI).toFloat())
            )
            drawCircle(gold, 9.dp.toPx(), c)
            repeat(8) { i ->
                val angle = i * PI / 4
                val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                drawLine(gold, c + dir * 13.dp.toPx(), c + dir * 17.dp.toPx(), 2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

/** x and y as fractions of the sky, radius in dp. */
private val STARS = listOf(
    Triple(0.08f, 0.35f, 1.6f), Triple(0.25f, 0.75f, 1.2f), Triple(0.38f, 0.2f, 1.4f),
    Triple(0.58f, 0.6f, 1.2f), Triple(0.69f, 0.18f, 1.6f), Triple(0.95f, 0.9f, 1.2f)
)
