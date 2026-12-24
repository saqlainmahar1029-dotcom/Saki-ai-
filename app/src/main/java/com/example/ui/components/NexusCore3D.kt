package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AgentExecutionStatus
import com.example.data.AutomationState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PureIce
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusSlate
import com.example.ui.theme.Ultraviolet
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated 3D-projected gyroscopic AI Intelligence Core rendered with Canvas.
 * Speed and glow color react directly to the real Firestore AutomationState.
 */
@Composable
fun NexusCore3D(
    automationState: AutomationState,
    activeAgentsCount: Int,
    totalAgentsCount: Int,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
) {
    val speedMultiplier = when (automationState) {
        AutomationState.RUNNING -> 1f
        AutomationState.PAUSED -> 0.35f
        AutomationState.IDLE -> 0.5f
        AutomationState.STOPPED -> 0.15f
    }
    val primaryGlow = when (automationState) {
        AutomationState.RUNNING -> ElectricCyan
        AutomationState.PAUSED -> StatusAmber
        AutomationState.IDLE -> ElectricBlue
        AutomationState.STOPPED -> StatusSlate
    }
    val secondaryGlow = when (automationState) {
        AutomationState.RUNNING -> Ultraviolet
        AutomationState.PAUSED -> StatusAmber.copy(alpha = 0.6f)
        AutomationState.IDLE -> Ultraviolet.copy(alpha = 0.7f)
        AutomationState.STOPPED -> GraphiteBorder
    }

    val transition = rememberInfiniteTransition(label = "nexus_core")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (9000 / speedMultiplier.coerceAtLeast(0.15f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (automationState == AutomationState.RUNNING) 1400 else 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val radius = minOf(cx, cy) * 0.92f

            // Ambient volumetric radial aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.34f * pulse),
                        secondaryGlow.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = radius * 1.05f,
                ),
                radius = radius * 1.05f,
                center = Offset(cx, cy),
            )

            // Outer horizon glass ring
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.85f),
                        MetallicSilver.copy(alpha = 0.35f),
                        secondaryGlow.copy(alpha = 0.85f),
                        Color.Transparent,
                        primaryGlow.copy(alpha = 0.85f),
                    ),
                    center = Offset(cx, cy),
                ),
                radius = radius * 0.88f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx()),
            )

            // 3D tilted gyroscopic ellipse 1
            rotate(degrees = orbitAngle * 0.6f, pivot = Offset(cx, cy)) {
                val w = radius * 1.72f
                val h = radius * 0.62f
                drawOval(
                    brush = Brush.linearGradient(listOf(primaryGlow, secondaryGlow, MetallicSilver.copy(alpha = 0.4f))),
                    topLeft = Offset(cx - w / 2f, cy - h / 2f),
                    size = Size(w, h),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // 3D tilted gyroscopic ellipse 2
            rotate(degrees = -orbitAngle * 0.85f + 58f, pivot = Offset(cx, cy)) {
                val w = radius * 1.56f
                val h = radius * 0.56f
                drawOval(
                    brush = Brush.linearGradient(listOf(secondaryGlow, ElectricCyan.copy(alpha = 0.8f), Color.Transparent)),
                    topLeft = Offset(cx - w / 2f, cy - h / 2f),
                    size = Size(w, h),
                    style = Stroke(width = 1.8.dp.toPx()),
                )
            }

            // 3D tilted gyroscopic ellipse 3
            rotate(degrees = orbitAngle * 0.4f - 52f, pivot = Offset(cx, cy)) {
                val w = radius * 1.38f
                val h = radius * 0.85f
                drawOval(
                    color = MetallicSilver.copy(alpha = 0.25f),
                    topLeft = Offset(cx - w / 2f, cy - h / 2f),
                    size = Size(w, h),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            // Orbiting agent constellation nodes (representing 22 agents)
            val nodeCount = totalAgentsCount.coerceIn(1, 22)
            for (i in 0 until nodeCount) {
                val baseAngle = (i.toFloat() / nodeCount.toFloat()) * 2f * PI.toFloat() + (orbitAngle * PI.toFloat() / 180f)
                val x = cx + cos(baseAngle) * radius * 0.88f
                val y = cy + sin(baseAngle) * radius * 0.88f
                val isLit = i < activeAgentsCount || (automationState == AutomationState.RUNNING && i % 3 == 0)
                drawCircle(
                    color = if (isLit) primaryGlow else MetallicSilver.copy(alpha = 0.35f),
                    radius = if (isLit) 3.4.dp.toPx() else 2.dp.toPx(),
                    center = Offset(x, y),
                )
            }

            // Central dark obsidian glass sphere
            val sphereRadius = radius * 0.42f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.95f),
                        secondaryGlow.copy(alpha = 0.85f),
                        ObsidianElevated,
                        VoidBlack,
                    ),
                    center = Offset(cx - sphereRadius * 0.25f, cy - sphereRadius * 0.25f),
                    radius = sphereRadius * 1.25f,
                ),
                radius = sphereRadius,
                center = Offset(cx, cy),
            )
            // Specular highlight arc
            drawArc(
                color = PureIce.copy(alpha = 0.55f),
                startAngle = 210f,
                sweepAngle = 75f,
                useCenter = false,
                topLeft = Offset(cx - sphereRadius * 0.82f, cy - sphereRadius * 0.82f),
                size = Size(sphereRadius * 1.64f, sphereRadius * 1.64f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = automationState.name,
                style = MaterialTheme.typography.labelMedium,
                color = PureIce,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$activeAgentsCount/$totalAgentsCount",
                style = MaterialTheme.typography.labelSmall,
                color = MetallicSilver,
            )
        }
    }
}

