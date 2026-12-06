/*
 * Copyright 2019 Jeremy Jamet / Kunzisoft.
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

import android.os.Parcel
import android.os.Parcelable
import com.keepasspn.database.element.binary.AttachmentPool
import com.keepasspn.database.element.database.DatabaseKDBX
import com.keepasspn.database.element.database.DatabaseVersioned
import com.keepasspn.database.element.entry.AutoType
import com.keepasspn.database.element.entry.EntryKDBX
import com.keepasspn.database.element.entry.EntryVersionedInterface
import com.keepasspn.database.element.icon.IconImage
import com.keepasspn.database.element.node.Node
import com.keepasspn.database.element.node.NodeId
import com.keepasspn.database.element.node.NodeIdUUID
import com.keepasspn.database.element.node.NodeType
import com.keepasspn.model.AppOrigin
import com.keepasspn.model.AppOriginEntryField
import com.keepasspn.model.CreditCard
import com.keepasspn.model.CreditCardEntryFields
import com.keepasspn.model.Passkey
import com.keepasspn.model.PasskeyEntryFields
import com.keepasspn.otp.OtpElement
import com.keepasspn.otp.OtpEntryFields
import com.keepasspn.utils.StringUtil.toFormattedColorInt
import com.keepasspn.utils.StringUtil.toFormattedColorString
import com.keepasspn.utils.readParcelableCompat
import java.io.IOException
import java.util.UUID

typealias EntryId = NodeId<UUID>

class Entry : Node, EntryVersionedInterface<Group> {

    var entryKDBX: EntryKDBX? = null
        internal set

    /**
     * Use this constructor to copy an Entry with exact same values
     */
    constructor(entry: Entry, copyHistory: Boolean = true) {
        if (entry.entryKDBX != null) {
            this.entryKDBX = EntryKDBX()
        }
        entry.entryKDBX?.let {
            this.entryKDBX?.updateWith(it, copyHistory)
        }
    }

    constructor(entry: EntryKDBX) {
        this.entryKDBX = entry
    }

    constructor(parcel: Parcel) {
        entryKDBX = parcel.readParcelableCompat()
    }

    override fun describeContents(): Int {
        return 0
    }

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeParcelable(entryKDBX, flags)
    }

    override var nodeId: EntryId
        get() = entryKDBX?.nodeId ?: NodeIdUUID()
        set(value) {
            entryKDBX?.nodeId = value
        }

    override var title: String
        get() = entryKDBX?.title ?: ""
        set(value) {
            entryKDBX?.title = value
        }

    override var icon: IconImage
        get() {
            return entryKDBX?.icon ?: IconImage()
        }
        set(value) {
            entryKDBX?.icon = value
        }

    override var tags: Tags
        get() = entryKDBX?.tags ?: Tags()
        set(value) {
            entryKDBX?.tags = value
        }

    var previousParentGroup: UUID = DatabaseVersioned.UUID_ZERO
        get() = entryKDBX?.previousParentGroup ?: DatabaseVersioned.UUID_ZERO
        private set

    fun setPreviousParentGroup(previousParent: Group?) {
        entryKDBX?.previousParentGroup = previousParent?.groupKDBX?.id ?: DatabaseVersioned.UUID_ZERO
    }

    override val type: NodeType
        get() = NodeType.ENTRY

    override var parent: Group?
        get() {
            entryKDBX?.parent?.let {
                return Group(it)
            }
            return null
        }
        set(value) {
            entryKDBX?.parent = value?.groupKDBX
        }

    override fun containsParent(): Boolean {
        return entryKDBX?.containsParent() ?: false
    }

    override fun afterAssignNewParent() {
        entryKDBX?.afterChangeParent()
    }

    override fun touch(modified: Boolean, touchParents: Boolean) {
        entryKDBX?.touch(modified, touchParents)
    }

    override fun isContainedIn(container: Group): Boolean {
        var contained: Boolean? = false
        container.groupKDBX?.let {
            contained = entryKDBX?.isContainedIn(it)
        }
        return contained ?: false
    }

    override fun indexInParent(): Int {
        return entryKDBX?.indexInParent() ?: -1
    }

    override var creationTime: DateInstant
        get() = entryKDBX?.creationTime ?: DateInstant()
        set(value) {
            entryKDBX?.creationTime = value
        }

    override var lastModificationTime: DateInstant
        get() = entryKDBX?.lastModificationTime ?: DateInstant()
        set(value) {
            entryKDBX?.lastModificationTime = value
        }

    override var lastAccessTime: DateInstant
        get() = entryKDBX?.lastAccessTime ?: DateInstant()
        set(value) {
            entryKDBX?.lastAccessTime = value
        }

    override var expiryTime: DateInstant
        get() = entryKDBX?.expiryTime ?: DateInstant()
        set(value) {
            entryKDBX?.expiryTime = value
        }

    override var expires: Boolean
        get() = entryKDBX?.expires ?: false
        set(value) {
            entryKDBX?.expires = value
        }

    override val isCurrentlyExpires: Boolean
        get() = entryKDBX?.isCurrentlyExpires ?: false

    override var username: String
        get() = entryKDBX?.username ?: ""
        set(value) {
            entryKDBX?.username = value
        }

    override var password: CharArray
        get() = entryKDBX?.password ?: charArrayOf()
        set(value) {
            entryKDBX?.password = value
        }

    override var url: String
        get() = entryKDBX?.url ?: ""
        set(value) {
            entryKDBX?.url = value
        }

    override var notes: String
        get() = entryKDBX?.notes ?: ""
        set(value) {
            entryKDBX?.notes = value
        }

    var backgroundColor: Int?
        get() {
            var colorInt: Int? = null
            entryKDBX?.backgroundColor?.let {
                try {
                    colorInt = it.toFormattedColorInt()
                } catch (_: Exception) {}
            }
            return colorInt
        }
        set(value) {
            entryKDBX?.backgroundColor = value?.toFormattedColorString() ?: ""
        }

    var foregroundColor: Int?
        get() {
            var colorInt: Int? = null
            entryKDBX?.foregroundColor?.let {
                try {
                    colorInt = it.toFormattedColorInt()
                } catch (_: Exception) {}
            }
            return colorInt
        }
        set(value) {
            entryKDBX?.foregroundColor = value?.toFormattedColorString() ?: ""
        }

    var customData: CustomData
        get() = entryKDBX?.customData ?: CustomData()
        set(value) {
            entryKDBX?.customData = value
        }

    var autoType: AutoType
        get() = entryKDBX?.autoType ?: AutoType()
        set(value) {
            entryKDBX?.autoType = value
        }

    private fun isTan(): Boolean {
        return title == PMS_TAN_ENTRY && username.isNotEmpty()
    }

    /**
     * {@inheritDoc}
     * Get the display title from an entry, <br></br>
     * [.startManageEntry] and [.stopManageEntry] must be called
     * before and after [.getVisualTitle]
     */
    fun getVisualTitle(): String {
        return if (isTan()) {
            "$PMS_TAN_ENTRY $username"
        } else {
            title.ifEmpty {
                url.ifEmpty {
                    username.ifEmpty { nodeId.toString() }
                }
            }
        }
    }

    /**
     * Retrieve extra fields to show, key is the label, value is the value of field (protected or not)
     * @return Map of label/value
     */
    fun getExtraFields(): List<Field> {
        val extraFields = mutableListOf<Field>()
        entryKDBX?.let {
            it.doForEachDecodedCustomField { field ->
                extraFields.add(field)
            }
        }
        return extraFields
    }

    /**
     * Update or add an extra field to the list (standard or custom)
     */
    fun putExtraField(field: Field) {
        entryKDBX?.putField(field)
    }

    fun addExtraFields(fields: List<Field>) {
        fields.forEach {
            putExtraField(it)
        }
    }

    fun removeAllFields() {
        entryKDBX?.removeAllFields()
    }

    fun getOtpElement(): OtpElement? {
        entryKDBX?.let {
            return OtpEntryFields.parseFields { key ->
                it.getFieldValue(key)?.charArrayValue
            }
        }
        return null
    }

    fun getCreditCard(): CreditCard? {
        entryKDBX?.let {
            return CreditCardEntryFields.parseFields { key ->
                it.getFieldValue(key)?.charArrayValue
            }
        }
        return null
    }

    fun getPasskey(): Passkey? {
        entryKDBX?.let {
            return PasskeyEntryFields.parseFields { key ->
                it.getFieldValue(key)?.charArrayValue
            }
        }
        return null
    }

    fun getAppOrigin(): AppOrigin? {
        entryKDBX?.let {
            return AppOriginEntryField.parseFields(url) { key ->
                it.getFieldValue(key)?.charArrayValue
            }
        }
        return null
    }

    fun startToManageFieldReferences(database: DatabaseKDBX) {
        entryKDBX?.startToManageFieldReferences(database)
    }

    fun stopToManageFieldReferences() {
        entryKDBX?.stopToManageFieldReferences()
    }

    fun getAttachments(attachmentPool: AttachmentPool, inHistory: Boolean = false): List<Attachment> {
        val attachments = mutableListOf<Attachment>()
        entryKDBX?.getAttachments(attachmentPool, inHistory)?.let {
            attachments.addAll(it)
        }
        return attachments
    }

    fun containsAttachment(): Boolean {
        return entryKDBX?.containsAttachment() == true
    }

    private fun removeAttachment(attachment: Attachment) {
        entryKDBX?.removeAttachment(attachment)
    }

    fun removeAllAttachments() {
        entryKDBX?.removeAttachments()
    }

    fun putAttachment(attachment: Attachment, attachmentPool: AttachmentPool) {
        entryKDBX?.putAttachment(attachment, attachmentPool)
    }

    fun getHistory(): List<Entry> {
        if (isHistoric())
            throw IOException("Cannot get history from a historical entry")
        val history = mutableListOf<Entry>()
        val entryKDBXHistory = entryKDBX?.history ?: listOf()
        for (entryHistory in entryKDBXHistory) {
            history.add(Entry(entryHistory))
        }
        return history
    }

    fun getMainEntryHistoryId(): EntryId {
        return entryKDBX?.historyMainEntryId?.let { NodeIdUUID(it) } ?: nodeId
    }

    fun isHistoric(): Boolean {
        return entryKDBX?.isHistoric() ?: false
    }

    fun addEntryToHistory(entry: Entry) {
        entry.entryKDBX?.let {
            entryKDBX?.addEntryToHistory(it)
        }
    }

    fun removeEntryFromHistory(position: Int): Entry? {
        entryKDBX?.removeEntryFromHistory(position)?.let {
            return Entry(it)
        }
        return null
    }

    fun removeOldestEntryFromHistory(): Entry? {
         entryKDBX?.removeOldestEntryFromHistory()?.let {
            return Entry(it)
        }
        return null
    }

    fun clearHistory() {
        entryKDBX?.clearHistory()
    }

    fun getSize(attachmentPool: AttachmentPool): Long {
        return entryKDBX?.getSize(attachmentPool) ?: 0L
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Entry

        if (entryKDBX != other.entryKDBX) return false

        return true
    }

    override fun hashCode(): Int {
        return entryKDBX?.hashCode() ?: 0
    }

    companion object {
        const val PMS_TAN_ENTRY = "<TAN>"

        @JvmField
        val CREATOR: Parcelable.Creator<Entry> = object : Parcelable.Creator<Entry> {
            override fun createFromParcel(parcel: Parcel): Entry {
                return Entry(parcel)
            }

            override fun newArray(size: Int): Array<Entry?> {
                return arrayOfNulls(size)
            }
        }
    }
}
