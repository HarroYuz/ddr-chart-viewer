package com.harroyuz.ddrchartviewer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.harroyuz.ddrchartviewer.app.AppState
import com.harroyuz.ddrchartviewer.domain.*

@Composable
internal fun ListFilters(state: AppState, search: String, setSearch: (String) -> Unit,
    filter: CatalogFilter, change: (CatalogFilter) -> Unit, modifier: Modifier = Modifier) {
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(search, setSearch, modifier = Modifier.weight(1f), singleLine = true,
                placeholder = { AutoScrollingText(when { filter.searchTitles && filter.searchArtists -> "搜索曲名 / 曲师"; filter.searchArtists -> "搜索曲师"; filter.searchTitles -> "搜索曲名 / 别名"; else -> "请选择搜索范围" }) }, shape = MaterialTheme.shapes.medium,
                trailingIcon = { if (search.isNotEmpty()) IconButton({ setSearch("") }) { Text("×", fontSize = 20.sp) } })
            IconButton({ filtersExpanded = !filtersExpanded }, Modifier.semantics { contentDescription = "展开或收起筛选" }) {
                val color = if (filtersExpanded || filter != CatalogFilter()) Purple else Muted
                Canvas(Modifier.size(22.dp)) {
                    val path = Path().apply {
                        moveTo(size.width * .1f, size.height * .2f); lineTo(size.width * .9f, size.height * .2f)
                        lineTo(size.width * .6f, size.height * .55f); lineTo(size.width * .6f, size.height * .8f)
                        lineTo(size.width * .4f, size.height * .9f); lineTo(size.width * .4f, size.height * .55f); close()
                    }
                    drawPath(path, color, style = Stroke(2.dp.toPx()))
                }
            }
        }
        if (filtersExpanded) {
            val tiers = remember(state.catalog, state.mode) {
                (state.catalog?.songs.orEmpty().flatMap { it.charts }.filter { it.mode == state.mode }
                    .map { it.tier() } + NO_TIER).distinct().sortedBy { if (it == NO_TIER) 100 else it }
            }
            val versions = remember(state.catalog) {
                (catalogVersions.values.flatten() + state.catalog?.songs.orEmpty().map { it.version }).distinct().sortedDescending()
            }
            CatalogFilterPanel(filter, change, tiers, versions) { setSearch(""); change(CatalogFilter()) }
        } else {
            val summary = remember(filter, search) { filter.appliedSummary(search) }
            if (summary.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { filtersExpanded = true }
                    .padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("已筛选", color = Purple, style = MaterialTheme.typography.labelSmall)
                    AutoScrollingText(summary, Modifier.weight(1f), color = Ink, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable private fun CatalogFilterPanel(f: CatalogFilter, change: (CatalogFilter) -> Unit, tiers: List<Int>, versions: List<Int>, reset: () -> Unit) {
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    Column(Modifier.fillMaxWidth().heightIn(max = windowHeight * .40f).verticalScroll(rememberScrollState()).padding(bottom = 3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        FilterRow("搜索范围") {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val button = Modifier.weight(1f, fill = false).width(76.dp)
                Choice("曲名", f.searchTitles, button) { change(f.copy(searchTitles = !f.searchTitles)) }
                Choice("曲师", f.searchArtists, button) { change(f.copy(searchArtists = !f.searchArtists)) }
            }
            Choice("重置", tint = MaterialTheme.colorScheme.error, click = reset)
        }
        FilterRow("难度") {
            FilterMenu("难度", f.levels, (1..19).toList(), 5, Modifier.weight(1f), Int::toString) { change(f.copy(levels = it)) }
            FilterMenu("定数", f.tiers, tiers, 5, Modifier.weight(1f),
                ::tierLabel) { change(f.copy(tiers = it)) }
        }
        FilterRow("版本") {
            FilterMenu("版本", f.versions, versions, 3, Modifier.weight(1f), ::versionName, header = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (era in Era.entries.reversed()) {
                        val children = catalogVersions.getValue(era)
                        val count = children.count { it in f.versions }
                        val total = children.count()
                        Choice(if (count in 1 until total) "${era.name} $count/$total" else era.name,
                            count == total, Modifier.weight(1f), series = true) { change(f.toggleEra(era)) }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 2.dp), color = Outline)
            }) { change(f.copy(versions = it)) }
        }
        FilterRow("成绩") {
            FilterMenu("FLARE", f.flares, (0..10).toList() + NO_SCORE, 4, Modifier.weight(1f),
                ::flareLabel) { change(f.copy(flares = it)) }
            FilterMenu("评级", f.ranks, (0..15).toList() + NO_SCORE, 4, Modifier.weight(1f),
                ::rankLabel) { change(f.copy(ranks = it)) }
            FilterMenu("COMBO", f.combos, listOf(0, 7, 8, 9, 10, NO_SCORE), 3, Modifier.weight(1f),
                ::comboLabel) { change(f.copy(combos = it)) }
        }
        FilterRow("状态") {
            StatusChoice("收藏", "已收藏", "未收藏", f.favorite) { change(f.copy(favorite = it)) }
            StatusChoice("稼动", "稼动中", "已删除", f.active) { change(f.copy(active = it)) }
            StatusChoice("SKILL", "IN TARGET", "不在分表中", f.target) { change(f.copy(target = it)) }
        }
    }
}

@Composable private fun FilterRow(title: String, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AutoScrollingText(title, Modifier.width(48.dp), color = Muted, fontSize = 11.sp, lineHeight = 14.sp)
        content()
    }
}

