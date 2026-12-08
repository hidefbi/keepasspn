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
package com.keepasspn.database.element.node

import android.os.Parcelable
import com.keepasspn.database.element.icon.IconImage

interface NodeVersionedInterface<ParentGroup> : NodeTimeInterface,  Parcelable {

    var title: String

    var icon: IconImage

    val type: NodeType

    var parent: ParentGroup?

    /**
     * Checks if the node has a parent.
     * @return True if a parent exists, false otherwise.
     */
    fun containsParent(): Boolean

    fun afterAssignNewParent()

    /**
     * Checks if this node is contained within the specified container group.
     * @param container The group to check against.
     * @return True if contained in the group, false otherwise.
     */
    fun isContainedIn(container: ParentGroup): Boolean

    fun indexInParent(): Int

    fun touch(
        modified: Boolean,
        touchParents: Boolean,
    )
}