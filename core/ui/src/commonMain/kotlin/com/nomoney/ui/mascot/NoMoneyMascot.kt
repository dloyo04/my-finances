package com.nomoney.ui.mascot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.color.NoMoneyMascotColors

/**
 * The coordinate space every emote in `NoMoneyEmotes.dc.html` is drawn in.
 * Kept verbatim so the transcribed numbers below can be read straight against
 * the reference rather than re-derived at some other scale.
 */
private const val artboardWidth = 120f
private const val artboardHeight = 104f

/** A sensible default when a caller has no size of its own — the reference's own card size. */
private val defaultMascotSize: Dp = 92.dp

/**
 * NoMoney's expressions, each named for the moment it belongs to rather than
 * for what the face does.
 *
 * The names come from `NoMoneyEmotes.dc.html`, which pairs every one with a
 * trigger inside the product. That pairing is the point: a mascot with twelve
 * interchangeable faces is decoration, and one whose face reports what just
 * happened is a second channel alongside the copy.
 */
enum class NoMoneyEmote {
    /** "¡Épale!" — a greeting. Onboarding's welcome. */
    Greeting,

    /** "¡Anotado!" — saved successfully. A new transaction landing. */
    Saved,

    /** "¡Lo lograste!" — celebration. A savings goal completed. */
    Achieved,

    /** "Ojo pelao" — careful. A high-spend insight. */
    Watchful,

    /** "¡Pasaste el límite!" — a real alert. A budget exceeded. */
    OverLimit,

    /** "Mamando y loco" — wiped out. A negative balance. */
    Broke,

    /** "¿Qué pasó?" — confused. An error, or a restore that failed. */
    Confused,

    /** "¿Y esto?" — curious. An empty state. */
    Curious,

    /** "Guardadito" — resting easy. A contribution to a goal. */
    Resting,

    /** "Todo a salvo" — protected. A backup completed. */
    Safe,

    /** "¡Me encanta!" — delighted. A positive insight. */
    Delighted,

    /** "Mmm, a ver…" — thinking. A report being calculated. */
    Thinking,
}

/**
 * Draws NoMoney wearing one of his [NoMoneyEmote]s.
 *
 * Drawn on a [Canvas] rather than shipped as vector assets: every expression
 * shares one body and differs only in eyes, mouth and a badge, so twelve
 * assets would be twelve copies of the same pig — and a change to his snout
 * would mean re-exporting all of them. It also keeps him in `commonMain`
 * without a per-platform drawable for each.
 *
 * [contentDescription] is REQUIRED and has no default. He never appears as
 * decoration: every use in the design is the subject of an empty state, a
 * celebration or a failure, and in each of those he is carrying meaning the
 * surrounding copy also carries. A null description would be right for a
 * flourish and is wrong for all twelve of these.
 */
@Composable
fun NoMoneyMascot(
    emote: NoMoneyEmote,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = defaultMascotSize,
) {
    Canvas(
        modifier = modifier
            .size(width = size, height = size * (artboardHeight / artboardWidth))
            .semantics { this.contentDescription = contentDescription },
    ) {
        val factor = this.size.width / artboardWidth
        scale(scale = factor, pivot = Offset.Zero) {
            drawBody(emote)
            drawFace(emote)
            drawAccessory(emote)
        }
    }
}

// ---------------------------------------------------------------------------
// The shared pig. Identical across all twelve, drawn before anything else.
// ---------------------------------------------------------------------------

private fun DrawScope.drawBody(emote: NoMoneyEmote) {
    // Ears: two triangles behind the head, drawn first so the body overlaps them.
    drawPath(triangle(32f, 30f, 30f, 13f, 49f, 26f), NoMoneyMascotColors.ear)
    drawPath(triangle(88f, 30f, 90f, 13f, 71f, 26f), NoMoneyMascotColors.ear)

    // The sunglasses variant wears a brow bar above the head; nothing else does.
    if (emote == NoMoneyEmote.Achieved) {
        drawRoundedRect(49f, 16f, 22f, 5.4f, 2.7f, NoMoneyMascotColors.feature)
    }

    drawOval(NoMoneyMascotColors.body, Offset(60f - 43f, 60f - 37f), Size(86f, 74f))
    drawOval(NoMoneyMascotColors.snout, Offset(60f - 18f, 74f - 13f), Size(36f, 26f))
    drawOval(NoMoneyMascotColors.feature, Offset(53f - 2.8f, 74f - 3.6f), Size(5.6f, 7.2f))
    drawOval(NoMoneyMascotColors.feature, Offset(67f - 2.8f, 74f - 3.6f), Size(5.6f, 7.2f))
}

// ---------------------------------------------------------------------------
// Eyes and mouth, which are what actually carry the expression.
// ---------------------------------------------------------------------------

