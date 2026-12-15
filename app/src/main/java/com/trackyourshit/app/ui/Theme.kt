package com.trackyourshit.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trackyourshit.app.R

/*
 * "DoodleMove" design system (from the Stitch export in the project root): a crumpled colouring-book page,
 * bold ink outlines, hard offset shadows, hand-cut paper scraps and crayon fills.
 */

// ================= Fonts =================

/** Boogaloo: bouncy marker lettering for page titles and card headings. */
val Boogaloo = FontFamily(Font(R.font.boogaloo, FontWeight.Normal))

@OptIn(ExperimentalTextApi::class)
private fun capriola(w: Int) =
    Font(R.font.capriola, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

/** Capriola: friendly rounded sans for everything you read. */
val Capriola = FontFamily(capriola(300), capriola(400), capriola(500), capriola(600), capriola(700))

@OptIn(ExperimentalTextApi::class)
private fun sono(w: Int) = Font(
    R.font.sono, FontWeight(w),
    variationSettings = FontVariation.Settings(FontVariation.weight(w), FontVariation.Setting("MONO", 0f)),
)

/** Sono: soft tabular numerals for kcal, grams, kg and reps. */
val Sono = FontFamily(sono(400), sono(500), sono(600), sono(700))

/** Numbers, per the design's mono-md / mono-sm tokens. */
// Proportional Sono with tabular figures: digits line up, words don't look typewritten.
val MonoMd = TextStyle(fontFamily = Sono, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, fontFeatureSettings = "tnum")
val MonoSm = TextStyle(fontFamily = Sono, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = "tnum")

private fun head(size: Int, line: Int, ls: Double = 0.0) =
    TextStyle(fontFamily = Boogaloo, fontWeight = FontWeight.Normal, fontSize = size.sp, lineHeight = line.sp, letterSpacing = ls.sp)

private fun body(size: Int, line: Int, ls: Double = 0.0, w: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Capriola, fontWeight = w, fontSize = size.sp, lineHeight = line.sp, letterSpacing = ls.sp)

private val PlayTypography = Typography(
    displayLarge = head(40, 44, 0.2),
    displayMedium = head(36, 40, 0.2),
    displaySmall = head(32, 36, 0.2),        // display-lg-mobile
    headlineLarge = head(28, 32, 0.1),       // headline-lg
    headlineMedium = head(25, 29),
    headlineSmall = head(22, 26),            // headline-md
    titleLarge = head(22, 26),
    titleMedium = body(18, 24),              // title-md
    titleSmall = body(15, 20, w = FontWeight.SemiBold),
    bodyLarge = body(16, 23),
    bodyMedium = body(15, 22),               // body-md
    bodySmall = body(13, 18, 0.1),           // body-sm
    labelLarge = body(15, 20, 0.2, FontWeight.Medium),  // label-lg
    labelMedium = body(13, 18, 0.2),
    labelSmall = body(12, 16, 0.3),          // label-sm
)

private val PlayShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),   // sm
    small = RoundedCornerShape(14.dp),       // DEFAULT
    medium = RoundedCornerShape(18.dp),      // md
    large = RoundedCornerShape(24.dp),       // lg
    extraLarge = RoundedCornerShape(32.dp),  // xl
)

/** Hand-cut paper scraps: every corner a slightly different radius, like `16px 24px 14px 22px`. */
private val SCRAPS = listOf(
    RoundedCornerShape(topStart = 16.dp, topEnd = 24.dp, bottomEnd = 14.dp, bottomStart = 22.dp),
    RoundedCornerShape(topStart = 22.dp, topEnd = 14.dp, bottomEnd = 24.dp, bottomStart = 16.dp),
    RoundedCornerShape(topStart = 14.dp, topEnd = 20.dp, bottomEnd = 18.dp, bottomStart = 24.dp),
)

fun scrapShape(seed: Int): Shape = SCRAPS[((seed % SCRAPS.size) + SCRAPS.size) % SCRAPS.size]

// ================= Colours =================

/** Ink for text and outlines on top of crayon fills, whatever the theme. */
val InkOnCrayon = Color(0xFF1E1B18)
val CrayonYellow = Color(0xFFFFD166)
val CrayonGreen = Color(0xFF06D6A0)

