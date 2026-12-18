package io.ymusic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.cz_theme_hint
import io.ymusic.ui.resources.cz_theme_restore
import org.jetbrains.compose.resources.stringResource

/** Theme keys of the Nexora themes in `AppSettings.theme`: "nx_<id>". */
private const val NX_PREFIX = "nx_"

fun isNexoraTheme(theme: String): Boolean = theme.startsWith(NX_PREFIX)

internal fun nexoraThemeById(theme: String): NxTheme? {
    if (!isNexoraTheme(theme)) return null
    val id = theme.removePrefix(NX_PREFIX)
    // A theme that was dropped from the list (older saved choice) resolves to the first one instead of breaking.
    return NexoraThemeList.firstOrNull { it.id == id } ?: NexoraThemeList.first()
}

private fun nx(rgb: Long) = Color(0xFF000000L or rgb)

/**
 * True while a Maqyren or a Nexora theme is active: floating chrome (bottom bar, mini players, chips, the
 * top-bar badge) takes its glass look. Set once at the app root, so a custom accent can't switch it off.
 */
val LocalGlassTheme = staticCompositionLocalOf { false }

/** The palette of a Nexora theme in the mode [systemDark] resolves to, or null when [theme] is not one. */
internal fun nexoraPaletteFor(theme: String, systemDark: Boolean, accentHex: String = ""): DesignPalette? {
    val t = nexoraThemeById(theme) ?: return null
    val p = if (systemDark) t.dark else t.light
    val accent = when {
        accentHex.isNotBlank() -> accentColorOf(accentHex)
        systemDark -> t.accentDark?.let(::nx) ?: lerp(nx(t.accent), Color.White, 0.28f)
        else -> nx(t.accent)
    }
    val bg = nx(p.bg)
    val ink = nx(p.text)
    val muted = nx(p.muted)
    val variant = nx(p.variant)
    val surface = nx(p.surface)
    val line = ink.copy(alpha = 0.16f).compositeOver(bg)
    return DesignPalette(
        isDark = systemDark,
        Accent = accent,
        InkStrong = ink, Ink = ink, InkMuted = muted, InkSoft = muted,
        InkSecondary = muted, InkFaint = muted.copy(alpha = 0.75f), IconDots = muted,
        OnInk = bg,
        OnAccent = if (accent.luminance() > 0.5f) Color(0xFF10161E) else Color.White,
        Placeholder = variant, PlaceholderDim = variant, PlaceholderIcon = muted.copy(alpha = 0.6f),
        StackNear = variant, StackFar = surface, StackTab = variant,
        Outline = line, OutlineSoft = line.copy(alpha = 0.7f),
        Divider = line.copy(alpha = 0.6f), DividerMini = line.copy(alpha = 0.6f),
        Surface = bg, SurfaceDim = surface, SurfaceElevated = surface,
        SettingsCard = variant, FieldPill = variant, BrandGreen = Color(0xFF1DB954),
    )
}

private val NxCategoryOrder = listOf(
    "core" to "Pokok", "premium" to "Premium", "transparent" to "Transparan", "snow" to "Salju",
)

/** The Transparan theme is a core theme: it can never be deleted. */
private const val NX_PROTECTED = "clearglass"

internal fun hiddenThemeIds(csv: String): Set<String> = parseIdList(csv).toSet()

/**
 * Swatch chips for the Nexora themes, grouped; [current] is `AppSettings.theme`. A long press on a chip deletes that
 * theme from the list ([onHide]; the chosen theme and Transparan are kept); [onRestore] brings all of them back.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NexoraThemePicker(
    current: String,
    hiddenCsv: String,
    onHide: (String) -> Unit,
    onRestore: () -> Unit,
    onPick: (String) -> Unit,
) {
    val hidden = hiddenThemeIds(hiddenCsv)
    NxCategoryOrder.forEach { (category, title) ->
        val themes = NexoraThemeList.filter { it.category == category && it.id !in hidden }
        if (themes.isEmpty()) return@forEach
        Column(Modifier.fillMaxWidth().padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 6.dp)) {
            Text(title, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.InkSecondary))
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                themes.forEach { t ->
                    val on = current == NX_PREFIX + t.id
                    val shape = RoundedCornerShape(50)
                    val canDelete = t.id != NX_PROTECTED && !on
                    Row(
                        Modifier.liquidPress().clip(shape)
                            .background(if (on) DesignColors.Accent.copy(alpha = 0.14f) else DesignColors.SurfaceDim.copy(alpha = 0.55f))
                            .border(if (on) 1.5.dp else 1.dp, if (on) DesignColors.Accent else DesignColors.Outline, shape)
                            .combinedClickable(
                                onClick = { onPick(NX_PREFIX + t.id) },
                                onLongClick = if (canDelete) ({ onHide(t.id) }) else null,
                            )
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Swatch: accent dot with the dark and light page colors beside it.
                        Box(Modifier.size(16.dp).clip(CircleShape).background(nx(t.accent)))
                        Box(Modifier.size(10.dp).clip(CircleShape).background(nx(t.dark.bg)).border(1.dp, DesignColors.Outline, CircleShape))
                        Box(Modifier.size(10.dp).clip(CircleShape).background(nx(t.light.bg)).border(1.dp, DesignColors.Outline, CircleShape))
                        Text(
                            t.name,
                            style = TextStyle(fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, color = if (on) DesignColors.Accent else DesignColors.Ink),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
    Text(
        stringResource(Res.string.cz_theme_hint),
        style = TextStyle(fontSize = 11.sp, color = DesignColors.InkSecondary),
        modifier = Modifier.padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 2.dp),
    )
    if (hidden.isNotEmpty()) {
        Text(
            stringResource(Res.string.cz_theme_restore),
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.Accent),
            modifier = Modifier.padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 6.dp)
                .clip(RoundedCornerShape(8.dp)).clickable(onClick = onRestore).padding(vertical = 4.dp),
        )
    }
}

/** Slow falling snow for the Salju theme (drawn over the whole app, never catches touches). Off with the liquid-animation checkbox. */
@Composable
fun SnowOverlay(modifier: Modifier = Modifier) {
    if (!LocalCustomize.current.liquidAnim) return
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "snow")
    val clock by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(24_000, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "snowClock",
    )
    androidx.compose.foundation.Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        for (i in 0 until 46) {
            // A fixed pseudo-random spread per flake; the clock only moves them down and sways them.
            val r1 = ((i * 7919) % 1000) / 1000f
            val r2 = ((i * 104729) % 997) / 997f
            val speed = 0.5f + r2
            val y = ((clock * speed + r1) % 1f) * (h + 20f) - 10f
            val x = w * r1 + 14f * kotlin.math.sin((clock * 6.2832f * 3f) + i)
            drawCircle(Color.White.copy(alpha = 0.35f + 0.5f * r2), radius = (1.5f + 2.8f * r2) * density, center = androidx.compose.ui.geometry.Offset(x, y))
        }
    }
}
