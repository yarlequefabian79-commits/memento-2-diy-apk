package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) {
    DARK("Oscuro"),
    LIGHT("Claro"),
    SYSTEM("Sistema")
}

@Immutable
data class MementoPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val cardGlass: Color,
    val cardSoft: Color,
    val topBar: Color,
    val inkPrimary: Color,
    val topBarTitle: Color,
    val muted: Color,
    val completed: Color,
    val redPrimary: Color,
    val redBright: Color,
    val redTint: Color,
    val redBorder: Color,
    val amberAccent: Color,
    val amberText: Color,
    val amberWarmText: Color,
    val amberTint: Color,
    val amberBorder: Color,
    val overdueRed: Color,
    val doneEmerald: Color,
    val greenTint: Color,
    val grayTint: Color,
    val divider: Color,
    val glassScrim: Color,
    val datePickerSurface: Color,
    val datePickerSecondaryText: Color,
    val timePickerDialBg: Color,
    val dialogCancelBorder: Color,
    val todayRing: Color,
    val todayFillSelected: Color,
    val todayFill: Color,
    val dialOuterRing: Color,
    val dialInnerRing: Color,
    val dialMinorTick: Color,
    val dialMinuteHand: Color,
    val onAmberButton: Color,
    val notificationCardBg: Color,
    val notificationCardBorder: Color,
    val cardBorder: Color,
    val waveStart: Color,
    val waveMid: Color,
    val waveEnd: Color
)

private val DarkMementoPalette = MementoPalette(
    isDark = true,
    background = BackgroundBlack,
    surface = SurfaceDark,
    cardGlass = CardGlassSurface,
    cardSoft = CardSoftTranslucent,
    topBar = TopBarTranslucent,
    inkPrimary = InkWhite,
    topBarTitle = TopBarTitleGray,
    muted = MutedGray,
    completed = CompletedGray,
    redPrimary = RedPrimary,
    redBright = RedBright,
    redTint = RedTintTranslucent,
    redBorder = RedBorderTranslucent,
    amberAccent = AmberAccent,
    amberText = AmberText,
    amberWarmText = AmberWarmText,
    amberTint = AmberTintTranslucent,
    amberBorder = AmberBorderTranslucent,
    overdueRed = OverdueRed,
    doneEmerald = DoneEmerald,
    greenTint = GreenTintTranslucent,
    grayTint = GrayTintTranslucent,
    divider = DividerTranslucent,
    glassScrim = GlassScrim,
    datePickerSurface = DatePickerSurfaceOpaque,
    datePickerSecondaryText = Color(0xFFD4D4DC),
    timePickerDialBg = Color(0xFF23222B),
    dialogCancelBorder = Color(0xFF71717A),
    todayRing = Color.White,
    todayFillSelected = Color(0x3DFFFFFF),
    todayFill = Color(0x1CFFFFFF),
    dialOuterRing = Color(0x33FFFFFF),
    dialInnerRing = Color(0x40EF233C),
    dialMinorTick = Color(0x66A1A1AA),
    dialMinuteHand = Color(0xFFD4D4DC),
    onAmberButton = BackgroundBlack,
    notificationCardBg = Color(0xFF222129),
    notificationCardBorder = Color(0x33FFFFFF),
    cardBorder = Color(0x2EFFFFFF),
    waveStart = DarkWaveStart,
    waveMid = DarkWaveMid,
    waveEnd = DarkWaveEnd
)

private val LightMementoPalette = MementoPalette(
    isDark = false,
    background = LightBackground,
    surface = LightSurface,
    cardGlass = LightCardSurface,
    cardSoft = LightCardSoft,
    topBar = LightTopBar,
    inkPrimary = LightInkPrimary,
    topBarTitle = LightTopBarTitle,
    muted = LightMuted,
    completed = LightCompleted,
    redPrimary = LightRedPrimary,
    redBright = LightRedBright,
    redTint = LightRedTint,
    redBorder = LightRedBorder,
    amberAccent = AmberAccent,
    amberText = LightAmberText,
    amberWarmText = LightAmberText,
    amberTint = LightAmberTint,
    amberBorder = LightAmberBorder,
    overdueRed = LightRedPrimary,
    doneEmerald = LightDoneEmerald,
    greenTint = LightGreenTint,
    grayTint = LightGrayTint,
    divider = LightDivider,
    glassScrim = LightGlassScrim,
    datePickerSurface = LightSurface,
    datePickerSecondaryText = LightMuted,
    timePickerDialBg = LightTimePickerDial,
    dialogCancelBorder = Color(0xFFA1A1AA),
    todayRing = LightRedPrimary,
    todayFillSelected = Color(0x28D91E36),
    todayFill = Color(0x14D91E36),
    dialOuterRing = Color(0x24141418),
    dialInnerRing = Color(0x38D91E36),
    dialMinorTick = Color(0x5252525B),
    dialMinuteHand = Color(0xFF27272A),
    onAmberButton = Color.White,
    notificationCardBg = Color(0xFFFFFFFF),
    notificationCardBorder = LightCardBorder,
    cardBorder = LightCardBorder,
    waveStart = LightWaveStart,
    waveMid = LightWaveMid,
    waveEnd = LightWaveEnd
)