/** Crayon box shared by every palette: meal and macro colours stay recognisable. */
data class FunColors(
    val ink: Color,
    val red: Color, val orange: Color, val yellow: Color, val green: Color,
    val blue: Color, val purple: Color, val pink: Color,
    /** Full-strength fills for "coloured-in" meals, readable with ink text. */
    val meals: List<Color>,
) {
    val protein get() = red
    val carbs get() = blue
    val fat get() = yellow
}

private val MealFills = listOf(CrayonYellow, Color(0xFFFFA552), Color(0xFF9DBBFF), CrayonGreen)

private val LightFun = FunColors(
    ink = Color(0xFF1E1B18),
    red = Color(0xFFD62828), orange = Color(0xFFFF9F1C), yellow = CrayonYellow, green = CrayonGreen,
    blue = Color(0xFF316BF3), purple = Color(0xFF9B5DE5), pink = Color(0xFFFF6FB5),
    meals = MealFills,
)

private val DarkFun = FunColors(
    ink = Color(0xFFFBDBD8),
    red = Color(0xFFFF6B60), orange = Color(0xFFFFB054), yellow = CrayonYellow, green = CrayonGreen,
    blue = Color(0xFF7FA2FF), purple = Color(0xFFC9A3F5), pink = Color(0xFFFF9CC8),
    meals = MealFills,
)

val LocalFun = staticCompositionLocalOf { LightFun }
val LocalIsDark = staticCompositionLocalOf { false }

data class Accents(
    val primary: Color, val primaryContainer: Color,
    val secondary: Color, val secondaryContainer: Color,
    val tertiary: Color, val tertiaryContainer: Color,
)

data class Palette(val name: String, val light: Accents, val dark: Accents)

val PALETTES = listOf(
    // The design's own crayon box: Cherry, Sky Marker, Tangerine.
    Palette(
        "DoodleMove",
        Accents(Color(0xFFB20112), Color(0xFFD62828), Color(0xFF0051D5), Color(0xFF316BF3), Color(0xFF7B4D00), Color(0xFF9C6300)),
        Accents(Color(0xFFFFB4AB), Color(0xFFD62828), Color(0xFFB4C5FF), Color(0xFF0053DB), Color(0xFFFFB95F), Color(0xFF9C6300)),
    ),
    Palette(
        "Bubblegum",
        Accents(Color(0xFFC2185B), Color(0xFFF0559A), Color(0xFF6A3FB5), Color(0xFF9B5DE5), Color(0xFF00749E), Color(0xFF00A6E0)),
        Accents(Color(0xFFFF9CC8), Color(0xFFC2185B), Color(0xFFC9A3F5), Color(0xFF6A3FB5), Color(0xFF7FDBFF), Color(0xFF00749E)),
    ),
    Palette(
        "Jungle",
        Accents(Color(0xFF1B7F47), Color(0xFF2EA866), Color(0xFF9C6300), Color(0xFFF4A100), Color(0xFFB3261E), Color(0xFFE8505B)),
        Accents(Color(0xFF7BE0AD), Color(0xFF1B7F47), Color(0xFFFFD166), Color(0xFF9C6300), Color(0xFFFF8F94), Color(0xFFB3261E)),
    ),
)

private fun lightScheme(a: Accents, ink: Color) = lightColorScheme(
    primary = a.primary, onPrimary = Color.White,
    primaryContainer = a.primaryContainer, onPrimaryContainer = Color(0xFFFFF1EF),
    secondary = a.secondary, onSecondary = Color.White,
    secondaryContainer = a.secondaryContainer, onSecondaryContainer = Color(0xFFFEFCFF),
    tertiary = a.tertiary, onTertiary = Color.White,
    tertiaryContainer = a.tertiaryContainer, onTertiaryContainer = Color(0xFFFFF2E7),
    // Screens are transparent: the crumpled paper drawn behind everything is the page.
    background = Color.Transparent, onBackground = ink,
    surface = Color.Transparent, onSurface = ink,
    surfaceVariant = Color(0xFFFFDAD6), onSurfaceVariant = Color(0xFF5C403D),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF0EE),
    surfaceContainer = Color(0xFFFFE9E6),
    surfaceContainerHigh = Color(0xFFFFE2DE),
    surfaceContainerHighest = Color(0xFFFBDBD8),
    surfaceDim = Color(0xFFF2D3CF), surfaceBright = Color(0xFFFFF8F7),
    inverseSurface = Color(0xFF3F2C2A), inverseOnSurface = Color(0xFFFFEDEA), inversePrimary = Color(0xFFFFB4AB),
    outline = ink, outlineVariant = Color(0xFFE5BDB9),
    error = Color(0xFFBA1A1A), onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A),
)

