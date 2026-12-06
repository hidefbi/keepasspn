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

import com.keepasspn.database.element.database.DatabaseKDBX
import com.keepasspn.database.element.node.NodeIdUUID

/**
 * Creation, lookup and placement of the entries and groups of the loaded database.
 *
 * The nodes belong to the database currently loaded, so they are read through
 * [kdbx] at each call, as the database may change.
 */
internal class DatabaseNodes(
    private val kdbx: () -> DatabaseKDBX?,
) {

    fun rootCanContainsEntry(): Boolean {
        return kdbx()?.rootCanContainsEntry() ?: false
    }

    fun createEntry(): Entry? {
        kdbx()?.let { database ->
            return Entry(database.createEntry()).apply {
                nodeId = database.newEntryId()
            }
        }
        return null
    }

    fun createGroup(): Group? {
        var group: Group? = null
        kdbx()?.let { database ->
            group = Group(database.createGroup()).apply {
                setNodeId(database.newGroupId())
            }
        }
        return group
    }

    fun getEntryById(id: EntryId): Entry? {
        kdbx()?.getEntryById(id)?.let {
            return Entry(it)
        }
        return null
    }

    fun getGroupById(groupId: GroupId): Group? {
        if (groupId is NodeIdUUID) {
            kdbx()?.getGroupById(groupId)?.let {
                return Group(it)
            }
        }
        return null
    }

    fun addEntryTo(entry: Entry, parent: Group) {
        entry.entryKDBX?.let { entryKDBX ->
            kdbx()?.addEntryTo(entryKDBX, parent.groupKDBX)
        }
        entry.afterAssignNewParent()
    }

    fun updateEntry(entry: Entry) {
        entry.entryKDBX?.let { entryKDBX ->
            kdbx()?.updateEntry(entryKDBX)
        }
    }

    fun removeEntryFrom(entry: Entry, parent: Group) {
        entry.entryKDBX?.let { entryKDBX ->
            kdbx()?.removeEntryFrom(entryKDBX, parent.groupKDBX)
        }
        entry.afterAssignNewParent()
    }

    fun addGroupTo(group: Group, parent: Group) {
        group.groupKDBX?.let { groupKDBX ->
            kdbx()?.addGroupTo(groupKDBX, parent.groupKDBX)
        }
        group.afterAssignNewParent()
    }

    fun updateGroup(group: Group) {
        group.groupKDBX?.let { groupKDBX ->
            kdbx()?.updateGroup(groupKDBX)
        }
    }

    fun removeGroupFrom(group: Group, parent: Group) {
        group.groupKDBX?.let { groupKDBX ->
            kdbx()?.removeGroupFrom(groupKDBX, parent.groupKDBX)
        }
        group.afterAssignNewParent()
    }
}