val LocalMementoPalette = staticCompositionLocalOf<MementoPalette> {
    DarkMementoPalette
}

val LocalReducedMotion = staticCompositionLocalOf { false }

val MementoColors: MementoPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalMementoPalette.current

private val MementoDarkColorScheme = darkColorScheme(
    primary = RedPrimary,
    onPrimary = Color.White,
    primaryContainer = RedContainer,
    onPrimaryContainer = RedOnContainer,
    secondary = AmberAccent,
    onSecondary = Color(0xFF1F1200),
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberText,
    tertiary = DoneEmerald,
    onTertiary = Color(0xFF042619),
    tertiaryContainer = GreenTintTranslucent,
    onTertiaryContainer = DoneEmerald,
    background = BackgroundBlack,
    onBackground = InkWhite,
    surface = BackgroundBlack,
    onSurface = InkWhite,
    surfaceVariant = SoftSlate,
    onSurfaceVariant = MutedGray,
    surfaceContainerLowest = CardGlassSurface,
    surfaceContainerLow = CardGlassSurface,
    surfaceContainer = CardSoftTranslucent,
    surfaceContainerHigh = GrayTintTranslucent,
    outline = DividerTranslucent,
    outlineVariant = DividerTranslucent,
    error = OverdueRed,
    onError = Color.White
)

private val MementoLightColorScheme = lightColorScheme(
    primary = LightRedPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE4E8),
    onPrimaryContainer = Color(0xFF7F1020),
    secondary = AmberAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = LightAmberText,
    tertiary = LightDoneEmerald,
    onTertiary = Color.White,
    tertiaryContainer = LightGreenTint,
    onTertiaryContainer = LightDoneEmerald,
    background = LightBackground,
    onBackground = LightInkPrimary,
    surface = LightSurface,
    onSurface = LightInkPrimary,
    surfaceVariant = LightCardSoft,
    onSurfaceVariant = LightMuted,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightCardSoft,
    surfaceContainerHigh = Color(0xFFE9E9EE),
    outline = Color(0x33141418),
    outlineVariant = LightDivider,
    error = LightRedPrimary,
    onError = Color.White
)

val AuraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
private fun animateMementoPalette(
    target: MementoPalette,
    reducedMotion: Boolean
): MementoPalette {
    val spec = tween<Color>(durationMillis = if (reducedMotion) 0 else 260)
    val bg by animateColorAsState(target.background, spec, label = "palette_bg")
    val surface by animateColorAsState(target.surface, spec, label = "palette_surface")
    val cardGlass by animateColorAsState(target.cardGlass, spec, label = "palette_card")
    val cardSoft by animateColorAsState(target.cardSoft, spec, label = "palette_card_soft")
    val topBar by animateColorAsState(target.topBar, spec, label = "palette_topbar")
    val inkPrimary by animateColorAsState(target.inkPrimary, spec, label = "palette_ink")
    val topBarTitle by animateColorAsState(target.topBarTitle, spec, label = "palette_topbar_title")
    val muted by animateColorAsState(target.muted, spec, label = "palette_muted")
    val divider by animateColorAsState(target.divider, spec, label = "palette_divider")
    val grayTint by animateColorAsState(target.grayTint, spec, label = "palette_gray_tint")
    val redPrimary by animateColorAsState(target.redPrimary, spec, label = "palette_red")
    val redTint by animateColorAsState(target.redTint, spec, label = "palette_red_tint")
    val redBorder by animateColorAsState(target.redBorder, spec, label = "palette_red_border")
    val cardBorder by animateColorAsState(target.cardBorder, spec, label = "palette_card_border")
    val waveStart by animateColorAsState(target.waveStart, spec, label = "palette_wave_start")
    val waveMid by animateColorAsState(target.waveMid, spec, label = "palette_wave_mid")
    val waveEnd by animateColorAsState(target.waveEnd, spec, label = "palette_wave_end")

    return target.copy(
        background = bg,
        surface = surface,
        cardGlass = cardGlass,
        cardSoft = cardSoft,
        topBar = topBar,
        inkPrimary = inkPrimary,
        topBarTitle = topBarTitle,
        muted = muted,
        divider = divider,
        grayTint = grayTint,
        redPrimary = redPrimary,
        redTint = redTint,
        redBorder = redBorder,
        cardBorder = cardBorder,
        waveStart = waveStart,
        waveMid = waveMid,
        waveEnd = waveEnd
    )
}

@Composable
fun AuraAgendaTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }

    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val animatedPalette = animateMementoPalette(
        target = if (useDark) DarkMementoPalette else LightMementoPalette,
        reducedMotion = reducedMotion
    )

    CompositionLocalProvider(
        LocalMementoPalette provides animatedPalette,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = if (useDark) MementoDarkColorScheme else MementoLightColorScheme,
            typography = AuraTypography,
            shapes = AuraShapes,
            content = content
        )
    }
}
