package com.zerox00.browser.web

import android.util.Base64
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

internal object AdapterVerify {
    fun valid(
        publicKey: String,
        data: ByteArray,
        signature: String,
        decode: (String) -> ByteArray = { Base64.decode(it, Base64.DEFAULT) },
    ): Boolean {
        if (publicKey.isBlank() || signature.isBlank()) return false
        return try {
            val key = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(decode(publicKey.trim())))
            val check = Signature.getInstance("SHA256withECDSA")
            check.initVerify(key)
            check.update(data)
            check.verify(decode(signature.trim()))
        } catch (e: GeneralSecurityException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }
}
