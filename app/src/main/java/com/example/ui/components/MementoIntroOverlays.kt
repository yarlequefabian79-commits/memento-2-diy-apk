package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BubbleRed
import com.example.ui.theme.InkWhite
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MementoColors
import com.example.ui.theme.RedBright
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TutorialScrim
import com.example.ui.theme.TutorialTooltipMuted
import com.example.ui.theme.TutorialTooltipText
import com.example.ui.theme.TutorialTooltipWhite
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class TutorialTarget {
    NAV_TABS,
    FAB_NEW_TASK,
    MODE_SELECTOR,
    TASK_CHECKBOX,
    LIST_SECTIONS,
    CALENDAR_GRID
}

data class TutorialStepData(
    val target: TutorialTarget,
    val message: String,
    val cornerRadiusDp: Float = 16f,
    val paddingDp: Float = 6f
)

val MEMENTO_TUTORIAL_STEPS = listOf(
    TutorialStepData(
        target = TutorialTarget.NAV_TABS,
        message = "Aquí cambias entre tu Check list y el Calendario.",
        cornerRadiusDp = 26f,
        paddingDp = 4f
    ),
    TutorialStepData(
        target = TutorialTarget.FAB_NEW_TASK,
        message = "Toca aquí para crear una tarea con su fecha y hora.",
        cornerRadiusDp = 22f,
        paddingDp = 6f
    ),
    TutorialStepData(
        target = TutorialTarget.MODE_SELECTOR,
        message = "Elige Creativo, Supervivencia o Hardcore. Cada modo cambia qué tan estricto es con tus tareas.",
        cornerRadiusDp = 16f,
        paddingDp = 6f
    ),
    TutorialStepData(
        target = TutorialTarget.TASK_CHECKBOX,
        message = "Toca la casilla para tachar la tarea cuando la termines.",
        cornerRadiusDp = 14f,
        paddingDp = 6f
    ),
    TutorialStepData(
        target = TutorialTarget.LIST_SECTIONS,
        message = "Tus tareas se mueven solas entre Por realizar, Vencidas y Lo lograste.",
        cornerRadiusDp = 20f,
        paddingDp = 4f
    ),
    TutorialStepData(
        target = TutorialTarget.CALENDAR_GRID,
        message = "Los puntos de colores muestran tus tareas por modo. El día de hoy está en el círculo blanco.",
        cornerRadiusDp = 22f,
        paddingDp = 4f
    )
)

