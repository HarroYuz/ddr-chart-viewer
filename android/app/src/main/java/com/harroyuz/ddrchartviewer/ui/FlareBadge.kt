package com.harroyuz.ddrchartviewer.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.harroyuz.ddrchartviewer.R
import com.harroyuz.ddrchartviewer.domain.ScoreLabels
import com.harroyuz.ddrchartviewer.domain.SkillEntry

private val flareMedals = intArrayOf(
    R.drawable.flare_1, R.drawable.flare_2, R.drawable.flare_3,
    R.drawable.flare_4, R.drawable.flare_5, R.drawable.flare_6,
    R.drawable.flare_7, R.drawable.flare_8, R.drawable.flare_9, R.drawable.flare_ex,
)

@Composable internal fun FlareBadge(level: Int, height: TextUnit = 20.sp) {
    val resource = flareMedals.getOrNull(level - 1) ?: return
    val heightDp = with(LocalDensity.current) { height.toDp() }
    Image(
        painter = painterResource(resource),
        contentDescription = "Flare ${ScoreLabels.flare(level)}",
        modifier = Modifier.height(heightDp).aspectRatio(77f / 87f),
    )
}

@Composable internal fun ScoreModifiers(entry: SkillEntry, alignEnd: Boolean = false) {
    val score = entry.score
    FlowRow(modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, if (alignEnd) Alignment.End else Alignment.Start),
        itemVerticalAlignment = Alignment.CenterVertically) {
        ComboLabel(score.clearKind, MaterialTheme.typography.labelSmall)
        if (score.flare in 1..10) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                AutoScrollingText("FLARE", color = Muted, style = MaterialTheme.typography.labelSmall)
                FlareBadge(score.flare)
            }
        } else {
            AutoScrollingText("FLARE ${ScoreLabels.flare(score.flare)}", color = Muted, style = MaterialTheme.typography.labelSmall)
        }
        AutoScrollingText("Skill ${entry.skill ?: "—"}", color = Muted, style = MaterialTheme.typography.labelSmall)
    }
}
