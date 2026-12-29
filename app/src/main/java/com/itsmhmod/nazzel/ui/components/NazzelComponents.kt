package com.itsmhmod.nazzel.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors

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
                colors = listOf(Color(0xFF18181B), Color(0xFF09090B)),
                start = Offset.Zero,
                end = Offset(w, h)
            ),
            cornerRadius = CornerRadius(16f * s, 16f * s)
        )
        drawRoundRect(
            color = Color(0xFF3F3F46),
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
 * Architectural subtle dot grid canvas from Nazzel Desktop's .canvas-bg
 */
@Composable
fun ArchitecturalDotCanvas(modifier: Modifier = Modifier) {
    val colors = LocalNazzelColors.current
    Canvas(modifier = modifier.fillMaxSize()) {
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

@Composable
fun NazzelCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalNazzelColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (elevated) colors.surface2 else colors.surface,
        border = BorderStroke(1.dp, if (elevated) colors.borderStrong else colors.border)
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
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(backgroundColor)
            .border(1.dp, dotColor.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
