package com.harroyuz.ddrchartviewer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.harroyuz.ddrchartviewer.domain.ScoreLabels

private val scoreBadgeShape = RoundedCornerShape(2.dp)
private fun metal(light: Long, dark: Long) = Brush.verticalGradient(listOf(Color(light), Color(dark)))
private val gold = metal(0xFFA56D00, 0xFF684000)
private val silver = metal(0xFF727984, 0xFF393D46)
private val crimson = metal(0xFFB21841, 0xFF690D2B)
private val red = metal(0xFFCF2916, 0xFF891609)
private val yellow = metal(0xFF907500, 0xFF615000)
private val blue = metal(0xFF146AC1, 0xFF063E83)
private val black = metal(0xFF39333F, 0xFF120F16)

// DDR WORLD uses the same rank color for the plus, plain and minus variants.
private fun rankBrush(rank: Int): Brush? = when (rank) {
    0 -> gold
    in 1..3 -> silver
    in 4..6 -> crimson
    in 7..9 -> red
    in 10..12 -> yellow
    in 13..14 -> blue
    15 -> black
    else -> null
}

private val fc = SolidColor(Color(0xFF62E6FF))
private val gfc = SolidColor(Color(0xFF83EF90))
private val pfc = SolidColor(Color(0xFFFFD652))
private val mfc = Brush.horizontalGradient(listOf(
    Color(0xFF7DEAFF), Color(0xFFACF6B7), Color(0xFFFFED91), Color(0xFFFFAAEC),
))

@Composable internal fun RankBadge(rank: Int, style: TextStyle, compact: Boolean = false) {
    val background = rankBrush(rank)
    val modifier = if (background == null) Modifier else Modifier.background(background, scoreBadgeShape)
        .padding(horizontal = if (compact) 1.dp else 4.dp)
    Text(ScoreLabels.rank(rank), modifier, style = style, fontWeight = FontWeight.Bold,
        color = if (background == null) Muted else Color.White, maxLines = 1)
}

@Composable internal fun ComboLabel(clearKind: Int, style: TextStyle, compact: Boolean = false) {
    val combo = ScoreLabels.combo(clearKind)
    if (combo == null) {
        if (!compact) Text(ScoreLabels.clear(clearKind), color = Muted, style = style)
        return
    }
    val brush = when (clearKind) {
        7 -> fc
        8 -> gfc
        9 -> pfc
        else -> mfc
    }
    BasicText(if (compact) combo else ScoreLabels.clear(clearKind),
        modifier = Modifier.background(Color(0xFF22252D), scoreBadgeShape)
            .padding(horizontal = if (compact) 1.dp else 4.dp),
        style = style.copy(brush = brush, fontWeight = FontWeight.Bold), maxLines = 1)
}
