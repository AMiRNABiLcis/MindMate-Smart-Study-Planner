package com.example.mindmate

import android.content.Context
import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.atLeastOnce
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.security.MessageDigest
import java.util.Base64

class UserSessionManagerTest {

    @Mock
    lateinit var mockContext: Context

    @Mock
    lateinit var mockPrefs: SharedPreferences

    @Mock
    lateinit var mockEditor: SharedPreferences.Editor

    private val store = mutableMapOf<String, Any?>()
    private lateinit var sessionManager: UserSessionManager

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        store.clear()

        whenever(mockContext.getSharedPreferences("mindmate_user_prefs", Context.MODE_PRIVATE))
            .thenReturn(mockPrefs)
        whenever(mockPrefs.edit()).thenReturn(mockEditor)

        whenever(mockPrefs.contains(any())).thenAnswer { inv ->
            store.containsKey(inv.getArgument<String>(0))
        }
        whenever(mockPrefs.getBoolean(any(), any())).thenAnswer { inv ->
            (store[inv.getArgument<String>(0)] as? Boolean) ?: inv.getArgument<Boolean>(1)
        }
        whenever(mockPrefs.getString(any(), anyOrNull())).thenAnswer { inv ->
            val key = inv.getArgument<String>(0)
            if (store.containsKey(key)) store[key] as? String else inv.getArgument<String?>(1)
        }

        whenever(mockEditor.putString(any(), anyOrNull())).thenAnswer { inv ->
            store[inv.getArgument<String>(0)] = inv.getArgument<String?>(1)
            mockEditor
        }
        whenever(mockEditor.putBoolean(any(), any())).thenAnswer { inv ->
            store[inv.getArgument<String>(0)] = inv.getArgument<Boolean>(1)
            mockEditor
        }
        whenever(mockEditor.remove(any())).thenAnswer { inv ->
            store.remove(inv.getArgument<String>(0))
            mockEditor
        }
        whenever(mockEditor.clear()).thenAnswer {
            store.clear()
            mockEditor
        }

        sessionManager = UserSessionManager(mockContext)
    }

    @Test
    fun registerUser_savesSaltedPbkdf2HashAndLogsIn() {
        sessionManager.registerUser("Alice", "Alice@Example.com", "pass123")

        assertTrue(sessionManager.isLoggedIn())
        assertEquals("Alice", sessionManager.getUserName())
        assertEquals("Alice@Example.com", sessionManager.getUserEmail())
        assertTrue(sessionManager.isEmailRegistered("  alice@example.com "))

        val storedHash = store["user_alice@example.com_hash"] as? String
        assertNotNull(storedHash)
        assertTrue(storedHash!!.startsWith("pbkdf2:"))
        assertNotEquals("pass123", storedHash)
        verify(mockEditor, atLeastOnce()).apply()
    }

    @Test
    fun registerUser_usesDistinctSaltsForSamePassword() {
        sessionManager.registerUser("User1", "u1@test.com", "samePass1")
        sessionManager.registerUser("User2", "u2@test.com", "samePass1")

        val h1 = store["user_u1@test.com_hash"] as String
        val h2 = store["user_u2@test.com_hash"] as String
        assertNotEquals(h1, h2)
    }

    @Test
    fun loginUser_withValidCredentials_succeedsAndRestoresProfile() {
        sessionManager.registerUser("Amir", "amir@example.com", "secret99")
        sessionManager.logout()
        assertFalse(sessionManager.isLoggedIn())

        val result = sessionManager.loginUser("  AMIR@example.com ", "secret99")

        assertEquals(LoginResult.SUCCESS, result)
        assertTrue(sessionManager.isLoggedIn())
        assertEquals("Amir", sessionManager.getUserName())
        assertEquals("AMIR@example.com", sessionManager.getUserEmail())
    }

    @Test
    fun loginUser_withWrongPassword_returnsWrongPassword() {
        sessionManager.registerUser("Amir", "amir@example.com", "secret99")
        sessionManager.logout()

        val result = sessionManager.loginUser("amir@example.com", "wrongPass")

        assertEquals(LoginResult.WRONG_PASSWORD, result)
        assertFalse(sessionManager.isLoggedIn())
    }

    @Test
    fun loginUser_withUnknownEmail_returnsEmailNotFound() {
        val result = sessionManager.loginUser("unknown@example.com", "secret99")

        assertEquals(LoginResult.EMAIL_NOT_FOUND, result)
        assertFalse(sessionManager.isLoggedIn())
    }

    @Test
    fun loginUser_legacySha256Account_stillLogsIn() {
        val legacyDigest = MessageDigest.getInstance("SHA-256")
            .digest("oldpass123".toByteArray(Charsets.UTF_8))
        val legacyHash = Base64.getEncoder().encodeToString(legacyDigest)

        store["user_legacy@example.com_name"] = "Legacy User"
        store["user_legacy@example.com_hash"] = legacyHash

        assertEquals(
            LoginResult.WRONG_PASSWORD,
            sessionManager.loginUser("legacy@example.com", "badpass")
        )
        assertEquals(
            LoginResult.SUCCESS,
            sessionManager.loginUser("legacy@example.com", "oldpass123")
        )
        assertTrue(sessionManager.isLoggedIn())
        assertEquals("Legacy User", sessionManager.getUserName())
    }

    @Test
    fun logout_clearsSessionButKeepsRegisteredAccount() {
        sessionManager.registerUser("Shimaa", "shimaa@example.com", "pass123")
        sessionManager.logout()

        assertFalse(sessionManager.isLoggedIn())
        assertEquals("", sessionManager.getUserName())
        assertEquals("", sessionManager.getUserEmail())
        assertTrue(sessionManager.isEmailRegistered("shimaa@example.com"))
    }

    @Test
    fun updateNameAndClearAllData_updateStoredValues() {
        sessionManager.registerUser("Old Name", "user@example.com", "pass123")
        sessionManager.updateName("New Name")

        assertEquals("New Name", sessionManager.getUserName())
        assertEquals("New Name", store["user_user@example.com_name"])

        sessionManager.clearAllData()
        assertFalse(sessionManager.isLoggedIn())
        assertFalse(sessionManager.isEmailRegistered("user@example.com"))
    }
}
