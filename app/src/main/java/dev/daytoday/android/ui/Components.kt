package dev.daytoday.android.ui

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.daytoday.android.engine.SentenceModel
import dev.daytoday.android.engine.SentenceToken
import dev.daytoday.android.engine.SkyMath
import dev.daytoday.android.engine.SkyPalette
import dev.daytoday.android.engine.TokenKind
import dev.daytoday.android.engine.WeatherGlyph
import dev.daytoday.android.model.Weather
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Vector glyphs (Reicon, MIT) and the sticker check
// ---------------------------------------------------------------------------

@Composable
fun GlyphIcon(
    glyph: String,
    modifier: Modifier = Modifier,
    tint: Color = LocalDayPalette.current.ink,
    outlineMultiplier: Float = 1f,
) {
    val spec = remember(glyph) { GlyphPaths.all[glyph] ?: GlyphPaths.all.getValue("sparkle") }
    val path = remember(spec) {
        PathParser().parsePathString(spec.pathData).toPath().also {
            if (spec.filled) it.fillType = PathFillType.EvenOdd
        }
    }
    Canvas(modifier = modifier) {
        val s = min(size.width, size.height) / 24f
        if (s <= 0f) return@Canvas
        withTransform({ scale(s, s, pivot = Offset.Zero) }) {
            if (spec.filled) {
                drawPath(path = path, color = tint, style = androidx.compose.ui.graphics.drawscope.Fill)
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(
                        width = (0.85f * spec.thicken.coerceAtLeast(0.35f)).coerceAtLeast(0.25f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            } else {
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(
                        width = 2.0f * outlineMultiplier,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

/**
 * Item picture: use the bundled multicolour sticker when the glyph has one,
 * and fall back to the monochrome Reicon glyph otherwise.
 */
@Composable
fun StickerGlyph(
    glyph: String,
    modifier: Modifier = Modifier,
    tint: Color = LocalDayPalette.current.ink,
) {
    val context = LocalContext.current
    val id = remember(glyph) {
        context.resources.getIdentifier("sticker_$glyph", "drawable", context.packageName)
    }
    if (id != 0) {
        Image(
            painter = painterResource(id),
            contentDescription = null,
            modifier = modifier,
        )
    } else {
        GlyphIcon(glyph = glyph, modifier = modifier, tint = tint)
    }
}

@Composable
fun StickerCheck(size: Dp, modifier: Modifier = Modifier) {
    val palette = LocalDayPalette.current
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension * 0.43f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        // Soft paper drop shadow.
        drawCircle(
            color = Color.Black.copy(alpha = if (palette.dark) 0.28f else 0.12f),
            radius = r * 1.02f,
            center = c + Offset(0f, r * 0.12f),
        )
        drawCircle(color = palette.green, radius = r, center = c)
        // White rim like a little cut-out sticker.
        drawCircle(
            color = Color.White.copy(alpha = if (palette.dark) 0.72f else 0.9f),
            radius = r,
            center = c,
            style = Stroke(width = r * 0.13f),
        )
        drawCircle(color = palette.green, radius = r * 0.87f, center = c)
        // Dark edge, then the hand-drawn tick.
        drawCircle(color = Color(0xFF15120F), radius = r, center = c, style = Stroke(width = r * 0.11f))
        val check = Path().apply {
            moveTo(c.x - r * 0.42f, c.y + r * 0.02f)
            lineTo(c.x - r * 0.10f, c.y + r * 0.33f)
            lineTo(c.x + r * 0.48f, c.y - r * 0.32f)
        }
        drawPath(
            path = check,
            color = Color(0xFF15120F),
            style = Stroke(width = r * 0.22f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // A tiny glint.
        drawArc(
            color = Color.White.copy(alpha = 0.65f),
            startAngle = 205f,
            sweepAngle = 42f,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.72f, c.y - r * 0.72f),
            size = Size(r * 1.44f, r * 1.44f),
            style = Stroke(width = r * 0.10f, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun HeaderIconButton(
    glyph: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalDayPalette.current.ink,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(46.dp)
            .semantics { this.contentDescription = contentDescription },
    ) {
        GlyphIcon(glyph = glyph, modifier = Modifier.size(25.dp), tint = tint)
    }
}

// ---------------------------------------------------------------------------
// Sky swatches and the live sky
// ---------------------------------------------------------------------------

fun Modifier.skySwatch(
    morning: Weather,
    ending: Weather? = null,
    shape: androidx.compose.ui.graphics.Shape,
): Modifier = clip(shape).drawBehind {
    val spec = SkyMath.swatch(morning, ending)
    val (startPair, endPair) = SkyMath.gradientLine(size.width, size.height, 155f)
    val stops = spec.colors.zip(spec.positions).map { (c, pos) -> pos to c.color() }.toTypedArray()
    drawRect(
        brush = Brush.linearGradient(
            *stops,
            start = Offset(startPair.first, startPair.second),
            end = Offset(endPair.first, endPair.second),
        ),
    )
}

@Composable
fun WeatherBadge(
    weather: Weather,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    selected: Boolean = false,
) {
    val palette = LocalDayPalette.current
    val shape = RoundedCornerShape((size.value * 0.29f).dp)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .skySwatch(weather, null, shape),
            contentAlignment = Alignment.Center,
        ) {
            val iconTint = if (SkyMath.palette(weather).isDark) Color.White else palette.ink
            GlyphIcon(
                glyph = WeatherGlyph.of(weather),
                modifier = Modifier.size((size.value * 0.47f).dp),
                tint = iconTint,
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(1.dp)
                    .border(2.dp, palette.ink, shape),
            )
        }
    }
}

@Composable
fun makeGrainBrush(): Brush {
    val bitmap = remember {
        val rnd = Random(7)
        val w = 96
        val pixels = IntArray(w * w)
        for (i in pixels.indices) {
            val light = rnd.nextBoolean()
            val value = if (light) 255 else 0
            val alpha = rnd.nextInt(18)
            pixels[i] = (alpha shl 24) or (value shl 16) or (value shl 8) or value
        }
        Bitmap.createBitmap(pixels, w, w, Bitmap.Config.ARGB_8888)
    }
    return remember(bitmap) {
        ShaderBrush(BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT))
    }
}

/**
 * A live composition of the app's sky palette: a soft printed base, deep
 * corners, a wandering glow, fine grain, and a top-down fade that reaches up
 * from the bottom by [reach]. It is deliberately drawn on a Compose Canvas so
 * it works on every Android version the app supports without an OpenGL setup.
 */
@Composable
fun SkyBackground(
    leading: Weather?,
    trailing: Weather?,
    reach: Float,
    modifier: Modifier = Modifier,
    hour: Float? = null,
    drift: Boolean = true,
) {
    val palette = LocalDayPalette.current
    val leadWeather = leading ?: Weather.CLEAR
    val trailWeather = trailing ?: leadWeather
    val lp: SkyPalette = remember(leadWeather, hour) {
        if (hour != null) SkyMath.tonedPalette(leadWeather, hour) else SkyMath.palette(leadWeather)
    }
    val tp: SkyPalette = remember(trailWeather, hour) {
        if (hour != null) SkyMath.tonedPalette(trailWeather, hour) else SkyMath.palette(trailWeather)
    }

    val topTarget = SkyMath.blend(lp.glow, lp.left, 0.35f).color()
    val midTarget = lp.left.color()
    val lowerRightTarget = SkyMath.blend(lp.left, tp.right, 0.55f).color()
    val rightTarget = tp.right.color()
    val deepLeftTarget = lp.leftDeep.color()
    val deepRightTarget = tp.rightDeep.color()
    val glowTarget = SkyMath.blend(lp.glow, tp.glow, 0.5f).color()

    val animSpec = tween<Color>(durationMillis = 680)
    val top by androidx.compose.animation.animateColorAsState(topTarget, animSpec, label = "sky-top")
    val left by androidx.compose.animation.animateColorAsState(midTarget, animSpec, label = "sky-left")
    val lowerRight by androidx.compose.animation.animateColorAsState(lowerRightTarget, animSpec, label = "sky-lr")
    val right by androidx.compose.animation.animateColorAsState(rightTarget, animSpec, label = "sky-right")
    val deepLeft by androidx.compose.animation.animateColorAsState(deepLeftTarget, animSpec, label = "sky-deep-left")
    val deepRight by androidx.compose.animation.animateColorAsState(deepRightTarget, animSpec, label = "sky-deep-right")
    val glow by androidx.compose.animation.animateColorAsState(glowTarget, animSpec, label = "sky-glow")

    val grain = makeGrainBrush()
    val infinite = rememberInfiniteTransition(label = "sky-drift")
    val driftPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(tween(42_000, easing = LinearEasing), RepeatMode.Restart),
        label = "sky-phase",
    )
    val phase = if (drift) driftPhase else 0f

    Canvas(modifier = modifier) {
        drawRect(color = palette.background)
        if (leading == null) return@Canvas
        val fraction = reach.coerceIn(0f, 1f)
        if (fraction <= 0.002f) return@Canvas
        val w = size.width
        val h = size.height
        val y0 = h * (1f - fraction)
        val bounds = Rect(0f, y0, w, h)

        drawIntoCanvas { canvas -> canvas.saveLayer(bounds, Paint()) }
        clipRect(left = 0f, top = y0, right = w, bottom = h) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to top,
                    0.42f to left,
                    0.76f to lowerRight,
                    1f to right,
                    startY = y0,
                    endY = h,
                ),
            )

            val sway = sin(phase) * w * 0.032f
            val rise = cos(phase * 0.77f) * h * 0.010f

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(deepLeft.copy(alpha = 0.86f), deepLeft.copy(alpha = 0f)),
                    center = Offset(w * 0.12f + sway, h * 1.02f + rise),
                    radius = w * 1.02f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(deepRight.copy(alpha = 0.92f), deepRight.copy(alpha = 0f)),
                    center = Offset(w * 0.94f - sway, h * 1.04f - rise),
                    radius = w * 1.0f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.78f), glow.copy(alpha = 0f)),
                    center = Offset(w * 0.5f + sway * 0.4f, y0 + (h - y0) * 0.78f + rise),
                    radius = w * 0.92f,
                ),
            )
            // Printed, not digital: a very fine static grain.
            drawRect(brush = grain, topLeft = Offset.Zero, size = size, alpha = 0.06f)

            // The sky reaches upward like light through paper: transparent at
            // its top edge, solid toward the bottom.
            val fadeMask = Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0f),
                0.16f to Color.White.copy(alpha = 0.06f),
                0.34f to Color.White.copy(alpha = 0.24f),
                0.52f to Color.White.copy(alpha = 0.62f),
                0.68f to Color.White.copy(alpha = 0.90f),
                0.82f to Color.White,
                1f to Color.White,
                startY = y0,
                endY = h,
            )
            drawRect(
                brush = fadeMask,
                topLeft = Offset(0f, y0),
                size = Size(w, h - y0),
                blendMode = BlendMode.DstIn,
            )
        }
        drawIntoCanvas { canvas -> canvas.restore() }
    }
}

