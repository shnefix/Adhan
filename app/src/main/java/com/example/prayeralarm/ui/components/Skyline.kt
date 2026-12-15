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
import com.example.prayeralarm.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val UNITS_WIDE = 200f
private const val UNITS_TALL = 92f

/**
 * Mosque silhouette standing on the bottom edge. It keeps its proportions; the ground and
 * the distance between the minarets stretch to the full width.
 */
@Composable
fun MosqueSkyline(modifier: Modifier = Modifier) {
    val fill = NavyCard
    val outline = NavyBorder
    val gold = GoldPrimary
    Canvas(modifier) {
        val u = min(size.width / UNITS_WIDE, size.height / UNITS_TALL)
        val mid = size.width / 2
        val base = size.height
        fun y(units: Float) = base - (UNITS_TALL - units) * u
        val minarets = listOf(size.width * 0.135f, size.width * 0.865f)

        val shape = Path().apply {
            moveTo(0f, base)
            lineTo(0f, y(69f))
            minarets.forEachIndexed { index, x ->
                if (index == 1) {
                    lineTo(mid - 44 * u, y(69f))
                    lineTo(mid - 44 * u, y(53f))
                    lineTo(mid - 34 * u, y(53f))
                    cubicTo(mid - 34 * u, y(31f), mid - 10 * u, y(27f), mid, y(9f))
                    cubicTo(mid + 10 * u, y(27f), mid + 34 * u, y(31f), mid + 34 * u, y(53f))
                    lineTo(mid + 44 * u, y(53f))
                    lineTo(mid + 44 * u, y(69f))
                }
                lineTo(x - 5 * u, y(69f))
                lineTo(x - 5 * u, y(23f))
                lineTo(x, y(11f))
                lineTo(x + 5 * u, y(23f))
                lineTo(x + 5 * u, y(69f))
            }
            lineTo(size.width, y(69f))
            lineTo(size.width, base)
        }
        drawPath(shape, fill)
        // The path is left open at the bottom, so the ground runs into whatever follows.
        drawPath(shape, outline, style = Stroke(1.dp.toPx()))

        drawLine(gold, Offset(mid, y(9f)), Offset(mid, y(1f)), 1.6f * u, StrokeCap.Round)
        minarets.forEach { x ->
            drawRoundRect(gold, Offset(x - 1.8f * u, y(31f)), Size(3.6f * u, 8 * u), CornerRadius(1.8f * u))
        }
        val door = Path().apply {
            moveTo(mid - 8 * u, base)
            lineTo(mid - 8 * u, y(73f))
            quadraticTo(mid - 8 * u, y(65f), mid, y(60f))
            quadraticTo(mid + 8 * u, y(65f), mid + 8 * u, y(73f))
            lineTo(mid + 8 * u, base)
            close()
        }
        drawPath(door, gold)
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
