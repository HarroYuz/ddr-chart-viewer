package com.harroyuz.ddrchartviewer.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.harroyuz.ddrchartviewer.domain.ScoreLabels

private val whiteInk = SolidColor(Color.White)
private val darkOutline = SolidColor(Color(0xFF27303B))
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

// Stroke and fill the same laid-out glyphs, keeping one measured label and one accessibility node.
@Composable internal fun OutlinedScoreText(
    label: String, style: TextStyle, fill: Brush, outline: Brush, modifier: Modifier = Modifier,
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    BasicText(label,
        modifier = modifier.padding(horizontal = 1.dp).drawWithContent {
            layout?.let { result ->
                val strokeWidth = result.layoutInput.style.fontSize.toPx() * .16f
                drawText(result, brush = outline, drawStyle = Stroke(width = strokeWidth, join = StrokeJoin.Round))
            }
            drawContent()
        },
        style = LocalTextStyle.current.merge(style).copy(brush = fill, fontWeight = FontWeight.Bold),
        maxLines = 1, onTextLayout = { layout = it })
}

@Composable internal fun RankBadge(rank: Int, style: TextStyle) {
    val label = ScoreLabels.rank(rank)
    val outline = rankBrush(rank)
    if (outline == null) Text(label, color = Muted, style = style)
    else OutlinedScoreText(label, style, whiteInk, outline)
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
    OutlinedScoreText(if (compact) combo else ScoreLabels.clear(clearKind), style, brush, darkOutline)
}
