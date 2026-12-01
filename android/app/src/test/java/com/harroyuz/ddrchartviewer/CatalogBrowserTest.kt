package com.harroyuz.ddrchartviewer

import com.harroyuz.ddrchartviewer.data.remote.icecream.IceCreamParser
import com.harroyuz.ddrchartviewer.domain.*
import org.junit.Assert.*
import org.junit.Test

class CatalogBrowserTest {
    private val first = Song("a", "Alpha", "别名", 13, false, listOf(
        ChartRef("a", 1, 11, 11.05), ChartRef("a", 3, 15, 15.0), ChartRef("a", 5, 11, 11.25)), "DJ TEST")
    private val second = Song("b", "Beta", "", 16, false, listOf(ChartRef("b", 1, 11, null)), "")
    private val third = Song("c", "Gamma", "", 17, false, listOf(ChartRef("c", 1, 11, 11.25)))
    private val songs = listOf(first, second, third)
    private val music = listOf(
        BjmMusic(1, "Alpha", "DJ Test", 1, listOf(0, 11, 0, 15)),
        BjmMusic(2, "Beta", "Guest", 2, listOf(0, 11)),
    )
    private val matcher = CatalogMatcher(songs, music)
    private fun record(id: Int, slot: Int, score: Int, skill: Int) =
        SkillEntry(BjmScore(id, slot, 5, 3, score, 0, 1), music[id - 1], skill)
    private val entries = listOf(record(1, 1, 700000, 500), record(1, 3, 990000, 510), record(2, 1, 800000, 650))
        .associateBy { it.score.key }
    private fun browse(filter: CatalogFilter = CatalogFilter(), query: String = "", order: CatalogOrder = CatalogOrder.TITLE,
                       desc: Boolean = false, mode: PlayMode = PlayMode.SP) =
        browseCatalog(songs, mode, query, filter, emptySet(), order, desc, matcher, entries)

    @Test fun previewListsAvailableDifficultiesAndResolvesScoresByModeAndSlot() {
        val song = first.copy(charts = first.charts.reversed())
        val sp = song.chartsFor(PlayMode.SP)
        val dp = song.chartsFor(PlayMode.DP)
        assertEquals(listOf(1, 3), sp.map { it.slot })
        assertEquals(listOf(5), dp.map { it.slot })
        assertTrue(second.chartsFor(PlayMode.DP).isEmpty())

        val bjm = music.first().copy(levels = listOf(0, 11, 0, 15, 0, 0, 11))
        val links = CatalogMatcher(listOf(song), listOf(bjm))
        val doubleScore = record(1, 5, 900000, 600).copy(music = bjm)
        val scores = entries + (doubleScore.score.key to doubleScore)
        assertEquals(700000, links.score(sp.first(), scores)?.score?.score)
        assertEquals(990000, links.score(sp.last(), scores)?.score?.score)
        assertEquals(doubleScore, links.score(dp.single(), scores))
        assertNull(links.score(dp.single(), entries))
    }

    @Test fun integerAndTierMustMatchTheSameChartAndMode() {
        val filter = CatalogFilter(levels = setOf(11), tiers = setOf(0))
        assertTrue(browse(filter).isEmpty())
        assertEquals(listOf("b"), browse(filter.copy(tiers = setOf(NO_TIER))).map { it.song.id })
        assertEquals(listOf(1), browse(filter.copy(tiers = setOf(5))).single().charts.map { it.slot })
        assertEquals(listOf(5), browse(filter.copy(tiers = setOf(25)), mode = PlayMode.DP).single().charts.map { it.slot })
    }

    @Test fun eraToggleCompletesPartialSelectionAndRemovesOnlyItsOwnChildren() {
        val selection = CatalogFilter(versions = setOf(13, 14)).toggleEra(Era.WHITE)
        assertEquals(setOf(13, 14, 15, 16), selection.versions)
        assertEquals(setOf(13), selection.toggleEra(Era.WHITE).versions)
        assertEquals(listOf("a", "b"), browse(selection).map { it.song.id })
        assertEquals(listOf("c"), browse(CatalogFilter().toggleEra(Era.GOLD)).map { it.song.id })
    }

