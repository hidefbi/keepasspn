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
package com.keepasspn.credentialprovider.passkey

import java.net.URI

/**
 * Decides whether a relying party id may be used from the origin the platform reported.
 * Only https web origins count. Any other origin, such as an android:apk-key-hash app, is refused,
 * because the RP id can't be checked against a web page for it.
 */
object PasskeyOrigin {

    fun matches(origin: String, rpId: String): Boolean {
        if (!origin.startsWith("https://", ignoreCase = true)) return false
        val pageHost = try {
            URI(origin).host?.lowercase()
        } catch (e: Exception) {
            null
        } ?: return false
        val rp = rpId.lowercase()
        return pageHost == rp || pageHost.endsWith(".$rp")
    }
}
