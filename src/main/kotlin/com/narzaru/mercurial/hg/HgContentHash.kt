package com.narzaru.mercurial.hg

import com.narzaru.mercurial.model.HgContentStat
import java.io.File
import java.io.IOException
import java.io.InputStream

object HgContentHash {

    const val PREFIX = "c:"

    private const val BUFFER_SIZE = 64 * 1024

    private const val NEW_LINE = '\n'.code.toByte()

    private const val NUL: Byte = 0

    fun of(input: InputStream): HgContentStat {
        val digest = HgHash.newDigest()
        val buffer = ByteArray(BUFFER_SIZE)
        var lineBreaks = 0
        var binary = false
        var last = NEW_LINE
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (read == 0) continue
            digest.update(buffer, 0, read)
            if (!binary) {
                for (i in 0 until read) {
                    when (buffer[i]) {
                        NEW_LINE -> lineBreaks++
                        NUL -> binary = true
                    }
                }
            }
            last = buffer[read - 1]
        }
        val lines = when {
            binary -> null
            last == NEW_LINE -> lineBreaks
            else -> lineBreaks + 1
        }
        return HgContentStat(PREFIX + HgHash.text(digest.digest()), lines)
    }

    fun ofFile(file: File): HgContentStat? {
        if (!file.isFile) return null
        return try {
            file.inputStream().use { of(it) }
        } catch (_: IOException) {
            null
        }
    }
}
