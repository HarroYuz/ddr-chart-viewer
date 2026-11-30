package com.harroyuz.ddrchartviewer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.harroyuz.ddrchartviewer.domain.*
import java.util.Locale

internal fun PlayerSettings.speedLabel(): String = if (speedMode == SpeedMode.REAL_SPEED) "Real Speed $realSpeed" else "Speed Rate ${String.format(Locale.ROOT, "%.2f", speed)}×"
internal fun PlayerSettings.summary(mode: PlayMode): String = buildList {
    add(speedLabel()); add("高度 $fieldHeight")
    if (constant) add("Constant ${constantMs}ms")
    if (mirror) add("MIRROR")
    if (reverse) add("REVERSE")
    if (flip && mode == PlayMode.DP) add("FLIP")
}.joinToString(" · ")

@Composable
internal fun PlayerConfigPanel(
    settings: PlayerSettings, mode: PlayMode, expanded: Boolean, onExpanded: (Boolean) -> Unit,
    onChange: (PlayerSettings) -> Unit, onRotaryStart: (PlayerNumber, Offset) -> Unit,
    onRotaryMove: (Offset) -> Unit, onRotaryEnd: () -> Unit, modifier: Modifier = Modifier,
) {
    var chooseMode by remember { mutableStateOf(false) }
    val useRealSpeed = settings.speedMode == SpeedMode.REAL_SPEED
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
        .background(MaterialTheme.colorScheme.surface).border(1.dp, Outline, RoundedCornerShape(10.dp))) {
        Row(Modifier.fillMaxWidth().clickable { onExpanded(!expanded) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (expanded) "播放器配置" else settings.summary(mode), color = if (expanded) Ink else Muted,
                fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(if (expanded) "收起 ▼" else "设置 ▲", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp))
        }
        AnimatedVisibility(expanded) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("流速", color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Box {
                        TextButton({ chooseMode = true }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                            Text(if (useRealSpeed) "Real Speed ▾" else "Speed Rate ▾", fontSize = 12.sp)
                        }
                        DropdownMenu(chooseMode, { chooseMode = false }) {
                            SpeedMode.entries.forEach { mode ->
                                DropdownMenuItem(text = { Text(if (mode == SpeedMode.REAL_SPEED) "Real Speed" else "Speed Rate") },
                                    onClick = { onChange(settings.copy(speedMode = mode)); chooseMode = false })
                            }
                        }
                    }
                    PlayerNumberControl(
                        label = if (useRealSpeed) "Real Speed（10～2000，步长 1）" else "Speed Rate（0.25～8.00，步长 0.01×）",
                        value = if (useRealSpeed) settings.realSpeed.toString() else String.format(Locale.ROOT, "%.2f", settings.speed),
                        decimal = !useRealSpeed,
                        onValue = { text -> if (useRealSpeed) text.toIntOrNull()?.takeIf { it in 10..2000 }?.let { onChange(settings.copy(realSpeed = it)); true } ?: false
                            else text.toFloatOrNull()?.takeIf { it in .25f..8f }?.let { onChange(settings.copy(speed = it)); true } ?: false },
                        onDecrease = { onChange(if (useRealSpeed) settings.copy(realSpeed = settings.realSpeed - 1) else settings.copy(speed = settings.speed - .01f)) },
                        onIncrease = { onChange(if (useRealSpeed) settings.copy(realSpeed = settings.realSpeed + 1) else settings.copy(speed = settings.speed + .01f)) },
                        onRotaryStart = { onRotaryStart(PlayerNumber.SPEED, it) }, onRotaryMove = onRotaryMove, onRotaryEnd = onRotaryEnd,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("谱面区域高度", color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    PlayerNumberControl("谱面区域高度（200～1000，步长 1）", settings.fieldHeight.toString(), false,
                        onValue = { text -> text.toIntOrNull()?.takeIf { it in 200..1000 }?.let { onChange(settings.copy(fieldHeight = it)); true } ?: false },
                        onDecrease = { onChange(settings.copy(fieldHeight = settings.fieldHeight - 1)) },
                        onIncrease = { onChange(settings.copy(fieldHeight = settings.fieldHeight + 1)) },
                        onRotaryStart = { onRotaryStart(PlayerNumber.HEIGHT, it) }, onRotaryMove = onRotaryMove, onRotaryEnd = onRotaryEnd)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Choice("Constant", settings.constant) { onChange(settings.copy(constant = !settings.constant)) }
                    Spacer(Modifier.weight(1f))
                    PlayerNumberControl("Constant 提前淡入（100～3000 ms，步长 10 ms）", settings.constantMs.toString(), false,
                        onValue = { text -> text.toIntOrNull()?.takeIf { it in 100..3000 && it % 10 == 0 }?.let { onChange(settings.copy(constantMs = it)); true } ?: false },
                        onDecrease = { onChange(settings.copy(constantMs = settings.constantMs - 10)) },
                        onIncrease = { onChange(settings.copy(constantMs = settings.constantMs + 10)) },
                        onRotaryStart = { onRotaryStart(PlayerNumber.CONSTANT, it) }, onRotaryMove = onRotaryMove, onRotaryEnd = onRotaryEnd)
                }
                Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Choice("MIRROR", settings.mirror) { onChange(settings.copy(mirror = !settings.mirror)) }
                    Choice("REVERSE", settings.reverse) { onChange(settings.copy(reverse = !settings.reverse)) }
                    if (mode == PlayMode.DP) Choice("FLIP", settings.flip) { onChange(settings.copy(flip = !settings.flip)) }
                }
            }
        }
    }
}

@Composable private fun Choice(label: String, selected: Boolean, action: () -> Unit) {
    FilterChip(selected, action, { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) })
}
