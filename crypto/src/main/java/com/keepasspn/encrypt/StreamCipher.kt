package com.keepasspn.encrypt

import org.bouncycastle.crypto.CipherParameters
import org.bouncycastle.crypto.DataLengthException

class StreamCipher(private val streamCipher: org.bouncycastle.crypto.StreamCipher) {
    @Throws(IllegalArgumentException::class)
    fun init(forEncryption: Boolean, params: CipherParameters?) {
        streamCipher.init(forEncryption, params)
    }

    @Throws(DataLengthException::class)
    fun processBytes(data: ByteArray): ByteArray {
        val size = data.size
        val out = ByteArray(size)
        streamCipher.processBytes(data, 0, size, out, 0)
        return out
    }
}