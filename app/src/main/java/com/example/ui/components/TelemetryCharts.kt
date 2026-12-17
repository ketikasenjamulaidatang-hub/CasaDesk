package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.util.FormatUtils

@Composable
fun RadialTelemetryGauge(
  percent: Float,
  accentColor: Color,
  label: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  gaugeSize: Dp = 112.dp,
) {
  val clamped = percent.coerceIn(0f, 100f)
  val animatedPercent by animateFloatAsState(
    targetValue = clamped,
    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
    label = "gauge_percent",
  )
  val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)

  Box(
    modifier = modifier.size(gaugeSize),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokeWidth = 10.dp.toPx()
      val pad = strokeWidth / 2f
      val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
      val startAngle = 140f
      val maxSweep = 260f

      // Background arc
      drawArc(
        color = trackColor,
        startAngle = startAngle,
        sweepAngle = maxSweep,
        useCenter = false,
        topLeft = Offset(pad, pad),
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )

      // Active arc with subtle glow gradient
      val sweep = (animatedPercent / 100f) * maxSweep
      if (sweep > 0.5f) {
        drawArc(
          brush = Brush.sweepGradient(
            colors = listOf(
              accentColor.copy(alpha = 0.65f),
              accentColor,
              accentColor,
            ),
          ),
          startAngle = startAngle,
          sweepAngle = sweep,
          useCenter = false,
          topLeft = Offset(pad, pad),
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
      }
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text = FormatUtils.formatPercent(animatedPercent),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = accentColor,
      )
      if (subtitle.isNotBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
    }
  }
}

data class SparklineSeries(
  val values: List<Float>,
  val color: Color,
  val fillAlpha: Float = 0.18f,
)

@Composable
fun TelemetrySparklineChart(
  seriesList: List<SparklineSeries>,
  maxValue: Float = 100f,
  modifier: Modifier = Modifier,
) {
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(110.dp),
  ) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas

    // Horizontal reference grid lines (25%, 50%, 75%)
    listOf(0.25f, 0.5f, 0.75f).forEach { fraction ->
      val y = h * (1f - fraction)
      drawLine(
        color = gridColor,
        start = Offset(0f, y),
        end = Offset(w, y),
        strokeWidth = 1.dp.toPx(),
      )
    }

    val safeMax = maxValue.coerceAtLeast(1f)

    seriesList.forEach { series ->
      val values = series.values
      if (values.isEmpty()) return@forEach

      val points = if (values.size == 1) {
        val y = h - (values.first().coerceIn(0f, safeMax) / safeMax) * (h - 8.dp.toPx()) - 4.dp.toPx()
        listOf(Offset(0f, y), Offset(w, y))
      } else {
        val stepX = w / (values.size - 1).coerceAtLeast(1)
        values.mapIndexed { idx, value ->
          val norm = (value.coerceIn(0f, safeMax) / safeMax)
          val x = idx * stepX
          val y = h - norm * (h - 10.dp.toPx()) - 5.dp.toPx()
          Offset(x, y)
        }
      }

      val linePath = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
          val prev = points[i - 1]
          val curr = points[i]
          val midX = (prev.x + curr.x) / 2f
          cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
        }
      }

      val fillPath = Path().apply {
        addPath(linePath)
        lineTo(points.last().x, h)
        lineTo(points.first().x, h)
        close()
      }

      drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
          colors = listOf(
            series.color.copy(alpha = series.fillAlpha),
            series.color.copy(alpha = 0.0f),
          ),
        ),
      )

      drawPath(
        path = linePath,
        color = series.color,
        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
      )

      // Live dot on latest point
      val last = points.last()
      drawCircle(
        color = series.color,
        radius = 4.dp.toPx(),
        center = last,
      )
    }
  }
}