@Composable private fun RowScope.StatusChoice(name: String, yes: String, no: String, state: FilterState, change: (FilterState) -> Unit) {
    val label = when (state) { FilterState.ANY -> "$name · 不限"; FilterState.YES -> yes; FilterState.NO -> no }
    Choice(label, state != FilterState.ANY, Modifier.weight(1f)) { change(state.next()) }
}

@Composable private fun FilterMenu(title: String, selected: Set<Int>, options: List<Int>, columns: Int,
    modifier: Modifier, label: (Int) -> String, header: (@Composable () -> Unit)? = null, change: (Set<Int>) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val window = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val summary = when (selected.size) { 0 -> ""; 1 -> " · ${label(selected.first())}"; else -> " · ${selected.size}项" }
    Box(modifier) {
        Choice("$title$summary ▾", selected.isNotEmpty() || open, Modifier.fillMaxWidth()) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false },
            modifier = Modifier.width((with(density) { window.width.toDp() } - 32.dp).coerceIn(120.dp, 360.dp))
                .heightIn(max = with(density) { window.height.toDp() } * .65f)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                header?.invoke()
                options.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { value ->
                            Choice(label(value), value in selected, Modifier.weight(1f)) { change(selected.toggle(value)) }
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Choice("不限", selected.isEmpty(), Modifier.fillMaxWidth()) { change(emptySet()); open = false }
            }
        }
    }
}

@Composable private fun Choice(label: String, pressed: Boolean = false, modifier: Modifier = Modifier,
    tint: Color = if (pressed) Purple else Ink, series: Boolean = false, click: () -> Unit) {
    Surface(modifier = modifier, shape = RoundedCornerShape(7.dp), border = BorderStroke(1.dp, if (pressed) Purple else Outline),
        color = if (pressed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface) {
        Row(Modifier.clickable(role = Role.Button, onClick = click).semantics { selected = pressed }
            .heightIn(min = 29.dp).padding(horizontal = 7.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            if (series) {
                Canvas(Modifier.size(15.dp)) {
                    val sheet = Size(size.width * .65f, size.height * .68f)
                    for (i in 2 downTo 0) {
                        val origin = Offset(size.width * (.06f + i * .12f), size.height * (.27f - i * .11f))
                        drawRect(if (pressed) Color(0xFFEEF0F8) else Color.White, origin, sheet)
                        drawRect(tint, origin, sheet, style = Stroke(1.dp.toPx()))
                    }
                }
                Spacer(Modifier.width(3.dp))
            }
            AutoScrollingText(label, color = tint, fontSize = 11.sp, lineHeight = 14.sp)
        }
    }
}

@Composable internal fun CatalogSortControls(order: CatalogOrder, descending: Boolean, choose: (CatalogOrder) -> Unit, reverse: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        TextButton({ menu = true }, contentPadding = PaddingValues(horizontal = 8.dp)) { AutoScrollingText("排序 · ${order.label} ▾", fontSize = 12.sp) }
        DropdownMenu(menu, { menu = false }) {
            CatalogOrder.entries.forEach { candidate ->
                DropdownMenuItem({ Text(candidate.label, color = if (candidate == order) Purple else Ink) }, { choose(candidate); menu = false })
            }
        }
    }
    TextButton(reverse, contentPadding = PaddingValues(horizontal = 4.dp)) { AutoScrollingText(if (descending) "↓ 降序" else "↑ 升序", fontSize = 12.sp) }
}
