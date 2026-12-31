package com.example.yearlydot.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** WCAG 대비율 (1~21) */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return maxOf(la, lb) / minOf(la, lb)
}

/**
 * 사용자가 고른 색이 [background] 위에서 잘 안 보이면(예: 기본 특별한 날 색 #C2C2C2 on 흰 배경 ≈ 1.8:1)
 * 색상 느낌은 유지한 채 [toward] 쪽으로 조금씩 진하게 만들어 [minRatio](그래픽 요소 기준 3:1)를 맞춘다.
 * 이미 충분히 보이는 색은 그대로 돌려준다.
 */
fun Color.readableOn(background: Color, toward: Color, minRatio: Float = 3f): Color {
    if (contrastRatio(this, background) >= minRatio) return this
    var fraction = 0.1f
    while (fraction < 1f) {
        val candidate = lerp(this, toward, fraction)
        if (contrastRatio(candidate, background) >= minRatio) return candidate
        fraction += 0.1f
    }
    return toward
}
