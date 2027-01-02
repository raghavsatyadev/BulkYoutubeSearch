package io.github.raghavsatyadev.support.preferences

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts user-managed YouTube Data API keys at rest with a non-exportable AES-256-GCM key held in
 * the Android Keystore.
 */
internal object ApiKeyCrypto {
  private const val ANDROID_KEYSTORE = "AndroidKeyStore"
  private const val KEY_ALIAS = "bys_youtube_api_keys_v1"
  private const val TRANSFORMATION = "AES/GCM/NoPadding"
  private const val PREFIX = "enc:v1:"
  private const val IV_BYTES = 12
  private const val TAG_BITS = 128

  fun isEncrypted(stored: String): Boolean = stored.startsWith(PREFIX)

  @Synchronized
  fun encrypt(plainJson: String): String {
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
    val iv = cipher.iv
    val ciphertext = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
    val combined = ByteArray(iv.size + ciphertext.size)
    System.arraycopy(iv, 0, combined, 0, iv.size)
    System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
    return PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
  }

  @Synchronized
  fun decryptOrPlain(stored: String): String {
    if (stored.isBlank() || stored == "[]") return "[]"
    if (!stored.startsWith(PREFIX)) return stored
    val combined = Base64.decode(stored.removePrefix(PREFIX), Base64.NO_WRAP)
    if (combined.size <= IV_BYTES) return "[]"
    val iv = combined.copyOfRange(0, IV_BYTES)
    val ciphertext = combined.copyOfRange(IV_BYTES, combined.size)
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(TAG_BITS, iv))
    return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
  }

  private fun getOrCreateSecretKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let {
      return it
    }
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec =
      KeyGenParameterSpec.Builder(
          KEY_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    generator.init(spec)
    return generator.generateKey()
  }
}
