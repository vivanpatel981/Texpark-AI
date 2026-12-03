package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanBright
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.WarningAmber

@Composable
fun TexparkLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1A2056), Color(0xFF0E294D)),
                start = Offset.Zero,
                end = Offset(w, h)
            ),
            cornerRadius = CornerRadius(w * 0.26f, h * 0.26f)
        )

        val topBar = Path().apply {
            moveTo(w * 0.18f, h * 0.24f)
            lineTo(w * 0.72f, h * 0.24f)
            lineTo(w * 0.65f, h * 0.38f)
            lineTo(w * 0.18f, h * 0.38f)
            close()
        }
        drawPath(
            path = topBar,
            brush = Brush.horizontalGradient(listOf(IndigoPrimary, IndigoBright, CyanBright))
        )

        val stem = Path().apply {
            moveTo(w * 0.42f, h * 0.36f)
            lineTo(w * 0.56f, h * 0.36f)
            lineTo(w * 0.56f, h * 0.74f)
            lineTo(w * 0.49f, h * 0.83f)
            lineTo(w * 0.42f, h * 0.74f)
            close()
        }
        drawPath(
            path = stem,
            brush = Brush.verticalGradient(listOf(CyanBright, IndigoPrimary, VioletBright))
        )

        val cx = w * 0.77f
        val cy = h * 0.26f
        val rOuter = w * 0.13f
        val rInner = w * 0.042f
        val spark = Path().apply {
            moveTo(cx, cy - rOuter)
            lineTo(cx + rInner, cy - rInner)
            lineTo(cx + rOuter, cy)
            lineTo(cx + rInner, cy + rInner)
            lineTo(cx, cy + rOuter)
            lineTo(cx - rInner, cy + rInner)
            lineTo(cx - rOuter, cy)
            lineTo(cx - rInner, cy - rInner)
            close()
        }
        drawPath(path = spark, color = CyanBright)
    }
}

@Composable
fun RebelsCoinVector(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    primaryColor: Color = MaterialTheme.colorScheme.secondary,
    secondaryColor: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.44f

        drawCircle(
            brush = Brush.linearGradient(listOf(primaryColor, secondaryColor)),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.11f)
        )

        val gem = Path().apply {
            moveTo(cx, cy - r * 0.56f)
            lineTo(cx + r * 0.48f, cy)
            lineTo(cx, cy + r * 0.56f)
            lineTo(cx - r * 0.48f, cy)
            close()
        }
        drawPath(path = gem, color = primaryColor)
    }
}

@Composable
fun BetaBadge(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = WarningAmber.copy(alpha = 0.18f),
        modifier = modifier
    ) {
        Text(
            text = "BETA",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = WarningAmber,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun CostPill(costRebels: Long, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
        modifier = modifier
    ) {
        Text(
            text = if (costRebels <= 0L) "FREE" else "$costRebels R",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StreakFlameVector(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    active: Boolean = true
) {
    val topColor = if (active) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val midColor = if (active) Color(0xFFF97316) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    val innerColor = if (active) Color(0xFFFDE047) else MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val outerFlame = Path().apply {
            moveTo(w * 0.52f, h * 0.08f)
            cubicTo(w * 0.68f, h * 0.24f, w * 0.86f, h * 0.40f, w * 0.82f, h * 0.64f)
            cubicTo(w * 0.79f, h * 0.82f, w * 0.66f, h * 0.92f, w * 0.50f, h * 0.92f)
            cubicTo(w * 0.30f, h * 0.92f, w * 0.18f, h * 0.78f, w * 0.20f, h * 0.58f)
            cubicTo(w * 0.21f, h * 0.44f, w * 0.32f, h * 0.36f, w * 0.35f, h * 0.25f)
            cubicTo(w * 0.42f, h * 0.30f, w * 0.46f, h * 0.20f, w * 0.52f, h * 0.08f)
            close()
        }
        drawPath(
            path = outerFlame,
            brush = Brush.verticalGradient(listOf(topColor, midColor))
        )

        val innerFlame = Path().apply {
            moveTo(w * 0.51f, h * 0.42f)
            cubicTo(w * 0.63f, h * 0.53f, w * 0.67f, h * 0.67f, w * 0.62f, h * 0.78f)
            cubicTo(w * 0.58f, h * 0.85f, w * 0.43f, h * 0.85f, w * 0.39f, h * 0.76f)
            cubicTo(w * 0.34f, h * 0.66f, w * 0.40f, h * 0.52f, w * 0.51f, h * 0.42f)
            close()
        }
        drawPath(path = innerFlame, color = innerColor)
    }
}

@Composable
fun StudioSparkIcon(): ImageVector = Icons.Rounded.AutoAwesome
