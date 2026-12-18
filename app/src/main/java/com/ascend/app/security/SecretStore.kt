package com.ascend.app.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

class SecretStore(context: Context) {
    private val prefs = context.getSharedPreferences("secure_settings", Context.MODE_PRIVATE)
    private val alias = "ascend_openrouter_key"
    private val transformation = "AES/GCM/NoPadding"

    private fun key(): java.security.Key {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        store.getKey(alias, null)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    fun saveApiKey(value: String) {
        val clean = value.trim()
        if (clean.isBlank()) { prefs.edit().remove("api_key").apply(); return }
        val bytes = clean.toByteArray(Charsets.UTF_8)
        require(bytes.size <= 512) { "Klucz API jest nieprawidłowo długi." }
        val cipher = Cipher.getInstance(transformation).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val encrypted = cipher.doFinal(bytes)
        prefs.edit().putString("api_key", Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)).apply()
    }

    fun apiKey(): String? = runCatching {
        val encoded = prefs.getString("api_key", null) ?: return@runCatching null
        val packed = Base64.decode(encoded, Base64.NO_WRAP)
        require(packed.size in 29..540) { "Zapisany klucz API jest uszkodzony." }
        val iv = packed.copyOfRange(0, 12)
        val data = packed.copyOfRange(12, packed.size)
        val cipher = Cipher.getInstance(transformation).apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv)) }
        String(cipher.doFinal(data), Charsets.UTF_8).trim().takeIf { it.isNotBlank() }
    }.getOrNull()
}
