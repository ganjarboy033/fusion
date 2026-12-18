package io.ymusic.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.cd_close
import io.ymusic.ui.resources.shorts_auto
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Liquid-glass motion, switched by one setting (`ui.liquidAnim`, Customization > Effects):
 *  - [liquidMelt]: a glass surface slowly "melts" — soft light blobs drift through it and drops of glass
 *    run down from its top edge, swell at the tip and fade;
 *  - [liquidPress]: a press squashes the control and lets it spring back with an overshoot, like a drop of liquid;
 *  - [liquidEnter] / [liquidExit]: things that appear or leave do so with a spring, not a linear fade;
 *  - [rememberMiniDismiss]: the mini player's X shrinks and sinks away before it is really closed.
 * Everything below reads [CustomizePrefs.liquidAnim]; off, each helper is a no-op and the old look stays.
 */
@Composable
fun Modifier.liquidMelt(tint: Color = DesignColors.Accent, intensity: Float = 1f): Modifier {
    if (!LocalCustomize.current.liquidAnim) return this
    val glassBoost = if (LocalGlassTheme.current) 1f else 0.55f
    val strength = intensity * glassBoost
    val transition = rememberInfiniteTransition(label = "liquidMelt")
    val clock by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
        label = "liquidMeltClock",
    )
    return this.drawBehind {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@drawBehind
        val time = clock * 2f * PI.toFloat()
        // Drifting light blobs.
        for (i in 0 until 3) {
            val phase = i * 2.1f
            val cx = w * (0.5f + 0.38f * sin(time + phase))
            val cy = h * (0.5f + 0.30f * cos(time * 0.8f + phase * 1.3f))
            val r = max(w, h) * (0.45f + 0.10f * sin(time * 1.3f + phase))
            val base = if (i % 2 == 0) tint else Color.White
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(base.copy(alpha = 0.20f * strength), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r,
                ),
                radius = r,
                center = Offset(cx, cy),
            )
        }
        // Drops of glass running down from the top edge.
        val dropW = 7.dp.toPx()
        for (i in 0 until 4) {
            val x = w * (0.14f + 0.24f * i) + 6.dp.toPx() * sin(time * 1.5f + i)
            val grow = 0.5f + 0.5f * sin(time * 2f + i * 1.7f)
            val len = h * (0.15f + 0.45f * grow)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.28f * strength), tint.copy(alpha = 0.10f * strength), Color.Transparent),
                    startY = 0f,
                    endY = len,
                ),
                topLeft = Offset(x - dropW / 2f, 0f),
                size = Size(dropW, len),
                cornerRadius = CornerRadius(dropW / 2f, dropW / 2f),
            )
            drawCircle(Color.White.copy(alpha = 0.25f * strength * grow), radius = dropW * 0.7f, center = Offset(x, len))
        }
    }
}

/** A press squashes the control wide and flat; releasing springs it back past 1.0 once. Touches are only watched, never consumed. */
@Composable
fun Modifier.liquidPress(squish: Float = 0.07f): Modifier {
    val enabled = LocalCustomize.current.liquidAnim
    var pressed by remember { mutableStateOf(false) }
    val wobble = spring<Float>(dampingRatio = 0.32f, stiffness = 420f)
    val sx by animateFloatAsState(if (pressed) 1f + squish else 1f, wobble, label = "liquidPressX")
    val sy by animateFloatAsState(if (pressed) 1f - squish * 1.4f else 1f, wobble, label = "liquidPressY")
    if (!enabled) return this
    return this
        .graphicsLayer {
            scaleX = sx
            scaleY = sy
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                waitForUpOrCancellation(PointerEventPass.Initial)
                pressed = false
            }
        }
}

/** Spring-in for things that appear (mini player, bars): grows, fades in and settles with a small overshoot. */
@Composable
fun liquidEnter(): EnterTransition =
    if (LocalCustomize.current.liquidAnim) {
        fadeIn(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) +
            expandVertically(spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow)) +
            scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow), initialScale = 0.86f)
    } else {
        fadeIn() + expandVertically()
    }

/** Spring-out: shrinks and fades, like a drop being pulled back into the surface. */
@Composable
fun liquidExit(): ExitTransition =
    if (LocalCustomize.current.liquidAnim) {
        fadeOut(spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)) +
            shrinkVertically(spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)) +
            scaleOut(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), targetScale = 0.86f)
    } else {
        fadeOut() + shrinkVertically()
    }

/** The mini player's closing motion: it sinks and shrinks away, THEN [dismiss] runs the real close. */
class MiniDismiss internal constructor(
    private val progress: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    private val scope: CoroutineScope,
    private val animated: Boolean,
    private val close: () -> Unit,
) {
    val modifier: Modifier = Modifier.graphicsLayer {
        val p = progress.value
        alpha = 1f - p
        scaleX = 1f - 0.12f * p
        scaleY = 1f - 0.40f * p
        translationY = size.height * 0.35f * p
        transformOrigin = TransformOrigin(0.5f, 1f)
    }

    fun dismiss() {
        if (!animated) {
            close()
            return
        }
        scope.launch {
            progress.animateTo(1f, tween(240, easing = FastOutLinearInEasing))
            close()
            // The composable may outlive the close (another deck's mini takes its place): bring it back.
            delay(120)
            progress.snapTo(0f)
        }
    }
}

@Composable
internal fun rememberMiniDismiss(onClose: (() -> Unit)?): MiniDismiss {
    val scope = rememberCoroutineScope()
    val animated = LocalCustomize.current.liquidAnim
    val progress = remember { Animatable(0f) }
    val latest by rememberUpdatedState(onClose)
    return remember(scope, animated) { MiniDismiss(progress, scope, animated) { latest?.invoke() } }
}

/** The X every mini player carries: closes (stops) that deck's player. */
@Composable
internal fun MiniCloseButton(onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = DesignColors.InkSecondary) {
    val label = stringResource(Res.string.cd_close)
    IconButton(
        onClick = onClick,
        modifier = modifier.size(36.dp).liquidPress().a11yActionLabel(label),
    ) {
        Icon(Icons.Default.Close, null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

/** A small round X laid over a bubble's corner (the bubble itself has no room for a button row). */
@Composable
internal fun BubbleCloseBadge(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.cd_close)
    Box(
        modifier.size(22.dp).liquidPress().clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick)
            .a11yActionLabel(label),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(13.dp))
    }
}

/** The Shorts "Auto" checkbox: ticked, a Short that ends scrolls to the next one by itself. */
@Composable
internal fun ShortsAutoToggle(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(Res.string.shorts_auto),
) {
    val accent = DesignColors.Accent
    val box by animateColorAsState(if (checked) accent else Color.Transparent, label = "autoBox")
    val tick by animateFloatAsState(
        if (checked) 1f else 0f,
        spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
        label = "autoTick",
    )
    val tap = rememberTap()
    Row(
        modifier.clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
            .liquidPress()
            .clickable { tap(); onChange(!checked) }
            .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(box)
                .border(1.5.dp, if (checked) accent else Color.White.copy(alpha = 0.85f), RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Check, null, tint = DesignColors.OnAccent,
                modifier = Modifier.size(13.dp).graphicsLayer {
                    scaleX = tick
                    scaleY = tick
                    alpha = tick.coerceIn(0f, 1f)
                },
            )
        }
        Text(
            label,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}
