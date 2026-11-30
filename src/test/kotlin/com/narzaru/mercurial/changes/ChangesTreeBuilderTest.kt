package com.narzaru.mercurial.changes

import com.narzaru.mercurial.model.HgChangeRow
import com.narzaru.mercurial.model.HgFileItem
import com.narzaru.mercurial.model.HgFileStatus
import com.narzaru.mercurial.model.HgTodoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.swing.tree.DefaultMutableTreeNode

class ChangesTreeBuilderTest {

    private fun file(path: String, added: Int = 0, removed: Int = 0) =
        HgFileItem(status = HgFileStatus.MODIFIED, path = path, added = added, removed = removed)

    private fun todo(path: String, line: Int, text: String = "fix") =
        HgTodoItem(file(path), lineNumber = line, text = text)

    private fun build(items: List<HgChangeRow>, reviewed: Set<String> = emptySet()) =
        ChangesTreeBuilder.build(items) { it.path in reviewed }

    private val DefaultMutableTreeNode.children: List<DefaultMutableTreeNode>
        get() = (0 until childCount).map { getChildAt(it) as DefaultMutableTreeNode }

    private val DefaultMutableTreeNode.dir: DirNode get() = userObject as DirNode

    private fun render(node: DefaultMutableTreeNode, depth: Int = 0): String = buildString {
        for (child in node.children) {
            append("  ".repeat(depth))
            when (val payload = child.userObject) {
                is DirNode -> append(payload.name).append("/\n")
                is FileNode -> append(payload.item.name).append('\n')
            }
            append(render(child, depth + 1))
        }
    }

    @Test
    fun `files are laid out by directory`() {
        val root = build(listOf(file("src/a.kt"), file("src/b.kt")))

        assertEquals("src/\n  a.kt\n  b.kt\n", render(root))
    }

    @Test
    fun `a chain of single child directories is collapsed`() {
        val root = build(listOf(file("Cad.Toolware.Tests/RayTracing/a.kt")))

        assertEquals("Cad.Toolware.Tests/RayTracing/\n  a.kt\n", render(root))
    }

    @Test
    fun `a chain is not collapsed where it branches`() {
        val root = build(listOf(file("a/b/one.kt"), file("a/c/two.kt")))

        assertEquals("a/\n  b/\n    one.kt\n  c/\n    two.kt\n", render(root))
    }

    @Test
    fun `directories come before files`() {
        val root = build(listOf(file("zzz/deep.kt"), file("aaa.kt")))

        assertEquals("zzz/\n  deep.kt\naaa.kt\n", render(root))
    }

    @Test
    fun `files of one directory are sorted alphabetically ignoring case`() {
        val root = build(listOf(file("src/B.kt"), file("src/a.kt"), file("src/C.kt")))

        assertEquals(listOf("a.kt", "B.kt", "C.kt"), root.children.single().children.map { it.toString() })
    }

    @Test
    fun `backslashes in a path give the same structure`() {
        val root = build(listOf(file("src\\sub\\a.kt")))

        assertEquals("src/sub/\n  a.kt\n", render(root))
    }

    @Test
    fun `a directory sums up the added and removed lines of its subtree`() {
        val root = build(
            listOf(
                file("a/x/one.kt", added = 3, removed = 1),
                file("a/y/two.kt", added = 4, removed = 2)
            )
        )

        val a = root.children.single().dir
        assertEquals(2, a.fileCount)
        assertEquals(7, a.added)
        assertEquals(3, a.removed)
    }

    @Test
    fun `a directory sums up untracked lines along with the diff and tells them apart`() {
        val untracked = HgFileItem(status = HgFileStatus.UNTRACKED, path = "a/y/new.txt", added = 5, isCountedFromContent = true)
        val root = build(listOf(file("a/x/one.kt", added = 3, removed = 1), untracked))

        val a = root.children.single().dir
        assertEquals(8, a.added)
        assertEquals(5, a.contentAdded)
        assertFalse(a.isAddedFromContent)
        val y = root.children.single().children.map { it.dir }.single { it.name == "y" }
        assertEquals(5, y.added)
        assertTrue(y.isAddedFromContent)
    }

    @Test
    fun `a directory without added lines is not marked as counted from content`() {
        val empty = HgFileItem(status = HgFileStatus.UNTRACKED, path = "a/empty.txt", isCountedFromContent = true)
        val root = build(listOf(empty, file("a/one.kt", removed = 2)))

        assertFalse(root.children.single().dir.isAddedFromContent)
    }

    @Test
    fun `a directory counts the reviewed files`() {
        val root = build(
            listOf(file("src/a.kt"), file("src/b.kt")),
            reviewed = setOf("src/a.kt")
        )

        val src = root.children.single().dir
        assertEquals(2, src.fileCount)
        assertEquals(1, src.reviewedCount)
    }

    @Test
    fun `an unchanged file is counted as reviewed`() {
        val same = HgFileItem(status = HgFileStatus.UNCHANGED, path = "src/same.kt", isUnchanged = true)
        val root = build(listOf(file("src/a.kt"), same), reviewed = setOf("src/a.kt"))

        val src = root.children.single().dir
        assertTrue(src.allReviewed)
        assertEquals(2, src.reviewedCount)
        assertEquals(2, src.fileCount)
    }

    @Test
    fun `a directory with every file reviewed is all reviewed`() {
        val root = build(listOf(file("src/a.kt"), file("src/b.kt")), reviewed = setOf("src/a.kt", "src/b.kt"))

        assertTrue(root.children.single().dir.allReviewed)
    }

