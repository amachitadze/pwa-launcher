package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppCategory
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

    private val _authLoading = MutableStateFlow(false)
    val authLoading = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError = _authError.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing = _isSyncing.asStateFlow()

    private val _syncSuccessMessage = MutableStateFlow<String?>(null)
    val syncSuccessMessage = _syncSuccessMessage.asStateFlow()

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

        // Clear out legacy auto-seeded default categories ("მთავარი", "სამუშაო", "გართობა")
        // and any duplicates so the user has full freedom without forced default categories
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getAllCategoriesList()
            val legacyNames = setOf("მთავარი", "სამუშაო", "გართობა")
            val seenNames = mutableSetOf<String>()
            existing.forEach { cat ->
                val nameLower = cat.name.trim().lowercase()
                if (legacyNames.contains(cat.name.trim()) || !seenNames.add(nameLower)) {
                    repository.deleteCategory(cat)
                }
            }
        }
    }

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
        }
    }

    fun updateCategory(category: AppCategory, newName: String) {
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
            autoCloudSync()
        }
    }

    fun deleteCategory(category: AppCategory) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCategory(category)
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
            }
        }
    }

    fun addApp(
        urlInput: String,
        customTitle: String = "",
        selectedCategory: String = "ზოგადი",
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
                    cardSize = "1x1",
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
    fun firebaseSignUp(email: String, password: String, onSuccess: () -> Unit = {}) {
        val trimmedEmail = email.trim()
        val trimmedPassword = password.trim()
        if (trimmedEmail.isBlank() || trimmedPassword.isBlank()) {
            _authError.value = "ელ-ფოსტა და პაროლი არ უნდა იყოს ცარიელი"
            return
        }

        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            try {
                withContext(Dispatchers.IO) {
                    firebaseService.signUp(trimmedEmail, trimmedPassword)
                }
                _isFirebaseLoggedIn.value = firebaseService.isLoggedIn
                _firebaseEmail.value = firebaseService.userEmail
                autoCloudSync()
                onSuccess()
            } catch (e: Exception) {
                _authError.value = e.localizedMessage ?: "რეგისტრაცია ვერ მოხერხდა"
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun firebaseSignIn(email: String, password: String, onSuccess: () -> Unit = {}) {
        val trimmedEmail = email.trim()
        val trimmedPassword = password.trim()
        if (trimmedEmail.isBlank() || trimmedPassword.isBlank()) {
            _authError.value = "ელ-ფოსტა და პაროლი არ უნდა იყოს ცარიელი"
            return
        }

        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            try {
                withContext(Dispatchers.IO) {
                    firebaseService.signIn(trimmedEmail, trimmedPassword)
                }
                _isFirebaseLoggedIn.value = firebaseService.isLoggedIn
                _firebaseEmail.value = firebaseService.userEmail
                
                syncFromCloud()
                onSuccess()
            } catch (e: Exception) {
                _authError.value = e.localizedMessage ?: "ავტორიზაცია ვერ მოხერხდა"
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun firebaseLogout() {
        firebaseService.logout()
        _isFirebaseLoggedIn.value = false
        _firebaseEmail.value = null
        _authError.value = null
        _syncSuccessMessage.value = null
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
    fun syncToCloud() {
        if (!firebaseService.isLoggedIn) {
            _errorMessage.value = "ავტორიზაცია აუცილებელია სინქრონიზაციისთვის"
            return
        }

        viewModelScope.launch {
            _isSyncing.value = true
            _syncSuccessMessage.value = null
            try {
                val currentApps = allApps.value
                withContext(Dispatchers.IO) {
                    firebaseService.syncToCloud(currentApps)
                }
                _syncSuccessMessage.value = "მონაცემები წარმატებით აიტვირთა ღრუბელში!"
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "სინქრონიზაცია ვერ მოხერხდა"
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun syncFromCloud() {
        if (!firebaseService.isLoggedIn) {
            _errorMessage.value = "ავტორიზაცია აუცილებელია სინქრონიზაციისთვის"
            return
        }

        viewModelScope.launch {
            _isSyncing.value = true
            _syncSuccessMessage.value = null
            try {
                val cloudApps = withContext(Dispatchers.IO) {
                    firebaseService.fetchFromCloud()
                }
                if (cloudApps.isNotEmpty()) {
                    val currentApps = allApps.value
                    currentApps.forEach { repository.delete(it) }
                    cloudApps.forEach { cloudApp ->
                        repository.insert(
                            PwaApp(
                                title = cloudApp.title,
                                url = cloudApp.url,
                                iconBase64 = cloudApp.iconBase64,
                                addedAt = cloudApp.addedAt,
                                position = cloudApp.position,
                                isFavorite = cloudApp.isFavorite,
                                cardSize = cloudApp.cardSize,
                                category = cloudApp.category
                            )
                        )
                    }
                    _syncSuccessMessage.value = "მონაცემები ჩამოიტვირთა ღრუბლიდან!"
                } else {
                    _syncSuccessMessage.value = "ღრუბელი ცარიელია. შეგიძლიათ ატვირთოთ თქვენი აპები."
                }
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "ღრუბლიდან მონაცემების მიღება ვერ მოხერხდა"
            } finally {
                _isSyncing.value = false
            }
        }
    }

    private fun autoCloudSync() {
        if (firebaseService.isLoggedIn) {
            viewModelScope.launch {
                try {
                    val currentApps = allApps.value
                    withContext(Dispatchers.IO) {
                        firebaseService.syncToCloud(currentApps)
                    }
                } catch (e: Exception) {
                    // Ignore background sync errors
                }
            }
        }
    }
}
