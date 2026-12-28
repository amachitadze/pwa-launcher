package com.example.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.SharedLinkPayload
import com.example.data.AppCategory
import com.example.data.PwaApp

// Dynamic Bento theme palette (supports Light & Dark modes)
data class BentoStyle(
    val bgGradientLight: List<Color>,
    val bgGradientDark: List<Color>,
    val accentLight: Color,
    val accentDark: Color,
    val textLight: Color,
    val textDark: Color,
    val secondaryLight: Color,
    val secondaryDark: Color,
    val iconBgLight: Color,
    val iconBgDark: Color
)

val LUXURY_BENTO_THEMES = listOf(
    // 1. Soft Ice Cloud / Slate
    BentoStyle(
        bgGradientLight = listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9)),
        bgGradientDark = listOf(Color(0xFF1E293B), Color(0xFF0F172A)),
        accentLight = Color(0xFF0284C7),
        accentDark = Color(0xFF38BDF8),
        textLight = Color(0xFF0F172A),
        textDark = Color(0xFFF8FAFC),
        secondaryLight = Color(0xFF64748B),
        secondaryDark = Color(0xFF94A3B8),
        iconBgLight = Color(0xFFF8FAFC),
        iconBgDark = Color(0xFF38BDF8).copy(alpha = 0.15f)
    ),
    // 2. Soft Warm Linen / Amber
    BentoStyle(
        bgGradientLight = listOf(Color(0xFFFFFFFF), Color(0xFFFFFBEB)),
        bgGradientDark = listOf(Color(0xFF262017), Color(0xFF17130E)),
        accentLight = Color(0xFFD97706),
        accentDark = Color(0xFFFCD34D),
        textLight = Color(0xFF0F172A),
        textDark = Color(0xFFF8FAFC),
        secondaryLight = Color(0xFF64748B),
        secondaryDark = Color(0xFFD4B895),
        iconBgLight = Color(0xFFF8FAFC),
        iconBgDark = Color.White.copy(alpha = 0.15f)
    ),
    // 3. Soft Lavender Mist
    BentoStyle(
        bgGradientLight = listOf(Color(0xFFFFFFFF), Color(0xFFF5F3FF)),
        bgGradientDark = listOf(Color(0xFF221C30), Color(0xFF14101E)),
        accentLight = Color(0xFF7C3AED),
        accentDark = Color(0xFFC084FC),
        textLight = Color(0xFF0F172A),
        textDark = Color(0xFFF8FAFC),
        secondaryLight = Color(0xFF64748B),
        secondaryDark = Color(0xFFC4B5FD),
        iconBgLight = Color(0xFFF8FAFC),
        iconBgDark = Color.White.copy(alpha = 0.15f)
    ),
    // 4. Soft Sage Green
    BentoStyle(
        bgGradientLight = listOf(Color(0xFFFFFFFF), Color(0xFFF0FDF4)),
        bgGradientDark = listOf(Color(0xFF162520), Color(0xFF0D1814)),
        accentLight = Color(0xFF16A34A),
        accentDark = Color(0xFF4ADE80),
        textLight = Color(0xFF0F172A),
        textDark = Color(0xFFF8FAFC),
        secondaryLight = Color(0xFF64748B),
        secondaryDark = Color(0xFFA7F3D0),
        iconBgLight = Color(0xFFF8FAFC),
        iconBgDark = Color.White.copy(alpha = 0.15f)
    ),
    // 5. Soft Sky Breeze
    BentoStyle(
        bgGradientLight = listOf(Color(0xFFFFFFFF), Color(0xFFF0F9FF)),
        bgGradientDark = listOf(Color(0xFF172433), Color(0xFF0F1823)),
        accentLight = Color(0xFF0284C7),
        accentDark = Color(0xFF60A5FA),
        textLight = Color(0xFF0F172A),
        textDark = Color(0xFFF8FAFC),
        secondaryLight = Color(0xFF64748B),
        secondaryDark = Color(0xFFBAE6FD),
        iconBgLight = Color(0xFFF8FAFC),
        iconBgDark = Color.White.copy(alpha = 0.15f)
    ),
    // 6. Soft Rose / Peach Pearl
    BentoStyle(
        bgGradientLight = listOf(Color(0xFFFFFFFF), Color(0xFFFFF1F2)),
        bgGradientDark = listOf(Color(0xFF26181E), Color(0xFF180F13)),
        accentLight = Color(0xFFE11D48),
        accentDark = Color(0xFFFB7185),
        textLight = Color(0xFF0F172A),
        textDark = Color(0xFFF8FAFC),
        secondaryLight = Color(0xFF64748B),
        secondaryDark = Color(0xFFFECDD3),
        iconBgLight = Color(0xFFF8FAFC),
        iconBgDark = Color.White.copy(alpha = 0.15f)
    )
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PwaHubMainScreen(
    viewModel: PwaViewModel,
    pendingSharedLink: SharedLinkPayload? = null,
    onSharedLinkConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val apps by viewModel.allApps.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val isAdding by viewModel.isAdding.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    // --- Firebase state ---
    val isFirebaseLoggedIn by viewModel.isFirebaseLoggedIn.collectAsStateWithLifecycle()
    val firebaseEmail by viewModel.firebaseEmail.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncSuccessMessage by viewModel.syncSuccessMessage.collectAsStateWithLifecycle()
    val cloudConflict by viewModel.cloudConflict.collectAsStateWithLifecycle()
    var showRestoreConfirm by remember { mutableStateOf(false) }

    var activeAppUrl by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf("ყველა") }

    // Theme Toggle State
    var isDarkTheme by remember { mutableStateOf(false) }

    // Search Toggle State
    var isSearchActive by remember { mutableStateOf(false) }
    var isControlCenterOpen by remember { mutableStateOf(false) }
    var selectedAppForMenu by remember { mutableStateOf<PwaApp?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }

    // Sheets & Modes
    var showAddDialog by remember { mutableStateOf(false) }
    var showCategoryManageDialog by remember { mutableStateOf(false) }
    var isSignUpTab by remember { mutableStateOf(false) }
    var isReorderMode by remember { mutableStateOf(false) }

    // Fast Add App inputs
    var urlInput by remember { mutableStateOf("") }
    var customTitleInput by remember { mutableStateOf("") }
    var addCategoryInput by remember { mutableStateOf("ზოგადი") }

    // Auth Inputs
    var authEmailInput by remember { mutableStateOf("") }
    var authPasswordInput by remember { mutableStateOf("") }

    // Edit App Sheet
    var editingApp by remember { mutableStateOf<PwaApp?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editUrl by remember { mutableStateOf("") }
    var editCardSize by remember { mutableStateOf("1x1") }
    var editCategory by remember { mutableStateOf("ზოგადი") }
    var editIsFavorite by remember { mutableStateOf(false) }

    // Manage Categories inputs
    var newCategoryName by remember { mutableStateOf("") }
    var editingCategoryItem by remember { mutableStateOf<AppCategory?>(null) }
    var editCategoryNameInput by remember { mutableStateOf("") }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            try {
                searchFocusRequester.requestFocus()
            } catch (e: Exception) {}
        } else {
            searchQuery = ""
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(pendingSharedLink?.id) {
        if (pendingSharedLink != null) {
            activeAppUrl = null
            isControlCenterOpen = false
            isReorderMode = false
            isSearchActive = false
            selectedAppForMenu = null
            editingApp = null
            showCategoryManageDialog = false
            if (drawerState.isOpen) {
                drawerState.close()
            }
            urlInput = pendingSharedLink.url
            customTitleInput = pendingSharedLink.title.orEmpty()
            addCategoryInput = if (selectedCategory == "ყველა") "ზოგადი" else selectedCategory
            showAddDialog = true
            onSharedLinkConsumed()
        }
    }

    if (activeAppUrl != null) {
        BackHandler { activeAppUrl = null }
        PwaWebView(url = activeAppUrl!!, onClose = { activeAppUrl = null })
        return
    }

    if (drawerState.isOpen) {
        BackHandler {
            coroutineScope.launch { drawerState.close() }
        }
    }

    if (isSearchActive) {
        BackHandler {
            isSearchActive = false
            searchQuery = ""
        }
    }

    if (isReorderMode) {
        BackHandler { isReorderMode = false }
    }
    if (isControlCenterOpen) {
        BackHandler {
            isControlCenterOpen = false
            viewModel.clearAuthError()
            viewModel.clearSyncSuccessMessage()
        }
    }

    // Adaptive Theme Colors
    val canvasBg = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardSurfaceBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val textPrimary = if (isDarkTheme) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val borderColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    val pillActiveBg = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0F172A)
    val pillActiveText = if (isDarkTheme) Color(0xFF0F172A) else Color.White
    val accentColor = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)

    val openAddSheet: () -> Unit = {
        addCategoryInput = if (selectedCategory == "ყველა") "ზოგადი" else selectedCategory
        showAddDialog = true
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isControlCenterOpen && !isReorderMode,
        drawerContent = {
            LauncherCategoriesDrawerSheet(
                apps = apps,
                categories = categories,
                selectedCategory = selectedCategory,
                onSelectCategory = { catName ->
                    selectedCategory = catName
                    coroutineScope.launch { drawerState.close() }
                },
                onManageCategories = {
                    coroutineScope.launch {
                        drawerState.close()
                        showCategoryManageDialog = true
                    }
                },
                onClose = {
                    coroutineScope.launch { drawerState.close() }
                },
                cardSurfaceBg = cardSurfaceBg,
                canvasBg = canvasBg,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                borderColor = borderColor,
                pillActiveBg = pillActiveBg,
                pillActiveText = pillActiveText,
                accentColor = accentColor
            )
        },
        modifier = modifier.fillMaxSize()
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = canvasBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(canvasBg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, top = 0.dp, bottom = 4.dp)
            ) {
                // Header Bar
                LauncherTopHeader(
                    isDarkTheme = isDarkTheme,
                    isSearchActive = isSearchActive,
                    isReorderMode = isReorderMode,
                    isControlCenterOpen = isControlCenterOpen,
                    isFirebaseLoggedIn = isFirebaseLoggedIn,
                    firebaseEmail = firebaseEmail,
                    totalAppsCount = apps.size,
                    selectedCategory = selectedCategory,
                    onOpenCategoriesDrawer = {
                        coroutineScope.launch { drawerState.open() }
                    },
                    onToggleSearch = {
                        isSearchActive = !isSearchActive
                        if (isSearchActive) isControlCenterOpen = false
                    },
                    onToggleControlCenter = {
                        val opening = !isControlCenterOpen
                        isControlCenterOpen = opening
                        if (opening) {
                            isSearchActive = false
                        } else {
                            viewModel.clearAuthError()
                            viewModel.clearSyncSuccessMessage()
                        }
                    },
                    onReorderDone = { isReorderMode = false },
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    cardSurfaceBg = cardSurfaceBg,
                    borderColor = borderColor,
                    accentColor = accentColor
                )

            // Animated Expandable Search Bar
            AnimatedVisibility(
                visible = isSearchActive,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cardSurfaceBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "ძიება",
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("ჩაწერეთ სახელი ან ლინკი...", fontSize = 13.sp, color = textSecondary) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary
                            ),
                            textStyle = TextStyle(fontSize = 14.sp)
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "გასუფთავება",
                                    tint = textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Error banner
            AnimatedVisibility(visible = errorMessage != null) {
                Surface(
                    color = Color(0xFFEF4444).copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFEF4444)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = errorMessage ?: "",
                            style = TextStyle(fontSize = 13.sp, color = Color(0xFFEF4444)),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.clearErrorMessage() },
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "დახურვა",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Filter apps by category and search query
            val filteredApps = remember(apps, selectedCategory, searchQuery) {
                apps.filter { app ->
                    val matchesCat = selectedCategory == "ყველა" || app.category == selectedCategory
                    val matchesSearch = searchQuery.isBlank() ||
                            app.title.contains(searchQuery, ignoreCase = true) ||
                            app.url.contains(searchQuery, ignoreCase = true)
                    matchesCat && matchesSearch
                }
            }

            // 3-Column Bento Grid Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (apps.isEmpty() && !isReorderMode) {
                    EmptyLauncherHero(
                        onAddClick = openAddSheet,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        accentColor = accentColor,
                        cardSurfaceBg = cardSurfaceBg
                    )
                } else if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cardSurfaceBg,
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier.size(60.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.SearchOff,
                                        contentDescription = null,
                                        tint = textSecondary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (searchQuery.isNotBlank()) "აპი ძიებით ვერ მოიძებნა" else "ამ კატეგორიაში აპები არ არის",
                                color = textSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            if (searchQuery.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { searchQuery = "" },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("ძიების გასუფთავება")
                                }
                            } else {
                                Button(
                                    onClick = openAddSheet,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                                ) {
                                    Text("აპის დამატება აქ", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    VibrantPackedBentoGrid(
                        apps = filteredApps,
                        allCategories = categories,
                        isDarkTheme = isDarkTheme,
                        isReorderMode = isReorderMode,
                        onAppClick = { app ->
                            if (!isReorderMode) {
                                activeAppUrl = app.url
                            }
                        },
                        onOpenAppMenu = { app ->
                            selectedAppForMenu = app
                        },
                        onMoveApps = { fromAppId, toAppId ->
                            viewModel.moveAppByIds(fromAppId, toAppId)
                        },
                        onAddSlotClick = openAddSheet,
                        cardSurfaceBg = cardSurfaceBg,
                        borderColor = borderColor,
                        textSecondary = textSecondary,
                        accentColor = accentColor
                    )
                }
            }
        }
        }

        // Full-Screen Top-Down Control Center Overlay (with vertical list & embedded Auth/Sync)
        AnimatedVisibility(
            visible = isControlCenterOpen,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            ) + fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            LauncherControlCenter(
                isDarkTheme = isDarkTheme,
                isFirebaseLoggedIn = isFirebaseLoggedIn,
                firebaseEmail = firebaseEmail,
                authLoading = authLoading,
                authError = authError,
                isSyncing = isSyncing,
                syncSuccessMessage = syncSuccessMessage,
                isSignUpTab = isSignUpTab,
                onTabChange = {
                    isSignUpTab = it
                    viewModel.clearAuthError()
                    viewModel.clearSyncSuccessMessage()
                },
                authEmailInput = authEmailInput,
                onEmailChange = { authEmailInput = it },
                authPasswordInput = authPasswordInput,
                onPasswordChange = { authPasswordInput = it },
                onSignIn = {
                    viewModel.firebaseSignIn(authEmailInput, authPasswordInput) {}
                },
                onSignUp = {
                    viewModel.firebaseSignUp(authEmailInput, authPasswordInput) {}
                },
                onLogout = { viewModel.firebaseLogout() },
                onUpload = { viewModel.syncToCloud() },
                onDownload = { showRestoreConfirm = true },
                onChangeEmail = { newEmail, currentPass, onSuccess ->
                    viewModel.changeEmail(newEmail, currentPass, onSuccess)
                },
                onChangePassword = { currentPass, newPass, onSuccess ->
                    viewModel.changePassword(currentPass, newPass, onSuccess)
                },
                onSendPasswordReset = { email, onSuccess ->
                    viewModel.sendPasswordReset(email, onSuccess)
                },
                onClearMessages = {
                    viewModel.clearAuthError()
                    viewModel.clearSyncSuccessMessage()
                },
                isReorderMode = isReorderMode,
                categoriesCount = categories.size,
                totalAppsCount = apps.size,
                onToggleTheme = { isDarkTheme = !isDarkTheme },
                onManageCategories = {
                    isControlCenterOpen = false
                    showCategoryManageDialog = true
                },
                onAddApp = {
                    isControlCenterOpen = false
                    openAddSheet()
                },
                onToggleReorder = {
                    isReorderMode = !isReorderMode
                    isControlCenterOpen = false
                },
                onClose = {
                    isControlCenterOpen = false
                    viewModel.clearAuthError()
                    viewModel.clearSyncSuccessMessage()
                },
                canvasBg = canvasBg,
                cardSurfaceBg = cardSurfaceBg,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                borderColor = borderColor,
                accentColor = accentColor
            )
        }
    }
    }

    // Bottom-Up Add App Sheet
    if (showAddDialog) {
        AddAppBottomSheet(
            isDarkTheme = isDarkTheme,
            isAdding = isAdding,
            urlInput = urlInput,
            onUrlChange = { urlInput = it },
            titleInput = customTitleInput,
            onTitleChange = { customTitleInput = it },
            categories = categories,
            selectedCategory = addCategoryInput,
            onCategoryChange = { addCategoryInput = it },
            onDismiss = {
                if (!isAdding) {
                    showAddDialog = false
                    urlInput = ""
                    customTitleInput = ""
                }
            },
            onConfirm = {
                viewModel.addApp(
                    urlInput = urlInput,
                    customTitle = customTitleInput,
                    selectedCategory = addCategoryInput
                ) {
                    showAddDialog = false
                    urlInput = ""
                    customTitleInput = ""
                }
            }
        )
    }

    // Bottom-Up Category Manager Sheet
    if (showCategoryManageDialog) {
        CategoryManagerBottomSheet(
            isDarkTheme = isDarkTheme,
            categories = categories,
            newCategoryName = newCategoryName,
            onNewCategoryNameChange = { newCategoryName = it },
            onAddCategory = {
                if (newCategoryName.isNotBlank()) {
                    viewModel.addCategory(newCategoryName)
                    newCategoryName = ""
                }
            },
            editingCategoryItem = editingCategoryItem,
            editCategoryNameInput = editCategoryNameInput,
            onStartEditCategory = { cat ->
                editingCategoryItem = cat
                editCategoryNameInput = cat.name
            },
            onEditCategoryNameChange = { editCategoryNameInput = it },
            onSaveEditCategory = { cat ->
                if (editCategoryNameInput.isNotBlank()) {
                    viewModel.updateCategory(cat, editCategoryNameInput)
                    editingCategoryItem = null
                    editCategoryNameInput = ""
                }
            },
            onCancelEditCategory = {
                editingCategoryItem = null
                editCategoryNameInput = ""
            },
            onDeleteCategory = { cat ->
                viewModel.deleteCategory(cat)
                if (selectedCategory == cat.name) {
                    selectedCategory = "ყველა"
                }
            },
            onMoveCategory = { from, to ->
                viewModel.moveCategory(from, to)
            },
            onDismiss = { showCategoryManageDialog = false }
        )
    }

    // Bottom-Up Edit App Sheet
    if (editingApp != null) {
        EditAppBottomSheet(
            isDarkTheme = isDarkTheme,
            app = editingApp!!,
            categories = categories,
            title = editTitle,
            onTitleChange = { editTitle = it },
            url = editUrl,
            onUrlChange = { editUrl = it },
            cardSize = editCardSize,
            onCardSizeChange = { editCardSize = it },
            category = editCategory,
            onCategoryChange = { editCategory = it },
            isFavorite = editIsFavorite,
            onFavoriteChange = { editIsFavorite = it },
            onDismiss = { editingApp = null },
            onConfirm = {
                val orig = editingApp
                if (orig != null && editTitle.isNotBlank() && editUrl.isNotBlank()) {
                    viewModel.updateApp(
                        orig.copy(
                            title = editTitle.trim(),
                            url = editUrl.trim(),
                            cardSize = editCardSize,
                            category = editCategory,
                            isFavorite = editIsFavorite
                        )
                    )
                }
                editingApp = null
            }
        )
    }

    // Modal Bottom Sheet for App 3-Dot Options
    if (selectedAppForMenu != null) {
        val currentApp = selectedAppForMenu!!
        PwaAppActionsBottomSheet(
            app = currentApp,
            allCategories = categories,
            isDarkTheme = isDarkTheme,
            onDismiss = { selectedAppForMenu = null },
            onToggleFavorite = {
                viewModel.toggleFavorite(currentApp)
                selectedAppForMenu = currentApp.copy(isFavorite = !currentApp.isFavorite)
            },
            onChangeSize = { newSize ->
                viewModel.updateCardSize(currentApp, newSize)
                selectedAppForMenu = currentApp.copy(cardSize = newSize)
            },
            onChangeCategory = { newCat ->
                viewModel.updateAppCategory(currentApp, newCat)
                selectedAppForMenu = currentApp.copy(category = newCat)
            },
            onEdit = {
                val appToEdit = currentApp
                selectedAppForMenu = null
                editingApp = appToEdit
                editTitle = appToEdit.title
                editUrl = appToEdit.url
                editCardSize = appToEdit.cardSize
                editCategory = appToEdit.category
                editIsFavorite = appToEdit.isFavorite
            },
            onDelete = {
                val appToDelete = currentApp
                selectedAppForMenu = null
                viewModel.deleteApp(appToDelete)
            },
            cardSurfaceBg = cardSurfaceBg,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            borderColor = borderColor,
            accentColor = accentColor
        )
    }

    if (showRestoreConfirm) {
        RestoreConfirmDialog(
            onConfirm = {
                showRestoreConfirm = false
                viewModel.syncFromCloud()
            },
            onDismiss = { showRestoreConfirm = false }
        )
    }

    if (cloudConflict) {
        CloudConflictDialog(
            onUseCloud = {
                viewModel.dismissCloudConflict()
                viewModel.syncFromCloud()
            },
            onUsePhone = { viewModel.syncToCloud() },
            onDismiss = { viewModel.dismissCloudConflict() }
        )
    }
}