    @Test
    fun `a directory with an unreviewed file is not all reviewed`() {
        val root = build(listOf(file("src/a.kt"), file("src/b.kt")), reviewed = setOf("src/a.kt"))

        assertFalse(root.children.single().dir.allReviewed)
    }

    @Test
    fun `a directory is not all reviewed while a hidden file of it is unreviewed`() {
        val shown = listOf(file("src/a.kt"))
        val root = ChangesTreeBuilder.build(shown, shown + file("src/hidden.kt")) { it.path == "src/a.kt" }

        assertFalse(root.children.single().dir.allReviewed)
    }

    @Test
    fun `a collapsed chain looks only at the files under its deepest directory`() {
        val shown = listOf(file("a/b/c/x.kt"))
        val root = ChangesTreeBuilder.build(shown, shown + file("a/b/hidden.kt")) { it.path == "a/b/c/x.kt" }

        val chain = root.children.single().dir
        assertEquals("a/b/c", chain.name)
        assertTrue(chain.allReviewed)
    }

    @Test
    fun `a nested directory is checked by its full path`() {
        val root = build(listOf(file("a/b/one.kt"), file("a/c/two.kt")), reviewed = setOf("a/b/one.kt"))

        val a = root.children.single()
        assertFalse(a.dir.allReviewed)
        assertTrue(a.children.first().dir.allReviewed)
        assertFalse(a.children.last().dir.allReviewed)
    }

    @Test
    fun `refresh recomputes whether a directory is all reviewed`() {
        val items = listOf(file("src/a.kt"))
        val root = build(items)
        assertFalse(root.children.single().dir.allReviewed)

        ChangesTreeBuilder.refresh(root, items) { true }

        assertTrue(root.children.single().dir.allReviewed)
    }

    @Test
    fun `TODO lines go to the root as a flat list`() {
        val root = build(listOf(todo("src/deep/a.kt", line = 10), todo("src/deep/a.kt", line = 20)))

        assertEquals(2, root.childCount)
        assertTrue(root.children.all { it.userObject is FileNode })
    }

    @Test
    fun `a TODO row is shown under the name of its file`() {
        val root = build(listOf(todo("src/deep/a.kt", line = 10)))

        assertEquals("a.kt\n", render(root))
    }

    @Test
    fun `refresh tells the TODO rows of one file apart by line`() {
        val root = build(listOf(todo("src/a.kt", line = 3, text = "one"), todo("src/a.kt", line = 7, text = "two")))

        ChangesTreeBuilder.refresh(
            root,
            listOf(todo("src/a.kt", line = 7, text = "two later"), todo("src/a.kt", line = 3, text = "one later"))
        ) { false }

        assertEquals(
            listOf("one later", "two later"),
            root.children.map { ((it.userObject as FileNode).row as HgTodoItem).text }
        )
    }

    @Test
    fun `filesOf of a TODO row returns the file it was found in`() {
        val todo = todo("src/a.kt", line = 3)
        val root = build(listOf(todo))

        assertEquals(listOf(todo.file), ChangesTreeBuilder.filesOf(root))
    }

    @Test
    fun `a file in the repository root stays in the tree root`() {
        val root = build(listOf(file("README.md")))

        assertEquals("README.md\n", render(root))
    }

    @Test
    fun `an empty list gives an empty tree`() {
        assertEquals(0, build(emptyList()).childCount)
    }

    @Test
    fun `filesOf collects every file of a subtree`() {
        val root = build(listOf(file("a/x/one.kt"), file("a/y/two.kt"), file("b/three.kt")))

        assertEquals(3, ChangesTreeBuilder.filesOf(root).size)
        assertEquals(2, ChangesTreeBuilder.filesOf(root.children.first()).size)
    }

    @Test
    fun `refresh carries the added and removed lines into a built tree`() {
        val root = build(listOf(file("a/x/one.kt"), file("a/y/two.kt")))

        ChangesTreeBuilder.refresh(
            root,
            listOf(file("a/x/one.kt", added = 3, removed = 1), file("a/y/two.kt", added = 4, removed = 2))
        ) { false }

        val a = root.children.single().dir
        assertEquals(7, a.added)
        assertEquals(3, a.removed)
        assertEquals(2, a.fileCount)
    }

    @Test
    fun `refresh keeps the tree nodes`() {
        val root = build(listOf(file("src/a.kt")))
        val before = root.children.single().children.single()

        ChangesTreeBuilder.refresh(root, listOf(file("src/a.kt", added = 5))) { false }

        val after = root.children.single().children.single()
        assertSame(before, after)
        assertEquals(5, (after.userObject as FileNode).item.added)
    }

    @Test
    fun `refresh recounts the reviewed files`() {
        val root = build(listOf(file("src/a.kt"), file("src/b.kt")))
        assertEquals(0, root.children.single().dir.reviewedCount)

        ChangesTreeBuilder.refresh(root, listOf(file("src/a.kt"), file("src/b.kt"))) { it.path == "src/a.kt" }

        assertEquals(1, root.children.single().dir.reviewedCount)
    }

    @Test
    fun `refresh leaves alone the files missing from the list`() {
        val root = build(listOf(file("src/a.kt", added = 9)))

        ChangesTreeBuilder.refresh(root, emptyList()) { false }

        val item = (root.children.single().children.single().userObject as FileNode).item
        assertEquals(9, item.added)
    }

    @Test
    fun `filesOf of a file node returns that file alone`() {
        val root = build(listOf(file("a.kt")))

        assertEquals(listOf("a.kt"), ChangesTreeBuilder.filesOf(root.children.single()).map { it.path })
    }
}
