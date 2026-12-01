/*
 * Copyright 2021 Jeremy Jamet / Kunzisoft.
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
package com.keepasspn.activities.fragments

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.RecyclerView
import com.keepasspn.R
import com.keepasspn.adapters.IconPickerAdapter
import com.keepasspn.database.ContextualDatabase
import com.keepasspn.database.element.icon.IconImageDraw
import com.keepasspn.viewmodels.IconPickerViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

abstract class IconFragment<T: IconImageDraw> : DatabaseFragment(),
        IconPickerAdapter.IconPickerListener<T> {

    protected lateinit var iconsGridView: RecyclerView
    protected lateinit var iconPickerAdapter: IconPickerAdapter<T>
    protected var iconActionSelectionMode = false

    protected val iconPickerViewModel: IconPickerViewModel by activityViewModels()

    abstract fun retrieveMainLayoutId(): Int

    abstract fun defineIconList(database: ContextualDatabase?)

    override fun onCreateView(inflater: LayoutInflater,
                              container: ViewGroup?,
                              savedInstanceState: Bundle?): View {
        return inflater.inflate(retrieveMainLayoutId(), container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Retrieve the textColor to tint the icon
        val ta = context?.obtainStyledAttributes(intArrayOf(android.R.attr.textColor))
        val tintColor = ta?.getColor(0, Color.BLACK) ?: Color.BLACK
        ta?.recycle()

        iconsGridView = view.findViewById(R.id.icons_grid_view)
        iconPickerAdapter = IconPickerAdapter(requireContext(), tintColor)
        iconPickerAdapter.iconPickerListener = this
        iconsGridView.adapter = iconPickerAdapter

        resetAppTimeoutWhenViewFocusedOrChanged(view)
    }

    // full refresh kept for now, finer notify calls would need a diff
    @SuppressLint("NotifyDataSetChanged")
    override fun onDatabaseRetrieved(database: ContextualDatabase) {
        iconPickerAdapter.iconDrawableFactory = database.iconDrawableFactory

        CoroutineScope(Dispatchers.IO).launch {
            val populateList = launch {
                iconPickerAdapter.clear()
                defineIconList(database)
            }
            withContext(Dispatchers.Main) {
                populateList.join()
                iconPickerAdapter.notifyDataSetChanged()
            }
        }
    }

    fun onIconDeleteClicked() {
        iconActionSelectionMode = false
    }
}