    @Test fun titleIncludesAliasAndArtistFieldWorksWithoutScoreData() {
        assertEquals(listOf("a"), browse(CatalogFilter(searchArtists = false), "别名").map { it.song.id })
        assertTrue(browse(CatalogFilter(searchArtists = false), "DJ").isEmpty())
        assertTrue(browse(CatalogFilter(searchTitles = false), "Alpha").isEmpty())
        val offline = browseCatalog(songs, PlayMode.SP, "ＤＪtest", CatalogFilter(searchTitles = false), emptySet(),
            CatalogOrder.TITLE, false, CatalogMatcher(songs, emptyList()), emptyMap())
        assertEquals("DJ TEST", offline.single().artist)
        assertEquals("Guest", browse(query = "guest").single().artist)
    }

    @Test fun scoreAndFlareSortUseOnlyMatchingChartsAndKeepMissingValuesLast() {
        val filter = CatalogFilter(levels = setOf(11))
        assertEquals(listOf("a", "b", "c"), browse(filter, order = CatalogOrder.SCORE).map { it.song.id })
        assertEquals(listOf("b", "a", "c"), browse(filter, order = CatalogOrder.SCORE, desc = true).map { it.song.id })
        assertEquals(listOf("a", "b", "c"), browse(order = CatalogOrder.SCORE, desc = true).map { it.song.id })
        assertEquals(listOf(650, 510, null), browse(order = CatalogOrder.FLARE, desc = true).map { it.value })
        assertEquals(listOf(510, 650, null), browse(order = CatalogOrder.FLARE).map { it.value })
    }

    @Test fun difficultySortUsesTierAndTitleSortCanReverse() {
        val filter = CatalogFilter(levels = setOf(11))
        assertEquals(listOf("b", "a", "c"), browse(filter, order = CatalogOrder.DIFFICULTY).map { it.song.id })
        assertEquals(listOf("c", "a", "b"), browse(filter, order = CatalogOrder.DIFFICULTY, desc = true).map { it.song.id })
        assertEquals(listOf("c", "b", "a"), browse(desc = true).map { it.song.id })
    }

    @Test fun gradeComboFlareAndSkillMustBelongToOneChart() {
        val basic = record(1, 1, 850000, 500).let { it.copy(score = it.score.copy(rank = 4, flare = 3, clearKind = 7), inTarget = true) }
        val expert = record(1, 3, 990000, 510).let { it.copy(score = it.score.copy(rank = 0, flare = 9, clearKind = 9)) }
        val records = listOf(basic, expert)
        val filter = CatalogFilter(flares = setOf(3, 9), ranks = setOf(4), combos = setOf(7), target = FilterState.YES)
        fun catalog(f: CatalogFilter) = browseCatalog(songs, PlayMode.SP, "", f, emptySet(), CatalogOrder.TITLE,
            false, matcher, records.associateBy { it.score.key }).flatMap { it.charts }
        fun scores(f: CatalogFilter) = browseScores(records, PlayMode.SP, "DJ", f.copy(searchTitles = false), emptySet(), matcher, true)
        assertEquals(listOf(first.charts[0]), catalog(filter))
        assertEquals(listOf(basic), scores(filter))
        assertTrue(catalog(filter.copy(combos = setOf(9))).isEmpty())
        assertTrue(scores(filter.copy(flares = setOf(9))).isEmpty())
        assertEquals(setOf("b", "c"), catalog(CatalogFilter(ranks = setOf(NO_SCORE))).map { it.songId }.toSet())
        assertTrue(scores(CatalogFilter(combos = setOf(NO_SCORE))).isEmpty())
        assertTrue(catalog(CatalogFilter(combos = setOf(0))).isEmpty())
        assertTrue(catalog(CatalogFilter(target = FilterState.NO)).none { it == first.charts[0] })
    }

