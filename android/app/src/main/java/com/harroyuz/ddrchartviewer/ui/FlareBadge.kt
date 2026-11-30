package com.harroyuz.ddrchartviewer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.harroyuz.ddrchartviewer.domain.ScoreLabels
import com.harroyuz.ddrchartviewer.domain.SkillEntry

// DDR WORLD's I–EX medal chart: /game/ddr/ddrworld/images/event/event_dan_rank/danrank_flare_head_image.png
private val medals = listOf(
    Color(0xFF2860C9), Color(0xFF44C8EC), Color(0xFF159C37),
    Color(0xFFFFCB37), Color(0xFFBD1420), Color(0xFF7521AF),
    Color(0xFF686970), Color(0xFFD9DADE), Color(0xFF24232B),
)
private val rainbow = Brush.horizontalGradient(listOf(Color(0xFF82E2EC), Color(0xFFFFE675), Color(0xFFEE9BE8)))
private val flareInks = medals.map(::SolidColor)
private val flareOutlines = medals.map { SolidColor(if (it.luminance() < .179f) Color.White else Color(0xFF27303B)) }
private val exOutline = SolidColor(Color(0xFF27303B))

@Composable internal fun FlareBadge(level: Int, labelSize: TextUnit = 10.sp) {
    if (level !in 1..10) return
    val label = ScoreLabels.flare(level)
    OutlinedScoreText(label, TextStyle(fontSize = labelSize, lineHeight = 12.sp, letterSpacing = 0.sp),
        fill = flareInks.getOrNull(level - 1) ?: rainbow,
        outline = flareOutlines.getOrNull(level - 1) ?: exOutline,
        modifier = Modifier.semantics { contentDescription = "Flare $label" })
}

@Composable internal fun ScoreModifiers(entry: SkillEntry, alignEnd: Boolean = false) {
    val score = entry.score
    FlowRow(modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, if (alignEnd) Alignment.End else Alignment.Start),
        itemVerticalAlignment = Alignment.CenterVertically) {
        ComboLabel(score.clearKind, MaterialTheme.typography.labelSmall)
        if (score.flare in 1..10) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("FLARE", color = Muted, style = MaterialTheme.typography.labelSmall)
                FlareBadge(score.flare)
            }
        } else {
            Text("FLARE ${ScoreLabels.flare(score.flare)}", color = Muted, style = MaterialTheme.typography.labelSmall)
        }
        Text("Skill ${entry.skill ?: "—"}", color = Muted, style = MaterialTheme.typography.labelSmall)
    }
}