@Composable
fun MementoSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val squareAlpha = remember { Animatable(0f) }
    val slash1Progress = remember { Animatable(0f) }
    val slash2Progress = remember { Animatable(0f) }
    val slash3Progress = remember { Animatable(0f) }
    val slash4Progress = remember { Animatable(0f) }
    val fallProgress = remember { Animatable(0f) }
    val mShrinkProgress = remember { Animatable(0f) }
    val signatureTextProgress = remember { Animatable(0f) }
    val signatureLineProgress = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }
    val ambientProgress = remember { Animatable(0f) }
    val loadingProgress = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    val exitSlideDp = remember { Animatable(0f) }
    var dismissed by remember { mutableStateOf(false) }

    val brandBlack = Color(0xFF040404)
    val squareRed = Color(0xFFF50404)
    val squareRedShade = Color(0xFFC40000)

    LaunchedEffect(reducedMotion) {
        if (dismissed) return@LaunchedEffect
        if (reducedMotion) {
            squareAlpha.snapTo(1f)
            fallProgress.snapTo(1f)
            mShrinkProgress.snapTo(1f)
            signatureTextProgress.snapTo(1f)
            signatureLineProgress.snapTo(1f)
            taglineAlpha.snapTo(1f)
            loadingProgress.snapTo(1f)
            delay(350L)
            overlayAlpha.animateTo(0f, animationSpec = tween(160))
            if (!dismissed) {
                dismissed = true
                onFinished()
            }
            return@LaunchedEffect
        }

        // Ambient light ring & red particles drift gently during the entrance
        val ambientJob = launch {
            ambientProgress.animateTo(1f, animationSpec = tween(2500, easing = LinearEasing))
        }
        // Smooth crimson loading bar runs in parallel across ~2.25s
        val progressJob = launch {
            loadingProgress.animateTo(1f, animationSpec = tween(2250, easing = FastOutSlowInEasing))
        }

        // 1. Show a solid crimson square FIRST (scaling smoothly 0.85 -> 1.0)
        squareAlpha.animateTo(1f, animationSpec = tween(280, easing = FastOutSlowInEasing))
        delay(170L)
        // 2. Diagonal & inner blade cuts slice the square into the M + 4 leftover scraps
        slash1Progress.animateTo(1f, animationSpec = tween(115, easing = FastOutSlowInEasing))
        slash2Progress.animateTo(1f, animationSpec = tween(115, easing = FastOutSlowInEasing))
        slash3Progress.animateTo(1f, animationSpec = tween(105, easing = FastOutSlowInEasing))
        slash4Progress.animateTo(1f, animationSpec = tween(105, easing = FastOutSlowInEasing))
        delay(70L)
        // 3. The 4 leftover scraps ("restos") detach and fall away, revealing the exact folded M
        fallProgress.animateTo(1f, animationSpec = tween(560, easing = FastOutLinearInEasing))
        delay(70L)
        // 4. Shrink the revealed crimson M smoothly down above the "memento" signature
        mShrinkProgress.animateTo(1f, animationSpec = tween(320, easing = FastOutSlowInEasing))
        signatureTextProgress.animateTo(1f, animationSpec = tween(340, easing = LinearEasing))
        launch {
            taglineAlpha.animateTo(1f, animationSpec = tween(360, easing = FastOutSlowInEasing))
        }
        signatureLineProgress.animateTo(1f, animationSpec = tween(280, easing = FastOutSlowInEasing))
        progressJob.join()
        ambientJob.cancel()
        delay(110L)
        // 5. Smooth fade-out combined with subtle upward drift
        launch {
            exitSlideDp.animateTo(-28f, animationSpec = tween(300, easing = FastOutSlowInEasing))
        }
        overlayAlpha.animateTo(0f, animationSpec = tween(300, easing = FastOutSlowInEasing))
        if (!dismissed) {
            dismissed = true
            onFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .offset(y = exitSlideDp.value.dp)
            .background(brandBlack)
            .pointerInput(Unit) {
                // Allow tapping anywhere to skip immediately so the splash never blocks the user
                detectTapGestures {
                    if (!dismissed) {
                        dismissed = true
                        onFinished()
                    }
                }
            }
            .testTag("memento_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Rising layered crimson waves matching the main app wave header
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(210.dp)
                .alpha(0.35f + 0.65f * squareAlpha.value)
        ) {
            MementoBottomWaves(modifier = Modifier.fillMaxSize())
        }

        // Subtle radial crimson glow, faint expanding light ring & discrete floating particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowAlpha = (0.14f + 0.18f * fallProgress.value) * squareAlpha.value
            if (glowAlpha > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RedPrimary.copy(alpha = glowAlpha),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.50f
                    ),
                    radius = size.minDimension * 0.50f,
                    center = center
                )
            }
            val amb = ambientProgress.value
            if (!reducedMotion && amb > 0.01f) {
                // Expanding minimalist light ring
                val ringRadius = size.minDimension * (0.20f + 0.34f * amb)
                val ringAlpha = (1f - amb) * 0.18f * squareAlpha.value
                if (ringAlpha > 0.005f) {
                    drawCircle(
                        color = RedBright.copy(alpha = ringAlpha),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
                // Discrete ambient floating crimson embers (6 lightweight dots)
                val particleSeeds = listOf(
                    Triple(0.18f, 0.72f, 2.2f),
                    Triple(0.82f, 0.68f, 2.6f),
                    Triple(0.28f, 0.34f, 1.8f),
                    Triple(0.74f, 0.30f, 2.0f),
                    Triple(0.12f, 0.48f, 1.6f),
                    Triple(0.88f, 0.50f, 2.1f)
                )
                particleSeeds.forEachIndexed { idx, (fx, fy, rDp) ->
                    val drift = (if (idx % 2 == 0) -1f else -0.7f) * 38.dp.toPx() * amb
                    val pAlpha = kotlin.math.sin((amb + idx * 0.14f) * kotlin.math.PI)
                        .toFloat()
                        .coerceIn(0f, 1f) * 0.42f * squareAlpha.value
                    if (pAlpha > 0.01f) {
                        drawCircle(
                            color = RedBright.copy(alpha = pAlpha),
                            radius = rDp.dp.toPx(),
                            center = Offset(size.width * fx, size.height * fy + drift)
                        )
                    }
                }
            }
        }

        // Starts smoothly 0.85 -> 1.0 as a solid square, reveals exact M when scraps fall, then shrinks (0.58x)
        val entryScale = 0.85f + 0.15f * squareAlpha.value
        val mScale = entryScale * (1f - 0.42f * mShrinkProgress.value)
        val mOffsetY = (-18f * mShrinkProgress.value).dp

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(228.dp)
                    .offset(y = -mOffsetY)
                    .scale(mScale),
                contentAlignment = Alignment.Center
            ) {
                // Exact user crimson folded M logo stays hidden until the cuts begin separating
                val mRevealAlpha = (fallProgress.value * 4.5f).coerceIn(0f, 1f)
                Image(
                    painter = painterResource(id = R.drawable.img_pitagoras_logo),
                    contentDescription = "Logo de Memento",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(228.dp)
                        .alpha(mRevealAlpha)
                        .clip(RoundedCornerShape(28.dp))
                        .testTag("splash_entry_small_logo")
                )

                // Exact solid crimson square -> blade cuts -> falling leftover scraps ("restos")
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseAlpha = squareAlpha.value
                    if (baseAlpha <= 0.01f) return@Canvas

                    // Measured exact bounding box of the crimson M inside img_pitagoras_logo.jpg (512x512):
                    // width=317/512, height=270/512, left=97/512, top=121/512
                    val mLeft = size.width * (97f / 512f)
                    val mTop = size.height * (121f / 512f)
                    val mWidth = size.width * (317f / 512f)
                    val mHeight = size.height * (270f / 512f)
                    fun pt(u: Float, v: Float) = Offset(mLeft + mWidth * u, mTop + mHeight * v)

                    // Draw solid crimson base square BEFORE scraps fall so there are zero seams or peeking M
                    val baseBlockAlpha = if (fallProgress.value > 0f) 0f else baseAlpha
                    if (baseBlockAlpha > 0.01f) {
                        drawRoundRect(
                            color = squareRed.copy(alpha = baseBlockAlpha),
                            topLeft = Offset(mLeft, mTop),
                            size = Size(mWidth, mHeight),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                        // Subtle inner bevel matching the 3D crimson fold aesthetic
                        drawRoundRect(
                            color = Color(0xFFFF4A4A).copy(alpha = 0.28f * baseBlockAlpha),
                            topLeft = Offset(mLeft + 1.dp.toPx(), mTop + 1.dp.toPx()),
                            size = Size(mWidth - 2.dp.toPx(), mHeight - 2.dp.toPx()),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    val fall = fallProgress.value
                    val scrapAlpha = ((1f - fall * 1.1f) * baseAlpha).coerceIn(0f, 1f)
                    val dropDistance = 290.dp.toPx() * fall * fall

                    // Show exact M silhouette body cleanly if scraps have started separating
                    if (fall > 0.001f && mRevealAlpha < 0.99f) {
                        val coreM = Path().apply {
                            val p0 = pt(0.00f, 0.00f)
                            moveTo(p0.x, p0.y)
                            lineTo(pt(0.31f, 0.00f).x, pt(0.31f, 0.00f).y)
                            lineTo(pt(0.50f, 0.22f).x, pt(0.50f, 0.22f).y)
                            lineTo(pt(0.69f, 0.00f).x, pt(0.69f, 0.00f).y)
                            lineTo(pt(1.00f, 0.00f).x, pt(1.00f, 0.00f).y)
                            lineTo(pt(1.00f, 0.65f).x, pt(1.00f, 0.65f).y)
                            lineTo(pt(0.69f, 1.00f).x, pt(0.69f, 1.00f).y)
                            lineTo(pt(0.69f, 0.43f).x, pt(0.69f, 0.43f).y)
                            lineTo(pt(0.50f, 0.65f).x, pt(0.50f, 0.65f).y)
                            lineTo(pt(0.31f, 0.43f).x, pt(0.31f, 0.43f).y)
                            lineTo(pt(0.31f, 1.00f).x, pt(0.31f, 1.00f).y)
                            lineTo(pt(0.00f, 0.65f).x, pt(0.00f, 0.65f).y)
                            close()
                        }
                        drawPath(
                            path = coreM,
                            color = squareRed.copy(alpha = (1f - mRevealAlpha) * baseAlpha)
                        )
                    }

                    // The 4 leftover scraps ("restos") partitioning the square minus the M
                    if (scrapAlpha > 0.01f && (fall > 0.001f || slash1Progress.value > 0f)) {
                        val wasteShards = listOf(
                            // 1. Top center triangle
                            ShardPiece(
                                path = Path().apply {
                                    val a = pt(0.31f, 0.00f)
                                    val b = pt(0.69f, 0.00f)
                                    val c = pt(0.50f, 0.22f)
                                    moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close()
                                },
                                pivot = pt(0.50f, 0.08f),
                                dx = 8.dp.toPx() * fall,
                                dy = -22.dp.toPx() * fall + dropDistance * 0.92f,
                                rotation = 28f * fall,
                                color = squareRed
                            ),
                            // 2. Center bottom cutout (shield between the M legs)
                            ShardPiece(
                                path = Path().apply {
                                    val a = pt(0.31f, 0.43f)
                                    val b = pt(0.50f, 0.65f)
                                    val c = pt(0.69f, 0.43f)
                                    val d = pt(0.69f, 1.00f)
                                    val e = pt(0.31f, 1.00f)
                                    moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y)
                                    lineTo(d.x, d.y); lineTo(e.x, e.y); close()
                                },
                                pivot = pt(0.50f, 0.72f),
                                dx = -4.dp.toPx() * fall,
                                dy = dropDistance * 1.28f,
                                rotation = -16f * fall,
                                color = squareRedShade
                            ),
                            // 3. Bottom-left corner triangle
                            ShardPiece(
                                path = Path().apply {
                                    val a = pt(0.00f, 0.65f)
                                    val b = pt(0.31f, 1.00f)
                                    val c = pt(0.00f, 1.00f)
                                    moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close()
                                },
                                pivot = pt(0.10f, 0.88f),
                                dx = -46.dp.toPx() * fall,
                                dy = dropDistance * 1.12f,
                                rotation = -42f * fall,
                                color = squareRed
                            ),
                            // 4. Bottom-right corner triangle
                            ShardPiece(
                                path = Path().apply {
                                    val a = pt(1.00f, 0.65f)
                                    val b = pt(1.00f, 1.00f)
                                    val c = pt(0.69f, 1.00f)
                                    moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close()
                                },
                                pivot = pt(0.90f, 0.88f),
                                dx = 46.dp.toPx() * fall,
                                dy = dropDistance * 1.12f,
                                rotation = 42f * fall,
                                color = squareRedShade
                            )
                        )

                        wasteShards.forEach { shard ->
                            if (fall > 0.001f) {
                                withTransform({
                                    translate(left = shard.dx, top = shard.dy)
                                    rotate(degrees = shard.rotation, pivot = shard.pivot)
                                }) {
                                    drawPath(
                                        path = shard.path,
                                        color = shard.color.copy(alpha = scrapAlpha)
                                    )
                                }
                            }
                        }
                    }

                    // Glowing blade cut lines along the exact 4 boundaries
                    val cutAlpha = ((1f - fall * 2.4f) * baseAlpha).coerceIn(0f, 1f)
                    if (cutAlpha > 0.01f) {
                        val darkSeam = brandBlack.copy(alpha = cutAlpha * 0.85f)
                        val cuts = listOf(
                            // Top V notch (left & right)
                            Triple(pt(0.30f, -0.02f), pt(0.50f, 0.22f), slash1Progress.value to Color.White),
                            Triple(pt(0.70f, -0.02f), pt(0.50f, 0.22f), slash1Progress.value to AmberAccent),
                            // Center leg cuts & inner V
                            Triple(pt(0.31f, 1.02f), pt(0.31f, 0.43f), slash2Progress.value to Color.White),
                            Triple(pt(0.31f, 0.43f), pt(0.50f, 0.65f), slash2Progress.value to AmberAccent),
                            Triple(pt(0.69f, 1.02f), pt(0.69f, 0.43f), slash2Progress.value to Color.White),
                            Triple(pt(0.69f, 0.43f), pt(0.50f, 0.65f), slash2Progress.value to AmberAccent),
                            // Bottom-left chamfer
                            Triple(pt(-0.02f, 0.63f), pt(0.32f, 1.02f), slash3Progress.value to Color.White),
                            // Bottom-right chamfer
                            Triple(pt(1.02f, 0.63f), pt(0.68f, 1.02f), slash4Progress.value to Color.White)
                        )
                        cuts.forEach { (start, end, state) ->
                            val (progress, color) = state
                            if (progress > 0f) {
                                val tip = lerpOffset(start, end, progress)
                                drawLine(
                                    color = darkSeam,
                                    start = start,
                                    end = tip,
                                    strokeWidth = 5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = color.copy(alpha = cutAlpha),
                                    start = start,
                                    end = tip,
                                    strokeWidth = 2.4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }

            // Signature-style "memento" written left-to-right + flowing signature underline flourish
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(220.dp)
                    .offset(y = (-24f * mShrinkProgress.value).dp)
            ) {
                Text(
                    text = "memento",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.Cursive,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Normal,
                        fontSize = 38.sp,
                        letterSpacing = 1.6.sp
                    ),
                    color = InkWhite.copy(alpha = if (signatureTextProgress.value > 0.01f) 0.96f else 0f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawWithContent {
                            clipRect(right = size.width * signatureTextProgress.value.coerceIn(0f, 1f)) {
                                this@drawWithContent.drawContent()
                            }
                        }
                        .testTag("splash_brand_title")
                )

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .testTag("splash_signature_line")
                ) {
                    val lineProg = signatureLineProgress.value
                    if (lineProg <= 0.01f) return@Canvas

                    val w = size.width
                    val h = size.height
                    val fullSignaturePath = Path().apply {
                        moveTo(w * 0.08f, h * 0.54f)
                        cubicTo(
                            w * 0.28f, h * 0.14f,
                            w * 0.54f, h * 0.72f,
                            w * 0.86f, h * 0.34f
                        )
                        cubicTo(
                            w * 0.92f, h * 0.28f,
                            w * 0.78f, h * 0.62f,
                            w * 0.94f, h * 0.64f
                        )
                    }
                    val measure = PathMeasure()
                    measure.setPath(fullSignaturePath, false)
                    val segment = Path()
                    val stopDistance = measure.length * lineProg.coerceIn(0f, 1f)
                    measure.getSegment(0f, stopDistance, segment, true)

                    drawPath(
                        path = segment,
                        color = RedBright.copy(alpha = 0.92f),
                        style = Stroke(
                            width = 2.1.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    if (lineProg < 0.98f) {
                        val tip = measure.getPosition(stopDistance)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.9f),
                            radius = 2.4.dp.toPx(),
                            center = tip
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Tus recuerdos, siempre contigo",
                    style = MaterialTheme.typography.bodySmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = InkWhite.copy(alpha = 0.72f * taglineAlpha.value),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = ((1f - taglineAlpha.value) * 6f).dp)
                        .testTag("splash_tagline")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Sleek crimson loading progress bar indicator
                Box(
                    modifier = Modifier
                        .width(142.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .testTag("splash_progress_bar")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(loadingProgress.value.coerceIn(0f, 1f))
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(RedPrimary, RedBright)
                                )
                            )
                    )
                }
            }
        }
    }
}

private data class ShardPiece(
    val path: Path,
    val pivot: Offset,
    val dx: Float,
    val dy: Float,
    val rotation: Float,
    val color: Color
)

private fun lerpOffset(start: Offset, end: Offset, fraction: Float): Offset {
    val t = fraction.coerceIn(0f, 1f)
    return Offset(
        x = start.x + (end.x - start.x) * t,
        y = start.y + (end.y - start.y) * t
    )
}

@Composable
fun MementoSpotlightTutorial(
    stepIndex: Int,
    targetBounds: Map<TutorialTarget, Rect>,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeIndex = stepIndex.coerceIn(0, MEMENTO_TUTORIAL_STEPS.lastIndex)
    val step = MEMENTO_TUTORIAL_STEPS[safeIndex]
    val isLastStep = safeIndex == MEMENTO_TUTORIAL_STEPS.lastIndex
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Consume background taps so user progresses intentionally through the guide
                detectTapGestures {}
            }
            .testTag("memento_spotlight_tutorial")
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { step.paddingDp.dp.toPx() }

        val rawRect = targetBounds[step.target]
        val fallbackRect = remember(step.target, screenWidthPx, screenHeightPx) {
            when (step.target) {
                TutorialTarget.NAV_TABS -> Rect(
                    screenWidthPx * 0.08f,
                    screenHeightPx * 0.84f,
                    screenWidthPx * 0.92f,
                    screenHeightPx * 0.96f
                )
                TutorialTarget.FAB_NEW_TASK -> Rect(
                    screenWidthPx * 0.78f,
                    screenHeightPx * 0.72f,
                    screenWidthPx * 0.94f,
                    screenHeightPx * 0.82f
                )
                TutorialTarget.MODE_SELECTOR -> Rect(
                    screenWidthPx * 0.06f,
                    screenHeightPx * 0.24f,
                    screenWidthPx * 0.94f,
                    screenHeightPx * 0.34f
                )
                TutorialTarget.TASK_CHECKBOX -> Rect(
                    screenWidthPx * 0.07f,
                    screenHeightPx * 0.38f,
                    screenWidthPx * 0.24f,
                    screenHeightPx * 0.48f
                )
                TutorialTarget.LIST_SECTIONS -> Rect(
                    screenWidthPx * 0.04f,
                    screenHeightPx * 0.14f,
                    screenWidthPx * 0.96f,
                    screenHeightPx * 0.36f
                )
                TutorialTarget.CALENDAR_GRID -> Rect(
                    screenWidthPx * 0.05f,
                    screenHeightPx * 0.24f,
                    screenWidthPx * 0.95f,
                    screenHeightPx * 0.72f
                )
            }
        }

        val desiredRect = (rawRect ?: fallbackRect).let { rect ->
            Rect(
                left = (rect.left - padPx).coerceAtLeast(4f),
                top = (rect.top - padPx).coerceAtLeast(4f),
                right = (rect.right + padPx).coerceAtMost(screenWidthPx - 4f),
                bottom = (rect.bottom + padPx).coerceAtMost(screenHeightPx - 4f)
            )
        }

        val animatedRect by animateRectAsState(
            targetValue = desiredRect,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            label = "spotlight_rect"
        )

        // 70% dark scrim with transparent cutout hole + thin amber border around the active element
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = TutorialScrim)

            val cornerPx = step.cornerRadiusDp.dp.toPx()
            val holeTopLeft = Offset(animatedRect.left, animatedRect.top)
            val holeSize = Size(
                width = (animatedRect.width).coerceAtLeast(16f),
                height = (animatedRect.height).coerceAtLeast(16f)
            )

            drawRoundRect(
                color = Color.Transparent,
                topLeft = holeTopLeft,
                size = holeSize,
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                blendMode = BlendMode.Clear
            )

            drawRoundRect(
                color = AmberAccent,
                topLeft = holeTopLeft,
                size = holeSize,
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = 1.8.dp.toPx())
            )
        }

        // White rounded speech bubble positioned cleanly above or below the spotlight
        val placeAbove = animatedRect.center.y > screenHeightPx * 0.56f
        val bubbleHorizontalMargin = 20.dp
        val estimatedBubbleHeightPx = with(density) { 172.dp.toPx() }
        val spacingPx = with(density) { 14.dp.toPx() }
        val topInsetPx = with(density) { 42.dp.toPx() }
        val bottomSafeLimitPx = screenHeightPx - with(density) { 42.dp.toPx() } - estimatedBubbleHeightPx

        val bubbleTopPx = if (placeAbove) {
            (animatedRect.top - estimatedBubbleHeightPx - spacingPx)
                .coerceIn(topInsetPx, bottomSafeLimitPx.coerceAtLeast(topInsetPx))
        } else {
            (animatedRect.bottom + spacingPx)
                .coerceIn(topInsetPx, bottomSafeLimitPx.coerceAtLeast(topInsetPx))
        }

        AnimatedContent(
            targetState = safeIndex,
            label = "tutorial_tooltip_content",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = bubbleHorizontalMargin)
                .offset { IntOffset(0, bubbleTopPx.roundToInt()) }
        ) { currentIdx ->
            val currentStep = MEMENTO_TUTORIAL_STEPS[currentIdx]
            val currentLast = currentIdx == MEMENTO_TUTORIAL_STEPS.lastIndex
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("tutorial_tooltip_card"),
                shape = RoundedCornerShape(18.dp),
                color = TutorialTooltipWhite,
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Paso ${currentIdx + 1} de ${MEMENTO_TUTORIAL_STEPS.size}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = BubbleRed
                        )
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.testTag("tutorial_skip_btn")
                        ) {
                            Text(
                                text = "Saltar",
                                color = TutorialTooltipMuted,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Text(
                        text = currentStep.message,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                            lineHeight = 22.sp
                        ),
                        color = TutorialTooltipText,
                        modifier = Modifier.testTag("tutorial_message_text")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Subtle progress dots
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            MEMENTO_TUTORIAL_STEPS.indices.forEach { dotIdx ->
                                val active = dotIdx == currentIdx
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (active) 18.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) BubbleRed else Color(0xFFD4D4D8)
                                        )
                                )
                            }
                        }

                        Button(
                            onClick = onNext,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BubbleRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tutorial_next_btn")
                        ) {
                            Text(
                                text = if (currentLast) "Empezar" else "Siguiente",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MementoOnboardingOverlay(
    initialName: String,
    onComplete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    var nameInput by rememberSaveable { mutableStateOf(initialName) }
    var showNameError by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.glassScrim)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("memento_onboarding_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.cardGlass,
            border = BorderStroke(1.dp, colors.cardBorder),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF040404)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_pitagoras_logo),
                        contentDescription = "Logo de Memento",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("onboarding_small_logo")
                    )
                }
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(colors.redPrimary)
                )
                Text(
                    text = "Bienvenido a Memento",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inkPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Primero ingresa tu nombre. Después te mostraremos una guía rápida de lo que puedes hacer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it
                        if (showNameError && it.isNotBlank()) showNameError = false
                    },
                    label = { Text("Tu nombre") },
                    placeholder = { Text("Ej. Fabian") },
                    singleLine = true,
                    isError = showNameError,
                    supportingText = if (showNameError) {
                        { Text("Escribe tu nombre para continuar.", color = colors.redBright) }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.redPrimary,
                        unfocusedBorderColor = colors.divider,
                        focusedTextColor = colors.inkPrimary,
                        unfocusedTextColor = colors.inkPrimary,
                        focusedLabelColor = colors.redBright,
                        unfocusedLabelColor = colors.muted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_name_input")
                )
                Button(
                    onClick = {
                        if (nameInput.trim().isEmpty()) {
                            showNameError = true
                        } else {
                            onComplete(nameInput.trim())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.redPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_continue_btn")
                ) {
                    Text("Continuar")
                }
            }
        }
    }
}
