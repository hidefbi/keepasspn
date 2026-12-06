/*
 * Copyright 2026 Jeremy Jamet / Kunzisoft.
 * Modified by hidefbi, 2026.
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
package com.keepasspn.database.element

import com.keepasspn.database.element.binary.AttachmentPool
import com.keepasspn.database.element.binary.BinaryData
import com.keepasspn.database.element.database.DatabaseKDBX

/**
 * Binary attachments of the loaded database.
 *
 * The attachments belong to the database currently loaded, so they are read through
 * [kdbx] at each call, as the database may change.
 */
internal class DatabaseAttachments(
    private val kdbx: () -> DatabaseKDBX?,
    private val compressionForNewEntry: () -> Boolean,
) {

    val attachmentPool: AttachmentPool
        get() = kdbx()?.attachmentPool ?: AttachmentPool()

    val allowMultipleAttachments: Boolean
        get() = kdbx() != null

    fun buildNewBinaryAttachment(): BinaryData? {
        return kdbx()?.buildNewBinaryAttachment( false,
                        compressionForNewEntry(),
                        false)
    }

    /**
     * Remove the [binaryData] from the binary pool if not used
     * @param clearCache Clear the cache if true
     */
    fun removeBinaryIfNotUsed(binaryData: BinaryData, clearCache: Boolean = false) {
        // Don't clear to fix upload multiple times
        kdbx()?.removeUnlinkedAttachment(binaryData, clearCache)
    }

    /**
     * Remove the binary data of an [Attachment] from the binary pool if not used
     * @param clearCache Clear the cache if true
     */
    fun removeAttachmentIfNotUsed(attachment: Attachment, clearCache: Boolean = false) {
        removeBinaryIfNotUsed(attachment.binaryData, clearCache)
    }

    fun removeUnlinkedAttachments() {
        kdbx()?.removeUnlinkedAttachments(true)
    }
}
