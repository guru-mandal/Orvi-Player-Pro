package app.marlboroadvance.mpvex.presentation.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import java.text.NumberFormat

/** Shared visual treatment; Material Slider retains touch, keyboard and accessibility behavior. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrviSlider(
  value: Float,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
  steps: Int = 0,
  onValueChangeFinished: (() -> Unit)? = null,
  colors: SliderColors = SliderDefaults.colors(),
  interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
  valueLabel: (Float) -> String = { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2; isGroupingUsed = false }.format(it) },
  showValue: Boolean = true,
  trackHeight: Dp = 4.dp,
  loopStart: Float? = null,
  loopEnd: Float? = null,
) {
  val dragged by interactionSource.collectIsDraggedAsState()
  val pressed by interactionSource.collectIsPressedAsState()
  val interacting = enabled && (dragged || pressed)
  val thumbSize by animateDpAsState(if (interacting) 16.dp else 12.dp, label = "orviSliderThumb")
  val bubbleOffset = with(LocalDensity.current) { -34.dp.roundToPx() }

  Slider(
    value = value.coerceIn(valueRange),
    onValueChange = onValueChange,
    modifier = modifier,
    enabled = enabled,
    valueRange = valueRange,
    steps = steps,
    onValueChangeFinished = onValueChangeFinished,
    colors = colors,
    interactionSource = interactionSource,
    thumb = { state ->
      Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
        Box(
          Modifier.size(thumbSize)
            .background(if (enabled) colors.thumbColor else colors.disabledThumbColor, CircleShape),
        )
        if (showValue && interacting) {
          Popup(
            alignment = Alignment.TopCenter,
            offset = IntOffset(0, bubbleOffset),
            properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false),
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.inverseSurface,
              contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            ) {
              Text(
                text = valueLabel(state.value),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      }
    },
    track = { state ->
      Canvas(Modifier.fillMaxWidth().height(trackHeight)) {
        val stroke = size.height
        val range = state.valueRange
        val span = range.endInclusive - range.start
        val rtl = layoutDirection == LayoutDirection.Rtl
        fun x(v: Float): Float {
          val fraction = if (span > 0f) ((v - range.start) / span).coerceIn(0f, 1f) else 0f
          return size.width * if (rtl) 1f - fraction else fraction
        }
        val origin = x(range.start)
        val progress = x(state.value)
        val centerY = size.height / 2f
        val active = if (enabled) colors.activeTrackColor else colors.disabledActiveTrackColor
        val inactive = if (enabled) colors.inactiveTrackColor else colors.disabledInactiveTrackColor
        drawLine(inactive.copy(alpha = inactive.alpha * 0.65f), Offset(0f, centerY), Offset(size.width, centerY), stroke, StrokeCap.Round)
        if (progress != origin) {
          drawLine(active, Offset(origin, centerY), Offset(progress, centerY), stroke, StrokeCap.Round)
        }
        val amber = Color(0xFFFFB300)
        if (loopStart != null && loopEnd != null && span > 0f) {
          drawLine(amber.copy(alpha = 0.45f), Offset(x(loopStart), centerY), Offset(x(loopEnd), centerY), stroke, StrokeCap.Round)
        }
        if (span > 0f) {
          listOfNotNull(loopStart, loopEnd).forEach { marker ->
            val markerX = x(marker)
            drawLine(amber, Offset(markerX, 0f), Offset(markerX, size.height), 2.dp.toPx(), StrokeCap.Round)
          }
        }
      }
    },
  )
}

/** Settings preference with the same slider visuals and existing live/commit callbacks. */
@Composable
fun OrviSliderPreference(
  value: Float,
  onValueChange: (Float) -> Unit,
  title: @Composable () -> Unit,
  valueRange: ClosedFloatingPointRange<Float>,
  summary: @Composable () -> Unit = {},
  sliderValue: Float = value,
  onSliderValueChange: (Float) -> Unit = onValueChange,
  valueSteps: Int = 0,
  enabled: Boolean = true,
) {
  var pending by remember(sliderValue) { mutableFloatStateOf(sliderValue) }
  Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
    ProvideTextStyle(MaterialTheme.typography.bodyLarge) { title() }
    ProvideTextStyle(MaterialTheme.typography.bodyMedium) { summary() }
    OrviSlider(
      value = sliderValue,
      onValueChange = {
        pending = it
        onSliderValueChange(it)
      },
      onValueChangeFinished = { onValueChange(pending) },
      valueRange = valueRange,
      steps = valueSteps,
      enabled = enabled,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}
