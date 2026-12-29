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
import androidx.compose.ui.draw.clip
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.SharedLinkPayload
import com.example.data.AppCategory
import com.example.data.AppsLayout
import com.example.ui.theme.MyApplicationTheme
import com.example.data.PwaApp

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
    val cloudConflict by viewModel.cloudConflict.collectAsStateWithLifecycle()
    var showRestoreConfirm by remember { mutableStateOf(false) }

    var activeAppUrl by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf("ყველა") }

    // Theme: follows the phone until the user picks one
    val darkChoice by viewModel.darkTheme.collectAsStateWithLifecycle()
    val isDarkTheme = darkChoice ?: isSystemInDarkTheme()
    val layouts by viewModel.layouts.collectAsStateWithLifecycle()
    val update by viewModel.update.collectAsStateWithLifecycle()
    var showCategorySheet by remember { mutableStateOf(false) }
    var showVault by remember { mutableStateOf(false) }
    val vaultViewModel: VaultViewModel = viewModel()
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
    var isSettingsOpen by remember { mutableStateOf(false) }
    var selectedAppForMenu by remember { mutableStateOf<PwaApp?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }

    // Sheets & Modes
    var showAddDialog by remember { mutableStateOf(false) }
    var showCategoryManageDialog by remember { mutableStateOf(false) }
    var isReorderMode by remember { mutableStateOf(false) }

    // Fast Add App inputs
    var urlInput by remember { mutableStateOf("") }
    var customTitleInput by remember { mutableStateOf("") }
    var addCategoryInput by remember { mutableStateOf("ზოგადი") }

    var editingApp by remember { mutableStateOf<PwaApp?>(null) }
    var addCardSize by remember { mutableStateOf("1x1") }
    var categoryToDelete by remember { mutableStateOf<AppCategory?>(null) }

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
            isSettingsOpen = false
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
        val openUrl = activeAppUrl!!
        MyApplicationTheme(darkTheme = isDarkTheme) {
            PwaWebView(
                url = openUrl,
                onClose = { activeAppUrl = null },
                startInDesktopMode = viewModel.isDesktopMode(openUrl),
                onDesktopModeChange = { viewModel.setDesktopMode(openUrl, it) },
                colors = LauncherColors.of(isDarkTheme)
            )
        }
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
                        isSettingsOpen = true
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
                    EmptyLauncher(
                        onAddLink = openAddSheet,
                        onQuickAdd = { site ->
                            urlInput = site
                            openAddSheet()
                        },
                        colors = colors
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
                        colors = colors,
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

        if (isSettingsOpen) {
            SettingsScreen(
                viewModel = viewModel,
                categoriesCount = categories.size,
                onReorder = {
                    isSettingsOpen = false
                    isReorderMode = true
                },
                onManageCategories = {
                    isSettingsOpen = false
                    showCategoryManageDialog = true
                },
                onRestore = { showRestoreConfirm = true },
                onClose = { isSettingsOpen = false },
                colors = colors
            )
        }
    }

    // Bottom-Up Add App Sheet
    if (showAddDialog) {
        val closeAddSheet = {
            showAddDialog = false
            urlInput = ""
            customTitleInput = ""
            addCardSize = "1x1"
        }
        AddAppSheet(
            isAdding = isAdding,
            url = urlInput,
            onUrlChange = { urlInput = it },
            title = customTitleInput,
            onTitleChange = { customTitleInput = it },
            categories = categories,
            category = addCategoryInput,
            onCategoryChange = { addCategoryInput = it },
            cardSize = addCardSize,
            onCardSizeChange = { addCardSize = it },
            onDismiss = { if (!isAdding) closeAddSheet() },
            onConfirm = {
                viewModel.addApp(
                    urlInput = urlInput,
                    customTitle = customTitleInput,
                    selectedCategory = addCategoryInput,
                    cardSize = addCardSize
                ) { closeAddSheet() }
            },
            colors = colors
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
            onDeleteCategory = { cat -> categoryToDelete = cat },
            onMoveCategory = { from, to ->
                viewModel.moveCategory(from, to)
            },
            onDismiss = { showCategoryManageDialog = false }
        )
    }

    categoryToDelete?.let { cat ->
        val count = apps.count { it.category == cat.name }
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("წავშალოთ „${cat.name}“?") },
            text = { Text(if (count == 0) "კატეგორია ცარიელია." else "მასში არსებული $count აპი „ზოგადში“ გადავა.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteCategory(cat)
                    if (selectedCategory == cat.name) selectedCategory = "ყველა"
                    categoryToDelete = null
                }) { Text("წაშლა") }
            },
            dismissButton = { TextButton(onClick = { categoryToDelete = null }) { Text("დატოვება") } }
        )
    }

    editingApp?.let { app ->
        EditAppSheet(
            app = app,
            categories = categories,
            desktopMode = viewModel.isDesktopMode(app.url),
            onSave = { updated, desktop ->
                viewModel.updateApp(updated)
                viewModel.setDesktopMode(updated.url, desktop)
                editingApp = null
            },
            onDismiss = { editingApp = null },
            colors = colors
        )
    }

    // Modal Bottom Sheet for App 3-Dot Options
    if (selectedAppForMenu != null) {
        val currentApp = selectedAppForMenu!!
        AppActionsSheet(
            app = currentApp,
            categories = categories,
            colors = colors,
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
                selectedAppForMenu = null
                editingApp = currentApp
            },
            onReorder = {
                selectedAppForMenu = null
                isReorderMode = true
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

    update?.let { UpdateDialog(it, onLater = { viewModel.postponeUpdate() }) }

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
            onPasswords = {
                showCategorySheet = false
                showVault = true
            },
            onDismiss = { showCategorySheet = false },
            colors = colors
        )
    }

    if (showVault) {
        VaultScreen(viewModel = vaultViewModel, colors = colors, onClose = { showVault = false })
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

/** Letter badges get a steady colour of their own, so apps without an icon stay easy to tell apart. */
fun badgeColor(title: String): Color {
    val palette = listOf(
        Color(0xFFC4302B), Color(0xFFB3541E), Color(0xFF1E7F4F), Color(0xFF2F3441),
        Color(0xFF5A6273), Color(0xFF1D6FA5), Color(0xFF6B46C1)
    )
    return palette[(title.hashCode() and Int.MAX_VALUE) % palette.size]
}

/** A flat card: icon over name. The star marks favourites, the dots open the app's menu. */
@Composable
fun BentoCard(
    app: PwaApp,
    colors: LauncherColors,
    isReorderMode: Boolean,
    isDropTarget: Boolean,
    onClick: () -> Unit,
    onOpenMenu: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        border = BorderStroke(
            width = if (isDropTarget || isReorderMode) 2.dp else 1.dp,
            color = if (isDropTarget || isReorderMode) colors.accent else colors.line
        ),
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = !isReorderMode, onClick = onClick)
            .testTag("app_card_${app.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (app.cardSize == "2x2") 72.dp else 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(badgeColor(app.title)),
                    contentAlignment = Alignment.Center
                ) {
                    PwaCustomIcon(iconBase64 = app.iconBase64, title = app.title, onColor = Color.White)
                }
                Text(
                    app.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (app.isFavorite) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = "რჩეული",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(14.dp)
                )
            }
            if (!isReorderMode) {
                IconButton(onClick = onOpenMenu, modifier = Modifier.align(Alignment.TopEnd).size(36.dp)) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "${app.title}: მენიუ",
                        tint = colors.muted,
                        modifier = Modifier.size(16.dp)
                    )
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