private fun DrawScope.drawFace(emote: NoMoneyEmote) {
    val eye = NoMoneyMascotColors.eye
    val feature = NoMoneyMascotColors.feature
    val white = NoMoneyMascotColors.eyeWhite

    when (emote) {
        NoMoneyEmote.Greeting -> {
            drawDot(49f, 51f, 4.2f, eye)
            drawDot(71f, 51f, 4.2f, eye)
            // The highlight is what turns a dot into an eye.
            drawDot(50.5f, 49.5f, 1.3f, white)
            drawDot(72.5f, 49.5f, 1.3f, white)
            drawFilledSmile(50f, 59f, 60f, 70f, 70f, 59f, feature)
        }

        NoMoneyEmote.Saved -> {
            drawDot(49f, 52f, 3.8f, eye)
            // One eye open, one winking: the asymmetry is the wink.
            drawCurve(66f, 53f, 71f, 48f, 76f, 53f, 3.4f, eye)
            drawCurve(51f, 60f, 60f, 68f, 69f, 60f, 3.6f, eye)
        }

        NoMoneyEmote.Achieved -> {
            drawRoundedRect(32f, 47f, 24f, 16f, 8f, eye)
            drawRoundedRect(64f, 47f, 24f, 16f, 8f, eye)
            // The bridge between the two lenses.
            drawRoundedRect(54f, 52f, 12f, 3.6f, 1.8f, eye)
            drawCurve(50f, 66f, 60f, 71f, 70f, 66f, 3f, feature)
        }

        NoMoneyEmote.Watchful -> {
            drawDot(49f, 53f, 3.6f, eye)
            drawDot(71f, 53f, 3.6f, eye)
            // Curving UP at the ends: a worried mouth, not a smile.
            drawCurve(52f, 66f, 60f, 61f, 68f, 66f, 3f, feature)
        }

        NoMoneyEmote.OverLimit -> {
            drawRingedEye(49f, 51f, 6f, 2.4f, 49f, 52f, 2.6f)
            drawRingedEye(71f, 51f, 6f, 2.4f, 71f, 52f, 2.6f)
            // An open oval mouth — the only one in the set.
            drawOval(feature, Offset(60f - 4.2f, 65f - 5.2f), Size(8.4f, 10.4f))
        }

        NoMoneyEmote.Broke -> {
            drawCross(38f, 47f, 47f, 56f, 3.6f, feature)
            drawCross(73f, 47f, 82f, 56f, 3.6f, feature)
            drawWavyMouth(NoMoneyMascotColors.distress)
        }

        NoMoneyEmote.Confused -> {
            drawSpiral(45f, feature)
            drawSpiral(67f, feature)
            drawWavyMouth(feature)
        }

        NoMoneyEmote.Curious -> {
            // A single raised brow, which is the whole expression.
            drawLine(
                color = eye,
                start = Offset(43f, 42f),
                end = Offset(54f, 40f),
                strokeWidth = 3f,
                cap = StrokeCap.Round,
            )
            drawRingedEye(50f, 53f, 5.6f, 2.2f, 52.4f, 53f, 2.6f)
            drawRingedEye(72f, 53f, 5.6f, 2.2f, 74.4f, 53f, 2.6f)
            drawDot(61f, 65f, 2.4f, eye)
        }

        NoMoneyEmote.Resting -> {
            // Closed, contented arcs rather than eyes.
            drawCurve(36f, 52f, 44f, 58f, 52f, 52f, 3.4f, feature)
            drawCurve(68f, 52f, 76f, 58f, 84f, 52f, 3.4f, feature)
            drawCurve(52f, 65f, 60f, 69f, 68f, 65f, 2.6f, feature)
        }

        NoMoneyEmote.Safe -> {
            drawDot(49f, 52f, 3.4f, eye)
            drawDot(71f, 52f, 3.4f, eye)
            drawCurve(52f, 64f, 60f, 70f, 68f, 64f, 3.2f, feature)
        }

        NoMoneyEmote.Delighted -> {
            drawHeartEye(49.1f)
            drawHeartEye(71.1f)
            drawCurve(52f, 65f, 60f, 71f, 68f, 65f, 3f, feature)
        }

        NoMoneyEmote.Thinking -> {
            // Pupils sit HIGH in the eye, which is what reads as looking up.
            drawRingedEye(49f, 51f, 5.4f, 2.2f, 49f, 48.6f, 2.5f)
            drawRingedEye(71f, 51f, 5.4f, 2.2f, 71f, 48.6f, 2.5f)
            drawCurve(53f, 65f, 60f, 63f, 67f, 65f, 3f, eye)
        }
    }
}

