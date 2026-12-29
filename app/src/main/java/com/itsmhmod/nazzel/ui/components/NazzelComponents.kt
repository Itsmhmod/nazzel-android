package com.itsmhmod.nazzel.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors

/**
 * Spring-physics press scale + subtle haptic tick for premium tactile feel on 120Hz displays.
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    scaleDown: Float = 0.965f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hapticFeedback = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bounceScale"
    )
    this
        .scale(scale)
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (haptic) hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        )
}

/**
 * Draws the Nazzel brand emblem directly via Canvas matching src/desktop/brandIcon.ts
 */
@Composable
fun NazzelBrandMark(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w / 64f

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1F1F24), Color(0xFF09090B)),
                start = Offset.Zero,
                end = Offset(w, h)
            ),
            cornerRadius = CornerRadius(16f * s, 16f * s)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x55FFFFFF), Color(0x18FFFFFF))
            ),
            cornerRadius = CornerRadius(16f * s, 16f * s),
            style = Stroke(width = 2f * s)
        )
        val stroke = Stroke(width = 4.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(
            color = Color(0xFFFAFAFA),
            start = Offset(32f * s, 16f * s),
            end = Offset(32f * s, 38f * s),
            strokeWidth = 4.5f * s,
            cap = StrokeCap.Round
        )
        val arrow = Path().apply {
            moveTo(22f * s, 30f * s)
            lineTo(32f * s, 40f * s)
            lineTo(42f * s, 30f * s)
        }
        drawPath(path = arrow, color = Color(0xFFFAFAFA), style = stroke)
        drawLine(
            color = Color(0xFFFAFAFA),
            start = Offset(18f * s, 47f * s),
            end = Offset(46f * s, 47f * s),
            strokeWidth = 4.5f * s,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFF38BDF8),
            radius = 4f * s,
            center = Offset(48f * s, 16f * s)
        )
    }
}

/**
 * Architectural subtle dot grid + slow breathing ambient aurora glow (120Hz AMOLED craft).
 */
@Composable
fun ArchitecturalDotCanvas(modifier: Modifier = Modifier) {
    val colors = LocalNazzelColors.current
    val infinite = rememberInfiniteTransition(label = "aurora")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auroraDrift"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        // Subtle ambient top aurora radial glow
        val glowAlpha = if (colors.isDark) 0.14f else 0.08f
        val glowCenter = Offset(
            x = size.width * (0.25f + 0.5f * drift),
            y = size.height * 0.08f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.accent.copy(alpha = glowAlpha), Color.Transparent),
                center = glowCenter,
                radius = size.width * 0.95f
            ),
            radius = size.width * 0.95f,
            center = glowCenter
        )

        // Subtle secondary glow near bottom-end
        val glow2Center = Offset(
            x = size.width * (0.85f - 0.35f * drift),
            y = size.height * 0.88f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF818CF8).copy(alpha = glowAlpha * 0.65f), Color.Transparent),
                center = glow2Center,
                radius = size.width * 0.75f
            ),
            radius = size.width * 0.75f,
            center = glow2Center
        )

        // Precision architectural dot matrix
        val spacing = 24.dp.toPx()
        val radius = 1.dp.toPx()
        var y = spacing / 2f
        while (y < size.height) {
            var x = spacing / 2f
            while (x < size.width) {
                drawCircle(color = colors.dotColor, radius = radius, center = Offset(x, y))
                x += spacing
            }
            y += spacing
        }
    }
}

/**
 * Premium Linear/Raycast-inspired card with vertical specular highlight border.
 */
@Composable
fun NazzelCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    accentGlow: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalNazzelColors.current
    val shape = RoundedCornerShape(20.dp)
    val borderBrush = if (accentGlow) {
        Brush.verticalGradient(
            colors = listOf(
                colors.accent.copy(alpha = 0.55f),
                colors.border,
                colors.accent.copy(alpha = 0.18f)
            )
        )
    } else if (elevated) {
        Brush.verticalGradient(
            colors = listOf(
                if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.14f),
                colors.border
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                if (colors.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f),
                colors.border.copy(alpha = 0.45f)
            )
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = if (elevated) colors.surface2.copy(alpha = 0.94f) else colors.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    dotColor: Color,
    backgroundColor: Color,
    textColor: Color = dotColor,
    pulsing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.6f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(backgroundColor)
            .border(1.dp, dotColor.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(10.dp), contentAlignment = Alignment.Center) {
            if (pulsing) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = pulseAlpha))
                )
            }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Sweeping Shimmer Skeleton Card displayed while yt-dlp analyzes a URL.
 */
