package com.example.ui

import androidx.compose.foundation.BorderStroke
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppCategory
import com.example.data.PwaApp
import com.example.data.PwaMetadataFetcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val NO_CATEGORY = "ზოგადი"

private val CARD_SIZES = listOf("1x1" to "პატარა", "2x1" to "განიერი", "1x2" to "მაღალი", "2x2" to "დიდი")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LauncherSheet(
    title: String,
    onDismiss: () -> Unit,
    colors: LauncherColors,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card
    ) {
        Column(modifier = Modifier.fillMaxWidth().imePadding().padding(bottom = 16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
            ) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.text, modifier = Modifier.weight(1f))
                SquareButton(Icons.Default.Close, "დახურვა", colors, container = colors.canvas, onClick = onDismiss)
            }
            // Only this part scrolls, so the footer's buttons are always on screen
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
            if (footer != null) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = footer
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, colors: LauncherColors) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.muted)
}

/** The five fullest categories as pills, then every category in a list with "+ ახალი" beside it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryPicker(
    categories: List<AppCategory>,
    popular: List<String>,
    selected: String,
    colors: LauncherColors,
    onAdd: (String) -> Unit,
    onSelect: (String) -> Unit
) {
    var naming by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    val options = categoryOptions(categories, selected)
    if (popular.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            popular.forEach { name -> DesignChip(name, name == selected, colors) { onSelect(name) } }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) {
            Surface(
                onClick = { open = true },
                shape = RoundedCornerShape(14.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.line),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp)) {
                    Text(selected, fontSize = 14.sp, color = colors.text, maxLines = 1, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "კატეგორიის არჩევა", tint = colors.muted)
                }
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { (value, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            open = false
                            onSelect(value)
                        }
                    )
                }
            }
        }
        DesignChip("+ ახალი", false, colors) { naming = true }
    }
    if (naming) {
        NewCategoryDialog(colors, onDismiss = { naming = false }) { name ->
            naming = false
            val existing = options.firstOrNull { it.first.equals(name, ignoreCase = true) }
            if (existing == null) onAdd(name)
            onSelect(existing?.first ?: name)
        }
    }
}

/** Each card size drawn as the shape it takes on the grid. */
@Composable
private fun SizePicker(selected: String, colors: LauncherColors, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CARD_SIZES.forEach { (value, label) ->
            val (columns, rows) = value.split("x").map { it.toInt() }
            val chosen = value == selected
            Surface(
                selected = chosen,
                onClick = { onSelect(value) },
                shape = RoundedCornerShape(16.dp),
                color = colors.card,
                border = BorderStroke(2.dp, if (chosen) colors.accent else colors.line),
                modifier = Modifier.weight(1f).semantics { contentDescription = label }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(width = (columns * 20 + (columns - 1) * 2).dp, height = (rows * 20 + (rows - 1) * 2).dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (chosen) colors.accent else colors.line)
                        )
                    }
                }
            }
        }
    }
}

private fun categoryOptions(categories: List<AppCategory>, current: String) =
    (listOf(NO_CATEGORY) + categories.map { it.name } + current).distinct().map { it to it }

@Composable
private fun TextInput(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    colors: LauncherColors,
    hint: String = "",
    type: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { Text(hint, color = colors.muted) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = type),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.text,
            unfocusedTextColor = colors.text,
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.line,
            focusedLabelColor = colors.accent,
            unfocusedLabelColor = colors.muted
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun IconPreview(iconBase64: String?, title: String, size: Int, colors: LauncherColors) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.3f).dp))
            .background(colors.accent),
        contentAlignment = Alignment.Center
    ) {
        PwaCustomIcon(iconBase64 = iconBase64, title = title, onColor = colors.onAccent)
    }
}

@Composable
private fun ConfirmButton(text: String, enabled: Boolean, busy: Boolean, colors: LauncherColors, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        if (busy) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.accent)
        } else {
            Text(text, fontWeight = FontWeight.Bold)
        }
    }
}

/** Adding a site: shows what was found at the link before it is saved. */
@Composable
fun AddAppSheet(
    isAdding: Boolean,
    url: String,
    onUrlChange: (String) -> Unit,
    title: String,
    onTitleChange: (String) -> Unit,
    categories: List<AppCategory>,
    popular: List<String>,
    category: String,
    onCategoryChange: (String) -> Unit,
    onAddCategory: (String) -> Unit,
    cardSize: String,
    onCardSizeChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    colors: LauncherColors
) {
    var preview by remember { mutableStateOf<PwaMetadataFetcher.Metadata?>(null) }
    var searching by remember { mutableStateOf(false) }

    LaunchedEffect(url) {
        preview = null
        searching = false
        val address = url.trim()
        if (address.length < 4 || !address.contains('.') || address.contains(' ')) return@LaunchedEffect
        delay(700) // wait until typing pauses
        searching = true
        val full = if (address.startsWith("http://") || address.startsWith("https://")) address else "https://$address"
        preview = runCatching { PwaMetadataFetcher.fetchMetadata(full) }.getOrNull()
        searching = false
    }

    LauncherSheet(
        "ახალი აპი",
        onDismiss,
        colors,
        footer = {
            ConfirmButton("დამატება", !isAdding && url.isNotBlank(), isAdding, colors, onConfirm)
        }
    ) {
        TextInput("ლინკი", url, onUrlChange, colors, "მაგ: notion.so", KeyboardType.Uri)
        if (searching) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.accent)
        preview?.let { found ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconPreview(found.iconBase64, title.ifBlank { found.title }, 48, colors)
                Text(found.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text, maxLines = 2)
            }
        }
        TextInput("სახელი", title, onTitleChange, colors, "არასავალდებულო")
        SectionLabel("კატეგორია", colors)
        CategoryPicker(categories, popular, category, colors, onAddCategory, onCategoryChange)
        SectionLabel("ბარათის ზომა", colors)
        SizePicker(cardSize, colors, onCardSizeChange)
    }
}

