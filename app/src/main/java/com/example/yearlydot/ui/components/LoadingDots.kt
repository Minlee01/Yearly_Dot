package com.example.yearlydot.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 로딩 애니메이션.
 */
@Composable
fun LoadingDots(
    modifier: Modifier = Modifier,
    color: Color = Color.Black,
    dotSize: Dp = 10.dp,
    spacing: Dp = 20.dp
) {
    val t by rememberInfiniteTransition(label = "dots").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 500, easing = FastOutSlowInEasing)),
        label = "shift"
    )
    // 보이는 칸은 3개: 0, spacing, 2*spacing 위치
    Canvas(modifier.size(width = spacing * 2 + dotSize, height = dotSize)) {
        val r = dotSize.toPx() / 2
        val step = spacing.toPx()
        for (i in 0..3) {
            // 0번은 왼쪽으로 빠지며 사라지고, 3번은 오른쪽 밖에서 나타난다
            val visibility = when (i) {
                0 -> 1f - t
                3 -> t
                else -> 1f
            }
            val half = r * visibility
            val centerX = r + (i - t) * step
            drawRect(
                color = color.copy(alpha = visibility),
                topLeft = Offset(centerX - half, r - half),
                size = Size(half * 2, half * 2)
            )
        }
    }
}

/** 시스템 스플래시 뒤에 이어서 보여 주는 흰 로딩 화면 */
@Composable
fun SplashContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        LoadingDots()
    }
}


@Preview(showBackground = true)
@Composable
private fun LoadingDotsPreview() {
    LoadingDots(modifier = Modifier.padding(16.dp))
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun SplashContentPreview() {
    SplashContent()
}