    @Test fun zeroPointFailureIsPlayedButAnExplicitNoPlayIsNot() {
        val base = record(1, 1, 0, 0)
        val unplayed = base.copy(score = base.score.copy(clearKind = 0))
        val failed = base.copy(score = base.score.copy(clearKind = 1))
        val f = CatalogFilter(ranks = setOf(NO_SCORE))
        assertNull(matcher.score(first.charts[0], mapOf(unplayed.score.key to unplayed)))
        assertTrue(f.matchesChart(11, 5, unplayed))
        assertFalse(f.matchesChart(11, 5, failed))
        assertEquals(failed, matcher.score(first.charts[0], mapOf(failed.score.key to failed)))
    }

    @Test fun statusCyclesAndDeletedSongsMatchOnBothLists() {
        assertEquals(listOf(FilterState.YES, FilterState.NO, FilterState.ANY), FilterState.entries.map { it.next() })
        val catalog = listOf(first.copy(deleted = true), second)
        val linked = CatalogMatcher(catalog, music)
        val favorites = setOf(first.id)
        fun songs(f: CatalogFilter) = browseCatalog(catalog, PlayMode.SP, "", f, favorites, CatalogOrder.TITLE, false, linked, entries)
        fun scores(f: CatalogFilter) = browseScores(entries.values.toList(), PlayMode.SP, "", f, favorites, linked, false)
        val all = CatalogFilter()
        assertEquals(2, songs(all).size)
        assertEquals(3, scores(all).size)
        val deletedFavorite = all.copy(active = FilterState.NO, favorite = FilterState.YES)
        assertEquals(first.id, songs(deletedFavorite).single().song.id)
        assertEquals(setOf(1), scores(deletedFavorite).map { it.score.musicId }.toSet())
        val activeOther = all.copy(active = FilterState.YES, favorite = FilterState.NO)
        assertEquals(second.id, songs(activeOther).single().song.id)
        assertEquals(2, scores(activeOther).single().score.musicId)
    }

    @Test fun unlinkedScoresKeepBjmaniaMetadataAndUnknownAvailability() {
        val entry = record(2, 1, 800000, 650).let { it.copy(music = it.music!!.copy(series = 21)) }
        val emptyCatalog = CatalogMatcher(emptyList(), music)
        val f = CatalogFilter(searchTitles = false, versions = setOf(20), levels = setOf(11), tiers = setOf(NO_TIER))
        fun scores(filter: CatalogFilter) = browseScores(listOf(entry), PlayMode.SP, "Ｇｕｅｓｔ", filter, emptySet(), emptyCatalog, false)
        assertEquals(listOf(entry), scores(f))
        assertTrue(scores(f.copy(active = FilterState.NO)).isEmpty())
        assertTrue(scores(f.copy(active = FilterState.YES)).isEmpty())
        assertTrue(scores(f.copy(searchArtists = false)).isEmpty())
    }

    @Test fun unlinkedScoreVersionsUseBjmaniaSeriesIds() {
        assertEquals("DDR 2014", bjmVersionName(15))
        assertEquals("未知版本", bjmVersionName(16))
        assertEquals("A", bjmVersionName(17))
        assertEquals("WORLD", bjmVersionName(21))
        assertEquals("未知版本", bjmVersionName(null))
    }

    @Test fun collapsedSummaryTracksEveryAppliedFilterAndCompactsOnlyCompleteSeries() {
        assertEquals("", CatalogFilter().appliedSummary("  "))
        val filter = CatalogFilter(levels = setOf(14, 12), tiers = setOf(5), versions = (17..20).toSet() + 13,
            searchTitles = false, flares = setOf(9), ranks = setOf(1), combos = setOf(8),
            favorite = FilterState.NO, active = FilterState.YES, target = FilterState.YES)
        assertEquals("关键词「TAG」 · 搜索范围 曲师 · 难度 12、14 · 定数 .05 · 版本 GOLD、X3 · FLARE IX · 评级 AA+ · COMBO GFC · 未收藏 · 稼动中 · IN TARGET",
            filter.appliedSummary(" TAG "))
        assertEquals("版本 WORLD、A3", CatalogFilter(versions = setOf(19, 20)).appliedSummary(""))
    }

    @Test fun detailArtistUsesSongCreditAndDecodesEntities() {
        assertEquals("A & B", IceCreamParser.songArtist("<span class='sp-artist'>A &amp; B</span>"))
        assertEquals("", IceCreamParser.songArtist("<title>song</title>"))
    }
}
