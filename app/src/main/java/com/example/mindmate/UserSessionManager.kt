package com.example.mindmate

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class UserSessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "mindmate_user_prefs"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_CURRENT_NAME = "current_user_name"
        private const val KEY_CURRENT_EMAIL = "current_user_email"

        private const val PBKDF2_PREFIX = "pbkdf2:"
        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 10_000
        private const val PBKDF2_KEY_BITS = 256
        private const val SALT_BYTES = 16

        private fun nameKey(email: String) = "user_${email.trim().lowercase()}_name"
        private fun hashKey(email: String) = "user_${email.trim().lowercase()}_hash"
    }

    private fun hashPassword(password: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = pbkdf2(password, salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        val encoder = Base64.getEncoder()
        return "$PBKDF2_PREFIX$PBKDF2_ITERATIONS:${encoder.encodeToString(salt)}:${encoder.encodeToString(derived)}"
    }

    private fun pbkdf2(password: String, salt: ByteArray, iterations: Int, keyBits: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, keyBits)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun legacySha256(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(password.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(hashBytes)
    }

    private fun verifyPassword(password: String, storedHash: String): Boolean {
        if (!storedHash.startsWith(PBKDF2_PREFIX)) {
            return MessageDigest.isEqual(
                legacySha256(password).toByteArray(Charsets.UTF_8),
                storedHash.toByteArray(Charsets.UTF_8)
            )
        }
        val parts = storedHash.removePrefix(PBKDF2_PREFIX).split(":")
        if (parts.size != 3) return false
        val iterations = parts[0].toIntOrNull() ?: return false
        if (iterations <= 0) return false
        return try {
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(parts[1])
            val expected = decoder.decode(parts[2])
            val actual = pbkdf2(password, salt, iterations, expected.size * 8)
            MessageDigest.isEqual(actual, expected)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun registerUser(name: String, email: String, password: String) {
        val normalizedEmail = email.trim().lowercase()
        prefs.edit().apply {
            putString(nameKey(normalizedEmail), name)
            putString(hashKey(normalizedEmail), hashPassword(password))

            putBoolean(KEY_IS_LOGGED_IN, true)
            putString(KEY_CURRENT_NAME, name)
            putString(KEY_CURRENT_EMAIL, email.trim())
            apply()
        }
    }

    fun loginUser(email: String, password: String): LoginResult {
        val normalizedEmail = email.trim().lowercase()
        val storedName = prefs.getString(nameKey(normalizedEmail), null)
        val storedHash = prefs.getString(hashKey(normalizedEmail), null)

        return when {
            storedHash == null -> {
                LoginResult.EMAIL_NOT_FOUND
            }
            !verifyPassword(password, storedHash) -> {
                LoginResult.WRONG_PASSWORD
            }
            else -> {
                prefs.edit().apply {
                    putBoolean(KEY_IS_LOGGED_IN, true)
                    putString(KEY_CURRENT_NAME, storedName ?: normalizedEmail.substringBefore("@"))
                    putString(KEY_CURRENT_EMAIL, email.trim())
                    apply()
                }
                LoginResult.SUCCESS
            }
        }
    }

    fun isEmailRegistered(email: String): Boolean {
        val normalizedEmail = email.trim().lowercase()
        return prefs.contains(hashKey(normalizedEmail))
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun getUserName(): String = prefs.getString(KEY_CURRENT_NAME, "") ?: ""

    fun getUserEmail(): String = prefs.getString(KEY_CURRENT_EMAIL, "") ?: ""

    fun updateName(newName: String) {
        val email = getUserEmail().trim().lowercase()
        if (email.isEmpty()) return
        prefs.edit().apply {
            putString(nameKey(email), newName)
            putString(KEY_CURRENT_NAME, newName)
            apply()
        }
    }

    fun logout() {
        prefs.edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, false)
            remove(KEY_CURRENT_NAME)
            remove(KEY_CURRENT_EMAIL)
            apply()
        }
    }

    fun clearAllData() {
        prefs.edit().clear().apply()
    }
}

enum class LoginResult {
    SUCCESS,
    EMAIL_NOT_FOUND,
    WRONG_PASSWORD
}
