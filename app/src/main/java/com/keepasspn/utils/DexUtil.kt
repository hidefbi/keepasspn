package com.keepasspn.utils

import android.content.res.Configuration

object DexUtil {

    // Determine if the current environment is in DeX mode. Always returns false on non-Samsung
    // devices.
    fun isDexMode(config: Configuration): Boolean {
        // This is the documented way to check this: https://developer.samsung.com/samsung-dex/modify-optimizing.html
        return try {
            val configClass = config.javaClass
            val enabledConstant = configClass.getField("SEM_DESKTOP_MODE_ENABLED").getInt(configClass)
            val enabledField = configClass.getField("semDesktopModeEnabled").getInt(config)
            val isEnabled = enabledConstant == enabledField


            isEnabled
        } catch (e: Exception) {
            false
        }
    }
}