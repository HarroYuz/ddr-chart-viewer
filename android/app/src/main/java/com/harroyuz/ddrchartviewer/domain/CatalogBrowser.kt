package com.harroyuz.ddrchartviewer.domain

import java.io.Serializable
import kotlin.math.roundToInt

internal enum class CatalogOrder(val label: String) {
    TITLE("标题"), DIFFICULTY("难度"), SCORE("成绩"), FLARE("Flare 分")
}

internal val catalogVersions = mapOf(
    Era.CLASSIC to (1..13), Era.WHITE to (14..16), Era.GOLD to (17..20),
)
private val versionNames = listOf("未知版本", "DDR", "2ndMIX", "3rdMIX", "4thMIX", "5thMIX", "DDRMAX", "DDRMAX2",
    "EXTREME", "SuperNOVA", "SuperNOVA2", "X", "X2", "X3", "DDR 2013", "DDR 2014", "A", "A20", "A20 PLUS", "A3", "WORLD")

internal fun versionName(version: Int) = versionNames.getOrElse(version) { "版本 $version" }
// BJMania skips series 16. From DDR A onward its IDs are one above the catalog IDs.
internal fun bjmCatalogVersion(series: Int?) = when (val id = series ?: 0) {
    in 1..15 -> id
    in 17..21 -> id - 1
    else -> 0
}
internal fun bjmVersionName(series: Int?) = versionName(bjmCatalogVersion(series))
internal const val NO_SCORE = -2
internal const val NO_TIER = -1

internal fun ChartRef.tier(): Int = constant?.let { ((it - level) * 100).roundToInt().coerceIn(0, 99) } ?: NO_TIER
internal fun Set<Int>.toggle(value: Int): Set<Int> = if (value in this) this - value else this + value

internal enum class FilterState {
    ANY, YES, NO;
    fun next() = entries[(ordinal + 1) % entries.size]
    fun matches(value: Boolean?) = this == ANY || value == (this == YES)
}

internal data class CatalogFilter(
    val levels: Set<Int> = emptySet(),
    val tiers: Set<Int> = emptySet(),
    val versions: Set<Int> = emptySet(),
    val searchTitles: Boolean = true,
    val searchArtists: Boolean = true,
    val flares: Set<Int> = emptySet(),
    val ranks: Set<Int> = emptySet(),
    val combos: Set<Int> = emptySet(),
    val favorite: FilterState = FilterState.ANY,
    val active: FilterState = FilterState.ANY,
    val target: FilterState = FilterState.ANY,
) : Serializable {
    fun matchesSong(keyword: String, title: String, aliases: String, artist: String, version: Int, isFavorite: Boolean, isActive: Boolean?): Boolean {
        if (!favorite.matches(isFavorite) || !active.matches(isActive) || versions.isNotEmpty() && version !in versions) return false
        return keyword.isEmpty() ||
            searchTitles && (CatalogMatcher.normalize(title).contains(keyword) || CatalogMatcher.normalize(aliases).contains(keyword)) ||
            searchArtists && CatalogMatcher.normalize(artist).contains(keyword)
    }

    fun matchesChart(level: Int?, tier: Int, entry: SkillEntry?): Boolean {
        val score = entry?.score?.takeIf { it.hasResult }
        val combo = score?.let { if (it.clearKind in 7..10) it.clearKind else 0 } ?: NO_SCORE
        return (levels.isEmpty() || level in levels) && (tiers.isEmpty() || tier in tiers) &&
            (flares.isEmpty() || (score?.flare ?: NO_SCORE) in flares) &&
            (ranks.isEmpty() || (score?.rank ?: NO_SCORE) in ranks) &&
            (combos.isEmpty() || combo in combos) && target.matches(entry?.inTarget == true)
    }

    fun toggleEra(era: Era): CatalogFilter {
        val children = catalogVersions.getValue(era).toSet()
        return copy(versions = if (versions.containsAll(children)) versions - children else versions + children)
    }
}

internal data class CatalogRow(val song: Song, val artist: String, val charts: List<ChartRef>, val value: Int?) {
    val normalizedTitle = CatalogMatcher.normalize(song.title)
}

internal fun browseCatalog(
    songs: List<Song>, mode: PlayMode, query: String, filter: CatalogFilter, favorites: Set<String>,
    order: CatalogOrder, descending: Boolean, matcher: CatalogMatcher, entries: Map<String, SkillEntry>,
): List<CatalogRow> {
    val keyword = CatalogMatcher.normalize(query.trim())
    val rows = songs.mapNotNull { song ->
        val artist = song.artist.ifBlank { matcher.music(song)?.artist.orEmpty() }
        if (!filter.matchesSong(keyword, song.title, song.aliases, artist, song.version, song.id in favorites, !song.deleted)) return@mapNotNull null
        val charts = song.charts.filter { chart ->
            chart.mode == mode && filter.matchesChart(chart.level, chart.tier(), matcher.score(chart, entries))
        }
        if (charts.isEmpty()) return@mapNotNull null
        val value = when (order) {
            CatalogOrder.TITLE -> null
            CatalogOrder.DIFFICULTY -> charts.maxOf { it.level * 100 + it.tier().coerceAtLeast(0) }
            CatalogOrder.SCORE -> charts.mapNotNull { matcher.score(it, entries)?.score?.score }.maxOrNull()
            CatalogOrder.FLARE -> charts.mapNotNull { matcher.score(it, entries)?.skill }.maxOrNull()
        }
        CatalogRow(song, artist, charts, value)
    }
    val byTitle = compareBy<CatalogRow> { it.normalizedTitle }.thenBy { it.song.id }
    if (order == CatalogOrder.TITLE) return rows.sortedWith(if (descending) byTitle.reversed() else byTitle)
    val byValue = if (descending) compareByDescending<CatalogRow> { it.value } else compareBy { it.value }
    return rows.sortedWith(compareBy<CatalogRow> { it.value == null }.then(byValue).then(byTitle))
}

internal fun browseScores(
    entries: List<SkillEntry>, mode: PlayMode, query: String, filter: CatalogFilter,
    favorites: Set<String>, matcher: CatalogMatcher, skillPage: Boolean,
): List<SkillEntry> {
    val keyword = CatalogMatcher.normalize(query.trim())
    val visible = entries.filter { entry ->
        if (entry.score.mode != mode) return@filter false
        val song = matcher.song(entry)
        val music = entry.music
        val title = song?.title ?: music?.title ?: "#${entry.score.musicId}"
        val artist = song?.artist.orEmpty().ifBlank { music?.artist.orEmpty() }
        val version = song?.version ?: bjmCatalogVersion(music?.series)
        filter.matchesSong(keyword, title, song?.aliases.orEmpty(), artist, version, song?.id in favorites, song?.deleted?.not()) &&
            filter.matchesChart(music?.level(entry.score.slot), matcher.chart(entry)?.tier() ?: NO_TIER, entry)
    }
    return if (skillPage) visible else visible.sortedByDescending { it.score.time }
}
