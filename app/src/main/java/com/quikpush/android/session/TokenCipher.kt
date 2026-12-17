// Copyright (c) 2026 Michael Filion
// This code is licensed under the GNU Affero General Public License v3.0, with additional terms in NOTICE.
// SPDX-License-Identifier: AGPL-3.0-only

package com.quikpush.android.session

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * @brief Encrypts the session token at rest with an AES-GCM key held in the Android Keystore.
 */
@Singleton
class TokenCipher @Inject constructor()
{
    /**
     * @brief Encrypts [plain] and returns Base64 of IV followed by ciphertext.
     */
    fun encrypt(plain: ByteArray): String
    {
        val cipher: Cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv: ByteArray = cipher.iv
        val sealed: ByteArray = cipher.doFinal(plain)
        return Base64.encodeToString(iv + sealed, Base64.NO_WRAP)
    }

    /**
     * @brief Decrypts a value from [encrypt].
     * @return The plain bytes, or null when the key is gone or the data was altered.
     */
    fun decrypt(encoded: String): ByteArray?
    {
        return try
        {
            val data: ByteArray = Base64.decode(encoded, Base64.NO_WRAP)
            val cipher: Cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, data, 0, IV_BYTES))
            cipher.doFinal(data, IV_BYTES, data.size - IV_BYTES)
        }
        catch (exception: java.security.GeneralSecurityException)
        {
            // The key can be lost (backup restored to a new device, keystore reset); the user signs in again.
            null
        }
        catch (exception: IllegalArgumentException)
        {
            null
        }
    }

    private fun key(): SecretKey
    {
        val keyStore: KeyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        val existing: SecretKey? = (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null)
        {
            return existing
        }

        val generator: KeyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        val spec: KeyGenParameterSpec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object
    {
        const val KEYSTORE: String = "AndroidKeyStore"
        const val ALIAS: String = "quikpush_session"
        const val TRANSFORMATION: String = "AES/GCM/NoPadding"
        const val IV_BYTES: Int = 12
        const val TAG_BITS: Int = 128
    }
}
