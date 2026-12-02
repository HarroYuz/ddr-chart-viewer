package com.harroyuz.ddrchartviewer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.harroyuz.ddrchartviewer.BuildConfig
import com.harroyuz.ddrchartviewer.app.*
import com.harroyuz.ddrchartviewer.data.JacketRepository
import com.harroyuz.ddrchartviewer.domain.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable fun AppScreen(state: AppState, model: AppViewModel, login: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var songId by rememberSaveable { mutableStateOf<String?>(null) }
    val song = state.catalog?.songs?.find { it.id == songId }
    val matcher = remember(state.catalog, state.scores?.music) { CatalogMatcher(state.catalog?.songs.orEmpty(), state.scores?.music.orEmpty()) }
    val entriesByKey = remember(state.entries) { state.entries.associateBy { it.score.key } }
    val listScreenState = rememberSaveableStateHolder()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); model.dismissMessage() } }
    val pages = listOf("曲库" to "▤", "成绩" to "◈", "Skill" to "✧", "设置" to "☷")
    BackHandler(enabled = state.chartRef != null || songId != null || tab != 0) {
        when {
            state.chartRef != null -> model.closeChart()
            songId != null -> songId = null
            else -> tab = 0
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (state.chartRef == null && songId == null) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    pages.forEachIndexed { index, (label, glyph) ->
                        NavigationBarItem(selected = tab == index, onClick = { tab = index },
                            icon = { Text(glyph, fontSize = 23.sp) }, label = { AutoScrollingText(label) })
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.chartRef != null) ChartScreen(state, model, matcher.score(state.chartRef, entriesByKey))
            else {
                if (song != null) SongTopBar("曲目详情", { songId = null }, song.id, state.mode, model::mode)
                else AppTopBar(pages[tab].first) {
                    ModeSwitch(state.mode, model::mode)
                    Spacer(Modifier.width(12.dp))
                    Surface(onClick = { tab = 1 }, shape = RoundedCornerShape(20.dp), color = Purple.copy(alpha = .12f),
                        modifier = Modifier.size(40.dp).semantics { contentDescription = "BJMania 账户与成绩" }) {
                        Box(contentAlignment = Alignment.Center) { Text(state.scores?.user?.name?.take(1)?.uppercase() ?: "♙", color = Purple, fontWeight = FontWeight.Bold) }
                    }
                }
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (song != null) SongDetail(song, state, matcher, entriesByKey, model)
                else when (tab) {
                    0 -> listScreenState.SaveableStateProvider("catalog") { CatalogScreen(state, model, matcher, entriesByKey) { songId = it } }
                    1, 2 -> listScreenState.SaveableStateProvider(if (tab == 2) "skill" else "scores") {
                        ScoreScreen(state, tab == 2, matcher, model.repository.jackets, login, model::syncScores) { songId = it }
                    }
                    else -> SettingsScreen(state, model, login)
                }
            }
        }
    }
}

@Composable internal fun SongTopBar(
    title: String, back: () -> Unit, songId: String, mode: PlayMode, changeMode: (PlayMode) -> Unit,
    modeEnabled: Boolean = true, slot: Int? = null,
) {
    val uri = LocalUriHandler.current
    AppTopBar(title, back) {
        ModeSwitch(mode, changeMode, modeEnabled)
        TextButton({
            uri.openUri("https://3icecream.com/ddr/song_details/$songId" + (slot?.let { "?diff=$it" } ?: ""))
        }) { AutoScrollingText("3icecream ↗") }
    }
}

@Composable private fun ModeSwitch(mode: PlayMode, change: (PlayMode) -> Unit, enabled: Boolean = true) {
    OutlinedButton(
        onClick = { change(if (mode == PlayMode.SP) PlayMode.DP else PlayMode.SP) },
        enabled = enabled,
        modifier = Modifier.width(64.dp).height(36.dp).semantics { contentDescription = "切换 SP/DP" },
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) { AutoScrollingText(mode.name) }
}

