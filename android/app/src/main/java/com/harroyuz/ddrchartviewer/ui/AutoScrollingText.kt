package com.harroyuz.ddrchartviewer.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.constrainWidth
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

// IIDX holds each end for 900 ms, with a linear 7 ms per pixel trip between them.
@Composable
internal fun Modifier.scrollOverflowText(text: String): Modifier {
    var overflow by remember { mutableIntStateOf(0) }
    val offset = if (overflow > 0) {
        val distance = overflow
        val animation = remember(text, distance) { Animatable(0f) }
        LaunchedEffect(animation) {
            val travel = tween<Float>((distance * 7L).coerceIn(1200L, 5000L).toInt(), easing = LinearEasing)
            while (isActive) {
                delay(900)
                animation.animateTo(distance.toFloat(), travel)
                delay(900)
                animation.animateTo(0f, travel)
            }
        }
        animation
    } else null
    return clipToBounds().layout { measurable, constraints ->
        val content = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
        val width = constraints.constrainWidth(content.width)
        overflow = (content.width - width).coerceAtLeast(0)
        layout(width, content.height) {
            content.placeRelative(-(offset?.value?.roundToInt() ?: 0).coerceIn(0, overflow), 0)
        }
    }
}

@Composable
internal fun AutoScrollingText(
    text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified, lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null, style: TextStyle = LocalTextStyle.current,
) {
    Text(text, modifier.scrollOverflowText(text), color = color, style = style, fontSize = fontSize,
        lineHeight = lineHeight, fontWeight = fontWeight, maxLines = 1, softWrap = false)
}
