package com.example.yearlydot.widget

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.yearlydot.ui.PreviewSamples
import com.example.yearlydot.ui.theme.YearlyDotTheme

// Glance 위젯은 일반 @Preview로 그릴 수 X -> 위젯과 같은 배경·여백·비트맵을 Compose로 흉내 내 크기 구간별로 확인
@Preview(name = "Widget sizes", showBackground = true, heightDp = 900)
@Preview(name = "Widget sizes, dark", showBackground = true, heightDp = 900, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun YearGridWidgetPreview() {
    YearlyDotTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WIDGET_SIZES.forEach { size ->
                    Text(
                        text = "${size.width.value.toInt()}×${size.height.value.toInt()}dp",
                        style = MaterialTheme.typography.labelMedium
                    )
                    WidgetFrame(size)
                }
            }
        }
    }
}

@Composable
private fun WidgetFrame(size: DpSize) {
    val density = LocalDensity.current.density
    val padding = widgetPadding(size)
    val bitmap = remember(size) {
        GridBitmapRenderer.render(
            today = PreviewSamples.today,
            colors = PreviewSamples.colors,
            specialBorders = PreviewSamples.specialBorders,
            widthPx = ((size.width - padding * 2).value * density).toInt(),
            heightPx = ((size.height - padding * 2).value * density).toInt()
        )
    }
    // YearGridContent와 같은 구조: 둥근 배경 → 여백 → 영역을 채우는 비트맵
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(padding)
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
    }
}
