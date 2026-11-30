package com.narzaru.mercurial.changes

import com.narzaru.mercurial.model.HgContentStat
import com.narzaru.mercurial.model.HgDiffStat
import com.narzaru.mercurial.model.HgFileItem
import com.narzaru.mercurial.model.HgFileStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiffStatsPlanTest {

    private fun item(path: String, base: String = "", head: String = "", copiedFrom: String = "") =
        HgFileItem(status = HgFileStatus.MODIFIED, path = path, copiedFrom = copiedFrom, baseRev = base, headRev = head)

    @Test
    fun `a file without its own revisions falls back to the target revision`() {
        assertEquals(DiffRange("42", ""), DiffStatsPlan.rangeOf(item("a.kt"), "42"))
    }

    @Test
    fun `a file carries its own range`() {
        assertEquals(DiffRange("7", "9"), DiffStatsPlan.rangeOf(item("a.kt", "7", "9"), "42"))
    }

    @Test
    fun `no files means no paths`() {
        assertTrue(DiffStatsPlan.pathsByRange(listOf(DiffRange("42", "")), emptyList(), "42").isEmpty())
    }

    @Test
    fun `files of one range are grouped together`() {
        val range = DiffRange("42", "")
        val files = listOf(item("a.kt"), item("b.kt"))

        assertEquals(
            mapOf(range to listOf("a.kt", "b.kt")),
            DiffStatsPlan.pathsByRange(listOf(range), files, "42")
        )
    }

    @Test
    fun `files of different ranges are grouped apart`() {
        val first = DiffRange("7", "9")
        val second = DiffRange("9", "11")
        val files = listOf(item("a.kt", "7", "9"), item("b.kt", "9", "11"))

        assertEquals(
            mapOf(first to listOf("a.kt"), second to listOf("b.kt")),
            DiffStatsPlan.pathsByRange(listOf(first, second), files, "42")
        )
    }

    @Test
    fun `a range that was not asked for is skipped`() {
        val known = DiffRange("7", "9")
        val files = listOf(item("a.kt", "7", "9"), item("b.kt", "9", "11"))

        assertEquals(
            mapOf(known to listOf("a.kt")),
            DiffStatsPlan.pathsByRange(listOf(known), files, "42")
        )
    }

    @Test
    fun `a renamed file brings its source path along`() {
        val range = DiffRange("42", "")
        val files = listOf(item("b.kt", copiedFrom = "a.kt"))

        assertEquals(
            mapOf(range to listOf("b.kt", "a.kt")),
            DiffStatsPlan.pathsByRange(listOf(range), files, "42")
        )
    }

    @Test
    fun `too many files drop the path filter altogether`() {
        val range = DiffRange("42", "")
        val files = (1..DiffStatsPlan.MAX_DIFF_PATHS + 1).map { item("file$it.kt") }

        assertTrue(DiffStatsPlan.pathsByRange(listOf(range), files, "42").isEmpty())
    }

    @Test
    fun `files right at the limit keep the path filter`() {
        val range = DiffRange("42", "")
        val files = (1..DiffStatsPlan.MAX_DIFF_PATHS).map { item("file$it.kt") }

        assertEquals(
            DiffStatsPlan.MAX_DIFF_PATHS,
            DiffStatsPlan.pathsByRange(listOf(range), files, "42")[range]?.size
        )
    }

    @Test
    fun `an open range is diffed against the working copy`() {
        assertEquals(
            listOf("diff", "--git", "--rev", "42", "path:a.kt"),
            DiffStatsPlan.arguments(DiffRange("42", ""), listOf("a.kt"), false)
        )
    }

    @Test
    fun `a closed range passes both revisions`() {
        assertEquals(
            listOf("diff", "--git", "--rev", "7", "--rev", "9"),
            DiffStatsPlan.arguments(DiffRange("7", "9"), emptyList(), false)
        )
    }

    @Test
    fun `end of line changes can be ignored`() {
        assertEquals(
            listOf("diff", "--git", "--rev", "42", DiffStatsPlan.IGNORE_EOL_FLAG, "path:a.kt"),
            DiffStatsPlan.arguments(DiffRange("42", ""), listOf("a.kt"), true)
        )
    }

    @Test
    fun `counted lines land on the file`() {
        val stats = mapOf(DiffRange("42", "") to mapOf("a.kt" to HgDiffStat(3, 1)))
        val counted = DiffStatsPlan.applyStats(listOf(item("a.kt")), stats, "42").single()
        assertEquals(3, counted.added)
        assertEquals(1, counted.removed)
        assertFalse(counted.isUnchanged)
        assertEquals("M", counted.status.letter)
    }

    @Test
    fun `a modified file without stats becomes unchanged`() {
        val counted = DiffStatsPlan.applyStats(listOf(item("a.kt")), emptyMap(), "42").single()
        assertTrue(counted.isUnchanged)
        assertEquals(HgFileStatus.UNCHANGED, counted.status)
        assertEquals(0, counted.added)
        assertEquals(0, counted.removed)
    }

    @Test
    fun `an added file without stats keeps its status`() {
        val added = HgFileItem(status = HgFileStatus.ADDED, path = "a.kt")
        val counted = DiffStatsPlan.applyStats(listOf(added), emptyMap(), "42").single()
        assertFalse(counted.isUnchanged)
        assertEquals("A", counted.status.letter)
    }

    @Test
    fun `a renamed file is counted under the path it came from`() {
        val stats = mapOf(DiffRange("42", "") to mapOf("old.kt" to HgDiffStat(5, 2)))
        val renamed = item("new.kt", copiedFrom = "old.kt")
        val counted = DiffStatsPlan.applyStats(listOf(renamed), stats, "42").single()
        assertEquals(5, counted.added)
        assertEquals(2, counted.removed)
        assertFalse(counted.isUnchanged)
    }

    @Test
    fun `stats of another range are not applied`() {
        val stats = mapOf(DiffRange("7", "9") to mapOf("a.kt" to HgDiffStat(5, 2)))
        val counted = DiffStatsPlan.applyStats(listOf(item("a.kt")), stats, "42").single()
        assertEquals(0, counted.added)
        assertTrue(counted.isUnchanged)
    }

    @Test
    fun `a file of a range whose diff failed stays as it was`() {
        val files = listOf(
            item("a.kt").copy(added = 3, removed = 1),
            item("b.kt", "7", "9")
        )
        val stats = mapOf(
            DiffRange("42", "") to null,
            DiffRange("7", "9") to emptyMap<String, HgDiffStat>()
        )

        val counted = DiffStatsPlan.applyStats(files, stats, "42")

        assertEquals(files[0], counted[0])
        assertTrue(counted[1].isUnchanged)
    }

    @Test
    fun `a file counted alone after a failed diff stays as it was`() {
        val files = listOf(item("a.kt").copy(added = 3, removed = 1))

        val counted = DiffStatsPlan.applyStatsToKeys(files, mapOf(DiffRange("42", "") to null), "42", setOf("a.kt"))

        assertEquals(files, counted)
    }

    @Test
    fun `a file of a range whose diff failed gets no hash`() {
        val stats = mapOf(
            DiffRange("42", "") to null,
            DiffRange("7", "9") to mapOf("b.kt" to HgDiffStat(1, 0, "h1"))
        )

        val hashes = DiffStatsPlan.diffHashes(listOf(item("a.kt"), item("b.kt", "7", "9")), stats, "42")

        assertEquals(mapOf("b.kt" to "h1"), hashes)
    }

    @Test
    fun `counting one file leaves the others as they were`() {
        val files = listOf(
            item("a.kt").copy(added = 1, removed = 1),
            item("b.kt").copy(added = 7, removed = 7)
        )
        val stats = mapOf(DiffRange("42", "") to mapOf("a.kt" to HgDiffStat(3, 0)))

        val counted = DiffStatsPlan.applyStatsToKeys(files, stats, "42", setOf("a.kt"))

        assertEquals(listOf(3, 7), counted.map { it.added })
        assertEquals(listOf(0, 7), counted.map { it.removed })
    }

    @Test
    fun `a file edited back to its base becomes unchanged`() {
        val files = listOf(item("a.kt").copy(added = 3, removed = 1))

        val counted = DiffStatsPlan.applyStatsToKeys(files, emptyMap(), "42", setOf("a.kt")).single()

        assertTrue(counted.isUnchanged)
        assertEquals(HgFileStatus.UNCHANGED, counted.status)
        assertEquals(0, counted.added)
    }

    @Test
    fun `an unchanged file edited again is modified once more`() {
        val files = listOf(
            item("a.kt").copy(status = HgFileStatus.UNCHANGED, isUnchanged = true)
        )
        val stats = mapOf(DiffRange("42", "") to mapOf("a.kt" to HgDiffStat(2, 1)))

        val counted = DiffStatsPlan.applyStatsToKeys(files, stats, "42", setOf("a.kt")).single()

        assertFalse(counted.isUnchanged)
        assertEquals("M", counted.status.letter)
        assertEquals(2, counted.added)
    }

    @Test
    fun `an added file counted alone never turns unchanged`() {
        val files = listOf(HgFileItem(status = HgFileStatus.ADDED, path = "a.kt", added = 4))

        val counted = DiffStatsPlan.applyStatsToKeys(files, emptyMap(), "42", setOf("a.kt")).single()

        assertFalse(counted.isUnchanged)
        assertEquals("A", counted.status.letter)
        assertEquals(0, counted.added)
    }

    @Test
    fun `a renamed file counted alone keeps its source path`() {
        val files = listOf(item("new.kt", copiedFrom = "old.kt"))
        val stats = mapOf(DiffRange("42", "") to mapOf("old.kt" to HgDiffStat(5, 2)))

        val counted = DiffStatsPlan.applyStatsToKeys(files, stats, "42", setOf("new.kt")).single()

        assertEquals(5, counted.added)
        assertEquals(2, counted.removed)
        assertFalse(counted.isUnchanged)
    }

    @Test
    fun `a key that matches nothing changes nothing`() {
        val files = listOf(item("a.kt").copy(added = 1))

        assertEquals(files, DiffStatsPlan.applyStatsToKeys(files, emptyMap(), "42", setOf("b.kt")))
    }

    @Test
    fun `a diff hash is keyed by the file's own path`() {
        val stats = mapOf(DiffRange("42", "") to mapOf("Src/A.kt" to HgDiffStat(1, 0, "h1")))

        val hashes = DiffStatsPlan.diffHashes(listOf(item("Src\\A.kt")), stats, "42")

        assertEquals(mapOf("src/a.kt" to "h1"), hashes)
    }

    @Test
    fun `a renamed file takes the hash found under its source`() {
        val stats = mapOf(DiffRange("42", "") to mapOf("old.kt" to HgDiffStat(5, 2, "h1")))

        val hashes = DiffStatsPlan.diffHashes(listOf(item("new.kt", copiedFrom = "old.kt")), stats, "42")

        assertEquals(mapOf("new.kt" to "h1"), hashes)
    }

    @Test
    fun `a counted file missing from the diff has the empty diff hash`() {
        val stats = mapOf(DiffRange("42", "") to emptyMap<String, HgDiffStat>())

        val hashes = DiffStatsPlan.diffHashes(listOf(item("a.kt")), stats, "42")

        assertEquals(mapOf("a.kt" to DiffStatsPlan.NO_DIFF_HASH), hashes)
    }

    @Test
    fun `a file of an uncounted range gets no hash`() {
        val stats = mapOf(DiffRange("7", "9") to mapOf("a.kt" to HgDiffStat(1, 0, "h1")))

        assertTrue(DiffStatsPlan.diffHashes(listOf(item("a.kt")), stats, "42").isEmpty())
    }

    private fun untracked(path: String, head: String = "") = HgFileItem(status = HgFileStatus.UNTRACKED, path = path, headRev = head)

    @Test
    fun `only an untracked file of the working copy is hashed by content`() {
        assertTrue(DiffStatsPlan.isHashedByContent(untracked("a.kt")))
        assertFalse(DiffStatsPlan.isHashedByContent(untracked("a.kt", head = "9")))
        for (status in HgFileStatus.entries - HgFileStatus.UNTRACKED) {
            assertFalse(status.letter, DiffStatsPlan.isHashedByContent(HgFileItem(status = status, path = "a.kt")))
        }
    }

    @Test
    fun `content hashed paths are the untracked ones`() {
        val files = listOf(item("a.kt"), untracked("b.kt"), HgFileItem(status = HgFileStatus.ADDED, path = "c.kt"), untracked("d.kt"))

        assertEquals(listOf("b.kt", "d.kt"), DiffStatsPlan.contentHashedPaths(files))
    }

    @Test
    fun `content stats are keyed like diff hashes and skip unreadable files`() {
        val stats = DiffStatsPlan.contentStats(listOf("Src\\B.kt", "gone.kt")) { path ->
            if (path == "gone.kt") null else HgContentStat("c:$path", 2)
        }

        assertEquals(mapOf("src/b.kt" to HgContentStat("c:Src\\B.kt", 2)), stats)
    }

    @Test
    fun `an untracked file takes its content hash instead of the empty diff hash`() {
        val stats = mapOf(DiffRange("42", "") to mapOf("a.kt" to HgDiffStat(1, 0, "h1")))

        val hashes = DiffStatsPlan.diffHashes(
            listOf(item("a.kt"), untracked("b.kt")), stats, "42", mapOf("b.kt" to HgContentStat("c:1", 4))
        )

        assertEquals(mapOf("a.kt" to "h1", "b.kt" to "c:1"), hashes)
    }

    @Test
    fun `a binary untracked file is still hashed by content`() {
        val hashes = DiffStatsPlan.diffHashes(
            listOf(untracked("logo.png")), emptyMap(), "42", mapOf("logo.png" to HgContentStat("c:1", null))
        )

        assertEquals(mapOf("logo.png" to "c:1"), hashes)
    }

    @Test
    fun `an untracked file shows its lines as added and is marked as counted from content`() {
        val stats = mapOf(DiffRange("42", "") to mapOf("a.kt" to HgDiffStat(3, 1)))

        val counted = DiffStatsPlan.applyStats(
            listOf(item("a.kt"), untracked("b.kt")), stats, "42", mapOf("b.kt" to HgContentStat("c:1", 12))
        )

        assertEquals(listOf(3, 12), counted.map { it.added })
        assertEquals(listOf(1, 0), counted.map { it.removed })
        assertEquals(listOf(false, true), counted.map { it.isCountedFromContent })
        assertEquals(HgFileStatus.UNTRACKED, counted[1].status)
        assertFalse(counted[1].isUnchanged)
    }

    @Test
    fun `an empty untracked file counts no lines but is still counted from content`() {
        val counted = DiffStatsPlan.applyStats(
            listOf(untracked("empty.txt")), emptyMap(), "42", mapOf("empty.txt" to HgContentStat("c:1", 0))
        ).single()

        assertEquals(0, counted.added)
        assertTrue(counted.isCountedFromContent)
    }

    @Test
    fun `a binary untracked file shows no count`() {
        val files = listOf(untracked("logo.png").copy(added = 5, isCountedFromContent = true))

        val counted = DiffStatsPlan.applyStats(
            files, emptyMap(), "42", mapOf("logo.png" to HgContentStat("c:1", null))
        ).single()

        assertEquals(0, counted.added)
        assertFalse(counted.isCountedFromContent)
    }

    @Test
    fun `an untracked file that could not be read shows no count`() {
        val files = listOf(untracked("gone.txt").copy(added = 5, isCountedFromContent = true))

        val counted = DiffStatsPlan.applyStats(files, emptyMap(), "42").single()

        assertEquals(0, counted.added)
        assertFalse(counted.isCountedFromContent)
    }

    @Test
    fun `an untracked file is counted from content even when the diff failed`() {
        val counted = DiffStatsPlan.applyStats(
            listOf(untracked("b.kt")), mapOf(DiffRange("42", "") to null), "42", mapOf("b.kt" to HgContentStat("c:1", 3))
        ).single()

        assertEquals(3, counted.added)
        assertTrue(counted.isCountedFromContent)
    }

    @Test
    fun `an untracked file of a committed range is not counted from content`() {
        val stats = mapOf(DiffRange("7", "9") to mapOf("b.kt" to HgDiffStat(2, 0)))

        val counted = DiffStatsPlan.applyStats(
            listOf(untracked("b.kt", head = "9").copy(baseRev = "7")), stats, "42", mapOf("b.kt" to HgContentStat("c:1", 30))
        ).single()

        assertEquals(2, counted.added)
        assertFalse(counted.isCountedFromContent)
    }

    @Test
    fun `an untracked file recounted alone takes its new line count`() {
        val files = listOf(
            item("a.kt").copy(added = 1, removed = 1),
            untracked("Src\\B.kt").copy(added = 4, isCountedFromContent = true)
        )

        val counted = DiffStatsPlan.applyStatsToKeys(
            files, emptyMap(), "42", setOf("src/b.kt"), mapOf("src/b.kt" to HgContentStat("c:2", 9))
        )

        assertEquals(files[0], counted[0])
        assertEquals(9, counted[1].added)
        assertTrue(counted[1].isCountedFromContent)
    }

    @Test
    fun `an untracked file without a content hash keeps whatever was known`() {
        val stats = mapOf(DiffRange("42", "") to emptyMap<String, HgDiffStat>())

        assertTrue(DiffStatsPlan.diffHashes(listOf(untracked("b.kt")), stats, "42").isEmpty())
    }

    @Test
    fun `an untracked file is hashed by content even when the diff failed`() {
        val hashes = DiffStatsPlan.diffHashes(
            listOf(item("a.kt"), untracked("b.kt")), emptyMap(), "42", mapOf("b.kt" to HgContentStat("c:1", 1))
        )

        assertEquals(mapOf("b.kt" to "c:1"), hashes)
    }

    @Test
    fun `windows separators match the reported path`() {
        val stats = mapOf(DiffRange("42", "") to mapOf("src/a.kt" to HgDiffStat(1, 0)))
        val counted = DiffStatsPlan.applyStats(listOf(item("src\\a.kt")), stats, "42").single()
        assertEquals(1, counted.added)
    }
}