@Composable
fun ShimmerAnalyzeSkeleton(modifier: Modifier = Modifier) {
    val colors = LocalNazzelColors.current
    val infinite = rememberInfiniteTransition(label = "shimmer")
    val progress by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )

    val base = if (colors.isDark) Color(0xFF1E1E24) else Color(0xFFE6E9EF)
    val highlight = if (colors.isDark) Color(0xFF32323D) else Color(0xFFF7F9FC)

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(progress * 600f, 0f),
        end = Offset(progress * 600f + 320f, 180f)
    )

    NazzelCard(modifier = modifier, elevated = true) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(shimmerBrush)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .height(16.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(shimmerBrush)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(shimmerBrush)
        )
    }
}

data class FloatingNavItem(
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0
)

/**
 * Floating Glassmorphic Pill Navigation Bar with spring-animated sliding indicator & haptics.
 */
@Composable
fun FloatingGlassNavBar(
    items: List<FloatingNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNazzelColors.current
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = if (colors.isDark) 24.dp else 14.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = colors.accent.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = 0.5f)
                ),
            shape = RoundedCornerShape(24.dp),
            color = colors.railBg.copy(alpha = 0.94f),
            border = BorderStroke(
                1.dp,
                Brush.verticalGradient(
                    colors = listOf(
                        if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
                        colors.border
                    )
                )
            )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                val count = items.size.coerceAtLeast(1)
                val itemWidth = maxWidth / count
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "navIndicator"
                )

                // Sliding glass pill indicator
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.accentSoft)
                        .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { index, item ->
                        val selected = index == selectedIndex
                        val tint by animateColorAsState(
                            targetValue = if (selected) colors.accent else colors.muted,
                            animationSpec = tween(220),
                            label = "navTint"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1f,
                            animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                            label = "navIconScale"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!selected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(index)
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            BadgedBox(
                                badge = {
                                    if (item.badgeCount > 0) {
                                        Badge(containerColor = colors.accent, contentColor = colors.bg) {
                                            Text(item.badgeCount.toString(), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .scale(iconScale)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                color = if (selected) colors.text else colors.muted,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Forces strict Left-to-Right direction for URLs, file paths, speeds, and technical specs
 * even inside Arabic RTL screens so URLs never invert or clip awkwardly.
 */
@Composable
fun LtrBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
    ) {
        Box(modifier = modifier) { content() }
    }
}

/**
 * Apple iOS-inspired Segmented Control with spring-animated sliding thumb.
 */
@Composable
fun AppleSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNazzelColors.current
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.inputBg,
        border = BorderStroke(1.dp, colors.border)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val count = options.size.coerceAtLeast(1)
            val tabWidth = maxWidth / count
            val offset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                label = "segmentOffset"
            )

            Box(
                modifier = Modifier
                    .offset(x = offset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.borderStrong, RoundedCornerShape(10.dp))
            )

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { idx, label ->
                    val selected = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(idx)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) colors.text else colors.muted,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Calm, human-readable error card replacing raw terminal stderr dumps.
 */
@Composable
fun FriendlyErrorBanner(
    error: com.itsmhmod.nazzel.engine.FriendlyError,
    isArabic: Boolean,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalNazzelColors.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var showTech by remember { androidx.compose.runtime.mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.dangerSoft,
        border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = error.title,
                color = colors.danger,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                text = error.message,
                color = colors.text2,
                fontSize = 12.sp,
                lineHeight = 19.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onAction != null && error.actionType != com.itsmhmod.nazzel.engine.ErrorActionType.NONE) {
                    val actionLabel = when (error.actionType) {
                        com.itsmhmod.nazzel.engine.ErrorActionType.UPDATE_ENGINE ->
                            if (isArabic) "تحديث المحرك الآن" else "Update Engine"
                        com.itsmhmod.nazzel.engine.ErrorActionType.RETRY ->
                            if (isArabic) "إعادة المحاولة" else "Retry"
                        else -> ""
                    }
                    androidx.compose.material3.Button(
                        onClick = onAction,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = colors.ctaBg,
                            contentColor = colors.ctaText
                        )
                    ) {
                        Text(actionLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                androidx.compose.material3.TextButton(
                    onClick = { showTech = !showTech },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (showTech) {
                            if (isArabic) "إخفاء التفاصيل" else "Hide details"
                        } else {
                            if (isArabic) "التفاصيل التقنية" else "Technical details"
                        },
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                }
            }

            if (showTech) {
                LtrBox(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = colors.inputBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(error.technicalDetails))
                            }
                    ) {
                        Text(
                            text = error.technicalDetails,
                            color = colors.muted,
                            fontSize = 11.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

