package com.example.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalAccountStoreTest {
    private lateinit var store: LocalAccountStore
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() {
        context.getSharedPreferences("local_accounts", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        store = LocalAccountStore(context)
    }

    @Test
    fun `account can sign in after creation and session is local`() {
        val created = store.createAccount(
            email = "User@example.com",
            password = "securePass123",
            displayName = "Test User",
            username = "test_user",
        )

        assertEquals("user@example.com", created.email)
        assertEquals(created, store.currentAccount())
        store.signOut()
        assertNull(store.currentAccount())
        assertEquals(created, store.signIn("USER@example.com", "securePass123"))
        assertEquals(created, store.currentAccount())
    }

    @Test
    fun `wrong password and duplicate local username are rejected`() {
        store.createAccount("one@example.com", "securePass123", "One", "shared_name")

        assertThrows(IllegalArgumentException::class.java) {
            store.signIn("one@example.com", "incorrectPass")
        }
        assertThrows(IllegalStateException::class.java) {
            store.createAccount("two@example.com", "securePass123", "Two", "shared_name")
        }
    }

    @Test
    fun `password hashes differ for different salts`() {
        val password = "securePass123"
        val firstSalt = PasswordHasher.newSalt()
        val secondSalt = PasswordHasher.newSalt()

        assertNotEquals(PasswordHasher.hash(password, firstSalt), PasswordHasher.hash(password, secondSalt))
    }
}
