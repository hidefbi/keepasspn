package com.keepasspn.biometric

import androidx.annotation.StringRes
import javax.crypto.Cipher

data class DeviceUnlockCryptoPrompt(
    var type: DeviceUnlockCryptoPromptType,
    var cipher: Cipher,
    @param:StringRes var titleId: Int,
    @param:StringRes var descriptionId: Int? = null,
    var isDeviceCredentialOperation: Boolean,
    var isBiometricOperation: Boolean
) {
    fun isOldCredentialOperation(): Boolean {
        return !isBiometricOperation && isDeviceCredentialOperation
    }
}

enum class DeviceUnlockCryptoPromptType {
    CREDENTIAL_ENCRYPTION, CREDENTIAL_DECRYPTION
}