// ---------------------------------------------------------------------------
// Badges, sparkles and the sweat drop — everything outside the head.
// ---------------------------------------------------------------------------

private fun DrawScope.drawAccessory(emote: NoMoneyEmote) {
    when (emote) {
        NoMoneyEmote.Greeting -> drawSparkle(19f, 25f, 4.6f, 1.7f)

        NoMoneyEmote.Saved -> {
            drawDot(98f, 28f, 10f, NoMoneyMascotColors.accent)
            drawTick(93f, 28f)
        }

        NoMoneyEmote.Achieved -> {
            drawSparkle(18f, 30f, 4f, 1.4f)
            drawSparkle(100f, 40f, 3.4f, 1.2f)
        }

        NoMoneyEmote.Watchful -> drawSweatDrop(100f, 34f, 5f, 12f)

        NoMoneyEmote.OverLimit -> {
            drawSweatDrop(86f, 40f, 4.5f, 12f)
            drawDot(98f, 28f, 10f, NoMoneyMascotColors.alert)
            drawRoundedRect(96.6f, 23f, 2.8f, 7f, 1.4f, NoMoneyMascotColors.eyeWhite)
            drawDot(98f, 33f, 1.7f, NoMoneyMascotColors.eyeWhite)
        }

        NoMoneyEmote.Confused -> drawQuestionBadge(NoMoneyMascotColors.puzzled)

        NoMoneyEmote.Curious -> drawQuestionBadge(NoMoneyMascotColors.accent)

        NoMoneyEmote.Safe -> {
            drawShield()
            drawPath(
                Path().apply {
                    moveTo(92.5f, 30f)
                    lineTo(95.7f, 33.2f)
                    lineTo(101f, 27f)
                },
                NoMoneyMascotColors.eyeWhite,
                style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        NoMoneyEmote.Thinking -> {
            // Trailing off and rising, so they read as a thought leaving him.
            drawDot(90f, 33f, 1.9f, NoMoneyMascotColors.thought)
            drawDot(97f, 30f, 1.9f, NoMoneyMascotColors.thought)
            drawDot(104f, 27f, 1.9f, NoMoneyMascotColors.thought)
        }

        // Broke, Resting and Delighted carry nothing: their faces already say it.
        NoMoneyEmote.Broke, NoMoneyEmote.Resting, NoMoneyEmote.Delighted -> Unit
    }
}

// ---------------------------------------------------------------------------
// Primitives. Named for what they draw on the pig, not for their geometry.
// ---------------------------------------------------------------------------

private fun triangle(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float): Path =
    Path().apply {
        moveTo(x1, y1)
        lineTo(x2, y2)
        lineTo(x3, y3)
        close()
    }

private fun DrawScope.drawDot(cx: Float, cy: Float, r: Float, color: Color) =
    drawCircle(color, radius = r, center = Offset(cx, cy))

private fun DrawScope.drawRoundedRect(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color) =
    drawRoundRect(
        color = color,
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
    )

/** A quadratic arc, the shape every mouth and closed eye in the set is made of. */
private fun DrawScope.drawCurve(
    x1: Float,
    y1: Float,
    cx: Float,
    cy: Float,
    x2: Float,
    y2: Float,
    width: Float,
    color: Color,
) = drawPath(
    Path().apply {
        moveTo(x1, y1)
        quadraticTo(cx, cy, x2, y2)
    },
    color,
    style = Stroke(width, cap = StrokeCap.Round),
)

/** The same arc, closed and filled — the open grin the greeting wears. */
private fun DrawScope.drawFilledSmile(
    x1: Float,
    y1: Float,
    cx: Float,
    cy: Float,
    x2: Float,
    y2: Float,
    color: Color,
) = drawPath(
    Path().apply {
        moveTo(x1, y1)
        quadraticTo(cx, cy, x2, y2)
        close()
    },
    color,
)

/** A white eye with a dark rim and a pupil that can sit off-centre. */
private fun DrawScope.drawRingedEye(
    cx: Float,
    cy: Float,
    r: Float,
    rim: Float,
    pupilX: Float,
    pupilY: Float,
    pupilR: Float,
) {
    drawCircle(NoMoneyMascotColors.eyeWhite, radius = r, center = Offset(cx, cy))
    drawCircle(NoMoneyMascotColors.eye, radius = r, center = Offset(cx, cy), style = Stroke(rim))
    drawCircle(NoMoneyMascotColors.eye, radius = pupilR, center = Offset(pupilX, pupilY))
}

private fun DrawScope.drawCross(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Color) {
    val stroke = Stroke(width, cap = StrokeCap.Round)
    drawPath(Path().apply { moveTo(x1, y1); lineTo(x2, y2) }, color, style = stroke)
    drawPath(Path().apply { moveTo(x2, y1); lineTo(x1, y2) }, color, style = stroke)
}

/** The wobbling mouth the broke and confused expressions share. */
private fun DrawScope.drawWavyMouth(color: Color) = drawPath(
    Path().apply {
        moveTo(52f, 65f)
        quadraticTo(55f, 61.5f, 58f, 65f)
        quadraticTo(61f, 68.5f, 64f, 65f)
    },
    color,
    style = Stroke(3f, cap = StrokeCap.Round),
)

/** A dazed spiral, drawn from the same relative path at either eye. */
private fun DrawScope.drawSpiral(originX: Float, color: Color) = drawPath(
    Path().apply {
        moveTo(originX, 52f)
        // The reference's two arcs, unrolled: a near-full turn, then a short
        // hook back toward the centre.
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(
                offset = Offset(originX, 43f),
                size = Size(9f, 9f),
            ),
            startAngleDegrees = 180f,
            sweepAngleDegrees = -300f,
            forceMoveTo = false,
        )
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(
                offset = Offset(originX + 2.1f, 47.6f),
                size = Size(4.8f, 4.8f),
            ),
            startAngleDegrees = -60f,
            sweepAngleDegrees = 200f,
            forceMoveTo = false,
        )
    },
    color,
    style = Stroke(2.4f, cap = StrokeCap.Round),
)

