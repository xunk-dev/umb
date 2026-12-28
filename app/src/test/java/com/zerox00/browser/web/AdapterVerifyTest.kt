package com.zerox00.browser.web

import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdapterVerifyTest {
    private val decode: (String) -> ByteArray = { Base64.getMimeDecoder().decode(it) }
    private val pair = KeyPairGenerator.getInstance("EC").apply { initialize(256) }.generateKeyPair()
    private val publicKey = Base64.getEncoder().encodeToString(pair.public.encoded)
    private val data = "{\"version\":2}".toByteArray()

    private fun sign(bytes: ByteArray): String {
        val signer = Signature.getInstance("SHA256withECDSA")
        signer.initSign(pair.private)
        signer.update(bytes)
        return Base64.getEncoder().encodeToString(signer.sign())
    }

    @Test
    fun acceptsTheMatchingSignature() {
        assertTrue(AdapterVerify.valid(publicKey, data, sign(data), decode))
    }

    @Test
    fun rejectsChangedData() {
        assertFalse(AdapterVerify.valid(publicKey, "{\"version\":3}".toByteArray(), sign(data), decode))
    }

    @Test
    fun rejectsAnotherKey() {
        val other = KeyPairGenerator.getInstance("EC").apply { initialize(256) }.generateKeyPair()
        val otherKey = Base64.getEncoder().encodeToString(other.public.encoded)
        assertFalse(AdapterVerify.valid(otherKey, data, sign(data), decode))
    }

    @Test
    fun rejectsEmptyOrBrokenInput() {
        assertFalse(AdapterVerify.valid("", data, sign(data), decode))
        assertFalse(AdapterVerify.valid(publicKey, data, "", decode))
        assertFalse(AdapterVerify.valid(publicKey, data, "!!!", decode))
        assertFalse(AdapterVerify.valid("AAAA", data, sign(data), decode))
    }
}
