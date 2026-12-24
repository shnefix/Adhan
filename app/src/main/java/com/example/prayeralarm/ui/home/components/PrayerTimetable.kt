package com.example.prayeralarm.ui.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.prayeralarm.R
import com.example.prayeralarm.domain.model.PrayerType
import com.example.prayeralarm.ui.home.PrayerScheduleItem
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.NavyBorder
import com.example.prayeralarm.ui.theme.NavyDark
import com.example.prayeralarm.ui.theme.OnGold
import com.example.prayeralarm.ui.theme.TextPrimary
import com.example.prayeralarm.ui.theme.TextSecondary
import java.time.Duration
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** Height of the curve from the screen edge to its top. */
private val CURVE_HEIGHT = 80.dp

/** Room for the largest circle, so that every circle is centred on the curve. */
private val CIRCLE_SLOT = 58.dp

/** Free space at each side of the row, as a share of one prayer's column. */
private const val SIDE_WEIGHT = 0.2f

/**
 * Today's five prayers on a curve that fills with gold as the day passes. Passed prayers are
 * solid gold and the next one has a gold ring.
 */
@Composable
fun PrayerTimetable(
    timetable: List<PrayerScheduleItem>,
    remainingSeconds: Long,
    modifier: Modifier = Modifier,
    isPastAllPrayers: Boolean = false
) {
    if (timetable.isEmpty()) return
    val nextIndex = timetable.indexOfFirst { it.isNextPrayer }
    val filled = filledCurve(timetable, remainingSeconds, isPastAllPrayers)
    val track = NavyBorder
    val gold = GoldPrimary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val top = CIRCLE_SLOT.toPx() / 2
                val height = CURVE_HEIGHT.toPx()
                val stroke = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
                // The row of prayers is mirrored in right-to-left languages.
                scale(scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, scaleY = 1f) {
                    drawPath(curve(1f, size.width, top, height), track, style = stroke)
                    if (filled > 0f) drawPath(curve(filled, size.width, top, height), gold, style = stroke)
                }
            }
    ) {
        Spacer(Modifier.weight(SIDE_WEIGHT))
        timetable.forEachIndexed { index, item ->
            PrayerOnCurve(
                item = item,
                isPassed = if (nextIndex == -1) isPastAllPrayers else index < nextIndex,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = CURVE_HEIGHT * (1f - rise(columnCentre(index, timetable.size))))
            )
        }
        Spacer(Modifier.weight(SIDE_WEIGHT))
    }
}