private fun darkScheme(a: Accents, ink: Color) = darkColorScheme(
    primary = a.primary, onPrimary = Color(0xFF690006),
    primaryContainer = a.primaryContainer, onPrimaryContainer = Color(0xFFFFF1EF),
    secondary = a.secondary, onSecondary = Color(0xFF002A78),
    secondaryContainer = a.secondaryContainer, onSecondaryContainer = Color(0xFFCDD7FF),
    tertiary = a.tertiary, onTertiary = Color(0xFF472A00),
    tertiaryContainer = a.tertiaryContainer, onTertiaryContainer = Color(0xFFFFF2E7),
    background = Color.Transparent, onBackground = ink,
    surface = Color.Transparent, onSurface = ink,
    surfaceVariant = Color(0xFF5C403D), onSurfaceVariant = Color(0xFFE5BDB9),
    surfaceContainerLowest = Color(0xFF281716),   // cards: one step up from the page so they read as paper scraps
    surfaceContainerLow = Color(0xFF2C1B19),
    surfaceContainer = Color(0xFF2C1B19),
    surfaceContainerHigh = Color(0xFF382523),
    surfaceContainerHighest = Color(0xFF43302E),
    surfaceDim = Color(0xFF1F0F0E), surfaceBright = Color(0xFF483432),
    inverseSurface = Color(0xFFFBDBD8), inverseOnSurface = Color(0xFF3F2C2A), inversePrimary = Color(0xFFBD1119),
    outline = ink.copy(alpha = 0.9f), outlineVariant = Color(0xFF5C403D),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
)

/** Resolves the user's light/dark choice (0 = follow phone, 1 = light, 2 = dark). */
@Composable
fun isDark(mode: Int) = when (mode) {
    1 -> false
    2 -> true
    else -> isSystemInDarkTheme()
}

@Composable
fun AppTheme(mode: Int, palette: Int, content: @Composable () -> Unit) {
    val dark = isDark(mode)
    val p = PALETTES.getOrElse(palette) { PALETTES[0] }
    val fun_ = if (dark) DarkFun else LightFun
    val scheme = if (dark) darkScheme(p.dark, fun_.ink) else lightScheme(p.light, fun_.ink)
    CompositionLocalProvider(LocalFun provides fun_, LocalIsDark provides dark) {
        MaterialTheme(colorScheme = scheme, typography = PlayTypography, shapes = PlayShapes, content = content)
    }
}

/**
 * Content sitting on a crayon fill: ink text and outlines regardless of light/dark mode,
 * so yellow/green/orange scraps stay readable at night too.
 */
@Composable
fun OnCrayon(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme.copy(
        onSurface = InkOnCrayon, onBackground = InkOnCrayon, onSurfaceVariant = Color(0xFF3E2B28),
        surfaceContainerLowest = Color(0xFFFFFDF7), error = Color(0xFF93000A), primary = Color(0xFF8A000E),
    )
    CompositionLocalProvider(LocalFun provides LocalFun.current.copy(ink = InkOnCrayon), LocalContentColor provides InkOnCrayon) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

// ================= Playbook building blocks =================

/** The crumpled colouring-book page everything sits on. */
@Composable
fun PaperBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val dark = LocalIsDark.current
    Box(modifier.background(if (dark) Color(0xFF1F0F0E) else Color(0xFFFFFDF7))) {
        Image(
            painterResource(if (dark) R.drawable.paper_dark else R.drawable.paper_light),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) { content() }
    }
}

/** Single-line text that shrinks (down to 60%) instead of being cut off. */
@Composable
fun FitText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
) {
    var scale by remember(text, style) { mutableFloatStateOf(1f) }
    var ready by remember(text, style) { mutableStateOf(false) }
    Text(
        text,
        style = style.copy(fontSize = style.fontSize * scale),
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        onTextLayout = { r ->
            if (r.hasVisualOverflow && scale > 0.6f) scale *= 0.9f else ready = true
        },
    )
}

/** A colour washed over the card paper, for gently tinted scraps. */
@Composable
fun wash(c: Color): Color =
    c.copy(alpha = if (LocalIsDark.current) 0.24f else 0.20f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLowest)

