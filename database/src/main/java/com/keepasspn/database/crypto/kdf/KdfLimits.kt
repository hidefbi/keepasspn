package com.keepasspn.database.crypto.kdf

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.io.Serializable

@Parcelize
data class KdfLimits(
    val memory: ULong,
    val parallelism: Long
) : Parcelable, Serializable