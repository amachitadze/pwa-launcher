package com.example

import com.example.data.PasswordGenerator
import com.example.data.VaultCrypto
import com.example.data.VaultEntry
import com.example.data.mayFill
import com.example.data.mergeEntries
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultTest {
    @Test
    fun derivedKeyMatchesThePlatformImplementation() {
        val salt = "salt-salt-salt-1".toByteArray()
        for ((iterations, length) in listOf(1 to 32, 2 to 32, 1000 to 48)) {
            val expected = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(PBEKeySpec("მთავარი password".toCharArray(), salt, iterations, length * 8))
                .encoded
            assertArrayEquals(expected, VaultCrypto.deriveKey("მთავარი password", salt, iterations, length))
        }
    }

    @Test
    fun sealedDataOpensOnlyWithTheSameKeyAndUnchanged() {
        val key = VaultCrypto.randomBytes(32)
        val plain = "secret".toByteArray()
        val sealed = VaultCrypto.seal(key, plain)

        assertArrayEquals(plain, VaultCrypto.open(key, sealed))
        assertThrows(Exception::class.java) { VaultCrypto.open(VaultCrypto.randomBytes(32), sealed) }
        sealed[sealed.lastIndex] = (sealed.last().toInt() xor 1).toByte()
        assertThrows(Exception::class.java) { VaultCrypto.open(key, sealed) }
    }

    @Test
    fun mergeKeepsTheNewestVersionAndRemembersDeletions() {
        val old = VaultEntry(id = "a", site = "a.com", login = "me", password = "1", updatedAt = 1)
        val changed = old.copy(password = "2", updatedAt = 2)
        val other = VaultEntry(id = "b", site = "b.com", login = "me", password = "3", updatedAt = 1)

        assertEquals("2", mergeEntries(listOf(old, other), listOf(changed)).first { it.id == "a" }.password)
        val removed = mergeEntries(listOf(changed), listOf(changed.tombstone(now = 3))).single()
        assertTrue(removed.deleted)
        assertEquals("", removed.password)
    }

    @Test
    fun passwordsAreFilledOnlyIntoTheSavedSiteOverHttps() {
        assertTrue(mayFill("github.com", "https://github.com/login"))
        assertTrue(mayFill("https://www.github.com", "https://gist.github.com/x"))
        assertFalse(mayFill("github.com", "http://github.com/login"))
        assertFalse(mayFill("github.com", "https://github.com.evil.example/login"))
        assertFalse(mayFill("github.com", "https://evilgithub.com"))
        assertFalse(mayFill("github.com", "https://github.com@evil.example/"))
        assertFalse(mayFill("gist.github.com", "https://github.com"))
        assertFalse(mayFill("com", "https://github.com"))
    }

    @Test
    fun generatedPasswordsContainEveryChosenKind() {
        repeat(200) {
            val password = PasswordGenerator.generate(12, upper = true, digits = true, symbols = true, avoidLookAlike = true)
            assertEquals(12, password.length)
            assertTrue(password.any { it.isLowerCase() })
            assertTrue(password.any { it.isUpperCase() })
            assertTrue(password.any { it.isDigit() })
            assertTrue(password.any { !it.isLetterOrDigit() })
            assertFalse(password.any { it in "0O1lI" })
        }
        assertTrue(PasswordGenerator.generate(20, false, false, false, false).all { it.isLowerCase() })
    }
}