/** Pressed state that "stamps" a thing down: offset grows, shadow shrinks. */
@Composable
private fun stampOffset(source: MutableInteractionSource, rest: Dp): Pair<Dp, Dp> {
    val pressed by source.collectIsPressedAsState()
    val push by animateDpAsState(if (pressed) 2.dp else 0.dp, tween(120), label = "stamp")
    return push to (rest - push).coerceAtLeast(1.dp)
}

/**
 * A hand-cut paper scrap: 2dp ink outline, flat 3dp ink shadow, slightly irregular corners.
 * [tint] washes the paper with a colour; [fill] colours it in with a full crayon (ink text on top);
 * [tilt] rotates it a degree or so, [tape] pins it with a strip of masking tape.
 */
@Composable
fun PlayCard(
    modifier: Modifier = Modifier,
    tint: Color? = null,
    fill: Color? = null,
    onClick: (() -> Unit)? = null,
    tilt: Float = 0f,
    tape: Boolean = false,
    seed: Int = 0,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ink = LocalFun.current.ink
    val shape = scrapShape(seed)
    val target = fill ?: tint?.let { wash(it) } ?: MaterialTheme.colorScheme.surfaceContainerLowest
    val bg by animateColorAsState(target, tween(300), label = "crayon-fill")
    val source = remember { MutableInteractionSource() }
    val (push, shadow) = if (onClick != null) stampOffset(source, 3.dp) else 0.dp to 3.dp
    Box(modifier.padding(end = 3.dp, bottom = 3.dp).graphicsLayer { rotationZ = tilt }) {
        Column(
            Modifier.fillMaxWidth()
                .offset(push, push)
                .drawBehind {
                    val o = shadow.toPx()
                    translate(o, o) { drawOutline(shape.createOutline(size, layoutDirection, this), ink) }
                }
                .drawWithContent {
                    drawContent()
                    if (tape) {
                        val w = 68.dp.toPx(); val h = 18.dp.toPx()
                        val tl = Offset(size.width / 2 - w / 2, -10.dp.toPx())
                        rotate(-2f, Offset(size.width / 2, tl.y + h / 2)) {
                            drawRoundRect(ink, tl + Offset(1.dp.toPx(), 1.dp.toPx()), Size(w, h), CornerRadius(3.dp.toPx()))
                            drawRoundRect(CrayonYellow.copy(alpha = 0.95f), tl, Size(w, h), CornerRadius(3.dp.toPx()))
                            drawRoundRect(ink, tl, Size(w, h), CornerRadius(3.dp.toPx()), style = Stroke(2.dp.toPx()))
                        }
                    }
                }
                .clip(shape)
                .background(bg)
                // the faint diagonal grain of a paper scrap
                .background(Brush.linearGradient(listOf(ScrapGrain, Color.Transparent, ScrapGrain2, Color.Transparent, ScrapGrain)))
                .border(2.dp, ink, shape)
                .let { if (onClick != null) it.clickable(source, indication = null, onClick = onClick) else it },
        ) {
            if (fill != null) OnCrayon { Column(content = content) } else content()
        }
    }
}

private val ScrapGrain = Color(0x081E1B18)
private val ScrapGrain2 = Color(0x0A1E1B18)

/** Fat rounded progress bar with an ink outline. */
@Composable
fun PlayBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 14.dp) {
    val ink = LocalFun.current.ink
    val shape = RoundedCornerShape(50)
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(300), label = "bar")
    Box(
        modifier.fillMaxWidth().height(height).clip(shape)
            .background(color.copy(alpha = 0.22f)).border(2.dp, ink, shape)
    ) {
        if (f > 0f) Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(shape).background(color).border(2.dp, ink, shape))
    }
}

/**
 * Little pill sticker. [solid] paints it in the full crayon (ink text); otherwise a light wash.
 * [mono] uses the tabular number font, for "525 kcal" style labels.
 */
@Composable
fun Sticker(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
    solid: Boolean = false,
    tilt: Float = 0f,
) {
    val ink = LocalFun.current.ink
    val shape = RoundedCornerShape(50)
    Text(
        text,
        style = if (mono) MonoSm else MaterialTheme.typography.labelSmall,
        color = if (solid) InkOnCrayon else ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.rotate(tilt).clip(shape).background(if (solid) color else wash(color)).border(2.dp, ink, shape)
            .padding(horizontal = 10.dp, vertical = 2.dp),
    )
}

