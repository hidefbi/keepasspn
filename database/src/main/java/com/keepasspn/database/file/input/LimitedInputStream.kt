/*
 * Copyright 2026 hidefbi.
 *
 * This file is part of KeePassPN.
 *
 *  KeePassPN is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  KeePassPN is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with KeePassPN.  If not, see <http://www.gnu.org/licenses/>.
 *
 */
package com.keepasspn.database.file.input

import java.io.IOException
import java.io.InputStream

/** Most decompressed bytes a database payload may produce. More is refused, not read. */
const val MAX_DECOMPRESSED_BYTES = 256L * 1024 * 1024

/**
 * Passes bytes through and fails with an IOException once more than [limit] bytes come out.
 * Stops a crafted gzip stream from using up memory.
 */
class LimitedInputStream(private val inner: InputStream, private val limit: Long) : InputStream() {

    private var total = 0L

    override fun read(): Int {
        val one = ByteArray(1)
        return if (read(one, 0, 1) <= 0) -1 else one[0].toInt() and 0xFF
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (len == 0) return 0
        // One byte past the limit is asked for, so a stream one byte too long is caught
        val want = minOf(len.toLong(), limit - total + 1).toInt()
        val n = inner.read(b, off, want)
        if (n > 0) {
            total += n
            if (total > limit) throw IOException("Decompressed size limit exceeded")
        }
        return n
    }

    override fun close() {
        inner.close()
    }
}
