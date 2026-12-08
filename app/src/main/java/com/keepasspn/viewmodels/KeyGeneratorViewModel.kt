/*
 * Copyright 2022 Jeremy Jamet / Kunzisoft.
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
package com.keepasspn.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepasspn.utils.clear
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class KeyGeneratorViewModel : ViewModel() {

    private val _keyGenerated = MutableStateFlow<CharArray?>(null)

    val keyGenerated: StateFlow<CharArray?> = _keyGenerated.asStateFlow()

    private val _keyGeneratedValidated = MutableSharedFlow<Unit>()

    /**
     * SharedFlow triggered when the generated key is validated.
     */
    val keyGeneratedValidated: SharedFlow<Unit> = _keyGeneratedValidated.asSharedFlow()

    private val _requireKeyGeneration = MutableSharedFlow<Unit>()

    /**
     * SharedFlow triggered when a key generation is required.
     */
    val requireKeyGeneration: SharedFlow<Unit> = _requireKeyGeneration.asSharedFlow()

    private val _passwordGeneratedValidated = MutableSharedFlow<Unit>()

    /**
     * SharedFlow triggered when the generated password is validated.
     */
    val passwordGeneratedValidated: SharedFlow<Unit> = _passwordGeneratedValidated.asSharedFlow()

    private val _requirePasswordGeneration = MutableSharedFlow<Unit>()

    /**
     * SharedFlow triggered when a password generation is required.
     */
    val requirePasswordGeneration: SharedFlow<Unit> = _requirePasswordGeneration.asSharedFlow()

    private val _passphraseGeneratedValidated = MutableSharedFlow<Unit>()

    val passphraseGeneratedValidated: SharedFlow<Unit> = _passphraseGeneratedValidated.asSharedFlow()

    private val _requirePassphraseGeneration = MutableSharedFlow<Unit>()

    val requirePassphraseGeneration: SharedFlow<Unit> = _requirePassphraseGeneration.asSharedFlow()

    private val _usernameGeneratedValidated = MutableSharedFlow<Unit>()
    val usernameGeneratedValidated: SharedFlow<Unit> = _usernameGeneratedValidated.asSharedFlow()

    private val _requireUsernameGeneration = MutableSharedFlow<Unit>()
    val requireUsernameGeneration: SharedFlow<Unit> = _requireUsernameGeneration.asSharedFlow()

    var isStandalone: Boolean = false

    fun setKeyGenerated(value: CharArray?) {
        _keyGenerated.value = value?.copyOf()
    }

    fun validateKeyGenerated() {
        viewModelScope.launch {
            _keyGeneratedValidated.emit(Unit)
        }
    }

    /**
     * Validate the generated password.
     */
    fun validatePasswordGenerated() {
        viewModelScope.launch {
            _passwordGeneratedValidated.emit(Unit)
        }
    }

    fun validatePassphraseGenerated() {
        viewModelScope.launch {
            _passphraseGeneratedValidated.emit(Unit)
        }
    }

    fun requireKeyGeneration() {
        viewModelScope.launch {
            _requireKeyGeneration.emit(Unit)
        }
    }

    /**
     * Require a password generation.
     */
    fun requirePasswordGeneration() {
        viewModelScope.launch {
            _requirePasswordGeneration.emit(Unit)
        }
    }

    fun requirePassphraseGeneration() {
        viewModelScope.launch {
            _requirePassphraseGeneration.emit(Unit)
        }
    }

    fun validateUsernameGenerated() {
        viewModelScope.launch {
            _usernameGeneratedValidated.emit(Unit)
        }
    }

    fun requireUsernameGeneration() {
        viewModelScope.launch {
            _requireUsernameGeneration.emit(Unit)
        }
    }

    override fun onCleared() {
        _keyGenerated.value?.clear()
    }
}