// ---------------------------------------------------------------------------
// Sentence
// ---------------------------------------------------------------------------

@Composable
fun WeatherPill(
    text: String,
    weather: Weather?,
    interactive: Boolean,
    prompt: Boolean,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    iconSize: Dp,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDayPalette.current
    val shape = RoundedCornerShape(50)
    val textColor = if (prompt) palette.lead else palette.ink
    val padH = (fontSize.value * 0.28f).dp
    val padV = (fontSize.value * 0.015f).dp
    val clickModifier = if (interactive) {
        Modifier
            .clip(shape)
            .background(palette.pill)
            .clickable(
                enabled = onClick != null,
                role = Role.Button,
                onClick = { onClick?.invoke() },
            )
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .then(clickModifier)
            .padding(horizontal = if (interactive) padH else 0.dp, vertical = padV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (weather != null) {
            GlyphIcon(
                glyph = WeatherGlyph.of(weather),
                modifier = Modifier.size(iconSize),
                tint = textColor,
            )
            Spacer(Modifier.width((fontSize.value * 0.14f).dp))
        }
        Text(
            text = text,
            color = textColor,
            fontFamily = Jakarta,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize,
            lineHeight = lineHeight,
            letterSpacing = (-0.4).sp,
            maxLines = 1,
            softWrap = false,
        )
        if (interactive) {
            Spacer(Modifier.width((fontSize.value * 0.08f).dp))
            GlyphIcon(
                glyph = "chevronDown",
                modifier = Modifier.size((fontSize.value * 0.42f).dp),
                tint = palette.lead,
                outlineMultiplier = 1.25f,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun SentenceFlow(
    model: SentenceModel,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 29.sp,
    lineHeight: TextUnit = 37.sp,
    onItemClick: (SentenceToken) -> Unit = {},
    onItemLongClick: ((SentenceToken) -> Unit)? = null,
    onWeatherClick: ((Boolean) -> Unit)? = null,
    onInlineAdd: (() -> Unit)? = null,
) {
    val palette = LocalDayPalette.current
    val gap = if (model.spaced) (fontSize.value * 0.25f).dp else 0.dp
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalArrangement = Arrangement.spacedBy(if (model.spaced) 0.dp else 2.dp),
    ) {
        for (token in model.tokens) {
            SentenceTokenView(
                token = token,
                spaced = model.spaced,
                fontSize = fontSize,
                lineHeight = lineHeight,
                onItemClick = onItemClick,
                onItemLongClick = onItemLongClick,
                onWeatherClick = onWeatherClick,
                onInlineAdd = onInlineAdd,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SentenceTokenView(
    token: SentenceToken,
    spaced: Boolean,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    onItemClick: (SentenceToken) -> Unit,
    onItemLongClick: ((SentenceToken) -> Unit)?,
    onWeatherClick: ((Boolean) -> Unit)?,
    onInlineAdd: (() -> Unit)?,
) {
    val palette = LocalDayPalette.current
    val iconSize = (fontSize.value * 0.82f).dp
    val checkSize = (fontSize.value * 0.90f).dp
    val letterSpacing = if (spaced) (-0.015f * fontSize.value).sp else 0.sp
    val targetColor = when {
        token.kind == TokenKind.LEAD -> palette.lead
        token.muted -> palette.lead
        else -> palette.ink
    }
    val textColor by androidx.compose.animation.animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(280),
        label = "sentence-token-color",
    )
    val strikeProgress by animateFloatAsState(
        targetValue = if (token.strike) 1f else 0f,
        animationSpec = if (token.strike) {
            tween(
                durationMillis = token.strikeDurationMs.coerceAtLeast(90),
                delayMillis = token.strikeDelayMs,
                easing = LinearEasing,
            )
        } else {
            tween(170)
        },
        label = "sentence-strike",
    )

    if (token.kind == TokenKind.ADD) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(palette.pill)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = { onInlineAdd?.invoke() },
                )
                .padding(
                    horizontal = (fontSize.value * 0.28f).dp,
                    vertical = (fontSize.value * 0.06f).dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphIcon(
                glyph = token.iconGlyph ?: "plus",
                modifier = Modifier.size((fontSize.value * 0.68f).dp),
                tint = palette.ink,
            )
            Spacer(Modifier.width((fontSize.value * 0.08f).dp))
            Text(
                text = token.text,
                color = palette.ink,
                fontFamily = Jakarta,
                fontWeight = FontWeight.SemiBold,
                fontSize = (fontSize.value * 0.82f).sp,
                lineHeight = (fontSize.value * 0.96f).sp,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
            )
        }
        return
    }

    if (token.kind == TokenKind.WEATHER) {
        Row(verticalAlignment = Alignment.Top) {
            WeatherPill(
                text = token.text,
                weather = token.weather,
                interactive = token.weatherInteractive,
                prompt = token.prompt,
                fontSize = fontSize,
                lineHeight = lineHeight,
                iconSize = iconSize,
                onClick = if (token.weatherInteractive) {
                    { onWeatherClick?.invoke(token.weatherEnding) }
                } else null,
            )
            if (token.punct.isNotEmpty()) {
                Text(
                    text = token.punct,
                    color = palette.lead,
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    letterSpacing = letterSpacing,
                    modifier = Modifier.padding(top = (fontSize.value * 0.10f).dp),
                )
            }
        }
        return
    }

    val clickModifier = if (token.canInteract && token.ownerId != null) {
        Modifier.combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = { onItemClick(token) },
            onLongClick = onItemLongClick?.let { callback -> { callback(token) } },
        )
    } else {
        Modifier
    }

    Row(
        modifier = clickModifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (token.check) {
            StickerCheck(size = checkSize)
            Spacer(Modifier.width((fontSize.value * 0.17f).dp))
        } else if (token.tilde) {
            GlyphIcon(
                glyph = "tilde",
                modifier = Modifier.size(iconSize),
                tint = palette.lead,
                outlineMultiplier = 1.15f,
            )
            Spacer(Modifier.width((fontSize.value * 0.14f).dp))
        } else if (token.iconGlyph != null) {
            StickerGlyph(
                glyph = token.iconGlyph,
                modifier = Modifier.size(iconSize),
                tint = palette.ink,
            )
            Spacer(Modifier.width((fontSize.value * 0.16f).dp))
        }

        Text(
            text = token.text,
            color = textColor,
            fontFamily = Jakarta,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize,
            lineHeight = lineHeight,
            letterSpacing = letterSpacing,
            modifier = Modifier.drawWithContent {
                drawContent()
                val p = strikeProgress
                if (p > 0.001f) {
                    val y = size.height * 0.535f
                    val overhang = 1.2.dp.toPx()
                    val right = size.width * p + overhang
                    clipRect(left = -overhang, top = 0f, right = right.coerceAtMost(size.width + overhang), bottom = size.height) {
                        drawLine(
                            color = palette.strike,
                            start = Offset(-overhang, y),
                            end = Offset(size.width + overhang, y),
                            strokeWidth = 2.15.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            },
        )
        if (token.punct.isNotEmpty()) {
            Text(
                text = token.punct,
                color = palette.lead,
                fontFamily = Jakarta,
                fontWeight = FontWeight.SemiBold,
                fontSize = fontSize,
                lineHeight = lineHeight,
                letterSpacing = letterSpacing,
            )
        }
    }
}

@Composable
fun DottedRule(modifier: Modifier = Modifier) {
    val palette = LocalDayPalette.current
    Canvas(modifier = modifier.fillMaxWidth().height(2.dp)) {
        val y = size.height / 2f
        drawLine(
            color = palette.rule,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.6.dp.toPx(), 3.4.dp.toPx()), 0f),
        )
    }
}

// ---------------------------------------------------------------------------
// Haptics: gentle, optional, and local to the phone
// ---------------------------------------------------------------------------

class GentleHaptics(private val perform: (Boolean) -> Unit) {
    fun tap() = perform(false)
    fun select() = perform(true)
}

@Composable
fun rememberGentleHaptics(): GentleHaptics {
    val view = LocalView.current
    val enabled = LocalDaySettings.current.haptics
    return remember(view, enabled) {
        GentleHaptics { strong ->
            if (enabled && view.isAttachedToWindow) {
                val effect = if (strong) {
                    if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS
                } else {
                    HapticFeedbackConstants.CONTEXT_CLICK
                }
                view.performHapticFeedback(effect)
            }
        }
    }
}
