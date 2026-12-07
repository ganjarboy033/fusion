package io.ymusic.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.bg_theme_dark
import io.ymusic.ui.resources.bg_theme_frutiger
import io.ymusic.ui.resources.bg_theme_light
import io.ymusic.ui.resources.bg_theme_liquid_glass
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * Maqyren's four themes expressed as YMusic [DesignPalette]s, so every existing screen keeps its
 * code and only the colors change. Values are taken from Maqyren's `core/theme/ColorKt`
 * (Dark = purple aurora, Light = ivory/gold, Frutiger = aqua, Liquid Glass = silver glacier).
 * The theme keys are stored in `AppSettings.theme` next to the old "light" / "dark" / "amoled".
 */
object MaqyrenThemeKeys {
    const val DARK = "maqyren_dark"
    const val LIGHT = "maqyren_light"
    const val FRUTIGER = "frutiger"
    const val LIQUID_GLASS = "liquid_glass"
    val all = listOf(DARK, LIGHT, FRUTIGER, LIQUID_GLASS)
}

fun isMaqyrenTheme(theme: String) = theme in MaqyrenThemeKeys.all

private fun maqyren(
    dark: Boolean,
    background: Long, primary: Long, surface: Long, surfaceVariant: Long,
    text: Long, muted: Long, outline: Long,
): DesignPalette {
    val ink = Color(text)
    val mutedC = Color(muted)
    val bg = Color(background)
    val sv = Color(surfaceVariant)
    val line = Color(outline)
    return DesignPalette(
        isDark = dark,
        Accent = Color(primary),
        InkStrong = ink, Ink = ink, InkMuted = mutedC, InkSoft = mutedC,
        InkSecondary = mutedC, InkFaint = mutedC.copy(alpha = 0.75f), IconDots = mutedC,
        OnInk = bg,
        OnAccent = if (dark) Color.White else Color(0xFF10161E),
        Placeholder = sv, PlaceholderDim = sv, PlaceholderIcon = mutedC.copy(alpha = 0.6f),
        StackNear = sv, StackFar = Color(surface), StackTab = sv,
        Outline = line, OutlineSoft = line.copy(alpha = 0.7f),
        Divider = line.copy(alpha = 0.6f), DividerMini = line.copy(alpha = 0.6f),
        Surface = bg, SurfaceDim = Color(surface), SurfaceElevated = Color(surface),
        SettingsCard = sv, FieldPill = sv, BrandGreen = Color(0xFF1DB954),
    )
}

val MaqyrenDarkPalette = maqyren(true, 0xFF101014, 0xFF8052B8, 0xFF1C1A22, 0xFF26232F, 0xFFF5F1FA, 0xFFB9B0C7, 0xFF3A3447)
val MaqyrenLightPalette = maqyren(false, 0xFFFAF8F1, 0xFFD8B968, 0xFFFFFFFF, 0xFFF3EFE3, 0xFF38352F, 0xFF6E685D, 0xFFD8D0BE)
val MaqyrenFrutigerPalette = maqyren(false, 0xFFE7F8FF, 0xFF49B9E8, 0xFFD5F2FA, 0xFFC2EAF6, 0xFF17445B, 0xFF3E6F87, 0xFF9AD6E8)
val MaqyrenLiquidGlassPalette = maqyren(false, 0xFFDCE3EC, 0xFFE0A526, 0xFFF3F6FA, 0xFFE1E7EF, 0xFF10161E, 0xFF3A4656, 0xFFC4CCD8)

fun maqyrenPaletteFor(theme: String): DesignPalette? = when (theme) {
    MaqyrenThemeKeys.DARK -> MaqyrenDarkPalette
    MaqyrenThemeKeys.LIGHT -> MaqyrenLightPalette
    MaqyrenThemeKeys.FRUTIGER -> MaqyrenFrutigerPalette
    MaqyrenThemeKeys.LIQUID_GLASS -> MaqyrenLiquidGlassPalette
    else -> null
}

private fun backdropFor(theme: String): DrawableResource? = when (theme) {
    MaqyrenThemeKeys.DARK -> Res.drawable.bg_theme_dark
    MaqyrenThemeKeys.LIGHT -> Res.drawable.bg_theme_light
    MaqyrenThemeKeys.FRUTIGER -> Res.drawable.bg_theme_frutiger
    MaqyrenThemeKeys.LIQUID_GLASS -> Res.drawable.bg_theme_liquid_glass
    else -> null
}

/**
 * Draws Maqyren's theme artwork behind the whole app. For any non-Maqyren theme it adds nothing.
 * Screens that fill their own opaque `Surface` hide it; the Discover page, mini player and Now
 * Playing use translucent surfaces (see [glassSurface]) so the artwork shows through.
 */
@Composable
fun MaqyrenBackdrop(theme: String, content: @Composable () -> Unit) {
    val res = backdropFor(theme)
    if (res == null) {
        content()
        return
    }
    Box(Modifier.fillMaxSize()) {
        Image(painterResource(res), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        content()
    }
}

/** Surface tint for floating chrome (mini player, bars): translucent so the backdrop reads through. */
@Composable
fun glassSurface(): Color {
    val p = DesignColors
    val glass = LocalCustomize.current.liquidGlass
    return if (p.Accent in MaqyrenThemePrimaries && glass) p.SurfaceDim.copy(alpha = LocalGlassAlpha.current) else p.SurfaceDim
}

internal val MaqyrenThemePrimaries = setOf(
    MaqyrenDarkPalette.Accent, MaqyrenLightPalette.Accent,
    MaqyrenFrutigerPalette.Accent, MaqyrenLiquidGlassPalette.Accent,
)

/** True while one of the four Maqyren themes is active (they are the only palettes with these accents). */
@Composable
fun isMaqyrenActive(): Boolean = DesignColors.Accent in MaqyrenThemePrimaries

/** "✨ MAQYREN x YMUSIC" identity badge for the app bar; draws nothing outside the Maqyren themes. */
@Composable
fun MaqyrenBadge(modifier: Modifier = Modifier) {
    val prefs = LocalCustomize.current
    if (!isMaqyrenActive() || !prefs.topBadge) return
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
    androidx.compose.material3.Text(
        "\u2728 " + prefs.badgeText.ifBlank { "MAQYREN x YMUSIC" },
        style = androidx.compose.ui.text.TextStyle(
            fontSize = 9.5.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            color = DesignColors.Accent,
        ),
        maxLines = 1,
        modifier = modifier
            .clip(shape)
            .background(DesignColors.Accent.copy(alpha = 0.12f))
            .border(1.dp, DesignColors.Accent.copy(alpha = 0.7f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}
