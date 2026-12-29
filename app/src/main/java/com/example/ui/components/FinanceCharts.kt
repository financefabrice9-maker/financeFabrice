package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.CustomCategory
import com.example.data.remote.CategoryInsightDto
import com.example.data.remote.ForecastPointDto
import com.example.data.remote.MonthlyPointDto
import com.example.domain.formatMoney
import com.example.domain.formatMonthShortFr
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MoneyBodyStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.SavingsTeal
import kotlin.math.max

@Composable
fun CashflowBarChart(
    monthlySeries: List<MonthlyPointDto>,
    modifier: Modifier = Modifier,
) {
    val visible = remember(monthlySeries) { monthlySeries.takeLast(6) }
    var targetProgress by remember(visible) { mutableFloatStateOf(0f) }
    LaunchedEffect(visible) { targetProgress = 1f }
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "cashflow_bars",
    )

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = remember(visible) {
        max(
            visible.maxOfOrNull { max(it.income, it.expenses) } ?: 1.0,
            1.0
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChartLegendDot(color = IncomeGreen, label = "Revenus")
            ChartLegendDot(color = ExpenseTerracotta, label = "Dépenses")
        }
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp),
        ) {
            val h = size.height
            val w = size.width
            // Horizontal reference lines
            for (i in 0..3) {
                val y = h * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            if (visible.isEmpty()) return@Canvas
            val groupWidth = w / visible.size
            val barWidth = (groupWidth * 0.28f).coerceIn(10.dp.toPx(), 24.dp.toPx())
            val gap = 4.dp.toPx()
            val radius = CornerRadius(5.dp.toPx(), 5.dp.toPx())

            visible.forEachIndexed { idx, point ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val incHeight = ((point.income / maxVal).toFloat() * (h - 8.dp.toPx()) * progress)
                val expHeight = ((point.expenses / maxVal).toFloat() * (h - 8.dp.toPx()) * progress)

                if (incHeight > 0f) {
                    drawRoundRect(
                        color = IncomeGreen,
                        topLeft = Offset(centerX - barWidth - gap / 2f, h - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = radius,
                    )
                }
                if (expHeight > 0f) {
                    drawRoundRect(
                        color = ExpenseTerracotta,
                        topLeft = Offset(centerX + gap / 2f, h - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = radius,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            visible.forEach { point ->
                Text(
                    text = formatMonthShortFr(point.month),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    categories: List<CategoryInsightDto>,
    totalExpenses: Double,
    currency: CurrencyOption,
    selectedCategory: String?,
    customCategories: List<CustomCategory> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val topSlices = remember(categories) { categories.take(6) }
    var targetSweep by remember(topSlices) { mutableFloatStateOf(0f) }
    LaunchedEffect(topSlices) { targetSweep = 1f }
    val progress by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "donut_sweep",
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val selectedInsight = topSlices.firstOrNull { it.category == selectedCategory }
    val centerTitle = selectedInsight?.let {
        resolveCategoryMeta(it.category, customCategories).label
    } ?: "Total dépenses"
    val centerAmount = selectedInsight?.amount ?: totalExpenses

    Box(
        modifier = modifier.size(196.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseStroke = 24.dp.toPx()
            val inset = baseStroke / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = baseStroke),
            )

            val total = topSlices.sumOf { it.amount }.takeIf { it > 0.0 } ?: return@Canvas
            var startAngle = -90f
            val gapDegrees = if (topSlices.size > 1) 3f else 0f
            topSlices.forEach { item ->
                val rawSweep = ((item.amount / total).toFloat() * 360f) * progress
                val sweep = (rawSweep - gapDegrees).coerceAtLeast(1f)
                val catColor = resolveCategoryMeta(item.category, customCategories).color
                val isHighlighted = selectedCategory == null || selectedCategory == item.category
                drawArc(
                    color = if (isHighlighted) catColor else catColor.copy(alpha = 0.28f),
                    startAngle = startAngle + gapDegrees / 2f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(
                        width = if (selectedCategory == item.category) baseStroke + 5.dp.toPx() else baseStroke,
                        cap = StrokeCap.Butt,
                    ),
                )
                startAngle += rawSweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formatMoney(centerAmount, currency),
                style = MoneyMediumStyle,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            if (selectedInsight != null) {
                Text(
                    text = "${selectedInsight.sharePercent} %",
                    style = MoneyBodyStyle,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun TrendForecastLineChart(
    monthlySeries: List<MonthlyPointDto>,
    forecast: List<ForecastPointDto>,
    modifier: Modifier = Modifier,
) {
    val actuals = remember(monthlySeries) { monthlySeries.takeLast(6) }
    val allPoints = remember(actuals, forecast) {
        actuals.map { it.month to it.expenses } + forecast.map { it.month to it.projectedExpenses }
    }
    var targetAnim by remember(allPoints) { mutableFloatStateOf(0f) }
    LaunchedEffect(allPoints) { targetAnim = 1f }
    val progress by animateFloatAsState(
        targetValue = targetAnim,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "forecast_line",
    )

    val actualColor = MaterialTheme.colorScheme.primary
    val forecastColor = SavingsTeal
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = remember(allPoints) {
        max(allPoints.maxOfOrNull { it.second } ?: 1.0, 1.0) * 1.15
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ChartLegendDot(color = actualColor, label = "Réel")
            ChartLegendDot(color = forecastColor, label = "Prévision 3 mois")
        }
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp),
        ) {
            val w = size.width
            val h = size.height
            val padY = 12.dp.toPx()
            val usableH = h - padY * 2f

            for (i in 0..3) {
                val y = padY + usableH * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            if (allPoints.isEmpty()) return@Canvas
            val stepX = if (allPoints.size > 1) w / (allPoints.size - 1) else 0f
            fun pointOffset(index: Int, value: Double): Offset {
                val x = if (allPoints.size > 1) index * stepX else w / 2f
                val normalized = (value / maxVal).toFloat() * progress
                val y = h - padY - normalized * usableH
                return Offset(x, y)
            }

            if (actuals.isNotEmpty()) {
                val actualPath = Path()
                val fillPath = Path()
                actuals.forEachIndexed { idx, pt ->
                    val o = pointOffset(idx, pt.expenses)
                    if (idx == 0) {
                        actualPath.moveTo(o.x, o.y)
                        fillPath.moveTo(o.x, h - padY)
                        fillPath.lineTo(o.x, o.y)
                    } else {
                        actualPath.lineTo(o.x, o.y)
                        fillPath.lineTo(o.x, o.y)
                    }
                }
                val lastActual = pointOffset(actuals.lastIndex, actuals.last().expenses)
                fillPath.lineTo(lastActual.x, h - padY)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(actualColor.copy(alpha = 0.22f), Color.Transparent),
                        startY = padY,
                        endY = h - padY,
                    ),
                )
                drawPath(
                    path = actualPath,
                    color = actualColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                actuals.forEachIndexed { idx, pt ->
                    val o = pointOffset(idx, pt.expenses)
                    drawCircle(color = Color.White, radius = 5.5.dp.toPx(), center = o)
                    drawCircle(color = actualColor, radius = 3.8.dp.toPx(), center = o)
                }

                if (forecast.isNotEmpty()) {
                    val forecastPath = Path().apply {
                        moveTo(lastActual.x, lastActual.y)
                        forecast.forEachIndexed { fIdx, fPt ->
                            val o = pointOffset(actuals.size + fIdx, fPt.projectedExpenses)
                            lineTo(o.x, o.y)
                        }
                    }
                    drawPath(
                        path = forecastPath,
                        color = forecastColor,
                        style = Stroke(
                            width = 2.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                        ),
                    )
                    forecast.forEachIndexed { fIdx, fPt ->
                        val o = pointOffset(actuals.size + fIdx, fPt.projectedExpenses)
                        drawCircle(color = forecastColor, radius = 4.dp.toPx(), center = o)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            allPoints.forEachIndexed { idx, (ym, _) ->
                val isForecast = idx >= actuals.size
                Text(
                    text = formatMonthShortFr(ym),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isForecast) SavingsTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isForecast) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color = color, shape = CircleShape),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
