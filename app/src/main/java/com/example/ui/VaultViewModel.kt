package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseService
import com.example.data.OpenVault
import com.example.data.VaultEntry
import com.example.data.VaultFile
import com.example.data.VaultStore
import com.example.data.hostOf
import com.example.data.mergeEntries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** State of the password vault. The data key and the entries live here only while unlocked. */
class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val store = VaultStore(application)
    private val cloud = FirebaseService(application)
    private val mutex = Mutex()

    private var open: OpenVault? = null

    /** A login taken from a web page, waiting for the vault to be unlocked. */
    private var pending: VaultEntry? = null

    /** Raised by [lock], so work that was still running cannot unlock the screen again. */
    @Volatile
    private var generation = 0

    private val _entries = MutableStateFlow<List<VaultEntry>?>(null)
    /** null while locked. */
    val entries = _entries.asStateFlow()

    private val _exists = MutableStateFlow(store.exists)
    val exists = _exists.asStateFlow()

    private val _checkingCloud = MutableStateFlow(false)
    /** True while looking for a vault to bring back, so that no second one gets created meanwhile. */
    val checkingCloud = _checkingCloud.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    val cloudReady: Boolean get() = cloud.isLoggedIn
    val cloudConfigured: Boolean get() = cloud.isConfigured
    val deviceUnlockSupported: Boolean get() = store.deviceUnlockSupported

    fun hasDeviceUnlock(): Boolean = store.read()?.let { store.hasDeviceUnlock(it) } == true

    fun clearMessage() {
        _message.value = null
    }

    fun lock() {
        generation++
        open = null
        _entries.value = null
        _message.value = null
        _exists.value = store.exists
    }

    fun saveAfterUnlock(entry: VaultEntry) {
        pending = entry
    }

    fun dropPending() {
        pending = null
    }

    /** Adds the waiting login, or updates the password of the same site and user name. */
    private fun savePending() {
        val entry = pending ?: return
        val current = open ?: return
        pending = null
        val same = current.entries.firstOrNull {
            !it.deleted && hostOf(it.site) == hostOf(entry.site) && it.login.equals(entry.login, ignoreCase = true)
        }
        if (same?.password == entry.password) {
            _message.value = "ეს ლოგინი უკვე შენახულია"
            return
        }
        val saved = same?.copy(password = entry.password, updatedAt = System.currentTimeMillis()) ?: entry
        val entries = current.entries.filterNot { it.id == saved.id } + saved
        show(store.write(current.file, current.key, mergeEntries(entries, emptyList())))
        _message.value = if (same == null) "პაროლი შენახულია" else "პაროლი განახლდა"
    }

    private fun forget() {
        open = null
        _entries.value = null
    }

    private fun work(block: suspend () -> Unit) {
        viewModelScope.launch {
            val started = generation
            mutex.withLock {
                if (started != generation) return@withLock
                _busy.value = true
                _message.value = null
                try {
                    withContext(Dispatchers.IO) { block() }
                    if (started != generation) forget()
                } catch (e: Exception) {
                    _message.value = e.localizedMessage ?: "ოპერაცია ვერ შესრულდა"
                } finally {
                    _busy.value = false
                }
            }
        }
    }

    private fun show(vault: OpenVault) {
        open = vault
        _exists.value = true
        _entries.value = vault.entries.filterNot { it.deleted }
    }

    /** On a phone without a vault, fetches the one the account already has, still sealed. */
    fun fetchFromCloud() {
        if (store.exists || !cloud.isLoggedIn) return
        _checkingCloud.value = true
        viewModelScope.launch {
            mutex.withLock {
                try {
                    withContext(Dispatchers.IO) {
                        val remote = cloud.downloadVault()?.let { store.parse(it) }
                        if (remote != null && !store.exists) store.adopt(remote)
                    }
                } catch (e: Exception) {
                    _message.value = "ღრუბელში საცავის შემოწმება ვერ მოხერხდა"
                } finally {
                    _exists.value = store.exists
                    _checkingCloud.value = false
                }
            }
        }
    }

    fun create(masterPassword: String) = work {
        show(store.create(masterPassword))
        savePending()
        syncWithCloud()
    }

    fun unlock(masterPassword: String) = work {
        val vault = store.read() ?: return@work
        val opened = store.unlock(vault, masterPassword)
        if (opened == null) {
            _message.value = "მთავარი პაროლი არასწორია"
        } else {
            show(opened)
            savePending()
            syncWithCloud()
        }
    }

    fun unlockWithDevice() = work {
        val vault = store.read() ?: return@work
        val opened = store.unlockWithDevice(vault)
        if (opened == null) {
            store.forgetDeviceUnlock()
            _message.value = "შედით მთავარი პაროლით"
        } else {
            show(opened)
            savePending()
            syncWithCloud()
        }
    }

    /** The system has just confirmed the owner. */
    fun enableDeviceUnlock() = work {
        store.enableDeviceUnlock(open ?: return@work)
        _message.value = "ახლა თითის ანაბეჭდით ან PIN-ით გაიხსნება"
    }

    fun save(entry: VaultEntry) = change { entries ->
        entries.filterNot { it.id == entry.id } + entry.copy(updatedAt = System.currentTimeMillis())
    }

    fun delete(entry: VaultEntry) = change { entries ->
        entries.map { if (it.id == entry.id) it.tombstone() else it }
    }

    private fun change(transform: (List<VaultEntry>) -> List<VaultEntry>) = work {
        val current = open ?: return@work
        show(store.write(current.file, current.key, mergeEntries(transform(current.entries), emptyList())))
        syncWithCloud()
    }

    /**
     * Merges with the cloud copy of the same vault and uploads the result, still sealed. A cloud
     * copy of another vault is left alone: overwriting it could destroy someone's only copy.
     */
    private fun syncWithCloud() {
        val current = open ?: return
        if (!cloud.isLoggedIn) return
        try {
            val remote = cloud.downloadVault()?.let { store.parse(it) }
            if (remote != null && remote.vaultId != current.file.vaultId) {
                _message.value = "ღრუბელში სხვა საცავია და არ შევცვლილა"
                return
            }
            var merged = current
            if (remote != null) {
                val theirs = store.openWithKey(remote, current.key).entries
                merged = store.write(current.file, current.key, mergeEntries(current.entries, theirs))
                show(merged)
            }
            cloud.uploadVault(store.toJson(merged.file))
        } catch (e: Exception) {
            _message.value = "შენახულია ტელეფონზე. ღრუბელში ვერ აიტვირთა"
        }
    }

    /** A new phone: fetch the sealed vault and open it with its master password. */
    fun restoreFromCloud(masterPassword: String) = work {
        val json = cloud.downloadVault()
        if (json == null) _message.value = "ღრუბელში საცავი ვერ მოიძებნა" else restore(json, masterPassword)
    }

    fun restoreFromFile(uri: Uri, masterPassword: String) = work {
        val json = getApplication<Application>().contentResolver.openInputStream(uri)
            ?.use { it.readBytes().toString(Charsets.UTF_8) }
        if (json == null) _message.value = "ფაილი ვერ წაიკითხა" else restore(json, masterPassword)
    }

    private fun restore(json: String, masterPassword: String) {
        val vault: VaultFile? = store.parse(json)
        val opened = vault?.let { store.unlock(it, masterPassword) }
        if (opened == null) {
            _message.value = "პაროლი არასწორია ან ფაილი დაზიანებულია"
            return
        }
        // Whatever is already unlocked here is kept, so restoring never loses a password
        val mine = open?.entries.orEmpty()
        store.forgetDeviceUnlock()
        show(store.write(opened.file, opened.key, mergeEntries(mine, opened.entries)))
        _message.value = "საცავი აღდგა"
        savePending()
        syncWithCloud()
    }

    fun exportToFile(uri: Uri) = work {
        val vault = store.read() ?: return@work
        getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
            ?.use { it.write(store.toJson(vault).toByteArray(Charsets.UTF_8)) }
            ?: throw Exception("ფაილი ვერ ჩაიწერა")
        _message.value = "დაშიფრული ასლი შენახულია"
    }
}