/**
 * Floating Obsidian Glass Panel with metallic hairline gradient border and layered depth.
 */
@Composable
fun NexusGlassCard(
    modifier: Modifier = Modifier,
    borderAccent: Color = GraphiteBorder,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val baseModifier = modifier
        .shadow(elevation = 10.dp, shape = shape, ambientColor = ElectricBlue.copy(alpha = 0.14f), spotColor = Ultraviolet.copy(alpha = 0.18f))
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    GraphiteSurface.copy(alpha = 0.86f),
                    ObsidianElevated.copy(alpha = 0.94f),
                )
            )
        )
        .border(
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        MetallicSilver.copy(alpha = 0.28f),
                        borderAccent.copy(alpha = 0.5f),
                        GraphiteBorder.copy(alpha = 0.3f),
                    )
                )
            ),
            shape = shape,
        )
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(padding)

    Column(modifier = baseModifier, content = content)
}

/**
 * Tactile 3D-beveled action button for START / PAUSE / RESUME / STOP controls.
 */
@Composable
fun NexusActionButton3D(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentStart: Color = ElectricBlue,
    accentEnd: Color = Ultraviolet,
    enabled: Boolean = true,
    isPrimary: Boolean = false,
    tag: String = "",
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = Color.Transparent,
        modifier = modifier
            .heightIn(min = if (isPrimary) 56.dp else 48.dp)
            .let { if (tag.isNotBlank()) it.testTag(tag) else it }
            .shadow(
                elevation = if (enabled && isPrimary) 14.dp else 4.dp,
                shape = shape,
                ambientColor = accentStart.copy(alpha = 0.45f),
                spotColor = accentEnd.copy(alpha = 0.45f),
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = if (enabled) {
                        Brush.horizontalGradient(
                            colors = listOf(
                                accentStart.copy(alpha = if (isPrimary) 1f else 0.25f),
                                accentEnd.copy(alpha = if (isPrimary) 1f else 0.18f),
                            )
                        )
                    } else {
                        Brush.horizontalGradient(listOf(GraphiteSurface, ObsidianElevated))
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (enabled) MetallicSilver.copy(alpha = if (isPrimary) 0.45f else 0.25f) else GraphiteBorder,
                    shape = shape,
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (enabled) PureIce else StatusSlate,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) PureIce else StatusSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun agentStatusColor(status: AgentExecutionStatus): Color = when (status) {
    AgentExecutionStatus.RUNNING -> ElectricCyan
    AgentExecutionStatus.COMPLETED -> StatusEmerald
    AgentExecutionStatus.QUEUED -> ElectricBlue
    AgentExecutionStatus.RETRYING -> StatusAmber
    AgentExecutionStatus.PAUSED -> StatusAmber
    AgentExecutionStatus.FAILED -> StatusCrimson
    AgentExecutionStatus.WAITING -> StatusSlate
}
