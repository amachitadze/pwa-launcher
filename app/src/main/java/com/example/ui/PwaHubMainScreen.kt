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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.SharedLinkPayload
import com.example.data.AppCategory
import com.example.data.AppsLayout
import com.example.ui.theme.MyApplicationTheme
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

    // Theme: follows the phone until the user picks one
    val darkChoice by viewModel.darkTheme.collectAsStateWithLifecycle()
    val isDarkTheme = darkChoice ?: isSystemInDarkTheme()
    val layouts by viewModel.layouts.collectAsStateWithLifecycle()
    var showCategorySheet by remember { mutableStateOf(false) }
    var showLayoutSheet by remember { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }

    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !isDarkTheme
            isAppearanceLightNavigationBars = !isDarkTheme
        }
    }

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
            showCategorySheet = false
            showLayoutSheet = false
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

    val colors = LauncherColors.of(isDarkTheme)
    val canvasBg = colors.canvas
    val cardSurfaceBg = colors.card
    val textPrimary = colors.text
    val textSecondary = colors.muted
    val borderColor = colors.line
    val accentColor = colors.accent

    val openAddSheet: () -> Unit = {
        addCategoryInput = if (selectedCategory == "ყველა") "ზოგადი" else selectedCategory
        showAddDialog = true
    }

    MyApplicationTheme(darkTheme = isDarkTheme) {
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
                HomeHeader(
                    title = if (selectedCategory == "ყველა") "ყველა აპი" else selectedCategory,
                    subtitle = run {
                        val count = if (selectedCategory == "ყველა") apps.size else apps.count { it.category == selectedCategory }
                        val account = if (isFirebaseLoggedIn) " · " + (firebaseEmail ?: "ანგარიში") else ""
                        "$count აპი$account"
                    },
                    isReorderMode = isReorderMode,
                    isSearchActive = isSearchActive,
                    onReorderDone = { isReorderMode = false },
                    onPickLayout = { showLayoutSheet = true },
                    onToggleSearch = { isSearchActive = !isSearchActive },
                    onOpenSettings = {
                        isSearchActive = false
                        isControlCenterOpen = true
                    },
                    colors = colors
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

            // Apps in the layout chosen for this category; dragging works in Bento only
            val layout = if (isReorderMode) AppsLayout.BENTO else layouts[selectedCategory] ?: AppsLayout.BENTO
            val openApp: (PwaApp) -> Unit = { app -> if (!isReorderMode) activeAppUrl = app.url }
            val openMenu: (PwaApp) -> Unit = { app -> selectedAppForMenu = app }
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
                } else when (layout) {
                    AppsLayout.BENTO -> VibrantPackedBentoGrid(
                        apps = filteredApps,
                        allCategories = categories,
                        isDarkTheme = isDarkTheme,
                        isReorderMode = isReorderMode,
                        onAppClick = openApp,
                        onOpenAppMenu = openMenu,
                        onMoveApps = { fromAppId, toAppId ->
                            viewModel.moveAppByIds(fromAppId, toAppId)
                        }
                    )
                    AppsLayout.GRID -> AppsIconGrid(filteredApps, openApp, openMenu, colors)
                    AppsLayout.LIST -> AppsList(filteredApps, openApp, openMenu, colors)
                    AppsLayout.CARDS -> AppsLargeCards(filteredApps, openApp, openMenu, colors)
                }
            }

            SnackbarHost(snackbarHost)
            if (!isReorderMode) {
                HomeBottomBar(
                    categoryLabel = if (selectedCategory == "ყველა") "კატეგორიები" else selectedCategory,
                    onOpenCategories = { showCategorySheet = true },
                    onAddApp = openAddSheet,
                    colors = colors
                )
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
                onToggleTheme = { viewModel.setDarkTheme(!isDarkTheme) },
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
                    viewModel.updateCategory(cat, editCategoryNameInput) { newName ->
                        if (selectedCategory == cat.name) selectedCategory = newName
                    }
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
                coroutineScope.launch {
                    val result = snackbarHost.showSnackbar(
                        message = "„${appToDelete.title}“ წაიშალა",
                        actionLabel = "დაბრუნება",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.restoreApp(appToDelete)
                }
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

    if (showCategorySheet) {
        CategorySheet(
            apps = apps,
            categories = categories,
            selected = selectedCategory,
            allKey = "ყველა",
            layoutOf = { name -> layouts[name] ?: AppsLayout.BENTO },
            onSelect = { name ->
                selectedCategory = name
                showCategorySheet = false
            },
            onManage = {
                showCategorySheet = false
                showCategoryManageDialog = true
            },
            onDismiss = { showCategorySheet = false },
            colors = colors
        )
    }

    if (showLayoutSheet) {
        LayoutSheet(
            categoryLabel = if (selectedCategory == "ყველა") "ყველა აპი" else selectedCategory,
            current = layouts[selectedCategory] ?: AppsLayout.BENTO,
            onPick = { layout, everywhere ->
                val targets = if (everywhere) {
                    listOf("ყველა") + categories.map { it.name } + apps.map { it.category }
                } else {
                    listOf(selectedCategory)
                }
                viewModel.setLayout(targets.distinct(), layout)
                showLayoutSheet = false
            },
            onDismiss = { showLayoutSheet = false },
            colors = colors
        )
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