@Composable
fun EditAppSheet(
    app: PwaApp,
    categories: List<AppCategory>,
    popular: List<String>,
    desktopMode: Boolean,
    onAddCategory: (String) -> Unit,
    onSave: (PwaApp, desktop: Boolean) -> Unit,
    onDismiss: () -> Unit,
    colors: LauncherColors
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember(app.id) { mutableStateOf(app.title) }
    var url by remember(app.id) { mutableStateOf(app.url) }
    var category by remember(app.id) { mutableStateOf(app.category) }
    var cardSize by remember(app.id) { mutableStateOf(app.cardSize) }
    var favorite by remember(app.id) { mutableStateOf(app.isFavorite) }
    var icon by remember(app.id) { mutableStateOf(app.iconBase64) }
    var desktop by remember(app.id) { mutableStateOf(desktopMode) }

    // The system picker hands over one image; no storage permission is involved
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) { encodeIcon(context, uri) }
                if (encoded != null) {
                    icon = encoded
                } else {
                    Toast.makeText(context, "სურათი ვერ წაიკითხა", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LauncherSheet(
        "რედაქტირება",
        onDismiss,
        colors,
        footer = {
            ConfirmButton("შენახვა", title.isNotBlank() && url.isNotBlank(), false, colors) {
                onSave(
                    app.copy(
                        title = title.trim(),
                        url = url.trim(),
                        category = category,
                        cardSize = cardSize,
                        isFavorite = favorite,
                        iconBase64 = icon
                    ),
                    desktop
                )
            }
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconPreview(icon, title, 64, colors)
            OutlinedButton(onClick = { pickImage.launch("image/*") }) {
                Text("ხატულის შეცვლა", color = colors.text)
            }
        }
        TextInput("სახელი", title, { title = it }, colors)
        TextInput("ლინკი", url, { url = it }, colors, type = KeyboardType.Uri)
        SectionLabel("კატეგორია", colors)
        CategoryPicker(categories, popular, category, colors, onAddCategory) { category = it }
        SectionLabel("ბარათის ზომა", colors)
        SizePicker(cardSize, colors) { cardSize = it }
        SwitchRow("რჩეული", "სიის თავში გამოჩნდება", favorite, colors) { favorite = it }
        SwitchRow("კომპიუტერის ვერსია", "საიტი დესკტოპის სახით გაიხსნება", desktop, colors) { desktop = it }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    colors: LauncherColors,
    onChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            Text(subtitle, fontSize = 12.sp, color = colors.muted)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** A small square PNG, so that a photo does not bloat the database and the cloud copy. */
private fun encodeIcon(context: Context, uri: Uri): String? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 192) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val source = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?: return null
    val side = minOf(source.width, source.height)
    val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
    val output = ByteArrayOutputStream()
    Bitmap.createScaledBitmap(square, 192, 192, true).compress(Bitmap.CompressFormat.PNG, 100, output)
    Base64.encodeToString(output.toByteArray(), Base64.DEFAULT)
}.getOrNull()

/** The menu of one app. */
@Composable
fun AppActionsSheet(
    app: PwaApp,
    categories: List<AppCategory>,
    popular: List<String>,
    onToggleFavorite: () -> Unit,
    onChangeSize: (String) -> Unit,
    onChangeCategory: (String) -> Unit,
    onAddCategory: (String) -> Unit,
    onEdit: () -> Unit,
    onReorder: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    colors: LauncherColors
) {
    val context = LocalContext.current
    LauncherSheet(app.title, onDismiss, colors) {
        Column {
            ActionRow(
                if (app.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                if (app.isFavorite) "რჩეულებიდან ამოღება" else "რჩეულებში დამატება",
                colors.text,
                onToggleFavorite
            )
            ActionRow(Icons.Default.Edit, "რედაქტირება", colors.text, onEdit)
            ActionRow(Icons.Default.OpenWith, "გადალაგება", colors.text, onReorder)
            ActionRow(Icons.Default.Share, "გაზიარება", colors.text) { shareLink(context, app.url, app.title) }
            ActionRow(Icons.Default.ContentCopy, "ლინკის კოპირება", colors.text) { copyLink(context, app.url) }
            ActionRow(Icons.Default.OpenInBrowser, "ბრაუზერში გახსნა", colors.text) { openInBrowser(context, app.url) }
            ActionRow(Icons.Default.Delete, "წაშლა", MaterialTheme.colorScheme.error, onDelete)
        }
        SectionLabel("ბარათის ზომა", colors)
        SizePicker(app.cardSize, colors, onChangeSize)
        SectionLabel("კატეგორია", colors)
        CategoryPicker(categories, popular, app.category, colors, onAddCategory, onChangeCategory)
    }
}

@Composable
internal fun ActionRow(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth().testTag("action_$label")) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color)
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = color)
        }
    }
}

internal fun shareLink(context: Context, url: String, title: String?) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, url)
        if (!title.isNullOrBlank()) putExtra(Intent.EXTRA_SUBJECT, title)
    }
    context.startActivity(Intent.createChooser(send, "ლინკის გაზიარება"))
}

internal fun copyLink(context: Context, url: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("URL", url))
    Toast.makeText(context, "ლინკი კოპირებულია", Toast.LENGTH_SHORT).show()
}

internal fun openInBrowser(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { Toast.makeText(context, "ბრაუზერი ვერ გაიხსნა", Toast.LENGTH_SHORT).show() }
}
