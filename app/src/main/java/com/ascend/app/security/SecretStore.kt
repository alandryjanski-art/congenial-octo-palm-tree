package com.ascend.app.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

/** Per-provider credentials encrypted with Android Keystore. Preserves legacy OpenRouter key storage. */
class SecretStore(context:Context) {
    private val prefs=context.getSharedPreferences("secure_settings",Context.MODE_PRIVATE)
    private val transformation="AES/GCM/NoPadding"
    private fun alias(provider:String)=if(provider=="openrouter") "ascend_openrouter_key" else "ascend_provider_"+provider
    private fun storageKey(provider:String)=if(provider=="openrouter") "api_key" else "provider_key_"+provider
    private fun key(provider:String):java.security.Key {
        val alias=alias(provider)
        val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        store.getKey(alias,null)?.let { return it }
        val generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }
    private fun validateProvider(provider:String):String {
        val id=provider.lowercase()
        require(id.matches(Regex("[a-z0-9_-]{2,40}"))) { "Nieprawidłowy identyfikator dostawcy." }
        return id
    }
    fun saveProviderKey(provider:String,value:String) {
        val id=validateProvider(provider);val clean=value.trim();val name=storageKey(id)
        if(clean.isBlank()) { prefs.edit().remove(name).apply();return }
        val bytes=clean.toByteArray(Charsets.UTF_8);require(bytes.size<=512) { "Klucz API jest nieprawidłowo długi." }
        val cipher=Cipher.getInstance(transformation).apply { init(Cipher.ENCRYPT_MODE,key(id)) }
        prefs.edit().putString(name,Base64.encodeToString(cipher.iv+cipher.doFinal(bytes),Base64.NO_WRAP)).apply()
    }
    fun providerKey(provider:String):String?=runCatching {
        val id=validateProvider(provider)
        val encoded=prefs.getString(storageKey(id),null) ?: return@runCatching null
        val packed=Base64.decode(encoded,Base64.NO_WRAP);require(packed.size in 29..540)
        val iv=packed.copyOfRange(0,12);val data=packed.copyOfRange(12,packed.size)
        val cipher=Cipher.getInstance(transformation).apply { init(Cipher.DECRYPT_MODE,key(id),GCMParameterSpec(128,iv)) }
        String(cipher.doFinal(data),Charsets.UTF_8).trim().takeIf { it.isNotBlank() }
    }.getOrNull()
    fun hasProviderKey(provider:String)=providerKey(provider)!=null
    fun saveApiKey(value:String)=saveProviderKey("openrouter",value)
    fun apiKey():String?=providerKey("openrouter")
}
