package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppCategory
import com.example.data.AppsLayout
import com.example.data.PwaApp

/** Colours of the main screen and its sheets. */
data class LauncherColors(
    val canvas: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color
) {
    companion object {
        fun of(dark: Boolean) = if (dark) {
            LauncherColors(
                Color(0xFF0E1118), Color(0xFF1A1F2B), Color(0xFFF1F3F8), Color(0xFFA3ABBC),
                Color(0xFF2C3445), Color(0xFF8EA8FF), Color(0xFF0E1118)
            )
        } else {
            LauncherColors(
                Color(0xFFF3F4F7), Color.White, Color(0xFF141824), Color(0xFF5A6273),
                Color(0xFFDDE0E8), Color(0xFF2B50D8), Color.White
            )
        }
    }
}

@Composable
fun HomeHeader(
    title: String,
    subtitle: String,
    isReorderMode: Boolean,
    isSearchActive: Boolean,
    onReorderDone: () -> Unit,
    onPickLayout: () -> Unit,
    onToggleSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    colors: LauncherColors
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isReorderMode) "გადალაგება" else title,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isReorderMode) "გადაათრიეთ ბარათები" else subtitle,
                fontSize = 12.sp,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isReorderMode) {
            Button(
                onClick = onReorderDone,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text("მზადაა", fontWeight = FontWeight.Bold)
            }
        } else {
            SquareButton(Icons.Default.SpaceDashboard, "განლაგების შეცვლა", colors, onClick = onPickLayout)
            SquareButton(
                if (isSearchActive) Icons.Default.SearchOff else Icons.Default.Search,
                "ძიება",
                colors,
                onClick = onToggleSearch
            )
            SquareButton(Icons.Default.Settings, "პარამეტრები", colors, onClick = onOpenSettings)
        }
    }
}

/** First run: what the app is for and the quickest ways to begin. */
@Composable
fun EmptyLauncher(
    onAddLink: () -> Unit,
    onQuickAdd: (String) -> Unit,
    colors: LauncherColors,
    insets: PaddingValues = PaddingValues()
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(insets)
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(shape = RoundedCornerShape(28.dp), color = colors.card, modifier = Modifier.size(88.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Language, contentDescription = null, tint = colors.accent, modifier = Modifier.size(40.dp))
            }
        }
        Text(
            "დაამატეთ პირველი აპი",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.text,
            textAlign = TextAlign.Center
        )
        Text(
            "ჩასვით საიტის ლინკი და გახსენით აპივით.",
            fontSize = 14.sp,
            color = colors.muted,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onAddLink,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
        ) {
            Text("ლინკის ჩასმა", fontWeight = FontWeight.Bold)
        }
        Text("სწრაფი დამატება", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("YouTube" to "youtube.com", "Wikipedia" to "wikipedia.org", "Notion" to "notion.so")
                .forEach { (name, site) ->
                    AssistChip(onClick = { onQuickAdd(site) }, label = { Text(name) })
                }
        }
    }
}

