package com.example.ui

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
    var appToDelete by remember { mutableStateOf<PwaApp?>(null) }

    LaunchedEffect(isSearchActive) {
        if (!isSearchActive) searchQuery = ""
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
                if (!isSearchActive) HomeHeader(
                    title = if (selectedCategory == "ყველა") "PWA Launcher" else selectedCategory,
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

            if (isSearchActive) {
                SearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onBack = {
                        isSearchActive = false
                        searchQuery = ""
                    },
                    focus = searchFocusRequester,
                    colors = colors
                )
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
                } else if (isSearchActive) {
                    SearchResults(filteredApps, openApp, openMenu, colors)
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

        if (showCategoryManageDialog) {
            CategoriesScreen(
                colors = colors,
                categories = categories,
                detailOf = { cat ->
                    "${apps.count { it.category == cat.name }} აპი · ${(layouts[cat.name] ?: AppsLayout.BENTO).label}"
                },
                onAdd = { viewModel.addCategory(it) },
                onRename = { cat, name ->
                    viewModel.updateCategory(cat, name) { newName ->
                        if (selectedCategory == cat.name) selectedCategory = newName
                    }
                },
                onDelete = { categoryToDelete = it },
                onMove = { from, to -> viewModel.moveCategory(from, to) },
                onClose = { showCategoryManageDialog = false }
            )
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
                onSignedOut = {
                    selectedCategory = "ყველა"
                    vaultViewModel.lock()
                },
                onPickLayout = {
                    isSettingsOpen = false
                    showLayoutSheet = true
                },
                onClose = { isSettingsOpen = false },
                colors = colors
            )
        }
    }

    // Offered first when an app is given a category
    val popularCategories = remember(apps) {
        apps.groupingBy { it.category }.eachCount().entries.sortedByDescending { it.value }.take(5).map { it.key }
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
            popular = popularCategories,
            category = addCategoryInput,
            onCategoryChange = { addCategoryInput = it },
            onAddCategory = { viewModel.addCategory(it) },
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

    categoryToDelete?.let { cat ->
        val count = apps.count { it.category == cat.name }
        LauncherDialog(
            title = "წავშალოთ „${cat.name}“?",
            text = if (count == 0) "კატეგორია ცარიელია." else "მასში არსებული $count აპი „ზოგადში“ გადავა.",
            colors = colors,
            primary = DialogChoice("წაშლა") {
                viewModel.deleteCategory(cat)
                if (selectedCategory == cat.name) selectedCategory = "ყველა"
                categoryToDelete = null
            },
            onDismiss = { categoryToDelete = null },
            DialogChoice("დატოვება") { categoryToDelete = null }
        )
    }

    editingApp?.let { app ->
        EditAppSheet(
            onAddCategory = { viewModel.addCategory(it) },
            app = app,
            categories = categories,
            popular = popularCategories,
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
            onAddCategory = { viewModel.addCategory(it) },
            categories = categories,
            popular = popularCategories,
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
                selectedAppForMenu = null
                appToDelete = currentApp
            },
        )
    }

    appToDelete?.let { app ->
        LauncherDialog(
            title = "წავშალოთ „${app.title}“?",
            text = "აპი სიიდან წაიშლება.",
            colors = colors,
            primary = DialogChoice("წაშლა") {
                appToDelete = null
                viewModel.deleteApp(app)
                coroutineScope.launch {
                    val result = snackbarHost.showSnackbar(
                        message = "„${app.title}“ წაიშალა",
                        actionLabel = "დაბრუნება",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.restoreApp(app)
                }
            },
            onDismiss = { appToDelete = null },
            DialogChoice("დატოვება") { appToDelete = null }
        )
    }

    if (cloudConflict) {
        CloudConflictDialog(
            colors = colors,
            onMerge = { viewModel.mergeWithCloud() },
            onUseCloud = {
                viewModel.dismissCloudConflict()
                viewModel.syncFromCloud()
            },
            onUsePhone = { viewModel.syncToCloud() },
            onDismiss = { viewModel.dismissCloudConflict() }
        )
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START) viewModel.checkForUpdateIfStale()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
            onAddCategory = { viewModel.addCategory(it) },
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

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    focus: FocusRequester,
    colors: LauncherColors
) {
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
        IconButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = "ძიების დახურვა", tint = colors.text)
        }
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("სახელი ან ლინკი", color = colors.muted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.text,
                unfocusedTextColor = colors.text,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.line
            ),
            modifier = Modifier.weight(1f).focusRequester(focus)
        )
    }
}

@Composable
private fun SearchResults(
    apps: List<PwaApp>,
    onOpen: (PwaApp) -> Unit,
    onMenu: (PwaApp) -> Unit,
    colors: LauncherColors
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("ნაპოვნია ${apps.size}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.muted)
        AppsList(apps, onOpen, onMenu, colors)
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
        border = when {
            isDropTarget -> BorderStroke(3.dp, colors.accent)
            isReorderMode -> null
            else -> BorderStroke(1.dp, colors.line)
        },
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = !isReorderMode, onClick = onClick)
            .drawWithContent {
                drawContent()
                if (isReorderMode && !isDropTarget) {
                    val stroke = 2.dp.toPx()
                    drawRoundRect(
                        color = colors.accent,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(22.dp.toPx()),
                        style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())))
                    )
                }
            }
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
            if (isReorderMode) {
                Icon(
                    Icons.Default.DragIndicator,
                    contentDescription = null,
                    tint = colors.muted,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(16.dp)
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
        val tone = remember(bitmapState) { iconTone(bitmapState.asAndroidBitmap()) }
        if (tone == null) {
            Image(
                bitmap = bitmapState,
                contentDescription = "$title Icon",
                contentScale = ContentScale.Crop,
                modifier = modifier.fillMaxSize()
            )
        } else {
            val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
            // White in the light theme and near black in the dark one, unless the drawing would vanish on it
            val dark = if (darkTheme) tone > 0.2f else tone > 0.8f
            BoxWithConstraints(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(28))
                    .background(if (dark) Color(0xFF12151D) else Color.White),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = bitmapState,
                    contentDescription = "$title Icon",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(maxWidth * 0.12f)
                )
            }
        }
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

/** For an icon with see-through parts, how light its drawing is (0 to 1); null when it is solid. */
private fun iconTone(bitmap: android.graphics.Bitmap): Float? {
    var seen = 0
    var clear = 0
    var light = 0f
    val step = maxOf(1, minOf(bitmap.width, bitmap.height) / 32)
    for (x in 0 until bitmap.width step step) {
        for (y in 0 until bitmap.height step step) {
            val pixel = bitmap.getPixel(x, y)
            seen++
            if (android.graphics.Color.alpha(pixel) < 128) {
                clear++
            } else {
                light += (0.299f * android.graphics.Color.red(pixel) +
                    0.587f * android.graphics.Color.green(pixel) +
                    0.114f * android.graphics.Color.blue(pixel)) / 255f
            }
        }
    }
    // A few clear corner pixels of a rounded square do not count
    if (seen == 0 || clear < seen * 0.08f) return null
    return if (clear == seen) 0.5f else light / (seen - clear)
}

fun formatDisplayHost(urlStr: String): String {
    val host = urlStr.removePrefix("http://").removePrefix("https://").trim()
    return if (host.length > 20) {
        host.take(18) + ".."
    } else {
        host
    }
}