@Composable private fun CatalogScreen(state: AppState, model: AppViewModel, matcher: CatalogMatcher, entries: Map<String, SkillEntry>, select: (String) -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(CatalogFilter()) }
    var order by rememberSaveable { mutableStateOf(CatalogOrder.TITLE) }
    var descending by rememberSaveable { mutableStateOf(false) }
    val songs = remember(state.catalog, state.mode, state.favorites, matcher, entries, search, filter, order, descending) {
        browseCatalog(state.catalog?.songs.orEmpty(), state.mode, search, filter, state.favorites, order, descending, matcher, entries)
    }
    val resultList = key(state.mode, search, filter, order, descending) { rememberLazyListState() }
    Column {
        ListFilters(state, search, { search = it }, filter, { filter = it }, Modifier.padding(horizontal = 18.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            AutoScrollingText("${songs.size} 首曲目 · ${state.mode}", color = Muted, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            CatalogSortControls(order, descending, { order = it }, { descending = !descending })
        }
        if (state.loading) EmptyState("正在读取本地曲库…")
        else if (state.catalog == null) EmptyState(if (state.busy) "正在下载曲目与 38 个难度列表…" else "尚无曲库缓存", "联网完成首次同步后，可离线浏览") { Button(onClick = { model.refresh() }, enabled = !state.busy) { Text("获取曲库") } }
        else if (songs.isEmpty()) EmptyState("没有匹配的曲目", "试试其他等级、模式或关键词")
        else LazyColumn(Modifier.weight(1f), state = resultList, contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(songs, key = { it.song.id }) { row ->
                val song = row.song
                Card(onClick = { select(song.id) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, Outline)) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Jacket(song.id, song.title, model.repository.jackets, Modifier.size(52.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                AutoScrollingText(versionName(song.version) + if (song.deleted) " · 删除曲" else "", color = Muted, fontSize = 10.sp)
                                AutoScrollingText(song.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                AutoScrollingText(row.artist.ifBlank { "曲师未收录" }, color = Muted, fontSize = 12.sp)
                            }
                            if (order == CatalogOrder.SCORE || order == CatalogOrder.FLARE) {
                                Spacer(Modifier.width(6.dp))
                                AutoScrollingText("${order.label} ${row.value ?: "—"}", color = Purple, fontSize = 11.sp)
                            }
                            val favorite = song.id in state.favorites
                            IconToggleButton(checked = favorite, onCheckedChange = { model.favorite(song.id) },
                                modifier = Modifier.align(Alignment.Top).semantics { contentDescription = "收藏 ${song.title}" }) {
                                Text(if (favorite) "★" else "☆", color = if (favorite) Purple else Muted, fontSize = 24.sp)
                            }
                        }
                        Spacer(Modifier.height(9.dp))
                        ChartButtons(row.charts, matcher, entries, model::openChart)
                    }
                }
            }
        }
    }
}

