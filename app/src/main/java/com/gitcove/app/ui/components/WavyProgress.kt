package com.gitcove.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.gitcove.app.ui.theme.CoveTheme
import kotlin.math.PI
import kotlin.math.sin

/**
 * M3 Expressive 波浪形进度指示器（material3 1.3 尚未内置 WavyProgressIndicator，自绘）。
 *
 * 线性 [CoveWavyLinearProgress]：圆头正弦波铺在弱化轨道上；确定态波幅沿推进方向
 * 渐强（越接近完成端波形越高，M3 Expressive 规范形态），不确定态为一段滑动 + 呼吸的波列。
 * （圆形波浪环已在 v1.4.0 移除：忙碌指示改用 material3 官方环形进度围绕图标。）
 *
 * 波形逐点采样进 Path，端点圆头，笔画 3dp；进度色默认 primary，轨道 outline 弱化。
 */

private val TWO_PI = (2.0 * PI).toFloat()

/** 线性波浪进度：[progress] 传 null 为不确定态（滑动波列），否则 0..1 确定态 */
@Composable
fun CoveWavyLinearProgress(
    progress: Float?,
    modifier: Modifier = Modifier,
    color: Color = CoveTheme.colors.primary,
    trackColor: Color = CoveTheme.colors.outline.copy(alpha = 0.35f)
) {
    val transition = rememberInfiniteTransition(label = "wavyLinear")
    val phase by transition.animateFloat(
        0f, TWO_PI,
        infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "phase"
    )
    val breath by transition.animateFloat(
        0.35f, 1f,
        infiniteRepeatable(tween(620, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath"
    )
    Canvas(modifier.fillMaxWidth().height(12.dp)) {
        val strokeW = 3.dp.toPx()
        val waveLen = 13.dp.toPx()
        val baseAmp = 2.2.dp.toPx()
        val mid = size.height / 2f
        // 弱化轨道
        drawLine(
            trackColor,
            Offset(0f, mid),
            Offset(size.width, mid),
            strokeWidth = strokeW * 0.8f,
            cap = StrokeCap.Round
        )
        if (progress == null) {
            // 不确定态：约 1/3 宽的波列自左向右滑动并呼吸
            val span = size.width * 0.34f
            val head = (phase / TWO_PI) * (size.width + span) - span
            drawLinearWave(
                from = head.coerceAtLeast(-waveLen),
                to = (head + span).coerceAtMost(size.width + waveLen),
                mid = mid, strokeW = strokeW, waveLen = waveLen,
                ampAt = { baseAmp * breath },
                phase = phase, color = color
            )
        } else {
            val p = progress.coerceIn(0f, 1f)
            val end = size.width * p
            // 确定态：波幅沿推进方向渐强（起端 35%，末端 100%）
            drawLinearWave(
                from = 0f, to = end,
                mid = mid, strokeW = strokeW, waveLen = waveLen,
                ampAt = { x ->
                    val t = if (end <= 1f) 1f else (x / end).coerceIn(0f, 1f)
                    baseAmp * (0.35f + 0.65f * t)
                },
                phase = phase, color = color
            )
        }
    }
}

/** 从 from 到 to 画一条正弦波（y = mid ± amp·sin(2πx/waveLen + phase)），圆头 */
private fun DrawScope.drawLinearWave(
    from: Float,
    to: Float,
    mid: Float,
    strokeW: Float,
    waveLen: Float,
    ampAt: (Float) -> Float,
    phase: Float,
    color: Color
) {
    if (to - from < strokeW) return
    val step = (waveLen / 8f).coerceAtLeast(2f)
    val path = Path()
    var x = from
    var first = true
    while (x <= to) {
        val y = mid + ampAt(x) * sin(TWO_PI * x / waveLen + phase)
        if (first) { path.moveTo(x, y); first = false } else path.lineTo(x, y)
        x += step
    }
    drawPath(path, color, style = Stroke(width = strokeW, cap = StrokeCap.Round))
}