/** The bar under the apps: categories on the left, adding on the right. */
@Composable
fun HomeBottomBar(
    categoryLabel: String,
    onOpenCategories: () -> Unit,
    onAddApp: () -> Unit,
    colors: LauncherColors
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = onOpenCategories,
            shape = RoundedCornerShape(20.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.line),
            shadowElevation = 4.dp,
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .testTag("categories_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.GridView, contentDescription = null, tint = colors.text)
                Text(
                    text = categoryLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = colors.muted)
            }
        }
        Button(
            onClick = onAddApp,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
            modifier = Modifier
                .height(56.dp)
                .testTag("add_app_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("ახალი აპი", fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorySheet(
    apps: List<PwaApp>,
    categories: List<AppCategory>,
    selected: String,
    allKey: String,
    layoutOf: (String) -> AppsLayout,
    onSelect: (String) -> Unit,
    onManage: () -> Unit,
    onPasswords: () -> Unit,
    onAddCategory: (String) -> Unit,
    onDismiss: () -> Unit,
    colors: LauncherColors
) {
    // "ზოგადი" holds apps without a category of their own and has no row in the database.
    val names = buildList {
        add(allKey)
        addAll(categories.map { it.name })
        apps.map { it.category }.distinct().filter { it !in this }.forEach { add(it) }
    }
    var naming by remember { mutableStateOf(false) }
    if (naming) {
        NewCategoryDialog(colors, onDismiss = { naming = false }) {
            naming = false
            onAddCategory(it)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("კატეგორიები", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.text)
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(names) { name ->
                    val count = if (name == allKey) apps.size else apps.count { it.category == name }
                    val isSelected = name == selected
                    Surface(
                        onClick = { onSelect(name) },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.canvas,
                        border = BorderStroke(2.dp, if (isSelected) colors.accent else Color.Transparent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (name == allKey) "ყველა აპი" else name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.text
                                )
                                Text("$count აპი · ${layoutOf(name).label}", fontSize = 12.sp, color = colors.muted)
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = "არჩეული", tint = colors.accent)
                            }
                        }
                    }
                }
                item {
                    OutlinedChoice("+ ახალი კატეგორია", colors, color = colors.accent) { naming = true }
                }
            }
            Surface(
                onClick = onPasswords,
                shape = RoundedCornerShape(16.dp),
                color = colors.canvas,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = colors.accent)
                    Spacer(Modifier.width(12.dp))
                    Text("პაროლები", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
                }
            }
            OutlinedButton(
                onClick = onManage,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.line),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("კატეგორიების მართვა", color = colors.text, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutSheet(
    categoryLabel: String,
    current: AppsLayout,
    onPick: (layout: AppsLayout, everywhere: Boolean) -> Unit,
    onDismiss: () -> Unit,
    colors: LauncherColors
) {
    var everywhere by remember { mutableStateOf(false) }
    LauncherSheet("განლაგება · $categoryLabel", onDismiss, colors) {
        AppsLayout.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(IntrinsicSize.Max)) {
                pair.forEach { layout ->
                    Surface(
                        onClick = { onPick(layout, everywhere) },
                        shape = RoundedCornerShape(18.dp),
                        color = colors.card,
                        border = BorderStroke(2.dp, if (layout == current) colors.accent else colors.line),
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("layout_${layout.key}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LayoutDrawing(layout, colors.line)
                            Spacer(Modifier.weight(1f).heightIn(min = 6.dp))
                            Text(layout.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
                            Text(layout.hint, fontSize = 11.sp, lineHeight = 14.sp, color = colors.muted)
                        }
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("ყველა კატეგორიაში", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
                Text("იგივე განლაგება ყველგან", fontSize = 12.sp, color = colors.muted)
            }
            Checkbox(
                checked = everywhere,
                onCheckedChange = {
                    everywhere = it
                    if (it) onPick(current, true)
                }
            )
        }
    }
}

/** Rows of blocks shaped like the cards of a layout. */
@Composable
private fun LayoutDrawing(layout: AppsLayout, color: Color) {
    @Composable
    fun RowScope.Block(weight: Float, height: Int) {
        Box(Modifier.weight(weight).height(height.dp).clip(RoundedCornerShape(4.dp)).background(color))
    }

    @Composable
    fun Line(content: @Composable RowScope.() -> Unit) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), content = content)
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when (layout) {
            AppsLayout.BENTO -> {
                Line {
                    Block(2f, 38)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(2) { Box(Modifier.fillMaxWidth().height(17.dp).clip(RoundedCornerShape(4.dp)).background(color)) }
                    }
                }
                Line {
                    Block(1f, 16)
                    Block(2f, 16)
                }
            }
            AppsLayout.GRID -> repeat(2) { Line { repeat(4) { Block(1f, 17) } } }
            AppsLayout.LIST -> repeat(3) { Line { Block(1f, 17) } }
            AppsLayout.CARDS -> {
                Line { Block(1f, 38) }
                Line { Block(1f, 16) }
            }
        }
    }
}

@Composable
private fun AppBadge(app: PwaApp, size: Int, colors: LauncherColors) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.3f).dp))
            .background(badgeColor(app.title)),
        contentAlignment = Alignment.Center
    ) {
        PwaCustomIcon(iconBase64 = app.iconBase64, title = app.title, onColor = Color.White)
    }
}

