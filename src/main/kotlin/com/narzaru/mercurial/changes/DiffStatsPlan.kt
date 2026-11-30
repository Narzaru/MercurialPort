package com.narzaru.mercurial.changes

import com.narzaru.mercurial.hg.HgPaths
import com.narzaru.mercurial.model.HgContentStat
import com.narzaru.mercurial.model.HgDiffStat
import com.narzaru.mercurial.model.HgFileItem
import com.narzaru.mercurial.model.HgFileStatus

data class DiffRange(val base: String, val head: String)

object DiffStatsPlan {

    const val MAX_DIFF_PATHS = 200

    const val IGNORE_EOL_FLAG = "--ignore-space-at-eol"

    const val NO_DIFF_HASH = "none"

    fun applyStats(
        files: List<HgFileItem>,
        stats: Map<DiffRange, Map<String, HgDiffStat>?>,
        targetRev: String,
        contentStats: Map<String, HgContentStat> = emptyMap()
    ): List<HgFileItem> = files.map { counted(it, stats, targetRev, contentStats) }

    fun applyStatsToKeys(
        files: List<HgFileItem>,
        stats: Map<DiffRange, Map<String, HgDiffStat>?>,
        targetRev: String,
        keys: Set<String>,
        contentStats: Map<String, HgContentStat> = emptyMap()
    ): List<HgFileItem> = files.map { item ->
        if (HgPaths.key(item.path) in keys) counted(item, stats, targetRev, contentStats) else item
    }

    fun diffHashes(
        files: List<HgFileItem>,
        stats: Map<DiffRange, Map<String, HgDiffStat>?>,
        targetRev: String,
        contentStats: Map<String, HgContentStat> = emptyMap()
    ): Map<String, String> {
        val hashes = HashMap<String, String>()
        for (item in files) {
            val key = HgPaths.key(item.path)
            if (isHashedByContent(item)) {
                contentStats[key]?.let { hashes[key] = it.hash }
                continue
            }
            val byPath = stats[rangeOf(item, targetRev)] ?: continue
            hashes[key] = statOf(item, byPath)?.hash?.ifEmpty { null } ?: NO_DIFF_HASH
        }
        return hashes
    }

    fun isHashedByContent(item: HgFileItem): Boolean =
        item.status == HgFileStatus.UNTRACKED && item.headRev.isEmpty()

    fun contentHashedPaths(files: List<HgFileItem>): List<String> =
        files.filter { isHashedByContent(it) }.map { it.path }

    fun contentStats(paths: List<String>, statOf: (String) -> HgContentStat?): Map<String, HgContentStat> {
        val stats = HashMap<String, HgContentStat>()
        for (path in paths) statOf(path)?.let { stats[HgPaths.key(path)] = it }
        return stats
    }

    private fun statOf(item: HgFileItem, byPath: Map<String, HgDiffStat>): HgDiffStat? =
        item.names.firstNotNullOfOrNull { byPath[HgPaths.normalize(it)] }

    private fun counted(
        item: HgFileItem,
        stats: Map<DiffRange, Map<String, HgDiffStat>?>,
        targetRev: String,
        contentStats: Map<String, HgContentStat>
    ): HgFileItem {
        if (isHashedByContent(item)) return countedByContent(item, contentStats[HgPaths.key(item.path)])
        val range = rangeOf(item, targetRev)
        if (range in stats && stats[range] == null) return item
        val stat = statOf(item, stats[range].orEmpty())
        val unchanged = statusOf(item) == HgFileStatus.MODIFIED && stat == null
        return item.copy(
            status = if (unchanged) HgFileStatus.UNCHANGED else statusOf(item),
            isUnchanged = unchanged,
            added = stat?.added ?: 0,
            removed = stat?.removed ?: 0,
            isCountedFromContent = false
        )
    }

    private fun countedByContent(item: HgFileItem, stat: HgContentStat?): HgFileItem {
        val lines = stat?.lines
        return item.copy(added = lines ?: 0, removed = 0, isCountedFromContent = lines != null)
    }

    private fun statusOf(item: HgFileItem): HgFileStatus =
        if (item.isUnchanged) HgFileStatus.MODIFIED else item.status

    fun rangeOf(item: HgFileItem, targetRev: String): DiffRange =
        DiffRange(item.baseRev.ifEmpty { targetRev }, item.headRev)

    fun pathsByRange(
        ranges: List<DiffRange>,
        files: List<HgFileItem>,
        targetRev: String
    ): Map<DiffRange, List<String>> {
        if (files.size > MAX_DIFF_PATHS) return emptyMap()
        val byRange = HashMap<DiffRange, MutableList<String>>()
        for (item in files) {
            val range = rangeOf(item, targetRev)
            if (range !in ranges) continue
            byRange.getOrPut(range) { ArrayList() }.addAll(item.names)
        }
        return byRange
    }

    fun arguments(range: DiffRange, paths: List<String>, ignoreEolChanges: Boolean): List<String> {
        val args = arrayListOf("diff", "--git", "--rev", range.base)
        if (range.head.isNotEmpty()) {
            args.add("--rev")
            args.add(range.head)
        }
        if (ignoreEolChanges) args.add(IGNORE_EOL_FLAG)
        paths.mapTo(args) { "path:$it" }
        return args
    }
}
