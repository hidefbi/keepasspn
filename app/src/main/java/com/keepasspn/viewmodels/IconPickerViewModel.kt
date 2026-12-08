package com.keepasspn.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepasspn.database.element.icon.IconImageCustom
import com.keepasspn.database.element.icon.IconImageStandard
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class IconPickerViewModel : ViewModel() {

    private val _standardIconPicked = MutableSharedFlow<IconImageStandard>()
    val standardIconPicked: SharedFlow<IconImageStandard> = _standardIconPicked.asSharedFlow()

    private val _customIconPicked = MutableSharedFlow<IconImageCustom>()
    val customIconPicked: SharedFlow<IconImageCustom> = _customIconPicked.asSharedFlow()

    private val _customIconsSelected = MutableStateFlow<List<IconImageCustom>>(emptyList())
    val customIconsSelected: StateFlow<List<IconImageCustom>> = _customIconsSelected.asStateFlow()

    private val _customIconAdded = MutableSharedFlow<IconCustomState>()
    val customIconAdded: SharedFlow<IconCustomState> = _customIconAdded.asSharedFlow()

    private val _customIconRemoved = MutableSharedFlow<IconCustomState>()
    val customIconRemoved: SharedFlow<IconCustomState> = _customIconRemoved.asSharedFlow()

    private val _customIconUpdated = MutableSharedFlow<IconCustomState>()
    val customIconUpdated: SharedFlow<IconCustomState> = _customIconUpdated.asSharedFlow()

    fun pickStandardIcon(icon: IconImageStandard) {
        viewModelScope.launch {
            _standardIconPicked.emit(icon)
        }
    }

    fun pickCustomIcon(icon: IconImageCustom) {
        viewModelScope.launch {
            _customIconPicked.emit(icon)
        }
    }

    fun selectCustomIcons(icons: List<IconImageCustom>) {
        _customIconsSelected.value = icons
    }

    fun deselectAllCustomIcons() {
        _customIconsSelected.value = emptyList()
    }

    fun addCustomIcon(customIcon: IconCustomState) {
        viewModelScope.launch {
            _customIconAdded.emit(customIcon)
        }
    }

    fun removeCustomIcon(customIcon: IconCustomState) {
        viewModelScope.launch {
            _customIconRemoved.emit(customIcon)
        }
    }

    fun updateCustomIcon(customIcon: IconCustomState) {
        viewModelScope.launch {
            _customIconUpdated.emit(customIcon)
        }
    }

    data class IconCustomState(
        var iconCustom: IconImageCustom? = null,
        var error: Boolean = true,
        var errorStringId: Int = -1,
        var errorConsumed: Boolean = false,
    )
}