/** Small icons, four in a row. A long press opens the app's menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppsIconGrid(
    apps: List<PwaApp>,
    onAppClick: (PwaApp) -> Unit,
    onOpenAppMenu: (PwaApp) -> Unit,
    colors: LauncherColors,
    insets: PaddingValues = PaddingValues()
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
                top = insets.calculateTopPadding() + 8.dp,
                bottom = insets.calculateBottomPadding() + 12.dp
            ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(apps, key = { it.id }) { app ->
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .combinedClickable(
                        role = Role.Button,
                        onClick = { onAppClick(app) },
                        onLongClickLabel = "აპის მენიუ",
                        onLongClick = { onOpenAppMenu(app) }
                    )
                    .testTag("app_card_${app.id}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppBadge(app, 64, colors)
                Text(
                    app.title,
                    fontSize = 12.sp,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** One app per row, with its address. */
@Composable
fun AppsList(
    apps: List<PwaApp>,
    onAppClick: (PwaApp) -> Unit,
    onOpenAppMenu: (PwaApp) -> Unit,
    colors: LauncherColors,
    insets: PaddingValues = PaddingValues(),
    title: String? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
                top = insets.calculateTopPadding() + 8.dp,
                bottom = insets.calculateBottomPadding() + 12.dp
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (title != null) {
            item { Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.muted) }
        }
        items(apps, key = { it.id }) { app ->
            AppSurface(app, onAppClick, onOpenAppMenu, colors) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AppBadge(app, 46, colors)
                    AppNameAndHost(app, colors, Modifier.weight(1f))
                    AppMenuButton(app, onOpenAppMenu, colors)
                }
            }
        }
    }
}

/** Square cards with a picture of each site. */
@Composable
fun AppsLargeCards(
    apps: List<PwaApp>,
    onAppClick: (PwaApp) -> Unit,
    onOpenAppMenu: (PwaApp) -> Unit,
    colors: LauncherColors,
    insets: PaddingValues = PaddingValues()
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Underneath the cards: photographs the sites that have no picture yet
        PreviewMaker(apps.map { it.url })
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(colors.canvas),
            contentPadding = PaddingValues(
                top = insets.calculateTopPadding() + 8.dp,
                bottom = insets.calculateBottomPadding() + 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(apps, key = { it.id }) { app ->
                AppSurface(app, onAppClick, onOpenAppMenu, colors) {
                    Column(modifier = Modifier.aspectRatio(1f)) {
                        val preview = rememberSitePreview(app.url)
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f).background(badgeColor(app.title)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (preview != null) {
                                Image(
                                    bitmap = preview,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(Modifier.size(96.dp)) {
                                    PwaCustomIcon(iconBase64 = app.iconBase64, title = app.title, onColor = Color.White)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppNameAndHost(app, colors, Modifier.weight(1f))
                            AppMenuButton(app, onOpenAppMenu, colors)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppSurface(
    app: PwaApp,
    onAppClick: (PwaApp) -> Unit,
    onOpenAppMenu: (PwaApp) -> Unit,
    colors: LauncherColors,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = colors.card,
        border = BorderStroke(1.dp, if (app.isFavorite) Color(0xFFF59E0B) else colors.line),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                role = Role.Button,
                onClick = { onAppClick(app) },
                onLongClickLabel = "აპის მენიუ",
                onLongClick = { onOpenAppMenu(app) }
            )
            .testTag("app_card_${app.id}"),
        content = content
    )
}

@Composable
private fun AppNameAndHost(app: PwaApp, colors: LauncherColors, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(
            app.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            formatDisplayHost(app.url),
            fontSize = 12.sp,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AppMenuButton(app: PwaApp, onOpenAppMenu: (PwaApp) -> Unit, colors: LauncherColors) {
    IconButton(onClick = { onOpenAppMenu(app) }) {
        Icon(Icons.Default.MoreVert, contentDescription = "${app.title}: მენიუ", tint = colors.muted)
    }
}
