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
package com.keepasspn.tests.passkey

import com.keepasspn.credentialprovider.passkey.PasskeyOrigin
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasskeyOriginTest {

    @Test
    fun pageOnTheRelyingPartyIsAllowed() {
        assertTrue(PasskeyOrigin.matches("https://login.example.com", "example.com"))
        assertTrue(PasskeyOrigin.matches("https://example.com", "example.com"))
    }

    @Test
    fun otherSitesAreRefused() {
        assertFalse(PasskeyOrigin.matches("https://evil.com", "example.com"))
        assertFalse(PasskeyOrigin.matches("https://example.com.evil.com", "example.com"))
        assertFalse(PasskeyOrigin.matches("https://notexample.com", "example.com"))
    }

    @Test
    fun appWithoutWebOriginIsRefused() {
        // Allow-listed apps report an android:apk-key-hash origin, the RP id can't be checked for them
        assertFalse(PasskeyOrigin.matches("android:apk-key-hash:abc123", "example.com"))
        assertFalse(PasskeyOrigin.matches("android:apk-key-hash:abc123", "android:apk-key-hash:abc123"))
    }

    @Test
    fun plainHttpIsRefused() {
        assertFalse(PasskeyOrigin.matches("http://example.com", "example.com"))
    }

    @Test
    fun rpIdIsCaseInsensitive() {
        assertTrue(PasskeyOrigin.matches("https://Login.Example.COM", "example.com"))
    }
}
