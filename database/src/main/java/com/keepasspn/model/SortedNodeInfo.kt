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
package com.keepasspn.model

import com.keepasspn.database.element.Tags
import com.keepasspn.database.element.icon.IconImage
import com.keepasspn.database.element.node.NodeId
import com.keepasspn.database.element.node.NodeNaturalOrderInterface
import com.keepasspn.database.element.node.NodeTimeInterface
import com.keepasspn.database.element.node.Nodes

interface SortedNodeInfo : NodeTimeInterface, NodeNaturalOrderInterface {
    val nodeId: NodeId<*>

    val title: String

    val icon: IconImage

    val tags: Tags

    val path: String?

    val isReferenced: Boolean
}

fun List<SortedNodeInfo>.toNodes(): Nodes {
    return Nodes(
        listGroupsIds =
            this.mapNotNull {
                when (it) {
                    is SortedGroupInfo -> it.nodeId
                    else -> null
                }
            },
        listEntriesIds =
            this.mapNotNull {
                when (it) {
                    is SortedEntryInfo -> it.nodeId
                    else -> null
                }
            }
    )
}