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
package com.keepasspn.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.Menu
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SortedList
import androidx.recyclerview.widget.SortedListAdapterCallback
import com.keepasspn.R
import com.keepasspn.database.element.SortNodeEnum
import com.keepasspn.database.element.database.DatabaseVersioned
import com.keepasspn.database.element.Tag
import com.keepasspn.database.element.node.NodeId
import com.keepasspn.database.element.node.NodeType
import com.keepasspn.database.element.icon.IconImageStandard
import com.keepasspn.icons.IconDrawableFactory
import com.keepasspn.icons.brand.BrandIconPreview
import com.keepasspn.model.EntryInfo
import com.keepasspn.model.GroupInfo
import com.keepasspn.model.SortedEntryInfo
import com.keepasspn.model.SortedGroupInfo
import com.keepasspn.model.SortedNodeInfo
import com.keepasspn.otp.TotpSummary
import com.keepasspn.settings.PreferencesUtil
import com.keepasspn.view.OtpDisplayView
import com.keepasspn.view.setTextSize
import com.keepasspn.view.strikeOut
import com.keepasspn.view.underline

/**
 * Create node list adapter.
 * @param context Context to use
 */
class NodesAdapter(
    private val context: Context,
    private val iconDrawableFactory: IconDrawableFactory,
    private var sortDatabaseParameters: SortNodeEnum.SortDatabaseParameters
) : RecyclerView.Adapter<NodesAdapter.NodeViewHolder>() {

    private var sortNode: SortNodeEnum = SortNodeEnum.DB
    private var sortNodeParameters: SortNodeEnum.SortNodeParameters = SortNodeEnum.SortNodeParameters()
    private var mNodeComparator: Comparator<SortedNodeInfo> = buildNodeComparator()
    private val mNodeSortedListCallback: NodeSortedListCallback
    private val mNodeSortedList: SortedList<SortedNodeInfo>
    private val mInflater: LayoutInflater = LayoutInflater.from(context)
    private var mCalculateViewTypeTextSize = Array(2) { true } // number of view type
    private var mTextSizeUnit: Int = TypedValue.COMPLEX_UNIT_PX
    private var mPrefSizeMultiplier: Float = 0F
    private var mTextDefaultDimension: Float = 0F
    private var mSubTextDefaultDimension: Float = 0F
    private var mMetaTextDefaultDimension: Float = 0F
    private var mNumberChildrenTextDefaultDimension: Float = 0F
    private var mIconDefaultDimension: Float = 0F

    private var mShowEntryColors: Boolean = true
    private var mShowUserNames: Boolean = true
    private var mShowNumberEntries: Boolean = true
    private var mShowTags: Boolean = false
    private var mShowUUID: Boolean = false
    private var mRecursiveNumberEntries: Boolean = false
    private val brandIconPreview = BrandIconPreview(context)
    private var mOldVirtualGroup = false
    private var mVirtualGroup = false
    // The TOTP Summary folder shows the codes themselves, not hidden ones
    var showAllOtpCodes: Boolean = false

    private var mPressedNodeId: NodeId<*>? = null
    // Order shown while a row is dragged; null means the sorted list is shown
    private var mDisplayOrder: MutableList<SortedNodeInfo>? = null
    private var mDisplayMoved = false
    private var mActionNodesList = mutableListOf<SortedNodeInfo>()
    private var mActionNodeIds = mutableSetOf<NodeId<*>>()
    private var mNodeClickCallback: NodeClickCallback? = null

    @ColorInt
    private val mColorSurfaceContainer: Int
    @ColorInt
    private val mTextColorPrimary: Int
    @ColorInt
    private val mTextColor: Int
    @ColorInt
    private val mTextColorSecondary: Int
    @ColorInt
    private val mColorSecondary: Int
    @ColorInt
    private val mColorOnSecondary: Int

    /**
     * Determine if the adapter contains or not any element
     * @return true if the list is empty
     */
    val isEmpty: Boolean
        get() = displayedSize() <= 0

    init {
        this.mIconDefaultDimension = context.resources.getDimension(R.dimen.list_icon_size_default)

        assignPreferences()

        this.mNodeSortedListCallback = NodeSortedListCallback()
        this.mNodeSortedList = SortedList(SortedNodeInfo::class.java, mNodeSortedListCallback)

        context.obtainStyledAttributes(intArrayOf(R.attr.colorSurfaceContainer)).also { taColorSurfaceContainer ->
            this.mColorSurfaceContainer = taColorSurfaceContainer.getColor(0, Color.BLACK)
        }.recycle()
        // Retrieve the color to tint the icon
        context.obtainStyledAttributes(intArrayOf(android.R.attr.textColorPrimary)).also { taTextColorPrimary ->
            this.mTextColorPrimary = taTextColorPrimary.getColor(0, Color.BLACK)
        }.recycle()
        // To get text color
        context.obtainStyledAttributes(intArrayOf(android.R.attr.textColor)).also { taTextColor ->
            this.mTextColor = taTextColor.getColor(0, Color.BLACK)
        }.recycle()
        // To get text color secondary
        context.obtainStyledAttributes(intArrayOf(android.R.attr.textColorSecondary)).also { taTextColorSecondary ->
            this.mTextColorSecondary = taTextColorSecondary.getColor(0, Color.BLACK)
        }.recycle()
        // To get background color for selection
        context.obtainStyledAttributes(intArrayOf(R.attr.colorSecondary)).also { taColorSecondary ->
            this.mColorSecondary = taColorSecondary.getColor(0, Color.GRAY)
        }.recycle()
        // To get text color for selection
        context.obtainStyledAttributes(intArrayOf(R.attr.colorOnSecondary)).also { taColorOnSecondary ->
            this.mColorOnSecondary = taColorOnSecondary.getColor(0, Color.WHITE)
        }.recycle()
    }

    private fun assignPreferences() {
        this.mPrefSizeMultiplier = PreferencesUtil.getListTextSize(context)

        notifyChangeSort(
            sortNodeEnum = PreferencesUtil.getListSort(context),
            sortDatabaseParameters = sortDatabaseParameters,
            sortNodeParameters = SortNodeEnum.SortNodeParameters(
                ascending = PreferencesUtil.getAscendingSort(context),
                groupsBefore = PreferencesUtil.getGroupsBeforeSort(context),
                recycleBinBottom = PreferencesUtil.getRecycleBinBottomSort(context)
            )
        )

        this.mShowEntryColors = PreferencesUtil.showEntryColors(context)
        this.mShowUserNames = PreferencesUtil.showUsernamesListEntries(context)
        this.mShowNumberEntries = PreferencesUtil.showNumberEntries(context)
        this.mShowTags = PreferencesUtil.showTags(context)
        this.mShowUUID = PreferencesUtil.showUUID(context)
        this.mRecursiveNumberEntries = PreferencesUtil.recursiveNumberEntries(context)

        // Reinit textSize for all view type
        mCalculateViewTypeTextSize.forEachIndexed { index, _ -> mCalculateViewTypeTextSize[index] = true }
    }

    /**
     * Rebuild the list by clear and build children from the list of [nodes]
     * @param isSearch If the list is a search list
     */
    fun rebuildList(
        nodes: List<SortedNodeInfo>,
        isSearch: Boolean = false
    ) {
        mOldVirtualGroup = mVirtualGroup
        mVirtualGroup = isSearch
        assignPreferences()
        mDisplayOrder = null
        mDisplayMoved = false
        mNodeSortedList.replaceAll(nodes)
    }

    private inner class NodeSortedListCallback: SortedListAdapterCallback<SortedNodeInfo>(this) {
        override fun compare(item1: SortedNodeInfo, item2: SortedNodeInfo): Int {
            return mNodeComparator.compare(item1, item2)
        }

        override fun areContentsTheSame(oldItem: SortedNodeInfo, newItem: SortedNodeInfo): Boolean {
            if (mOldVirtualGroup != mVirtualGroup)
                return false
            var typeContentTheSame = true
            if (oldItem is SortedEntryInfo && newItem is SortedEntryInfo) {
                typeContentTheSame = oldItem.getVisualTitle() == newItem.getVisualTitle()
                        && oldItem.username == newItem.username
                        && oldItem.backgroundColor == newItem.backgroundColor
                        && oldItem.foregroundColor == newItem.foregroundColor
                        && oldItem.otpModel == newItem.otpModel
                        && oldItem.containsAttachment() == newItem.containsAttachment()
            } else if (oldItem is SortedGroupInfo && newItem is SortedGroupInfo) {
                typeContentTheSame = oldItem.numberOfChildEntries == newItem.numberOfChildEntries
                        && oldItem.notes == newItem.notes
            }
            return typeContentTheSame
                    && oldItem.nodeId == newItem.nodeId
                    && oldItem::class == newItem::class
                    && oldItem.title == newItem.title
                    && oldItem.icon == newItem.icon
                    && oldItem.isCurrentlyExpires == newItem.isCurrentlyExpires
                    && oldItem.tags == newItem.tags
                    && oldItem.path == newItem.path
        }

        override fun areItemsTheSame(item1: SortedNodeInfo, item2: SortedNodeInfo): Boolean {
            return item1.nodeId == item2.nodeId
        }
    }

    fun notifyNodeChanged(node: SortedNodeInfo) {
        for (i in 0 until displayedSize()) {
            if (displayedAt(i).nodeId == node.nodeId) {
                notifyItemChanged(i)
                break
            }
        }
    }

    fun setActionNodes(actionNodes: List<SortedNodeInfo>) {
        val oldIds = mActionNodeIds.toSet()
        val newIds = actionNodes.map { it.nodeId }.toSet()

        val nodesToUpdate = mutableSetOf<SortedNodeInfo>()
        // Items that were selected and now are not
        mActionNodesList.forEach { if (it.nodeId !in newIds) nodesToUpdate.add(it) }
        // Items that were not selected and now are
        actionNodes.forEach { if (it.nodeId !in oldIds) nodesToUpdate.add(it) }

        this.mActionNodesList.apply {
            clear()
            addAll(actionNodes)
        }
        this.mActionNodeIds.apply {
            clear()
            addAll(newIds)
        }
        nodesToUpdate.forEach {
            notifyNodeChanged(it)
        }
    }

    fun unselectActionNodes() {
        setActionNodes(listOf())
    }

    fun buildNodeComparator(): Comparator<SortedNodeInfo> {
        return this.sortNode.getNodeComparator(
            this.sortDatabaseParameters,
            this.sortNodeParameters
        )
    }

    /**
     * Notify a change sort of the list
     */
    fun notifyChangeSort(
        sortNodeEnum: SortNodeEnum? = null,
        sortDatabaseParameters: SortNodeEnum.SortDatabaseParameters? = null,
        sortNodeParameters: SortNodeEnum.SortNodeParameters? = null
    ) {
        this.sortNode = sortNodeEnum ?: this.sortNode
        this.sortDatabaseParameters = sortDatabaseParameters ?: this.sortDatabaseParameters
        this.sortNodeParameters = sortNodeParameters ?: this.sortNodeParameters
        this.mNodeComparator = buildNodeComparator()
    }

    override fun getItemViewType(position: Int): Int {
        return when (displayedAt(position)) {
            is GroupInfo -> NodeType.GROUP.ordinal
            else -> NodeType.ENTRY.ordinal
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NodeViewHolder {
        val view: View = if (viewType == NodeType.GROUP.ordinal) {
            mInflater.inflate(R.layout.item_list_nodes_group, parent, false)
        } else {
            mInflater.inflate(R.layout.item_list_nodes_entry, parent, false)
        }
        val nodeViewHolder = NodeViewHolder(view)
        mTextDefaultDimension = nodeViewHolder.text.textSize
        mSubTextDefaultDimension = nodeViewHolder.subText?.textSize ?: mSubTextDefaultDimension
        mMetaTextDefaultDimension = nodeViewHolder.meta.textSize
        nodeViewHolder.numberChildren?.let {
            mNumberChildrenTextDefaultDimension = it.textSize
        }
        return nodeViewHolder
    }

    /**
     * Brand bitmap drawn instead of the key icon of an entry, when the entry keeps the default icon
     * and its web address matches a brand. The database is not changed.
     */
    private fun brandBitmapFor(node: SortedNodeInfo): Bitmap? {
        if (node !is EntryInfo) return null
        val webDomain = node.url
        val hasDefaultIcon = node.icon.custom.uuid == DatabaseVersioned.UUID_ZERO
                && node.icon.standard.id == IconImageStandard.KEY_ID
        if (webDomain.isBlank() || !hasDefaultIcon) return null
        brandIconPreview.load(webDomain, mColorSurfaceContainer, mTextColorPrimary) {
            notifyEntriesWithUrl(webDomain)
        }
        return brandIconPreview.bitmapFor(webDomain)
    }

    /** Refreshes the entries with [url] once their brand has been looked up */
    private fun notifyEntriesWithUrl(url: String) {
        for (position in 0 until displayedSize()) {
            val node = displayedAt(position)
            if (node is EntryInfo && node.url == url) {
                notifyItemChanged(position)
            }
        }
    }

    // The drag handle only starts a drag on touch, the click opens the menu
    @SuppressLint("ClickableViewAccessibility")
    override fun onBindViewHolder(holder: NodeViewHolder, position: Int) {
        val node = displayedAt(position)

        // Node selection
        val isSelected = mActionNodeIds.contains(node.nodeId)
        holder.container.isSelected = isSelected
        holder.pressOverlay?.visibility =
            if (node.nodeId == mPressedNodeId) View.VISIBLE else View.GONE

        // Assign text
        holder.text.apply {
            text = node.title
            setTextSize(mTextSizeUnit, mTextDefaultDimension, mPrefSizeMultiplier)
            strikeOut(node.isCurrentlyExpires)
            underline(node.isReferenced)
        }
        // Tags
        holder.tags.apply {
            val tags = node.tags
            if (mShowTags) {
                val tagsAdapter = TagsAdapter(this.context, TagsAdapter.TagViewType.SMALL)
                layoutManager = LinearLayoutManager(
                    context,
                    LinearLayoutManager.HORIZONTAL,
                    false
                )
                adapter = tagsAdapter
                tagsAdapter.setTags(tags)
                tagsAdapter.toggleSelection(isSelected)
                tagsAdapter.onItemClickListener = object : TagsAdapter.OnItemClickListener {
                    override fun onItemClick(item: Tag) {
                        mNodeClickCallback?.onNodeClick(node)
                    }

                    override fun onItemLongClick(item: Tag): Boolean {
                        mNodeClickCallback?.onNodeLongClick(node)
                        return true
                    }
                }
            }
            visibility = if (tags.isNotEmpty()) View.VISIBLE else View.GONE
        }
        // Add meta text to show UUID
        holder.meta.apply {
            val nodeId = node.nodeId.toVisualString()
            if (mShowUUID && nodeId != null) {
                text = nodeId
                setTextSize(mTextSizeUnit, mMetaTextDefaultDimension, mPrefSizeMultiplier)
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }
        // Add path
        node.path?.let { path ->
            holder.path?.apply {
                text = path
                visibility = View.VISIBLE
            }
        } ?: run {
            holder.path?.visibility = View.GONE
        }

        // Assign icon colors
        var iconColor = if (holder.container.isSelected)
            mColorOnSecondary
        else when (node) {
            is GroupInfo -> mTextColor
            is EntryInfo -> mColorSecondary
            else -> mColorSecondary
        }

        // Specific elements for entry
        if (node is EntryInfo) {
            holder.text.text = node.getVisualTitle()
            // Add subText with username
            holder.subText?.apply {
                val username = node.username
                if (mShowUserNames && username.isNotEmpty()) {
                    visibility = View.VISIBLE
                    text = username
                    setTextSize(mTextSizeUnit, mSubTextDefaultDimension, mPrefSizeMultiplier)
                    strikeOut(node.isCurrentlyExpires)
                } else {
                    visibility = View.GONE
                }
            }

            // OTP
            holder.otpDisplay?.setAlwaysVisibleToken(showAllOtpCodes)
            holder.otpDisplay?.setOtpModel(node.otpModel)

            // Attachment
            holder.attachmentIcon?.visibility =
                if (node.containsAttachment()) View.VISIBLE else View.GONE

            // Passkey
            holder.passkeyIcon?.visibility =
                if (node.passkey != null) View.VISIBLE else View.GONE

            // Assign colors
            assignBackgroundColor(holder.container, node)
            assignBackgroundColor(holder.otpDisplay, node)
            val foregroundColor = if (mShowEntryColors) node.foregroundColor else null
            if (!isSelected) {
                if (foregroundColor != null) {
                    holder.text.setTextColor(foregroundColor)
                    holder.subText?.setTextColor(foregroundColor)
                    holder.otpDisplay?.setTokenTextColor(foregroundColor)
                    holder.otpDisplay?.setProgressIndicatorColor(foregroundColor)
                    holder.attachmentIcon?.setColorFilter(foregroundColor)
                    holder.passkeyIcon?.setColorFilter(foregroundColor)
                    holder.meta.setTextColor(foregroundColor)
                    holder.path?.setTextColor(foregroundColor)
                    iconColor = foregroundColor
                } else {
                    holder.text.setTextColor(mTextColor)
                    holder.subText?.setTextColor(mTextColorSecondary)
                    holder.otpDisplay?.setTokenTextColor(mTextColorSecondary)
                    holder.otpDisplay?.setProgressIndicatorColor(mColorSecondary)
                    holder.attachmentIcon?.setColorFilter(mTextColorSecondary)
                    holder.passkeyIcon?.setColorFilter(mTextColorSecondary)
                    holder.meta.setTextColor(mTextColor)
                    holder.path?.setTextColor(mTextColor)
                }
            } else {
                holder.text.setTextColor(mColorOnSecondary)
                holder.subText?.setTextColor(mColorOnSecondary)
                holder.otpDisplay?.setTokenTextColor(mColorOnSecondary)
                holder.otpDisplay?.setProgressIndicatorColor(mColorOnSecondary)
                holder.attachmentIcon?.setColorFilter(mColorOnSecondary)
                holder.passkeyIcon?.setColorFilter(mColorOnSecondary)
                holder.meta.setTextColor(mColorOnSecondary)
                holder.path?.setTextColor(mColorOnSecondary)
            }
        }

        // Add number of entries in groups
        if (node is SortedGroupInfo) {
            if (mShowNumberEntries) {
                holder.numberChildren?.apply {
                    text = node.numberOfChildEntries.toString()
                    setTextSize(mTextSizeUnit, mNumberChildrenTextDefaultDimension, mPrefSizeMultiplier)
                    visibility = View.VISIBLE
                }
            } else {
                holder.numberChildren?.visibility = View.GONE
            }
        }

        // Assign image
        holder.imageIdentifier?.setColorFilter(iconColor)
        holder.icon.apply {
            val brandBitmap = brandBitmapFor(node)
            if (TotpSummary.isSummary(node)) {
                clearColorFilter()
                setImageResource(R.drawable.ic_totp_summary)
            } else if (brandBitmap != null) {
                clearColorFilter()
                setImageBitmap(brandBitmap)
            } else {
                iconDrawableFactory.assignDatabaseIcon(this, node.icon, iconColor)
            }
            // Relative size of the icon
            layoutParams?.apply {
                height = (mIconDefaultDimension * mPrefSizeMultiplier).toInt()
                width = (mIconDefaultDimension * mPrefSizeMultiplier).toInt()
            }
        }

        // Assign drag handle and up/down menu, only for groups in database order
        holder.dragHandle?.let { handle ->
            handle.visibility = if (node is GroupInfo && !TotpSummary.isSummary(node) && isGroupReorderAllowed()) View.VISIBLE else View.GONE
            handle.setOnClickListener { showMoveMenu(handle, node) }
            handle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    onDragHandleStart?.invoke(holder)
                }
                false
            }
        }

        // Assign click
        holder.container.setOnClickListener {
            mNodeClickCallback?.onNodeClick(node)
        }
        holder.container.setOnLongClickListener {
            mNodeClickCallback?.onNodeLongClick(node) ?: false
        }
    }

    /**
     * Called with the view holder of a group when its drag handle is touched, to start a drag
     */
    var onDragHandleStart: ((RecyclerView.ViewHolder) -> Unit)? = null

    /**
     * Groups can be reordered only in database order, with groups listed before entries
     */
    fun isGroupReorderAllowed(): Boolean {
        return sortNode == SortNodeEnum.DB && sortNodeParameters.groupsBefore
    }

    fun isNodeReorderAllowed(): Boolean {
        return sortNode == SortNodeEnum.DB
    }

    private fun displayedSize(): Int {
        return mDisplayOrder?.size ?: mNodeSortedList.size()
    }

    private fun displayedAt(position: Int): SortedNodeInfo {
        return mDisplayOrder?.get(position) ?: mNodeSortedList.get(position)
    }

    /**
     * Start showing a drag order: rows are moved in it without touching the database order.
     */
    fun beginDisplayOrder() {
        if (mDisplayOrder == null) {
            mDisplayOrder = ArrayList<SortedNodeInfo>(mNodeSortedList.size()).also { order ->
                for (position in 0 until mNodeSortedList.size()) {
                    order.add(mNodeSortedList.get(position))
                }
            }
            mDisplayMoved = false
        }
    }

    /**
     * Move a row to another position of the drag order.
     */
    fun moveDisplayed(fromPosition: Int, toPosition: Int) {
        val order = mDisplayOrder ?: return
        if (fromPosition == toPosition) return
        order.add(toPosition, order.removeAt(fromPosition))
        mDisplayMoved = true
        notifyItemMoved(fromPosition, toPosition)
    }

    /**
     * Keep the drag order until the database list is rebuilt with the saved order.
     */
    fun commitDisplayOrder() {
        // The order is replaced by rebuildList once the reorder is saved
    }

    /**
     * Drop the drag order and show the sorted list again.
     */
// Full list reload, a range update would need the old and new positions
    @SuppressLint("NotifyDataSetChanged")
    fun cancelDisplayOrder() {
        if (mDisplayOrder == null) return
        val moved = mDisplayMoved
        mDisplayOrder = null
        mDisplayMoved = false
        if (moved) notifyDataSetChanged()
    }

    /**
     * Index of the node at [position] among the listed nodes of the same kind (groups or entries).
     */
    fun listedIndexAt(position: Int): Int {
        val kind = kindOf(displayedAt(position))
        var index = 0
        for (other in 0 until position) {
            if (kindOf(displayedAt(other)) == kind) index++
        }
        return index
    }

    fun sameKind(node: SortedNodeInfo, other: SortedNodeInfo): Boolean {
        return kindOf(node) == kindOf(other)
    }

    private fun kindOf(node: SortedNodeInfo): Int {
        return when {
            node is GroupInfo && !TotpSummary.isSummary(node) -> KIND_GROUP
            node is GroupInfo -> KIND_SPECIAL_GROUP
            else -> KIND_ENTRY
        }
    }

    /**
     * Darken the row of [node] while its actions are shown, or restore it when [node] is null.
     */
    fun setPressedNode(node: SortedNodeInfo?) {
        val previous = mPressedNodeId?.let { positionOfNodeId(it) } ?: -1
        mPressedNodeId = node?.nodeId
        val current = node?.let { positionOfNodeId(it.nodeId) } ?: -1
        if (previous >= 0) notifyItemChanged(previous)
        if (current >= 0 && current != previous) notifyItemChanged(current)
    }

    /**
     * Position of [node] in the list, or -1 if it is not listed.
     */
    fun positionOf(node: SortedNodeInfo): Int {
        return positionOfNodeId(node.nodeId)
    }

    private fun positionOfNodeId(nodeId: NodeId<*>): Int {
        for (position in 0 until displayedSize()) {
            if (displayedAt(position).nodeId == nodeId) return position
        }
        return -1
    }

    fun isGroupAt(position: Int): Boolean {
        return position >= 0 && position < displayedSize()
                && displayedAt(position).let { it is GroupInfo && !TotpSummary.isSummary(it) }
    }

    fun nodeAt(position: Int): SortedNodeInfo {
        return displayedAt(position)
    }

    /**
     * Number of groups among the listed nodes
     */
    fun groupCount(): Int {
        var count = 0
        for (position in 0 until displayedSize()) {
            val item = displayedAt(position)
            if (item is GroupInfo && !TotpSummary.isSummary(item)) count++
        }
        return count
    }

    /**
     * Index of a listed group among the listed groups, or -1 if the node is not a listed group
     */
    fun groupIndexOf(node: SortedNodeInfo): Int {
        var index = 0
        for (position in 0 until displayedSize()) {
            val item = displayedAt(position)
            if (item is GroupInfo && !TotpSummary.isSummary(item)) {
                if (item.nodeId == node.nodeId) return index
                index++
            }
        }
        return -1
    }

    private fun showMoveMenu(anchor: View, node: SortedNodeInfo) {
        val index = groupIndexOf(node)
        if (index < 0) return
        val popup = PopupMenu(anchor.context, anchor)
        popup.menu.add(Menu.NONE, MENU_MOVE_UP, 0, R.string.group_move_up).isEnabled = index > 0
        popup.menu.add(Menu.NONE, MENU_MOVE_DOWN, 1, R.string.group_move_down).isEnabled =
            index < groupCount() - 1
        popup.setOnMenuItemClickListener { item ->
            val targetIndex = if (item.itemId == MENU_MOVE_UP) index - 1 else index + 1
            mNodeClickCallback?.onGroupReorder(node, targetIndex)
            true
        }
        popup.show()
    }

    private fun assignBackgroundColor(view: View?, entry: EntryInfo) {
        view?.let {
            ViewCompat.setBackgroundTintList(
                view,
                ColorStateList.valueOf(
                    if (!view.isSelected) {
                        (if (mShowEntryColors) entry.backgroundColor else null)
                            ?: mColorSurfaceContainer
                    } else {
                        mColorSecondary
                    }
                )
            )
        }
    }

    override fun getItemCount(): Int {
        return displayedSize()
    }

    /**
     * Assign a listener when a node is clicked
     */
    fun setOnNodeClickListener(nodeClickCallback: NodeClickCallback?) {
        this.mNodeClickCallback = nodeClickCallback
    }

    /**
     * Callback listener to redefine to do an action when a node is clicked
     */
    interface NodeClickCallback {
        fun onNodeClick(node: SortedNodeInfo)
        fun onNodeLongClick(node: SortedNodeInfo): Boolean
        /**
         * Called when a group is moved to another position among its sibling groups
         */
        fun onGroupReorder(node: SortedNodeInfo, targetIndex: Int) {}
    }

    class NodeViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        var container: View = itemView.findViewById(R.id.node_container)
        var imageIdentifier: ImageView? = itemView.findViewById(R.id.node_image_identifier)
        var icon: ImageView = itemView.findViewById(R.id.node_icon)
        var text: TextView = itemView.findViewById(R.id.node_text)
        var subText: TextView? = itemView.findViewById(R.id.node_subtext)
        var tags: RecyclerView = itemView.findViewById(R.id.node_tags_list_view)
        var meta: TextView = itemView.findViewById(R.id.node_meta)
        var path: TextView? = itemView.findViewById(R.id.node_path)
        var otpDisplay: OtpDisplayView? = itemView.findViewById(R.id.node_otp_display)
        var numberChildren: TextView? = itemView.findViewById(R.id.node_child_numbers)
        var attachmentIcon: ImageView? = itemView.findViewById(R.id.node_attachment_icon)
        var passkeyIcon: ImageView? = itemView.findViewById(R.id.node_passkey_icon)
        var dragHandle: View? = itemView.findViewById(R.id.node_drag_handle)
        var pressOverlay: View? = itemView.findViewById(R.id.node_press_overlay)
    }

    companion object {
        private val TAG = NodesAdapter::class.java.name
        private const val MENU_MOVE_UP = 1
        private const val MENU_MOVE_DOWN = 2
        private const val KIND_GROUP = 0
        private const val KIND_ENTRY = 1
        private const val KIND_SPECIAL_GROUP = 2
    }
}
