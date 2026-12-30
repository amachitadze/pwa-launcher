package com.example.data

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.squareup.moshi.Moshi
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** An unlocked vault: the data key is in memory only, until [VaultStore] is told to forget it. */
class OpenVault(val file: VaultFile, val key: ByteArray, val entries: List<VaultEntry>)

/**
 * Keeps the sealed vault in the app's no-backup folder, so Android's own backup never copies it.
 * All calls are slow enough to belong off the main thread.
 */
class VaultStore(context: Context) {
    private val file = File(context.noBackupFilesDir, "vault.json")
    private val prefs = context.getSharedPreferences("vault_device", Context.MODE_PRIVATE)
    private val moshi = Moshi.Builder().build()
    private val vaultAdapter = moshi.adapter(VaultFile::class.java)
    private val entriesAdapter = moshi.adapter(VaultEntries::class.java)

    val exists: Boolean get() = file.exists()

    fun read(): VaultFile? = if (exists) parse(file.readText()) else null

    /** Keeps a sealed vault from elsewhere; it still opens only with its master password. */
    fun adopt(vault: VaultFile) {
        forgetDeviceUnlock()
        file.writeText(toJson(vault))
    }

    fun delete() {
        forgetDeviceUnlock()
        file.delete()
    }

    fun parse(json: String): VaultFile? = runCatching { vaultAdapter.fromJson(json) }.getOrNull()

    fun toJson(vault: VaultFile): String = vaultAdapter.toJson(vault)

    fun create(masterPassword: String): OpenVault {
        val salt = VaultCrypto.randomBytes(16)
        val key = VaultCrypto.randomBytes(32)
        val wrapped = VaultCrypto.seal(VaultCrypto.deriveKey(masterPassword, salt, VaultCrypto.ITERATIONS), key)
        val empty = VaultFile(
            vaultId = UUID.randomUUID().toString(),
            salt = encode(salt),
            iterations = VaultCrypto.ITERATIONS,
            wrappedKey = encode(wrapped),
            data = ""
        )
        forgetDeviceUnlock()
        return write(empty, key, emptyList())
    }

    /** null when the password is wrong. */
    fun unlock(vault: VaultFile, masterPassword: String): OpenVault? = runCatching {
        val derived = VaultCrypto.deriveKey(masterPassword, decode(vault.salt), vault.iterations)
        openWithKey(vault, VaultCrypto.open(derived, decode(vault.wrappedKey)))
    }.getOrNull()

    fun openWithKey(vault: VaultFile, key: ByteArray): OpenVault {
        val plain = VaultCrypto.open(key, decode(vault.data))
        val entries = entriesAdapter.fromJson(String(plain, Charsets.UTF_8))!!.entries
        return OpenVault(vault, key, entries)
    }

    /** Seals [entries] and replaces the file in one step, so a crash cannot leave half a vault. */
    fun write(vault: VaultFile, key: ByteArray, entries: List<VaultEntry>): OpenVault {
        val json = entriesAdapter.toJson(VaultEntries(entries)).toByteArray(Charsets.UTF_8)
        val updated = vault.copy(data = encode(VaultCrypto.seal(key, json)))
        val temporary = File(file.parentFile, "vault.tmp")
        temporary.writeText(toJson(updated))
        if (!temporary.renameTo(file)) {
            file.writeText(temporary.readText())
            temporary.delete()
        }
        return OpenVault(updated, key, entries)
    }

    // --- Unlocking with the fingerprint or the phone's PIN (Android 11 and newer) ---

    val deviceUnlockSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun hasDeviceUnlock(vault: VaultFile): Boolean =
        deviceUnlockSupported && prefs.getString(KEY_VAULT, null) == vault.vaultId

    /**
     * Keeps a second copy of the data key, sealed by a key that the phone releases only for a
     * short while after the owner proves who they are. Call right after such a proof.
     */
    fun enableDeviceUnlock(open: OpenVault) {
        if (!deviceUnlockSupported) return
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, createDeviceKey())
        val sealed = cipher.iv + cipher.doFinal(open.key)
        prefs.edit().putString(KEY_SEALED, encode(sealed)).putString(KEY_VAULT, open.file.vaultId).apply()
    }

    /** Call right after the system confirmed the owner. null when the stored copy is unusable. */
    fun unlockWithDevice(vault: VaultFile): OpenVault? = runCatching {
        val sealed = decode(prefs.getString(KEY_SEALED, null)!!)
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, store.getKey(ALIAS, null) as SecretKey, GCMParameterSpec(128, sealed, 0, 12))
        openWithKey(vault, cipher.doFinal(sealed, 12, sealed.size - 12))
    }.getOrNull()

    fun forgetDeviceUnlock() {
        prefs.edit().clear().apply()
    }

    private fun createDeviceKey(): SecretKey {
        check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(true)
                .setUserAuthenticationParameters(
                    30,
                    KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL
                )
                .build()
        )
        return generator.generateKey()
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)

    private companion object {
        const val ALIAS = "pwa_launcher_vault"
        const val KEY_SEALED = "sealed_key"
        const val KEY_VAULT = "vault_id"
    }
}
