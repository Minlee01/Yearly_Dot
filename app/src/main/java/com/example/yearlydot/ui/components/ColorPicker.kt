package com.example.yearlydot.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.yearlydot.R
import com.example.yearlydot.ui.theme.YearlyDotTheme
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import android.graphics.Color as AndroidColor

private const val HEX_DIGITS = "0123456789ABCDEF"

/** ARGB에서 알파를 뺀 "RRGGBB" */
private fun Int.toHex(): String = "%06X".format(this and 0xFFFFFF)

/**
 * 직접 구현한 컬러 휠 색 선택기. 휠에서 색상·채도를, 슬라이더에서 밝기를 고른다.
 *
 * 드래그하는 동안에도 [onSelect]가 계속 호출되므로, 호출하는 쪽은 값을 바로 저장하지 말고
 * draft 상태에만 반영해야 한다.
 *
 * @param selected 선택된 색(ARGB)
 */
@Composable
fun ColorPicker(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // ARGB로만 들면 채도·밝기가 0일 때 색상(휠 위치)을 잃어버림 => HSV로 들고 있게
    var hsv by remember { mutableStateOf(Hsv.from(selected)) }
    // 프리셋 선택 등 바깥에서 색이 바뀐 경우에만 다시 맞춘다
    LaunchedEffect(selected) {
        if (selected != hsv.toArgb()) hsv = Hsv.from(selected)
    }

    fun change(next: Hsv) {
        hsv = next
        onSelect(next.toArgb())
    }

    // 직접 입력한 색은 HSV 변환 오차 없이 그대로 보여 주기 위해 selected를 우선한다
    val shownArgb = selected
    val hex = "#" + shownArgb.toHex()

    // HEX 입력 칸. 입력하는 동안에는 휠·슬라이더 값으로 덮어쓰지 않는다
    val focusManager = LocalFocusManager.current
    var hexInput by remember { mutableStateOf(shownArgb.toHex()) }
    var editing by remember { mutableStateOf(false) }
    LaunchedEffect(shownArgb, editing) {
        if (!editing) hexInput = shownArgb.toHex()
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HueSaturationWheel(
            hsv = hsv,
            onChange = ::change,
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .aspectRatio(1f)
                .align(Alignment.CenterHorizontally)
                .semantics { contentDescription = hex }
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.color_brightness), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(12.dp))
            Slider(
                value = hsv.value,
                onValueChange = { change(hsv.copy(value = it)) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color(shownArgb), CircleShape)
                    // 흰색 등 배경과 비슷한 색도 보이게 외곽선을 둔다
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
            Spacer(Modifier.width(12.dp))
            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val digits = raw.uppercase().filter { it in HEX_DIGITS }.take(6)
                    hexInput = digits
                    // 6자리가 완성됐을 때만 색을 바꾼다
                    if (digits.length == 6) {
                        val argb = (0xFF000000 or digits.toLong(16)).toInt()
                        hsv = Hsv.from(argb)
                        onSelect(argb)
                    }
                },
                prefix = { Text("#") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                // 6자리가 아닌 채로 포커스가 빠지면 LaunchedEffect가 현재 색으로 되돌린다
                modifier = Modifier
                    .width(140.dp)
                    .onFocusChanged { editing = it.isFocused }
            )
        }
    }
}

/** 각도 = 색상(0~360), 중심에서의 거리 = 채도(0~1). 밝기는 위에 검은 막을 덮어 표현한다 */
@Composable
private fun HueSaturationWheel(hsv: Hsv, onChange: (Hsv) -> Unit, modifier: Modifier = Modifier) {
    // pointerInput(Unit) 안에서 최신 값과 콜백을 쓰기 위해
    val currentHsv by rememberUpdatedState(hsv)
    val currentOnChange by rememberUpdatedState(onChange)

    fun pick(position: Offset, size: IntSize) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = minOf(center.x, center.y)
        val d = position - center
        // 화면 좌표는 y가 아래로 커지므로 atan2 각도도 sweepGradient와 같은 시계 방향이다
        val hue = ((Math.toDegrees(atan2(d.y, d.x).toDouble()) + 360.0) % 360.0).toFloat()
        val saturation = (d.getDistance() / radius).coerceIn(0f, 1f)
        currentOnChange(currentHsv.copy(hue = hue, saturation = saturation))
    }

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            // 탭과 드래그를 한 제스처로 처리한다. 이벤트를 소비해 부모 세로 스크롤이 가로채지 않게 한다
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                pick(down.position, size)
                drag(down.id) { change ->
                    change.consume()
                    pick(change.position, size)
                }
            }
        }
    ) {
        val radius = size.minDimension / 2f
        val hues = (0..6).map { Color.hsv((it * 60f) % 360f, 1f, 1f) }
        drawCircle(Brush.sweepGradient(hues, center), radius)
        drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), center, radius), radius)
        drawCircle(Color.Black.copy(alpha = 1f - hsv.value), radius)

        val angle = Math.toRadians(hsv.hue.toDouble())
        val handle = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (hsv.saturation * radius)
        val handleRadius = 10.dp.toPx()
        drawCircle(Color(hsv.toArgb()), handleRadius, handle)
        drawCircle(Color.White, handleRadius, handle, style = Stroke(3.dp.toPx()))
        drawCircle(Color.Black.copy(alpha = 0.4f), handleRadius + 1.5.dp.toPx(), handle, style = Stroke(1.dp.toPx()))
    }
}

private data class Hsv(val hue: Float, val saturation: Float, val value: Float) {
    fun toArgb(): Int = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))

    companion object {
        fun from(argb: Int): Hsv {
            val out = FloatArray(3)
            AndroidColor.colorToHSV(argb, out)
            return Hsv(out[0], out[1], out[2])
        }
    }
}

@Preview(name = "Wheel", showBackground = true)
@Composable
private fun ColorPickerPreview() {
    YearlyDotTheme(dynamicColor = false) {
        ColorPicker(selected = 0xFF00897B.toInt(), onSelect = {}, modifier = Modifier.padding(16.dp))
    }
}

@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ColorPickerDarkPreview() {
    YearlyDotTheme(dynamicColor = false) {
        Surface {
            ColorPicker(selected = 0xFF4A4A4A.toInt(), onSelect = {}, modifier = Modifier.padding(16.dp))
        }
    }
}