@Composable
private fun PrayerOnCurve(item: PrayerScheduleItem, isPassed: Boolean, modifier: Modifier) {
    val isNext = item.isNextPrayer
    val textColor = when {
        isNext -> GoldPrimary
        isPassed -> TextSecondary
        else -> TextPrimary
    }
    val nextLabel = stringResource(R.string.next_prayer)
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            if (isNext) stateDescription = nextLabel
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(CIRCLE_SLOT), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(if (isNext) CIRCLE_SLOT else 47.dp)
                    .background(if (isPassed) GoldPrimary else NavyDark, CircleShape)
                    .border(
                        width = if (isNext) 3.dp else 2.dp,
                        color = if (isPassed || isNext) GoldPrimary else TextSecondary,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                PrayerIcon(
                    type = item.type,
                    color = if (isPassed) OnGold else textColor,
                    modifier = Modifier.size(if (isNext) 32.dp else 26.dp)
                )
            }
        }
        val weight = if (isNext) FontWeight.Bold else FontWeight.Medium
        Text(
            text = item.type.displayName,
            modifier = Modifier.padding(top = 4.dp),
            fontSize = columnText(14.sp),
            color = textColor,
            fontWeight = weight,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = item.time.format(timeFormatter),
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = columnText(17.sp),
            color = textColor,
            fontWeight = weight,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** A fifth of the screen can't hold "Maghrib" at the largest text sizes. */
@Composable
private fun columnText(size: TextUnit): TextUnit {
    val fontScale = LocalDensity.current.fontScale
    return size * (minOf(fontScale, 1.2f) / fontScale)
}

/** The sun through the day, and the moon for Isha. */
@Composable
internal fun PrayerIcon(type: PrayerType, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val u = size.width / 24
        fun at(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, at(x1, y1), at(x2, y2), 2 * u, StrokeCap.Round)

        when (type) {
            PrayerType.FAJR, PrayerType.MAGHRIB -> {
                line(3f, 19f, 21f, 19f)
                drawArc(
                    color, 180f, 180f, useCenter = false,
                    topLeft = at(7f, 14f), size = Size(10 * u, 10 * u),
                    style = Stroke(2 * u, cap = StrokeCap.Round)
                )
                // Rising at Fajr, setting at Maghrib.
                val (tip, tail) = if (type == PrayerType.FAJR) 4f to 10f else 10f to 4f
                val wing = if (type == PrayerType.FAJR) 2.5f else -2.5f
                line(12f, tail, 12f, tip)
                line(12f, tip, 9.5f, tip + wing)
                line(12f, tip, 14.5f, tip + wing)
            }
            PrayerType.DHUHR -> {
                drawCircle(color, 4.5f * u, at(12f, 12f), style = Stroke(2 * u))
                rays(color, at(12f, 12f), u, 0..7)
            }
            PrayerType.ASR -> {
                // Lower in the sky: whole sun just above the horizon.
                drawCircle(color, 4f * u, at(12f, 12f), style = Stroke(2 * u))
                rays(color, at(12f, 12f), u, 4..8)
                line(4f, 20.5f, 20f, 20.5f)
            }
            PrayerType.ISHA -> {
                val full = Path().apply { addOval(Rect(at(12f, 12f), 9 * u)) }
                val bite = Path().apply { addOval(Rect(at(16f, 9f), 8 * u)) }
                drawPath(Path.combine(PathOperation.Difference, full, bite), color)
            }
        }
    }
}

/** Sun rays an eighth of a turn apart; 0 points right, 2 down, 4 left, 6 up. */
private fun DrawScope.rays(color: Color, centre: Offset, u: Float, which: IntRange) {
    which.forEach { i ->
        val angle = i * PI / 4
        val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
        drawLine(color, centre + dir * (8 * u), centre + dir * (10 * u), 2 * u, StrokeCap.Round)
    }
}

/** The curve from the left edge up to [end] (0 to 1) of the way across. */
private fun curve(end: Float, width: Float, top: Float, height: Float) = Path().apply {
    moveTo(0f, top + height)
    quadraticTo(width * end / 2, top + height - 2 * height * end, width * end, top + height * (1 - rise(end)))
}

/** Height of the curve at [x], both from 0 to 1. */
private fun rise(x: Float) = 4 * x * (1 - x)

/** Centre of a prayer's column as a share of the width. */
private fun columnCentre(index: Int, count: Int) = (SIDE_WEIGHT + index + 0.5f) / (count + 2 * SIDE_WEIGHT)

/**
 * How much of the curve is gold, from 0 to 1. Between two prayers it moves from one circle to
 * the other with the countdown; it is empty before Fajr and full after Isha.
 */
internal fun filledCurve(
    timetable: List<PrayerScheduleItem>,
    remainingSeconds: Long,
    isPastAllPrayers: Boolean
): Float {
    val next = timetable.indexOfFirst { it.isNextPrayer }
    if (next == -1) return if (isPastAllPrayers) 1f else 0f
    if (next == 0) return 0f
    val from = columnCentre(next - 1, timetable.size)
    return from + (columnCentre(next, timetable.size) - from) * shareToNext(timetable, next, remainingSeconds)
}

/** How much of the time between the previous prayer and the one at index [next] has passed, from 0 to 1. */
internal fun shareToNext(timetable: List<PrayerScheduleItem>, next: Int, remainingSeconds: Long): Float {
    // In northern summers Isha can fall after midnight.
    val between = Duration.between(timetable[next - 1].time, timetable[next].time).seconds.mod(86_400L)
    return if (between == 0L) 1f else (1f - remainingSeconds.toFloat() / between).coerceIn(0f, 1f)
}
