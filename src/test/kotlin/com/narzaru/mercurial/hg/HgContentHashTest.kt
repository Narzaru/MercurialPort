package com.narzaru.mercurial.hg

import com.narzaru.mercurial.changes.DiffStatsPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.InputStream

class HgContentHashTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun statOf(bytes: ByteArray) = HgContentHash.of(ByteArrayInputStream(bytes))

    private fun hashOf(text: String) = statOf(text.toByteArray()).hash

    private fun linesOf(text: String) = statOf(text.toByteArray()).lines

    private class TricklingStream(private val bytes: ByteArray) : InputStream() {
        private var position = 0
        override fun read(): Int = if (position < bytes.size) bytes[position++].toInt() and 0xFF else -1
        override fun read(target: ByteArray, offset: Int, length: Int): Int {
            if (position >= bytes.size) return -1
            val count = minOf(length, 1000, bytes.size - position)
            System.arraycopy(bytes, position, target, offset, count)
            position += count
            return count
        }
    }

    @Test
    fun `a content hash is a prefixed hex hash of the diff hash length`() {
        val hash = hashOf("hello")

        assertTrue(hash.startsWith(HgContentHash.PREFIX))
        val hex = hash.removePrefix(HgContentHash.PREFIX)
        assertEquals(HgHash.LENGTH, hex.length)
        assertTrue(hex.all { it in "0123456789abcdef" })
    }

    @Test
    fun `a content hash never looks like a diff hash`() {
        val hash = hashOf("diff --git a/a.kt b/a.kt\n@@ -1 +1 @@\n-old\n+new")
        val diffHash = HgDiffStatParser.parse("diff --git a/a.kt b/a.kt\n@@ -1 +1 @@\n-old\n+new".toByteArray())
            .getValue("a.kt").hash

        assertNotEquals(diffHash, hash)
        assertNotEquals(DiffStatsPlan.NO_DIFF_HASH, hash)
        assertTrue(hash.any { it !in "0123456789abcdef" })
    }

    @Test
    fun `a content hash does not break the stored mark format`() {
        assertTrue(' ' !in HgContentHash.PREFIX && ',' !in HgContentHash.PREFIX)
    }

    @Test
    fun `the same content gives the same hash`() {
        assertEquals(hashOf("text\n"), hashOf("text\n"))
    }

    @Test
    fun `different content gives a different hash`() {
        assertNotEquals(hashOf("text\n"), hashOf("text \n"))
        assertNotEquals(hashOf(""), hashOf("\n"))
    }

    @Test
    fun `content read in pieces hashes like content read at once`() {
        val bytes = ByteArray(3 * 1024 * 1024 + 7) { (it % 251).toByte() }

        assertEquals(statOf(bytes), HgContentHash.of(TricklingStream(bytes)))
    }

    @Test
    fun `an empty file has no lines`() {
        assertEquals(0, linesOf(""))
    }

    @Test
    fun `every line ending counts one line`() {
        assertEquals(1, linesOf("one\n"))
        assertEquals(3, linesOf("one\ntwo\nthree\n"))
        assertEquals(2, linesOf("\n\n"))
    }

    @Test
    fun `a last line without a line ending still counts`() {
        assertEquals(1, linesOf("one"))
        assertEquals(2, linesOf("one\ntwo"))
    }

    @Test
    fun `windows line endings count once per line`() {
        assertEquals(2, linesOf("one\r\ntwo\r\n"))
        assertEquals(2, linesOf("one\r\ntwo"))
    }

    @Test
    fun `a lone carriage return does not end a line`() {
        assertEquals(1, linesOf("one\rtwo\n"))
    }

    @Test
    fun `a file with a zero byte is binary and has no line count`() {
        assertNull(statOf(byteArrayOf(0x50, 0x4E, 0x47, 0x00, 0x0A)).lines)
    }

    @Test
    fun `lines of a large file read in pieces are counted across the pieces`() {
        val line = "x".repeat(99) + "\n"
        val text = line.repeat(50_000) + "tail"
        val bytes = text.toByteArray()

        val stat = HgContentHash.of(TricklingStream(bytes))

        assertEquals(50_001, stat.lines)
        assertEquals(statOf(bytes), stat)
    }

    @Test
    fun `a zero byte far into a large file still makes it binary`() {
        val bytes = ByteArray(2 * 1024 * 1024) { if (it % 80 == 79) '\n'.code.toByte() else 'a'.code.toByte() }
        bytes[bytes.size - 3] = 0

        assertNull(HgContentHash.of(TricklingStream(bytes)).lines)
    }

    @Test
    fun `a file is hashed and counted by its bytes`() {
        val file = folder.newFile("a.txt")
        file.writeBytes("line\r\nlast".toByteArray())

        val stat = HgContentHash.ofFile(file)

        assertEquals(hashOf("line\r\nlast"), stat?.hash)
        assertEquals(2, stat?.lines)
    }

    @Test
    fun `a missing file has no hash`() {
        assertNull(HgContentHash.ofFile(folder.root.resolve("gone.txt")))
    }

    @Test
    fun `a directory has no hash`() {
        assertNull(HgContentHash.ofFile(folder.newFolder("dir")))
    }
}
