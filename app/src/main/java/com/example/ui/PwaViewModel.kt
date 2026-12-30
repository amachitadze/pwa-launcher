package com.example.ui

import android.webkit.CookieManager
import android.webkit.WebStorage
import com.example.data.VaultStore
import java.io.File
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppCategory
import com.example.data.AppsLayout
import com.example.data.AppUpdate
import com.example.data.UpdateChecker
import androidx.core.content.pm.PackageInfoCompat
import com.example.data.LauncherPrefs
import com.example.data.CloudData
import com.example.data.FirebasePwaApp
import com.example.data.FirebaseService
import com.example.data.PwaApp
import com.example.data.PwaDatabase
import com.example.data.PwaMetadataFetcher
import com.example.data.PwaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class PwaViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: PwaRepository
    val allApps: StateFlow<List<PwaApp>>
    val allCategories: StateFlow<List<AppCategory>>

    private val _isAdding = MutableStateFlow(false)
    val isAdding = _isAdding.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    // --- Firebase Integration States ---
    val firebaseService = FirebaseService(application)
    private val _isFirebaseLoggedIn = MutableStateFlow(firebaseService.isLoggedIn)
    val isFirebaseLoggedIn = _isFirebaseLoggedIn.asStateFlow()

    private val _firebaseEmail = MutableStateFlow(firebaseService.userEmail)
    val firebaseEmail = _firebaseEmail.asStateFlow()

    private val _firebaseName = MutableStateFlow(firebaseService.userName)
    val firebaseName = _firebaseName.asStateFlow()

    private val _signOutProblem = MutableStateFlow<String?>(null)
    val signOutProblem = _signOutProblem.asStateFlow()

    private val _signOutNote = MutableStateFlow<String?>(null)
    val signOutNote = _signOutNote.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError = _authError.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing = _isSyncing.asStateFlow()

    private val _syncSuccessMessage = MutableStateFlow<String?>(null)
    val syncSuccessMessage = _syncSuccessMessage.asStateFlow()

    /** True after sign-in when the phone and the cloud hold different apps. */
    private val _cloudConflict = MutableStateFlow(false)
    val cloudConflict = _cloudConflict.asStateFlow()

    private val syncMutex = Mutex()

    private val prefs = LauncherPrefs(application)
    private val _layouts = MutableStateFlow(prefs.layouts())
    val layouts = _layouts.asStateFlow()
    private val _darkTheme = MutableStateFlow(prefs.darkTheme)
    val darkTheme = _darkTheme.asStateFlow()

    fun setLayout(categories: List<String>, layout: AppsLayout) {
        categories.forEach { prefs.setLayout(it, layout) }
        _layouts.value = prefs.layouts()
    }

    /** null goes back to following the phone. */
    fun setDarkTheme(dark: Boolean?) {
        prefs.darkTheme = dark
        _darkTheme.value = dark
    }

    init {
        val database = PwaDatabase.getDatabase(application)
        repository = PwaRepository(database.pwaAppDao())

        allApps = repository.allApps
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

        allCategories = repository.allCategories
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

        // Drop duplicate category names
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getAllCategoriesList()
            val seenNames = mutableSetOf<String>()
            existing.forEach { cat ->
                val nameLower = cat.name.trim().lowercase()
                if (!seenNames.add(nameLower)) {
                    repository.deleteCategory(cat)
                }
            }
        }
    }

    private val updateChecker = UpdateChecker()
    private val _update = MutableStateFlow<AppUpdate?>(null)
    /** The update to offer right now, if any. */
    val update = _update.asStateFlow()

    private val _updateStatus = MutableStateFlow<String?>(null)
    val updateStatus = _updateStatus.asStateFlow()

    private var lastUpdateCheck = 0L

    /** The app can stay in memory for days, so coming back to it asks again, at most hourly. */
    fun checkForUpdateIfStale() {
        if (System.currentTimeMillis() - lastUpdateCheck > 60 * 60 * 1000L) checkForUpdate(askedByUser = false)
    }

    /** A check the user did not ask for stays silent when it fails or was postponed. */
    fun checkForUpdate(askedByUser: Boolean) {
        lastUpdateCheck = System.currentTimeMillis()
        viewModelScope.launch {
            if (askedByUser) _updateStatus.value = "მოწმდება..."
            try {
                val found = withContext(Dispatchers.IO) {
                    val app = getApplication<Application>()
                    val info = app.packageManager.getPackageInfo(app.packageName, 0)
                    updateChecker.check(PackageInfoCompat.getLongVersionCode(info))
                }
                val postponed = System.currentTimeMillis() < prefs.updatePostponedUntil
                if (found != null && (askedByUser || found.required || !postponed)) _update.value = found
                _updateStatus.value = if (found == null) "უახლესი ვერსია გაქვთ" else "ხელმისაწვდომია ${found.versionName}"
            } catch (e: Exception) {
                if (askedByUser) _updateStatus.value = "ვერ შემოწმდა. შეამოწმეთ ინტერნეტი"
            }
        }
    }

    fun postponeUpdate() {
        prefs.updatePostponedUntil = System.currentTimeMillis() + 3 * 24 * 60 * 60 * 1000L
        _update.value = null
    }

    // After the fields above, which the check uses
    init {
        checkForUpdate(askedByUser = false)
    }

    fun isDesktopMode(url: String) = prefs.isDesktopMode(url)

    fun setDesktopMode(url: String, desktop: Boolean) = prefs.setDesktopMode(url, desktop)

    fun addCategory(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getAllCategoriesList()
            if (existing.any { it.name.equals(trimmed, ignoreCase = true) }) {
                _errorMessage.value = "კატეგორია '$trimmed' უკვე არსებობს"
                return@launch
            }
            val nextPos = existing.size
            repository.insertCategory(AppCategory(name = trimmed, position = nextPos))
            autoCloudSync()
        }
    }

    fun updateCategory(category: AppCategory, newName: String, onRenamed: (String) -> Unit = {}) {
        val trimmed = newName.trim()
        if (trimmed.isBlank() || trimmed.equals(category.name, ignoreCase = true)) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getAllCategoriesList()
            if (existing.any { it.id != category.id && it.name.equals(trimmed, ignoreCase = true) }) {
                _errorMessage.value = "კატეგორია '$trimmed' უკვე არსებობს"
                return@launch
            }
            val oldName = category.name
            repository.updateCategory(category.copy(name = trimmed))
            allApps.value.filter { it.category == oldName }.forEach { app ->
                repository.update(app.copy(category = trimmed))
            }
            prefs.renameLayout(oldName, trimmed)
            _layouts.value = prefs.layouts()
            withContext(Dispatchers.Main) { onRenamed(trimmed) }
            autoCloudSync()
        }
    }

    fun deleteCategory(category: AppCategory) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCategory(category)
            prefs.removeLayout(category.name)
            _layouts.value = prefs.layouts()
            allApps.value.filter { it.category == category.name }.forEach { app ->
                repository.update(app.copy(category = "ზოგადი"))
            }
            autoCloudSync()
        }
    }

    fun moveCategory(fromIndex: Int, toIndex: Int) {
        val current = allCategories.value.toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            viewModelScope.launch(Dispatchers.IO) {
                current.forEachIndexed { index, cat ->
                    repository.updateCategory(cat.copy(position = index))
                }
                autoCloudSync()
            }
        }
    }

    fun addApp(
        urlInput: String,
        customTitle: String = "",
        selectedCategory: String = "ზოგადი",
        cardSize: String = "1x1",
        onFinished: () -> Unit
    ) {
        val rawUrl = urlInput.trim()
        if (rawUrl.isBlank()) {
            _errorMessage.value = "შეიყვანეთ ვალიდური URL"
            return
        }

        val fullUrl = if (!rawUrl.startsWith("http://") && !rawUrl.startsWith("https://")) {
            "https://$rawUrl"
        } else {
            rawUrl
        }

        viewModelScope.launch {
            _isAdding.value = true
            _errorMessage.value = null
            try {
                val metadata = withContext(Dispatchers.IO) {
                    PwaMetadataFetcher.fetchMetadata(fullUrl)
                }

                val finalTitle = if (customTitle.isNotBlank()) {
                    customTitle.trim()
                } else if (metadata.title.isNotBlank()) {
                    metadata.title
                } else {
                    try {
                        val host = java.net.URL(fullUrl).host.removePrefix("www.")
                        host.ifBlank { "ახალი აპი" }
                    } catch (e: Exception) {
                        fullUrl.removePrefix("https://").removePrefix("http://").substringBefore("/")
                    }
                }

                val nextPosition = allApps.value.size
                val newApp = PwaApp(
                    title = finalTitle,
                    url = fullUrl,
                    iconBase64 = metadata.iconBase64,
                    position = nextPosition,
                    isFavorite = false,
                    cardSize = cardSize,
                    category = if (selectedCategory == "ყველა") "ზოგადი" else selectedCategory
                )

                repository.insert(newApp)
                autoCloudSync()
                onFinished()
            } catch (e: Exception) {
                _errorMessage.value = "ვერ მოხერხდა აპის დამატება: ${e.localizedMessage}"
            } finally {
                _isAdding.value = false
            }
        }
    }

    fun toggleFavorite(app: PwaApp) {
        viewModelScope.launch {
            val updated = app.copy(isFavorite = !app.isFavorite)
            repository.update(updated)
            autoCloudSync()
        }
    }

    fun updateCardSize(app: PwaApp, newSize: String) {
        viewModelScope.launch {
            val updated = app.copy(cardSize = newSize)
            repository.update(updated)
            autoCloudSync()
        }
    }

    fun updateAppCategory(app: PwaApp, newCategory: String) {
        viewModelScope.launch {
            val updated = app.copy(category = newCategory)
            repository.update(updated)
            autoCloudSync()
        }
    }

    fun moveApp(fromIndex: Int, toIndex: Int) {
        val currentList = allApps.value.toMutableList()
        if (fromIndex in currentList.indices && toIndex in currentList.indices) {
            val app = currentList.removeAt(fromIndex)
            currentList.add(toIndex, app)

            viewModelScope.launch {
                currentList.forEachIndexed { idx, item ->
                    repository.update(item.copy(position = idx))
                }
                autoCloudSync()
            }
        }
    }

    fun moveAppByIds(fromAppId: Int, toAppId: Int) {
        val currentList = allApps.value.toMutableList()
        val fromIndex = currentList.indexOfFirst { it.id == fromAppId }
        val toIndex = currentList.indexOfFirst { it.id == toAppId }
        if (fromIndex != -1 && toIndex != -1 && fromIndex != toIndex) {
            val app = currentList.removeAt(fromIndex)
            currentList.add(toIndex, app)

            viewModelScope.launch {
                currentList.forEachIndexed { idx, item ->
                    repository.update(item.copy(position = idx))
                }
                autoCloudSync()
            }
        }
    }

    fun deleteApp(app: PwaApp) {
        viewModelScope.launch {
            repository.delete(app)
            autoCloudSync()
        }
    }

    /** Undo of [deleteApp]: the row comes back with its old id and place. */
    fun restoreApp(app: PwaApp) {
        viewModelScope.launch {
            repository.insert(app)
            autoCloudSync()
        }
    }

    fun updateApp(app: PwaApp) {
        viewModelScope.launch {
            repository.update(app)
            autoCloudSync()
        }
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    // --- Firebase Authentication Methods ---
    fun firebaseSignUp(email: String, password: String, name: String = "") =
        withCredentials(email, password, "რეგისტრაცია ვერ მოხერხდა") { e, p -> firebaseService.signUp(e, p, name) }

    fun firebaseSignIn(email: String, password: String) =
        withCredentials(email, password, "ავტორიზაცია ვერ მოხერხდა") { e, p -> firebaseService.signIn(e, p) }

    fun googleSignIn(googleIdToken: String) =
        authenticate("Google-ით შესვლა ვერ მოხერხდა") { firebaseService.signInWithGoogle(googleIdToken) }

    private fun withCredentials(email: String, password: String, fallback: String, action: (String, String) -> Unit) {
        val trimmedEmail = email.trim()
        val trimmedPassword = password.trim()
        if (trimmedEmail.isBlank() || trimmedPassword.isBlank()) {
            _authError.value = "ელ-ფოსტა და პაროლი არ უნდა იყოს ცარიელი"
            return
        }
        authenticate(fallback) { action(trimmedEmail, trimmedPassword) }
    }

    private fun authenticate(fallback: String, action: () -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            _signOutNote.value = null
            try {
                withContext(Dispatchers.IO) { action() }
                _isFirebaseLoggedIn.value = firebaseService.isLoggedIn
                _firebaseEmail.value = firebaseService.userEmail
                _firebaseName.value = firebaseService.userName
                reconcileWithCloud()
            } catch (e: Exception) {
                _authError.value = e.localizedMessage ?: fallback
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun showAuthError(message: String) {
        _authError.value = message
    }

    fun changeName(name: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            try {
                withContext(Dispatchers.IO) { firebaseService.changeName(name) }
                _firebaseName.value = firebaseService.userName
                _syncSuccessMessage.value = "სახელი შენახულია"
                onSuccess()
            } catch (e: Exception) {
                _authError.value = e.localizedMessage ?: "სახელის შენახვა ვერ მოხერხდა"
            } finally {
                _authLoading.value = false
            }
        }
    }

    /**
     * Saves to the cloud, then empties the phone. When saving fails nothing is removed; with
     * [force] the apps are removed anyway, and the password vault always stays.
     */
    fun signOut(force: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSyncing.value = true
            _authError.value = null
            _syncSuccessMessage.value = null
            _signOutProblem.value = null
            try {
                val vaultKept = withContext(Dispatchers.IO) {
                    syncMutex.withLock {
                        if (!force) saveBeforeLeaving()
                        val kept = releaseVault(upload = !force)
                        repository.replaceAll(emptyList(), emptyList())
                        File(getApplication<Application>().noBackupFilesDir, "previews").deleteRecursively()
                        firebaseService.logout()
                        kept
                    }
                }
                // Signing out of the sites too, so the next person does not find them open
                CookieManager.getInstance().removeAllCookies(null)
                WebStorage.getInstance().deleteAllData()
                _isFirebaseLoggedIn.value = false
                _firebaseEmail.value = null
                _firebaseName.value = null
                _cloudConflict.value = false
                _signOutNote.value = if (vaultKept) {
                    "გამოხვედით. პაროლების საცავი ტელეფონზე დარჩა, რადგან ღრუბელში მისი ზუსტი ასლი არ არის."
                } else {
                    "გამოხვედით. ტელეფონი გასუფთავდა."
                }
                onDone()
            } catch (e: Exception) {
                _signOutProblem.value = e.localizedMessage ?: "სინქრონიზაცია ვერ მოხერხდა"
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun dismissSignOutProblem() {
        _signOutProblem.value = null
    }

    /** Before the two sides were ever reconciled, overwriting the cloud could lose apps: add instead. */
    private suspend fun saveBeforeLeaving() {
        if (firebaseService.autoSyncEnabled) {
            upload()
            return
        }
        val cloud = firebaseService.downloadFromCloud()
        val local = localData()
        val known = cloud.apps.map { it.url }.toSet()
        val added = local.apps.filterNot { it.url in known }
            .mapIndexed { index, app -> app.copy(position = cloud.apps.size + index) }
        firebaseService.uploadToCloud(
            CloudData(cloud.apps + added, (cloud.categories + local.categories).distinct())
        )
    }

    /** The vault leaves the phone only when the cloud holds exactly the same one. True when it stays. */
    private fun releaseVault(upload: Boolean): Boolean {
        val store = VaultStore(getApplication<Application>())
        val mine = store.read() ?: return false
        if (!upload) return true
        val remote = firebaseService.downloadVault()
        if (remote == null) {
            firebaseService.uploadVault(store.toJson(mine))
        } else if (store.parse(remote) != mine) {
            return true
        }
        store.delete()
        return false
    }

    fun changeEmail(newEmail: String, currentPassword: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            _syncSuccessMessage.value = null
            try {
                val updatedEmail = withContext(Dispatchers.IO) {
                    firebaseService.changeEmail(newEmail, currentPassword)
                }
                _firebaseEmail.value = updatedEmail
                _syncSuccessMessage.value = "ელ-ფოსტა წარმატებით შეიცვალა: $updatedEmail"
                onSuccess()
            } catch (e: Exception) {
                _authError.value = e.localizedMessage ?: "ელ-ფოსტის შეცვლა ვერ მოხერხდა"
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            _syncSuccessMessage.value = null
            try {
                withContext(Dispatchers.IO) {
                    firebaseService.changePassword(currentPassword, newPassword)
                }
                _syncSuccessMessage.value = "პაროლი წარმატებით შეიცვალა!"
                onSuccess()
            } catch (e: Exception) {
                _authError.value = e.localizedMessage ?: "პაროლის შეცვლა ვერ მოხერხდა"
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun sendPasswordReset(email: String, onSuccess: () -> Unit = {}) {
        val trimmed = email.trim()
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            _syncSuccessMessage.value = null
            try {
                withContext(Dispatchers.IO) {
                    firebaseService.sendPasswordResetEmail(trimmed)
                }
                _syncSuccessMessage.value = "პაროლის აღდგენის ბმული გაიგზავნა ელ-ფოსტაზე: $trimmed"
                onSuccess()
            } catch (e: Exception) {
                _authError.value = e.localizedMessage ?: "აღდგენის ბმულის გაგზავნა ვერ მოხერხდა"
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun clearSyncSuccessMessage() {
        _syncSuccessMessage.value = null
    }

    // --- Firebase Database Synchronization Methods ---

    /** Manual upload: the user decides that this device's data is the right one. */
    fun syncToCloud() {
        runSync("სინქრონიზაცია ვერ მოხერხდა") {
            upload()
            firebaseService.autoSyncEnabled = true
            _cloudConflict.value = false
            _syncSuccessMessage.value = "მონაცემები წარმატებით აიტვირთა ღრუბელში!"
        }
    }

    /** Manual restore: replaces the local data. The screen asks for confirmation first. */
    fun syncFromCloud() {
        runSync("ღრუბლიდან მონაცემების მიღება ვერ მოხერხდა") {
            val cloud = firebaseService.downloadFromCloud()
            if (cloud.apps.isEmpty()) {
                _syncSuccessMessage.value = "ღრუბელი ცარიელია. შეგიძლიათ ატვირთოთ თქვენი აპები."
            } else {
                replaceLocal(cloud)
            }
        }
    }

    /** Keeps the apps of both sides; where both have an address, the phone's version wins. */
    fun mergeWithCloud() {
        _cloudConflict.value = false
        runSync("სიების გაერთიანება ვერ მოხერხდა") {
            val cloud = firebaseService.downloadFromCloud()
            val local = localData()
            val known = local.apps.map { it.url }.toSet()
            val added = cloud.apps.filterNot { it.url in known }
                .mapIndexed { index, app -> app.copy(position = local.apps.size + index) }
            replaceLocal(CloudData(local.apps + added, (local.categories + cloud.categories).distinct()))
            upload()
            _syncSuccessMessage.value = "სიები გაერთიანდა"
        }
    }

    // --- Backup to a file, with or without an account ---

    /** Writes the apps of the chosen categories; with none given, everything. */
    fun exportToFile(uri: android.net.Uri, only: Set<String>? = null) = fileWork("ფაილი ვერ ჩაიწერა") {
        val all = localData()
        val data = if (only == null) {
            all
        } else {
            CloudData(all.apps.filter { it.category in only }, all.categories.filter { it in only })
        }
        val json = backupAdapter.toJson(data)
        val stream = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
            ?: throw Exception("ფაილი ვერ ჩაიწერა")
        stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        "ასლი შენახულია"
    }

    /** With [merge] the apps of the file are added to those here; otherwise they take their place. */
    fun importFromFile(uri: android.net.Uri, merge: Boolean) = fileWork("ფაილი ვერ წაიკითხა") {
        val json = getApplication<Application>().contentResolver.openInputStream(uri)
            ?.use { it.readBytes().toString(Charsets.UTF_8) }
        val data = json?.let { runCatching { backupAdapter.fromJson(it) }.getOrNull() }
        // An empty list would wipe the phone, so a wrong file must never get that far
        if (data == null || data.apps.isEmpty()) throw Exception("ეს ფაილი აპების ასლი არ არის")
        var added = 0
        syncMutex.withLock {
            if (merge) added = addFrom(data) else writeLocal(data)
        }
        autoCloudSync()
        if (merge) "დაემატა $added აპი" else "აპები აღდგა ფაილიდან"
    }

    /** Adds what is missing here and leaves the existing apps as they are. */
    private suspend fun addFrom(data: CloudData): Int {
        val local = repository.getAllAppsList()
        val known = local.map { it.url }.toMutableSet()
        var position = (local.maxOfOrNull { it.position } ?: -1) + 1
        var added = 0
        data.apps.sortedBy { it.position }.forEach {
            if (known.add(it.url)) {
                repository.insert(
                    PwaApp(
                        title = it.title,
                        url = it.url,
                        iconBase64 = it.iconBase64,
                        addedAt = it.addedAt,
                        position = position++,
                        isFavorite = it.isFavorite,
                        cardSize = it.cardSize,
                        category = it.category
                    )
                )
                added++
            }
        }
        val categories = repository.getAllCategoriesList()
        var next = categories.size
        (data.categories + data.apps.map { it.category })
            .distinct()
            .filter { name -> name != "ზოგადი" && categories.none { it.name.equals(name, ignoreCase = true) } }
            .forEach { repository.insertCategory(AppCategory(name = it, position = next++)) }
        return added
    }

    private val _backupMessage = MutableStateFlow<String?>(null)
    val backupMessage = _backupMessage.asStateFlow()

    private val backupAdapter
        get() = com.squareup.moshi.Moshi.Builder().build().adapter(CloudData::class.java)

    private fun fileWork(fallback: String, block: suspend () -> String) {
        viewModelScope.launch {
            _backupMessage.value = try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: Exception) {
                e.localizedMessage ?: fallback
            }
        }
    }

    fun dismissCloudConflict() {
        _cloudConflict.value = false
    }

    /** First contact after sign-in: never overwrite either side when both hold apps. */
    private fun reconcileWithCloud() {
        runSync("ღრუბელთან შედარება ვერ მოხერხდა") {
            val cloud = firebaseService.downloadFromCloud()
            val local = localData()
            when {
                cloud.apps.isEmpty() -> {
                    upload()
                    firebaseService.autoSyncEnabled = true
                }
                local.apps.isEmpty() -> replaceLocal(cloud)
                local == cloud -> firebaseService.autoSyncEnabled = true
                else -> _cloudConflict.value = true
            }
        }
    }

    private fun runSync(fallback: String, block: suspend () -> Unit) {
        if (!firebaseService.isLoggedIn) {
            _errorMessage.value = "ავტორიზაცია აუცილებელია სინქრონიზაციისთვის"
            return
        }

        viewModelScope.launch {
            _isSyncing.value = true
            _authError.value = null
            _syncSuccessMessage.value = null
            try {
                withContext(Dispatchers.IO) { syncMutex.withLock { block() } }
            } catch (e: Exception) {
                // The control center shows authError; the main screen shows errorMessage.
                val message = e.localizedMessage ?: fallback
                _authError.value = message
                _errorMessage.value = message
            } finally {
                _isSyncing.value = false
            }
        }
    }

    private suspend fun localData(): CloudData = CloudData(
        apps = repository.getAllAppsList().map {
            FirebasePwaApp(
                title = it.title,
                url = it.url,
                iconBase64 = it.iconBase64,
                addedAt = it.addedAt,
                position = it.position,
                isFavorite = it.isFavorite,
                cardSize = it.cardSize,
                category = it.category
            )
        },
        categories = repository.getAllCategoriesList().map { it.name }
    )

    private suspend fun upload() {
        firebaseService.uploadToCloud(localData())
    }

    private suspend fun replaceLocal(cloud: CloudData) {
        writeLocal(cloud)
        firebaseService.autoSyncEnabled = true
        _syncSuccessMessage.value = "მონაცემები ჩამოიტვირთა ღრუბლიდან!"
    }

    private suspend fun writeLocal(cloud: CloudData) {
        val apps = cloud.apps.map {
            PwaApp(
                title = it.title,
                url = it.url,
                iconBase64 = it.iconBase64,
                addedAt = it.addedAt,
                position = it.position,
                isFavorite = it.isFavorite,
                cardSize = it.cardSize,
                category = it.category
            )
        }
        // Backups made before categories were synced only name them on the apps.
        val names = (cloud.categories + apps.map { it.category })
            .filter { it != "ზოგადი" }
            .distinct()
        repository.replaceAll(apps, names.mapIndexed { index, name -> AppCategory(name = name, position = index) })
    }

    private fun autoCloudSync() {
        if (!firebaseService.isLoggedIn || !firebaseService.autoSyncEnabled) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // One upload at a time, each reading the database after the previous one finished.
                syncMutex.withLock { if (firebaseService.isLoggedIn) upload() }
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "სინქრონიზაცია ვერ მოხერხდა"
            }
        }
    }
}