/** Primary "stamp" button: a pill with an ink outline and hard shadow that presses down. */
@Composable
fun PlayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color? = null,
    doodle: Doodle? = null,
) {
    val ink = LocalFun.current.ink
    val shape = RoundedCornerShape(50)
    val source = remember { MutableInteractionSource() }
    val (push, shadow) = stampOffset(source, 3.dp)
    val bg = if (enabled) color else MaterialTheme.colorScheme.surfaceContainerHighest
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        contentColor != null -> contentColor
        color == MaterialTheme.colorScheme.primary -> MaterialTheme.colorScheme.onPrimary
        color.lum() > 0.45f -> InkOnCrayon
        else -> Color.White
    }
    // propagateMinConstraints: wraps its label by default, fills only when the caller asks for it.
    Box(modifier.padding(end = 3.dp, bottom = 3.dp), propagateMinConstraints = true) {
        Row(
            Modifier.heightIn(min = 50.dp)
                .offset(push, push)
                .drawBehind { if (enabled) translate(shadow.toPx(), shadow.toPx()) { drawOutline(shape.createOutline(size, layoutDirection, this), ink) } }
                .clip(shape).background(bg).border(2.dp, if (enabled) ink else ink.copy(alpha = 0.35f), shape)
                .clickable(source, indication = null, enabled = enabled, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (doodle != null) { DoodleIcon(doodle, size = 22.dp); Spacer(Modifier.width(8.dp)) }
            Text(text, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun Color.lum() = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** Round icon button with an ink ring and a small hard shadow (the design's `button-icon`). */
@Composable
fun StampIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    content: @Composable BoxScope.() -> Unit,
) {
    val ink = LocalFun.current.ink
    val source = remember { MutableInteractionSource() }
    val (push, shadow) = stampOffset(source, 2.dp)
    Box(modifier.padding(end = 2.dp, bottom = 2.dp)) {
        Box(
            Modifier.size(size).offset(push, push)
                .drawBehind { drawCircle(ink, radius = this.size.minDimension / 2, center = center + Offset(shadow.toPx(), shadow.toPx())) }
                .clip(CircleShape).background(color).border(2.dp, ink, CircleShape)
                .clickable(source, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides if (color.lum() > 0.45f) InkOnCrayon else ink) { content() }
        }
    }
}

/** Sticker-style choice chip: crayon-yellow when picked. Same parameters as Material's FilterChip. */
@Composable
fun PlayChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val ink = LocalFun.current.ink
    val shape = RoundedCornerShape(50)
    val bg by animateColorAsState(if (selected) CrayonYellow else MaterialTheme.colorScheme.surfaceContainerLowest, tween(200), label = "chip")
    Box(modifier.padding(end = 2.dp, bottom = 2.dp)) {
        Row(
            Modifier.heightIn(min = 38.dp)
                .drawBehind { if (selected) translate(2.dp.toPx(), 2.dp.toPx()) { drawOutline(shape.createOutline(size, layoutDirection, this), ink) } }
                .clip(shape).background(bg).border(2.dp, ink, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(6.dp)) }
            CompositionLocalProvider(
                LocalContentColor provides if (selected) InkOnCrayon else MaterialTheme.colorScheme.onSurface,
                LocalTextStyle provides MaterialTheme.typography.labelLarge,
            ) { label() }
        }
    }
}

/** Big doodle-style calorie ring. */
@Composable
fun CalorieRing(eaten: Double, goal: Double, modifier: Modifier = Modifier, size: Dp = 150.dp) {
    val ink = LocalFun.current.ink
    val over = eaten > goal
    val color = if (over) LocalFun.current.red else CrayonGreen
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val frac by animateFloatAsState(if (goal > 0) (eaten / goal).toFloat().coerceIn(0f, 1f) else 0f, tween(300), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 20.dp.toPx()
            val inset = stroke / 2 + 3.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val tl = Offset(inset, inset)
            drawArc(track, 0f, 360f, false, tl, arcSize, style = Stroke(stroke))
            if (frac > 0f) drawArc(color, -90f, 360f * frac, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
            // ink outlines either side of the band
            val outer = this.size.width / 2 - 2.dp.toPx()
            val inner = outer - stroke - 2.dp.toPx()
            drawCircle(ink, outer, style = Stroke(2.dp.toPx()))
            drawCircle(ink, inner, style = Stroke(2.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FitText(eaten.f0(), MaterialTheme.typography.displaySmall, Modifier.padding(horizontal = 26.dp))
            FitText("of ${goal.f0()}", MonoSm, Modifier.padding(horizontal = 26.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
