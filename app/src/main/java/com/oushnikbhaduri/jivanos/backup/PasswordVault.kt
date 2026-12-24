package com.oushnikbhaduri.jivanos.backup

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Remembers the backup password, so automatic backups can use it. */
interface PasswordVault {
    fun get(): String?

    /** Null forgets it. */
    fun set(password: String?)
}

/** Stores the password encrypted with a key that never leaves this phone. */
class KeystoreVault(context: Context) : PasswordVault {
    private val state = context.getSharedPreferences("backup-password", Context.MODE_PRIVATE)

    override fun get(): String? {
        val stored = state.getString("password", null) ?: return null
        return try {
            val (nonce, data) = stored.split(":").map { Base64.getDecoder().decode(it) }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, nonce))
            cipher.doFinal(data).decodeToString()
        } catch (_: GeneralSecurityException) {
            null // The key is gone, for example after moving to a new phone. The user sets it again.
        }
    }

    override fun set(password: String?) {
        if (password == null) {
            state.edit().clear().apply()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val encoder = Base64.getEncoder()
        val data = cipher.doFinal(password.encodeToByteArray())
        state.edit().putString("password", "${encoder.encodeToString(cipher.iv)}:${encoder.encodeToString(data)}").apply()
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, purposes)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val ALIAS = "backup-password"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
