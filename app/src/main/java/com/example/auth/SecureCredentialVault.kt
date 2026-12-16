package com.example.auth

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.ContextCompat
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and decrypts the user's "Remember Me" password using a hardware-backed
 * AES-256-GCM key stored in AndroidKeyStore so passwords are never saved in plaintext.
 */
object SecureCredentialVault {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "goat_remember_me_aes_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    fun encryptForRememberMe(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "v1:$ivB64:$dataB64"
        }.getOrDefault("")
    }

    fun decryptRememberMe(storedRecord: String): String {
        if (storedRecord.isBlank()) return ""
        return runCatching {
            val parts = storedRecord.split(":")
            if (parts.size != 3 || parts[0] != "v1") return@runCatching ""
            val iv = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[2], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("")
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }
}

/**
 * Verifies the device owner using whichever passkey/lock method the device has configured:
 * Fingerprint, Face ID, PIN, Pattern, or Device Password.
 */
object DevicePasskeyAuthenticator {

    fun isDevicePasskeyConfigured(context: Context): Boolean {
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            ?: return false
        return keyguard.isDeviceSecure
    }

    /**
     * Launches native Android biometric / device-credential verification (Fingerprint, Face ID,
     * PIN, Pattern, or Password). On Android 7–9 (API 24–28), returns a confirm-credential
     * Intent via [onLaunchLegacyCredentialIntent].
     */
    fun authenticate(
        context: Context,
        title: String,
        subtitle: String,
        onVerified: () -> Unit,
        onError: (String) -> Unit,
        onLaunchLegacyCredentialIntent: (Intent) -> Unit,
    ) {
        if (!isDevicePasskeyConfigured(context)) {
            onError("No screen lock or biometric passkey is set on this device. Please set a Fingerprint, Face ID, PIN, or Pattern in Android Settings first.")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val builder = BiometricPrompt.Builder(context)
                    .setTitle(title)
                    .setSubtitle(subtitle)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                    )
                } else {
                    @Suppress("DEPRECATION")
                    builder.setDeviceCredentialAllowed(true)
                }

                val prompt = builder.build()
                val cancellationSignal = CancellationSignal()
                val executor = ContextCompat.getMainExecutor(context)

                prompt.authenticate(
                    cancellationSignal,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onVerified()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            val isUserCanceled =
                                errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                                    errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                            if (!isUserCanceled) {
                                onError(errString?.toString()?.takeIf { it.isNotBlank() } ?: "Device passkey verification failed.")
                            }
                        }

                        override fun onAuthenticationFailed() {
                            // System prompt stays open and allows retry
                        }
                    },
                )
            }.onFailure { err ->
                onError(err.message ?: "Unable to open device passkey verification.")
            }
        } else {
            val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            @Suppress("DEPRECATION")
            val intent = keyguard?.createConfirmDeviceCredentialIntent(title, subtitle)
            if (intent != null) {
                onLaunchLegacyCredentialIntent(intent)
            } else {
                onError("Unable to open device lock verification on this device.")
            }
        }
    }
}
