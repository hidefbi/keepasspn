package com.keepasspn.database

import androidx.annotation.StringRes

data class ProgressMessage(
    @param:StringRes
    var titleId: Int? = null,
    @param:StringRes
    var messageId: Int? = null,
    @param:StringRes
    var warningId: Int? = null,
    var cancelable: (() -> Unit)? = null
)
