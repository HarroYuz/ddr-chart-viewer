package com.harroyuz.ddrchartviewer.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.harroyuz.ddrchartviewer.R
import com.harroyuz.ddrchartviewer.domain.ScoreLabels

// BJMania rank order, from AAA through E.
private val gradeIcons = intArrayOf(
    R.drawable.grade_aaa,
    R.drawable.grade_aa_plus, R.drawable.grade_aa, R.drawable.grade_aa_minus,
    R.drawable.grade_a_plus, R.drawable.grade_a, R.drawable.grade_a_minus,
    R.drawable.grade_b_plus, R.drawable.grade_b, R.drawable.grade_b_minus,
    R.drawable.grade_c_plus, R.drawable.grade_c, R.drawable.grade_c_minus,
    R.drawable.grade_d_plus, R.drawable.grade_d, R.drawable.grade_e,
)

private val darkOutline = SolidColor(Color(0xFF27303B))
private val fc = SolidColor(Color(0xFF62E6FF))
private val gfc = SolidColor(Color(0xFF83EF90))
private val pfc = SolidColor(Color(0xFFFFD652))
private val mfc = Brush.horizontalGradient(listOf(
    Color(0xFF7DEAFF), Color(0xFFACF6B7), Color(0xFFFFED91), Color(0xFFFFAAEC),
))

// Stroke and fill the same laid-out glyphs, keeping one measured label and one accessibility node.
@Composable private fun OutlinedScoreText(
    label: String, style: TextStyle, fill: Brush, outline: Brush, modifier: Modifier = Modifier,
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    BasicText(label,
        modifier = modifier.scrollOverflowText(label).padding(horizontal = 1.dp).drawWithContent {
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
    val resource = gradeIcons.getOrNull(rank)
    if (resource == null) {
        AutoScrollingText(label, color = Muted, style = style)
        return
    }
    val painter = painterResource(resource)
    val height = with(LocalDensity.current) { (style.fontSize * 1.35f).toDp() }
    Image(
        painter = painter,
        contentDescription = label,
        modifier = Modifier.height(height).aspectRatio(painter.intrinsicSize.width / painter.intrinsicSize.height),
    )
}

@Composable internal fun ComboLabel(clearKind: Int, style: TextStyle, compact: Boolean = false) {
    val combo = ScoreLabels.combo(clearKind)
    if (combo == null) {
        if (!compact) AutoScrollingText(ScoreLabels.clear(clearKind), color = Muted, style = style)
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
