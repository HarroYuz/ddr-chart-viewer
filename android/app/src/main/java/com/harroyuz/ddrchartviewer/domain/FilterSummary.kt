package com.harroyuz.ddrchartviewer.domain

internal fun tierLabel(value: Int) = if (value == NO_TIER) "无定数" else "." + value.toString().padStart(2, '0')
internal fun flareLabel(value: Int) = if (value == NO_SCORE) "无成绩" else ScoreLabels.flare(value)
internal fun rankLabel(value: Int) = if (value == NO_SCORE) "无成绩" else ScoreLabels.rank(value)
internal fun comboLabel(value: Int) = if (value == NO_SCORE) "无成绩" else ScoreLabels.combo(value) ?: "无 FC"

private fun versionLabels(versions: Set<Int>): List<String> = buildList {
    for (version in versions.sortedDescending()) {
        val series = catalogVersions.entries.find { version in it.value }
        if (series != null && series.value.all { it in versions }) {
            if (version == series.value.last) add(series.key.name)
        } else add(versionName(version))
    }
}

internal fun CatalogFilter.appliedSummary(query: String): String = buildList {
    if (query.isNotBlank()) add("关键词「${query.trim()}」")
    if (!searchTitles || !searchArtists) {
        val scope = when { searchTitles -> "曲名"; searchArtists -> "曲师"; else -> "未选择" }
        add("搜索范围 $scope")
    }
    if (levels.isNotEmpty()) add("难度 ${levels.sorted().joinToString("、")}")
    if (tiers.isNotEmpty()) add("定数 ${tiers.sorted().joinToString("、", transform = ::tierLabel)}")
    if (versions.isNotEmpty()) add("版本 ${versionLabels(versions).joinToString("、")}")
    if (flares.isNotEmpty()) add("FLARE ${flares.sorted().joinToString("、", transform = ::flareLabel)}")
    if (ranks.isNotEmpty()) add("评级 ${ranks.sorted().joinToString("、", transform = ::rankLabel)}")
    if (combos.isNotEmpty()) add("COMBO ${combos.sorted().joinToString("、", transform = ::comboLabel)}")
    if (favorite != FilterState.ANY) add(if (favorite == FilterState.YES) "已收藏" else "未收藏")
    if (active != FilterState.ANY) add(if (active == FilterState.YES) "稼动中" else "已删除")
    if (target != FilterState.ANY) add(if (target == FilterState.YES) "IN TARGET" else "不在分表中")
}.joinToString(" · ")