@Composable
fun LauncherCategoriesDrawerSheet(
    apps: List<PwaApp>,
    categories: List<AppCategory>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    onManageCategories: () -> Unit,
    onClose: () -> Unit,
    cardSurfaceBg: Color,
    canvasBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderColor: Color,
    pillActiveBg: Color,
    pillActiveText: Color,
    accentColor: Color
) {
    ModalDrawerSheet(
        drawerContainerColor = cardSurfaceBg,
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        modifier = Modifier
            .widthIn(max = 310.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "კატეგორიები",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = textPrimary
                        )
                        Text(
                            text = "${categories.size} კატეგორია",
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("drawer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "დახურვა",
                        tint = textSecondary
                    )
                }
            }

            HorizontalDivider(
                color = borderColor,
                modifier = Modifier.padding(top = 8.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                item(key = "all") {
                    val isAllSelected = selectedCategory == "ყველა"
                    DrawerCategoryRow(
                        label = "ყველა",
                        count = apps.size,
                        icon = Icons.Default.Apps,
                        isSelected = isAllSelected,
                        onClick = { onSelectCategory("ყველა") },
                        canvasBg = canvasBg,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        borderColor = borderColor,
                        pillActiveBg = pillActiveBg,
                        pillActiveText = pillActiveText,
                        modifier = Modifier.testTag("drawer_category_all")
                    )
                }

                items(categories, key = { it.id }) { cat ->
                    val isSelected = selectedCategory == cat.name
                    val count = remember(apps, cat.name) {
                        apps.count { it.category == cat.name }
                    }
                    DrawerCategoryRow(
                        label = cat.name,
                        count = count,
                        icon = Icons.Default.Label,
                        isSelected = isSelected,
                        onClick = { onSelectCategory(cat.name) },
                        canvasBg = canvasBg,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        borderColor = borderColor,
                        pillActiveBg = pillActiveBg,
                        pillActiveText = pillActiveText,
                        modifier = Modifier.testTag("drawer_category_${cat.id}")
                    )
                }

                if (categories.isEmpty()) {
                    item(key = "empty_hint") {
                        Text(
                            text = "კატეგორიები ჯერ არ დამატებულა. დასამატებლად დააჭირეთ ქვემოთ ღილაკს.",
                            fontSize = 12.sp,
                            color = textSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                color = borderColor,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Button(
                onClick = onManageCategories,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("drawer_manage_categories_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "კატეგორიების მართვა",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DrawerCategoryRow(
    label: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    canvasBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderColor: Color,
    pillActiveBg: Color,
    pillActiveText: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) pillActiveBg else canvasBg,
        border = BorderStroke(1.dp, if (isSelected) pillActiveBg else borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) pillActiveText else textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) pillActiveText else textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) pillActiveText.copy(alpha = 0.18f) else borderColor.copy(alpha = 0.55f)
            ) {
                Text(
                    text = count.toString(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) pillActiveText else textSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyLauncherHero(
    onAddClick: () -> Unit,
    textPrimary: Color,
    textSecondary: Color,
    accentColor: Color,
    cardSurfaceBg: Color
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = cardSurfaceBg,
            border = BorderStroke(2.dp, accentColor),
            modifier = Modifier
                .size(86.dp)
                .clickable { onAddClick() }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "დამატება",
                    tint = accentColor,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "დაამატეთ თქვენი პირველი აპლიკაცია",
                style = TextStyle(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            )
            Text(
                text = "შეიყვანეთ ნებისმიერი ვებ-გვერდის ლინკი",
                style = TextStyle(
                    fontSize = 13.sp,
                    color = textSecondary
                )
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VibrantBentoCard(
    app: PwaApp,
    theme: BentoStyle,
    isDarkTheme: Boolean,
    isReorderMode: Boolean,
    isDropTarget: Boolean,
    onClick: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val bgGradient = if (isDarkTheme) theme.bgGradientDark else theme.bgGradientLight
    val textColor = if (isDarkTheme) theme.textDark else theme.textLight
    val secondaryText = if (isDarkTheme) theme.secondaryDark else theme.secondaryLight
    val iconBg = if (isDarkTheme) theme.iconBgDark else theme.iconBgLight
    val dropAccent = if (isDarkTheme) theme.accentDark else theme.accentLight

    Surface(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = when {
                isDropTarget -> 2.5.dp
                app.isFavorite -> 2.dp
                else -> 1.dp
            },
            color = when {
                isDropTarget -> dropAccent
                app.isFavorite -> Color(0xFFF59E0B)
                isDarkTheme -> Color.White.copy(alpha = 0.12f)
                else -> Color.Black.copy(alpha = 0.06f)
            }
        ),
        modifier = Modifier
            .fillMaxSize()
            .clickable(enabled = !isReorderMode, onClick = onClick)
            .testTag("app_card_${app.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(bgGradient))
                .padding(10.dp)
        ) {
            when (app.cardSize) {
                "2x1" -> {
                    // Wide Horizontal Bento Card (takes 2 of 3 columns)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = iconBg,
                            modifier = Modifier.size(52.dp)
                        ) {
                            PwaCustomIcon(
                                iconBase64 = app.iconBase64,
                                title = app.title,
                                onColor = textColor,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = app.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (app.isFavorite) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            if (app.category != "ზოგადი" && app.category != "მთავარი") {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.05f),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = app.category,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = secondaryText,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (app.isFavorite) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "ფავორიტი",
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(18.dp).padding(end = 4.dp)
                                )
                            }
                            if (isReorderMode) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(
                                            color = if (isDarkTheme) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                                            shape = RoundedCornerShape(8.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DragIndicator,
                                        contentDescription = "გადათრევა",
                                        tint = textColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = onOpenMenu,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "პარამეტრები",
                                        tint = secondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                "2x2" -> {
                    // Large Showcase Bento Card (takes 2 columns and 230dp height)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = iconBg,
                                modifier = Modifier.size(56.dp)
                            ) {
                                PwaCustomIcon(
                                    iconBase64 = app.iconBase64,
                                    title = app.title,
                                    onColor = textColor,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (app.category != "ზოგადი" && app.category != "მთავარი") {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.05f),
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Text(
                                            text = app.category,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = secondaryText,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (app.isFavorite) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "ფავორიტი",
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(18.dp).padding(end = 4.dp)
                                    )
                                }
                                if (isReorderMode) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(
                                                color = if (isDarkTheme) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                                                shape = RoundedCornerShape(8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DragIndicator,
                                            contentDescription = "გადათრევა",
                                            tint = textColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = onOpenMenu,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "პარამეტრები",
                                            tint = secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(bottom = 4.dp)) {
                            Text(
                                text = app.title,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                "1x2" -> {
                    // Tall Vertical Bento Card (takes 1 column, 230dp height)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = iconBg,
                                modifier = Modifier.size(46.dp)
                            ) {
                                PwaCustomIcon(
                                    iconBase64 = app.iconBase64,
                                    title = app.title,
                                    onColor = textColor,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (app.isFavorite) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                if (isReorderMode) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .background(
                                                color = if (isDarkTheme) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                                                shape = RoundedCornerShape(8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DragIndicator,
                                            contentDescription = "გადათრევა",
                                            tint = textColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = onOpenMenu,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "პარამეტრები",
                                            tint = secondaryText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = app.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (app.category != "ზოგადი" && app.category != "მთავარი") {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.05f)
                                ) {
                                    Text(
                                        text = app.category,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = secondaryText,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Standard 1x1 True Square Bento Card (110dp x 110dp)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = iconBg,
                                modifier = Modifier.size(42.dp)
                            ) {
                                PwaCustomIcon(
                                    iconBase64 = app.iconBase64,
                                    title = app.title,
                                    onColor = textColor,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (app.isFavorite) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                if (isReorderMode) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .background(
                                                color = if (isDarkTheme) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                                                shape = RoundedCornerShape(8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DragIndicator,
                                            contentDescription = "გადათრევა",
                                            tint = textColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = onOpenMenu,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "პარამეტრები",
                                            tint = secondaryText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = app.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VibrantAddSlotCard(
    onClick: () -> Unit,
    cardSurfaceBg: Color,
    borderColor: Color,
    textSecondary: Color,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardSurfaceBg,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = Modifier
            .fillMaxSize()
            .clickable { onClick() }
            .testTag("add_slot_card")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.15f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "ახალი აპი",
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "ახალი აპი",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = textSecondary
            )
        }
    }
}

@Composable
fun PwaCustomIcon(
    iconBase64: String?,
    title: String,
    onColor: Color,
    modifier: Modifier = Modifier
) {
    val bitmapState = remember(iconBase64) {
        if (!iconBase64.isNullOrBlank()) {
            try {
                val decodedString = Base64.decode(iconBase64, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.size)
                bitmap?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    if (bitmapState != null) {
        Image(
            bitmap = bitmapState,
            contentDescription = "$title Icon",
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
    } else {
        val firstLetter = title.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = firstLetter,
                style = TextStyle(
                    fontSize = 24.sp,
                    color = onColor,
                    fontWeight = FontWeight.ExtraBold
                )
            )
        }
    }
}

fun formatDisplayHost(urlStr: String): String {
    val host = urlStr.removePrefix("http://").removePrefix("https://").trim()
    return if (host.length > 20) {
        host.take(18) + ".."
    } else {
        host
    }
}
