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
package com.keepasspn.tests.file

import com.keepasspn.database.file.input.LimitedInputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException

class LimitedInputStreamTest {

    @Test
    fun streamAtTheLimitIsRead() {
        val data = ByteArray(10) { it.toByte() }
        val out = LimitedInputStream(ByteArrayInputStream(data), 10).readBytes()
        assertArrayEquals(data, out)
    }

    @Test
    fun streamOneByteOverTheLimitIsRefused() {
        try {
            LimitedInputStream(ByteArrayInputStream(ByteArray(11)), 10).readBytes()
            fail("the limit should refuse the stream")
        } catch (e: IOException) {
            assertEquals("Decompressed size limit exceeded", e.message)
        }
    }

    @Test
    fun singleByteReadsCountToo() {
        val input = LimitedInputStream(ByteArrayInputStream(ByteArray(3)), 2)
        assertEquals(0, input.read())
        assertEquals(0, input.read())
        try {
            input.read()
            fail("the third byte should be refused")
        } catch (e: IOException) {
            assertEquals("Decompressed size limit exceeded", e.message)
        }
    }
}
