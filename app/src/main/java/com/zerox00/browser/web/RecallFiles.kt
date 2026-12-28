package com.zerox00.browser.web

import android.util.Base64
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val MODE = "AES/GCM/NoPadding"
private const val IV_BYTES = 12
private const val RESERVE = 500L * 1024 * 1024

private fun cipher(mode: Int, key: ByteArray, iv: ByteArray): Cipher =
    Cipher.getInstance(MODE).apply { init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv)) }

internal class RecallFiles(private val folder: File) {
    private val keys = HashMap<String, ByteArray>()

    private fun at(name: String): File = File(folder, File(name).name)

    fun open(name: String, mime: String) {
        folder.mkdirs()
        val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val wrapped = ProxySecret.seal(Base64.encodeToString(key, Base64.NO_WRAP)) ?: return
        keys[name] = key
        at(name).writeText("$wrapped\n${mime.take(100).replace("\n", "")}\n")
    }

    fun part(name: String, data: String) {
        val key = keys[name] ?: return
        if (folder.usableSpace < RESERVE) {
            close(name)
            at(name).delete()
            return
        }
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        val sealed = iv + cipher(Cipher.ENCRYPT_MODE, key, iv).doFinal(Base64.decode(data, Base64.DEFAULT))
        at(name).appendText(Base64.encodeToString(sealed, Base64.NO_WRAP) + "\n")
    }

    fun close(name: String) {
        keys.remove(name)
    }

    fun export(name: String, into: File): String? = try {
        at(name).bufferedReader().use { reader ->
            val key = reader.readLine()?.let { ProxySecret.open(it) }?.let { Base64.decode(it, Base64.NO_WRAP) }
            val mime = reader.readLine()
            if (key == null || mime == null) return null
            into.outputStream().use { out ->
                reader.forEachLine { line ->
                    val bytes = Base64.decode(line, Base64.NO_WRAP)
                    val iv = bytes.copyOf(IV_BYTES)
                    out.write(cipher(Cipher.DECRYPT_MODE, key, iv).doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES))
                }
            }
            mime
        }
    } catch (e: IOException) {
        null
    } catch (e: GeneralSecurityException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    fun delete(names: List<String>) {
        names.forEach { at(it).delete() }
    }

    fun size(name: String): Long = at(name).length() * 3 / 4

    fun mime(name: String): String = try {
        at(name).bufferedReader().use { it.readLine(); it.readLine().orEmpty() }
    } catch (e: IOException) {
        ""
    }
}