@Composable private fun ChartButtons(charts: List<ChartRef>, matcher: CatalogMatcher, entries: Map<String, SkillEntry>, open: (ChartRef) -> Unit) {
    val gap = 4.dp
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val count = charts.size.coerceAtLeast(1)
        val width = ((maxWidth - gap * (count - 1)) / count).coerceIn(48.dp, 64.dp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(gap)) {
            charts.forEach { chart ->
                val color = difficultyColor(chart.difficulty)
                val score = matcher.score(chart, entries)?.score
                Surface(onClick = { open(chart) }, shape = RoundedCornerShape(12.dp),
                    color = color.copy(alpha = .13f), border = BorderStroke(1.dp, color.copy(alpha = .55f)),
                    modifier = Modifier.width(width).semantics {
                        contentDescription = "${chart.mode} ${chart.difficulty.shortName} ${chart.level}${difficultySuffix(chart.level, chart.constant).orEmpty()}"
                    }) {
                    Column(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalArrangement = if (score == null) Arrangement.Center else Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        DifficultyNumber(chart.level, chart.constant, color = color, mainSize = 21.sp, fractionSize = 11.sp)
                        if (score != null) {
                            val labelSize = when { width < 52.dp -> 7.sp; width < 56.dp -> 8.sp; else -> 9.sp }
                            val labelStyle = TextStyle(fontSize = labelSize, lineHeight = 11.sp, letterSpacing = 0.sp)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                if (score.flare in 1..10) FlareBadge(score.flare, height = labelSize * 1.8f)
                                Spacer(Modifier.weight(1f))
                                ComboLabel(score.clearKind, labelStyle, compact = true)
                                Spacer(Modifier.weight(1f))
                                if (score.rank in 0..15) RankBadge(score.rank, labelStyle)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun SongDetail(song: Song, state: AppState, matcher: CatalogMatcher, entries: Map<String, SkillEntry>, model: AppViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Jacket(song.id, song.title, model.repository.jackets, Modifier.size(60.dp))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                AutoScrollingText(versionName(song.version), color = Muted, style = MaterialTheme.typography.labelSmall)
                AutoScrollingText(song.title, color = Ink, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
                AutoScrollingText(song.artist.ifBlank { matcher.music(song)?.artist.orEmpty() }.ifBlank { "曲师未收录" },
                    color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            val favorite = song.id in state.favorites
            IconToggleButton(checked = favorite, onCheckedChange = { model.favorite(song.id) },
                modifier = Modifier.semantics { contentDescription = "收藏曲目" }) {
                Text(if (favorite) "★" else "☆", color = if (favorite) Purple else Muted, fontSize = 23.sp)
            }
        }
        song.chartsFor(state.mode).forEach { chart ->
            DetailChartRow(chart, matcher.score(chart, entries)) { model.openChart(chart) }
        }
    }
}

@Composable private fun DetailChartRow(chart: ChartRef, entry: SkillEntry?, open: () -> Unit) {
    val accent = difficultyColor(chart.difficulty)
    Surface(onClick = open, shape = MaterialTheme.shapes.small, color = accent.copy(alpha = .06f)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                AutoScrollingText(chart.difficulty.shortName, color = accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                DifficultyNumber(chart.level, chart.constant, color = accent, mainSize = 21.sp, fractionSize = 11.sp)
            }
            Column(Modifier.weight(2f)) {
                ChartScoreSummary(entry, Modifier.fillMaxWidth())
                ChartScoreMetadata(entry)
            }
        }
    }
}

@Composable internal fun ChartScoreSummary(entry: SkillEntry?, modifier: Modifier = Modifier) {
    // Reserve one line each for the score and badges, including when the chart is unplayed.
    val height = with(LocalDensity.current) { 22.sp.toDp() * 2 }
    Box(modifier.height(height), contentAlignment = Alignment.CenterEnd) {
        if (entry == null) {
            AutoScrollingText("暂无成绩", color = Muted, style = MaterialTheme.typography.bodySmall)
        } else {
            val score = entry.score
            Column(horizontalAlignment = Alignment.End) {
                Row(Modifier.scrollOverflowText("${score.score}/${score.rank}"),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AutoScrollingText("%,d".format(Locale.ROOT, score.score), color = Ink,
                        fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
                    RankBadge(score.rank, MaterialTheme.typography.labelLarge)
                }
                ScoreModifiers(entry, Modifier.scrollOverflowText("${score.clearKind}/${score.flare}/${entry.skill}"))
            }
        }
    }
}

@Composable internal fun ChartScoreMetadata(entry: SkillEntry?) {
    val style = MaterialTheme.typography.labelSmall
    val measurer = rememberTextMeasurer()
    val target = measurer.measure("IN TARGET", style)
    // Reserve the full timestamp even when this chart has no score.
    val timestamp = measurer.measure("2000-12-31 23:59", style)
    val density = LocalDensity.current
    val width = with(density) { (target.size.width + timestamp.size.width).toDp() + 4.dp }
    val line = with(density) { maxOf(target.size.height, timestamp.size.height).toDp() }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth < width
        Box(Modifier.fillMaxWidth().height(if (stacked) line * 2 else line)) {
            if (entry?.inTarget == true) {
                AutoScrollingText("IN TARGET", Modifier.align(if (stacked) Alignment.TopStart else Alignment.CenterStart),
                    color = Purple, style = style)
            }
            if (entry != null) {
                AutoScrollingText(date(entry.score.time * 1000),
                    Modifier.align(if (stacked) Alignment.BottomEnd else Alignment.CenterEnd), color = Muted, style = style)
            }
        }
    }
}

@Composable private fun ScoreScreen(state: AppState, skillPage: Boolean, matcher: CatalogMatcher, jackets: JacketRepository, login: () -> Unit, sync: () -> Unit, selectSong: (String) -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(CatalogFilter()) }
    val visible = remember(state.entries, state.mode, search, filter, state.favorites, matcher, skillPage) {
        browseScores(state.entries, state.mode, search, filter, state.favorites, matcher, skillPage)
    }
    if (state.scores == null) {
        EmptyState("连接 BJMania", "登录后同步 DDR 成绩、Flare 等级与 Skill 对象曲。") { Button(login, enabled = !state.busy) { Text("登录 BJMania") } }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { AutoScrollingText(state.scores.user.name, fontWeight = FontWeight.Bold); AutoScrollingText("同步于 ${date(state.scores.updatedAt)}", color = Muted, style = MaterialTheme.typography.labelSmall) }
                OutlinedButton(sync, enabled = !state.busy) { Text("同步") }
            }
        }
        if (skillPage) {
            item {
                SkillSummaryCard(state.mode, state.summaries.filter { it.mode == state.mode })
            }
        }
        item("filters") { ListFilters(state, search, { search = it }, filter, { filter = it }) }
        item {
            Text("${visible.size} 条成绩", color = Muted, style = MaterialTheme.typography.labelMedium)
        }
        if (visible.isEmpty()) item { EmptyState("暂无符合筛选的成绩", "可切换 SP/DP 或重新同步") }
        items(visible, key = { it.score.key }) { entry ->
            ScoreCard(entry, matcher.song(entry), matcher.chart(entry), jackets, selectSong)
        }
    }
}

@Composable private fun SkillSummaryCard(mode: PlayMode, summaries: List<SkillSummary>) {
    val total = summaries.sumOf { it.total }
    Card(colors = CardDefaults.cardColors(containerColor = Purple.copy(alpha = .1f))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                AutoScrollingText("$mode FLARE SKILL", color = Purple, fontSize = 10.sp, lineHeight = 14.sp)
                AutoScrollingText(total.toString(), color = Ink, fontSize = 30.sp, lineHeight = 33.sp, fontWeight = FontWeight.Black)
                AutoScrollingText(SkillRank.name(total), color = Purple, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.weight(1.9f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SkillSummaryColumn("类别", summaries, Modifier.weight(1.4f), Alignment.Start) { it.era.name }
                SkillSummaryColumn("总分", summaries, Modifier.weight(1.2f)) { it.total.toString() }
                SkillSummaryColumn("个数", summaries, Modifier.weight(1f)) { "${it.count}/30" }
                SkillSummaryColumn("下限", summaries, Modifier.weight(.9f)) { it.border.toString() }
            }
        }
    }
}

@Composable private fun SkillSummaryColumn(
    label: String, summaries: List<SkillSummary>, modifier: Modifier,
    alignment: Alignment.Horizontal = Alignment.End, value: (SkillSummary) -> String,
) {
    Column(modifier, horizontalAlignment = alignment, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        AutoScrollingText(label, color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
        summaries.forEach { summary ->
            AutoScrollingText(value(summary), color = Ink, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable private fun ScoreCard(entry: SkillEntry, song: Song?, chart: ChartRef?, jackets: JacketRepository, selectSong: (String) -> Unit) {
    val score = entry.score
    val music = entry.music
    val title = song?.title ?: music?.title ?: "未匹配曲目 #${score.musicId}"
    val artist = song?.artist.orEmpty().ifBlank { music?.artist.orEmpty() }
    val version = song?.let { versionName(it.version) } ?: bjmVersionName(music?.series)
    val difficulty = Difficulty.fromSlot(score.slot)
    val level = chart?.level ?: music?.level(score.slot)?.takeIf { it > 0 }
    Card(
        modifier = if (song != null) Modifier.clickable { selectSong(song.id) } else Modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Outline),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val jacketSize = with(LocalDensity.current) { 46.sp.toDp().coerceAtLeast(46.dp) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Jacket(song?.id, title, jackets, Modifier.size(jacketSize))
                Column(Modifier.weight(1f)) {
                    AutoScrollingText(listOfNotNull(version, music?.era?.name).joinToString(" · "),
                        color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
                    AutoScrollingText(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 19.sp)
                    AutoScrollingText(artist.ifBlank { "曲师未收录" }, color = Muted, fontSize = 12.sp, lineHeight = 15.sp)
                }
                val accent = difficultyColor(difficulty)
                Column(Modifier.widthIn(min = 60.dp, max = 86.dp).heightIn(min = jacketSize),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    DifficultyNumber(level, chart?.constant, color = accent, mainSize = 25.sp, fractionSize = 13.sp)
                    AutoScrollingText(difficulty.shortName, color = accent, fontSize = 10.sp, lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold)
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        AutoScrollingText("%,d".format(Locale.ROOT, score.score), color = Ink, fontSize = 18.sp,
                            lineHeight = 21.sp, fontWeight = FontWeight.Bold)
                        RankBadge(score.rank, MaterialTheme.typography.labelLarge)
                    }
                    ScoreModifiers(entry)
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (entry.inTarget) AutoScrollingText("IN TARGET", color = Purple, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall)
                    AutoScrollingText(date(score.time * 1000), color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
                }
            }
            if (chart == null) Text("尚未关联 3icecream 谱面", color = Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable private fun SettingsScreen(state: AppState, model: AppViewModel, login: () -> Unit) {
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("数据与账户", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("3icecream 曲库", fontWeight = FontWeight.Bold)
                Text("本机更新：${date(state.catalog?.updatedAt ?: 0)}\n源数据更新：${date(state.catalog?.sourceUpdatedAt ?: 0)}", color = Muted, style = MaterialTheme.typography.bodySmall)
                Text("每天自动检查曲目、等级与参考定数。Android 可能延后后台任务；打开应用会补查。", style = MaterialTheme.typography.bodySmall)
                Text("曲绘按曲目 ID 永久缓存，已下载的 ID 不会重复请求；更新曲库不会刷新曲绘。", style = MaterialTheme.typography.bodySmall)
                Button({ model.refresh() }, enabled = !state.busy) { Text("立即更新曲库") }
            }
        }
        Card {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("BJMania", fontWeight = FontWeight.Bold)
                Text(state.scores?.let { "${it.user.name} · ${it.scores.size} 条成绩\n${date(it.updatedAt)}" } ?: "尚未同步账户", color = Muted)
                Button(login, enabled = !state.busy) { Text("登录 / 恢复登录") }
                OutlinedButton(model::syncScores, enabled = !state.busy) { Text("同步成绩、Flare、Skill") }
                TextButton(model::logout, enabled = !state.busy) { Text("退出登录并清除本机成绩") }
            }
        }
        Text("关于", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("DDR Chart Viewer ${BuildConfig.VERSION_NAME}\n原生 Android 谱面浏览与无音乐播放。", color = Muted)
        Text("参考定数只是社区难度参考。Skill 使用 BJMania 的等级 / Flare 对照表与对象曲规则。成绩仅在本机缓存，退出登录会清除。", style = MaterialTheme.typography.bodySmall)
        TextButton({ uri.openUri("https://3icecream.com/difficulty_list/15") }) { Text("数据来源：3icecream") }
        TextButton({ uri.openUri("https://u.bjmania.com/panel/ddr/score") }) { Text("成绩来源：BJMania") }
        TextButton({ uri.openUri("https://github.com/HarroYuz/ddr-chart-viewer") }) { Text("GitHub · 源代码与反馈") }
        TextButton({ uri.openUri("https://github.com/HarroYuz/ddr-chart-viewer/blob/main/LICENSE") }) { Text("GNU GPL v3 · 沿用 IIDX Chart Viewer 许可") }
    }
}

@Composable fun EmptyState(title: String, subtitle: String = "", action: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (subtitle.isNotBlank()) Text(subtitle, color = Muted, style = MaterialTheme.typography.bodyMedium)
        action()
    }
}
private fun date(millis: Long): String = if (millis <= 0) "暂无" else SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(millis))
