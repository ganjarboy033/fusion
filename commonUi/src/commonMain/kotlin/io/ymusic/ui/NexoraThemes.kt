package io.ymusic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/** Theme keys of the Nexora themes in `AppSettings.theme`: "nx_<id>". */
private const val NX_PREFIX = "nx_"

fun isNexoraTheme(theme: String): Boolean = theme.startsWith(NX_PREFIX)

internal fun nexoraThemeById(theme: String): NxTheme? {
    if (!isNexoraTheme(theme)) return null
    val id = theme.removePrefix(NX_PREFIX)
    return NexoraThemeList.firstOrNull { it.id == id }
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
    "core" to "Inti", "galaxy" to "Galaksi", "cute" to "Imut", "nusantara" to "Nusantara",
    "fruit" to "Buah", "transparent" to "Transparan", "other" to "Lainnya", "mori" to "Mori",
)

/** Swatch chips for the Nexora themes, grouped by the kit's categories; [current] is `AppSettings.theme`. */
@Composable
internal fun NexoraThemePicker(current: String, onPick: (String) -> Unit) {
    NxCategoryOrder.forEach { (category, title) ->
        val themes = NexoraThemeList.filter { it.category == category }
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
                    Row(
                        Modifier.clip(shape)
                            .background(if (on) DesignColors.Accent.copy(alpha = 0.14f) else DesignColors.SurfaceDim.copy(alpha = 0.55f))
                            .border(if (on) 1.5.dp else 1.dp, if (on) DesignColors.Accent else DesignColors.Outline, shape)
                            .clickable { onPick(NX_PREFIX + t.id) }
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
}