/** A four-pointed star. Both sparkle sizes in the set are this shape scaled. */
private fun DrawScope.drawSparkle(x: Float, y: Float, long: Float, short: Float) = drawPath(
    Path().apply {
        moveTo(x, y)
        lineTo(x + short, y + long)
        lineTo(x + long, y + long + short)
        lineTo(x + short, y + long + short * 2)
        lineTo(x, y + long * 2 + short * 2)
        lineTo(x - short, y + long + short * 2)
        lineTo(x - long, y + long + short)
        lineTo(x - short, y + long)
        close()
    },
    NoMoneyMascotColors.accent,
)

/**
 * A teardrop: pointed at the top, round at the bottom.
 *
 * Drawn as two mirrored quadratics rather than the reference's quad-plus-arc.
 * The arc form needs its rect positioned relative to a point the path has
 * already travelled to, and getting that subtly wrong produces a drop that is
 * simply absent — which is what the first attempt did, invisibly, until the
 * golden showed two worried faces with nothing beside them.
 */
private fun DrawScope.drawSweatDrop(x: Float, y: Float, width: Float, drop: Float) = drawPath(
    Path().apply {
        moveTo(x, y)
        quadraticTo(x + width, y + drop * 0.62f, x, y + drop)
        quadraticTo(x - width, y + drop * 0.62f, x, y)
        close()
    },
    NoMoneyMascotColors.sweat,
)

private fun DrawScope.drawTick(x: Float, y: Float) = drawPath(
    Path().apply {
        moveTo(x, y)
        lineTo(x + 3.4f, y + 3.4f)
        lineTo(x + 9.4f, y - 3.6f)
    },
    NoMoneyMascotColors.eyeWhite,
    style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
)

private fun DrawScope.drawQuestionBadge(color: Color) {
    drawDot(99f, 27f, 10.5f, color)
    drawPath(
        Path().apply {
            moveTo(96f, 24f)
            // The hook of the question mark: a small arc, then a drop to the stem.
            arcTo(
                rect = androidx.compose.ui.geometry.Rect(
                    offset = Offset(96f, 21f),
                    size = Size(6f, 6f),
                ),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 240f,
                forceMoveTo = false,
            )
            quadraticTo(99f, 29.1f, 99f, 30.1f)
        },
        NoMoneyMascotColors.eyeWhite,
        style = Stroke(2.2f, cap = StrokeCap.Round),
    )
    drawDot(99f, 32f, 1.4f, NoMoneyMascotColors.eyeWhite)
}

private fun DrawScope.drawShield() = drawPath(
    Path().apply {
        moveTo(97f, 20f)
        lineTo(106f, 23f)
        lineTo(106f, 29f)
        cubicTo(106f, 35.5f, 101.7f, 38.6f, 97f, 40.4f)
        cubicTo(92.3f, 38.6f, 88f, 35.5f, 88f, 29f)
        lineTo(88f, 23f)
        close()
    },
    NoMoneyMascotColors.accent,
)

/** Two lobes and a point — the heart the delighted expression wears for eyes. */
private fun DrawScope.drawHeartEye(centreX: Float) {
    val love = NoMoneyMascotColors.love
    drawDot(centreX - 2.5f, 50f, 2.7f, love)
    drawDot(centreX + 2.5f, 50f, 2.7f, love)
    drawPath(
        triangle(centreX - 5f, 51.4f, centreX, 57.4f, centreX + 5f, 51.4f),
        love,
    )
}
