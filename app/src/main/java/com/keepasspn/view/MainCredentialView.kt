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
package com.keepasspn.view

import android.content.Context
import android.net.Uri
import android.os.Parcel
import android.os.Parcelable
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import com.keepasspn.R
import com.keepasspn.activities.helpers.ExternalFileHelper
import com.keepasspn.activities.helpers.setOpenDocumentClickListener
import com.keepasspn.database.MainCredential
import com.keepasspn.hardware.HardwareKey
import com.keepasspn.model.CredentialStorage
import com.keepasspn.utils.KeyboardUtil.showKeyboard
import com.keepasspn.utils.clear
import com.keepasspn.utils.toCharArrayCopy

class MainCredentialView @JvmOverloads constructor(context: Context,
                                                   attrs: AttributeSet? = null,
                                                   defStyle: Int = 0)
    : FrameLayout(context, attrs, defStyle) {

    private var checkboxPasswordView: CompoundButton
    private var passwordTextView: EditText
    private var checkboxKeyFileView: CompoundButton
    private var keyFileSelectionView: KeyFileSelectionView
    private var checkboxHardwareView: CompoundButton
    private var hardwareKeySelectionView: HardwareKeySelectionView
    private var passwordLayout: View
    private var passwordCard: View
    private var keyFileCard: View
    private var hardwareCard: View

    var onConditionToStoreCredentialChanged: ((CredentialStorage, verified: Boolean) -> Unit)? = null
    var onValidateListener: (() -> Unit)? = null

    private var mCredentialStorage: CredentialStorage = CredentialStorage.PASSWORD

    init {
        val inflater = context.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater?
        inflater?.inflate(R.layout.view_main_credentials, this)

        checkboxPasswordView = findViewById(R.id.password_checkbox)
        passwordTextView = findViewById(R.id.password_text_view)
        checkboxKeyFileView = findViewById(R.id.keyfile_checkbox)
        keyFileSelectionView = findViewById(R.id.keyfile_selection)
        checkboxHardwareView = findViewById(R.id.hardware_key_checkbox)
        hardwareKeySelectionView = findViewById(R.id.hardware_key_selection)
        passwordLayout = findViewById(R.id.password_input_layout)
        passwordCard = findViewById(R.id.password_card)
        keyFileCard = findViewById(R.id.keyfile_card)
        hardwareCard = findViewById(R.id.hardware_card)
        passwordCard.background = UnlockSkin.card(context, 0)
        keyFileCard.background = UnlockSkin.card(context, 1)
        hardwareCard.background = UnlockSkin.card(context, 2)
        passwordLayout.background = UnlockSkin.field(context)

        val onEditorActionListener = object : TextView.OnEditorActionListener {
            override fun onEditorAction(v: TextView?, actionId: Int, event: KeyEvent?): Boolean {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    validateCredential()
                    return true
                }
                return false
            }
        }

        passwordTextView.setOnEditorActionListener(onEditorActionListener)
        passwordTextView.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {}

            override fun onTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {}

            override fun afterTextChanged(editable: Editable) {
                if (editable.toString().isNotEmpty() && !checkboxPasswordView.isChecked)
                    checkboxPasswordView.isChecked = true
            }
        })
        passwordTextView.setOnKeyListener { _, _, keyEvent ->
            var handled = false
            if (keyEvent.action == KeyEvent.ACTION_DOWN
                && keyEvent?.keyCode == KeyEvent.KEYCODE_ENTER
            ) {
                validateCredential()
                handled = true
            }
            handled
        }

        checkboxPasswordView.setOnCheckedChangeListener { _, _ ->
            updateCard(passwordCard, passwordLayout, checkboxPasswordView.isChecked)
            onConditionToStoreCredentialChanged?.invoke(
                mCredentialStorage,
                conditionToStoreCredential()
            )
        }
        checkboxKeyFileView.setOnCheckedChangeListener { _, checked ->
            if (checked) {
                if (keyFileSelectionView.uri == null) {
                    checkboxKeyFileView.isChecked = false
                }
            }
            updateCard(keyFileCard, keyFileSelectionView, checkboxKeyFileView.isChecked)
            onConditionToStoreCredentialChanged?.invoke(
                mCredentialStorage,
                conditionToStoreCredential()
            )
        }
        checkboxHardwareView.setOnCheckedChangeListener { _, checked ->
            if (checked) {
                if (hardwareKeySelectionView.hardwareKey == null) {
                    checkboxHardwareView.isChecked = false
                }
            }
            updateCard(hardwareCard, hardwareKeySelectionView, checkboxHardwareView.isChecked)
            onConditionToStoreCredentialChanged?.invoke(
                mCredentialStorage,
                conditionToStoreCredential()
            )
        }

        hardwareKeySelectionView.selectionListener = { _ ->
            checkboxHardwareView.isChecked = true
        }
        updateCard(passwordCard, passwordLayout, checkboxPasswordView.isChecked)
        updateCard(keyFileCard, keyFileSelectionView, checkboxKeyFileView.isChecked)
        updateCard(hardwareCard, hardwareKeySelectionView, checkboxHardwareView.isChecked)
    }

    private fun updateCard(card: View, body: View, checked: Boolean) {
        card.isActivated = checked
        body.alpha = if (checked) 1f else 0.5f
    }

    fun validateCredential() {
        onValidateListener?.invoke()
    }

    fun populatePasswordTextView(text: CharArray?) {
        if (text == null) {
            passwordTextView.setText("")
            if (checkboxPasswordView.isChecked)
                checkboxPasswordView.isChecked = false
        } else {
            passwordTextView.setCharArray(text)
            if (!checkboxPasswordView.isChecked)
                checkboxPasswordView.isChecked = true
        }
    }

    fun populateKeyFileView(uri: Uri?) {
        if (uri == null || uri.toString().isEmpty()) {
            keyFileSelectionView.uri = null
            if (checkboxKeyFileView.isChecked)
                checkboxKeyFileView.isChecked = false
        } else {
            keyFileSelectionView.uri = uri
            if (!checkboxKeyFileView.isChecked)
                checkboxKeyFileView.isChecked = true
        }
    }

    fun populateHardwareKeyView(hardwareKey: HardwareKey?) {
        if (hardwareKey == null) {
            hardwareKeySelectionView.hardwareKey = null
            if (checkboxHardwareView.isChecked)
                checkboxHardwareView.isChecked = false
        } else {
            hardwareKeySelectionView.hardwareKey = hardwareKey
            if (!checkboxHardwareView.isChecked)
                checkboxHardwareView.isChecked = true
        }
    }

    fun setOpenKeyfileClickListener(externalFileHelper: ExternalFileHelper?) {
        keyFileSelectionView.setOpenDocumentClickListener(externalFileHelper)
    }

    fun isFill(): Boolean {
        return checkboxPasswordView.isChecked
                || (checkboxKeyFileView.isChecked && keyFileSelectionView.uri != null)
                || (checkboxHardwareView.isChecked && hardwareKeySelectionView.hardwareKey != null)
    }

    fun getMainCredential(): MainCredential {
        return MainCredential().apply {
            this.password = if (checkboxPasswordView.isChecked) {
                passwordTextView.text.toCharArrayCopy()
            } else null
            this.keyFileUri = if (checkboxKeyFileView.isChecked)
                keyFileSelectionView.uri else null
            this.hardwareKey = if (checkboxHardwareView.isChecked)
                hardwareKeySelectionView.hardwareKey else null
        }
    }

    fun conditionToStoreCredential(): Boolean {
        return when (mCredentialStorage) {
            CredentialStorage.PASSWORD -> checkboxPasswordView.isChecked
            CredentialStorage.KEY_FILE -> false
            CredentialStorage.HARDWARE_KEY -> false
        }
    }

    fun retrieveCredentialForStorage(listener: CredentialStorageListener): ByteArray? {
        return when (mCredentialStorage) {
            CredentialStorage.PASSWORD -> {
                val password = CharArray(passwordTextView.length())
                android.text.TextUtils.getChars(passwordTextView.text, 0, passwordTextView.length(), password, 0)
                val res = listener.passwordToStore(password)
                password.clear()
                res
            }
            CredentialStorage.KEY_FILE -> listener.keyfileToStore(keyFileSelectionView.uri)
            CredentialStorage.HARDWARE_KEY -> listener.hardwareKeyToStore()
        }
    }

    interface CredentialStorageListener {
        fun passwordToStore(password: CharArray?): ByteArray?
        fun keyfileToStore(keyfile: Uri?): ByteArray?
        fun hardwareKeyToStore(): ByteArray?
    }

    fun requestPasswordFocus() {
        passwordTextView.requestFocusFromTouch()
        onConditionToStoreCredentialChanged?.invoke(
            mCredentialStorage,
            conditionToStoreCredential()
        )
    }

    // Select the password field and open keyboard, call it once the window has focus
    fun focusPasswordFieldAndOpenKeyboard() {
        passwordTextView.requestFocusFromTouch()
        passwordTextView.showKeyboard()
    }

    override fun onSaveInstanceState(): Parcelable {
        val superState = super.onSaveInstanceState()
        val saveState = SavedState(superState)
        saveState.mCredentialStorage = this.mCredentialStorage
        return saveState
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is SavedState) {
            super.onRestoreInstanceState(state)
            return
        }
        super.onRestoreInstanceState(state.superState)
        this.mCredentialStorage = state.mCredentialStorage ?: CredentialStorage.DEFAULT
    }

    internal class SavedState : BaseSavedState {
        var mCredentialStorage: CredentialStorage? = null

        constructor(superState: Parcelable?) : super(superState) {}

        private constructor(parcel: Parcel) : super(parcel) {
            mCredentialStorage = CredentialStorage.getFromOrdinal(parcel.readInt())
        }

        override fun writeToParcel(out: Parcel, flags: Int) {
            super.writeToParcel(out, flags)
            out.writeInt(mCredentialStorage?.ordinal ?: 0)
        }

        companion object CREATOR : Parcelable.Creator<SavedState> {
            override fun createFromParcel(parcel: Parcel): SavedState {
                return SavedState(parcel)
            }

            override fun newArray(size: Int): Array<SavedState?> {
                return arrayOfNulls(size)
            }
        }
    }
}