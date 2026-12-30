package com.example.ui

import androidx.compose.ui.window.SecureFlagPolicy
import android.app.KeyguardManager
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PasswordGenerator
import com.example.data.VaultEntry
import com.example.data.hostOf
import com.example.data.mayFill
import kotlin.math.roundToInt

private const val MIN_MASTER_LENGTH = 10

private sealed interface VaultPage {
    data object Main : VaultPage
    data object Help : VaultPage
    data object Backup : VaultPage
    data class Entry(val entry: VaultEntry) : VaultPage
    data class Edit(val entry: VaultEntry?) : VaultPage

    /** The generator on its own page; its result goes into the draft of [editing]. */
    data class Generate(val editing: VaultEntry?, val fromList: Boolean) : VaultPage
}

/** What is typed into the editor, kept while the generator page is open. */
private class Draft(entry: VaultEntry?) {
    var site by mutableStateOf(entry?.site.orEmpty())
    var login by mutableStateOf(entry?.login.orEmpty())
    var password by mutableStateOf(entry?.password.orEmpty())
    var note by mutableStateOf(entry?.note.orEmpty())
}

/**
 * The password manager, over the whole screen. It locks itself when closed and when the app goes
 * to the background, and the system blocks screenshots of it.
 *
 * With [pageUrl] set it only offers the logins that belong to that page, to be passed to [onFill].
 */
@Composable
fun VaultScreen(
    viewModel: VaultViewModel,
    colors: LauncherColors,
    onClose: () -> Unit,
    pageUrl: String? = null,
    onFill: (VaultEntry) -> Unit = {}
) {
    var page by remember { mutableStateOf<VaultPage>(VaultPage.Main) }
    var draft by remember { mutableStateOf(Draft(null)) }
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val exists by viewModel.exists.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val checkingCloud by viewModel.checkingCloud.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.fetchFromCloud() }

    val close = {
        viewModel.dropPending()
        viewModel.lock()
        onClose()
    }
    val back = {
        viewModel.clearMessage()
        when (val current = page) {
            VaultPage.Main -> close()
            is VaultPage.Edit -> page = current.entry?.let { VaultPage.Entry(it) } ?: VaultPage.Main
            is VaultPage.Generate -> page = if (current.fromList) VaultPage.Main else VaultPage.Edit(current.editing)
            else -> page = VaultPage.Main
        }
    }
    val edit: (VaultEntry?) -> Unit = {
        draft = Draft(it)
        page = VaultPage.Edit(it)
    }

    // Lock when the app leaves the screen. The file picker also does that, so backup keeps its page.
    val owner = LocalLifecycleOwner.current
    var pickingFile by remember { mutableStateOf(false) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !pickingFile) viewModel.lock()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(entries == null) {
        if (entries == null && page != VaultPage.Help && page != VaultPage.Backup) page = VaultPage.Main
    }

    Dialog(
        onDismissRequest = back,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            securePolicy = SecureFlagPolicy.SecureOn
        )
    ) {
        BackHandler(onBack = back)
        GlassPage(
            colors = colors,
            modifier = Modifier.imePadding(),
            header = {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                val title = when (val current = page) {
                    VaultPage.Main -> "პაროლები"
                    VaultPage.Help -> "როგორ არის დაცული"
                    VaultPage.Backup -> "სარეზერვო ასლი"
                    is VaultPage.Entry -> hostOf(current.entry.site).ifBlank { current.entry.site }
                    is VaultPage.Edit -> if (current.entry == null) "ახალი პაროლი" else "რედაქტირება"
                    is VaultPage.Generate -> "გენერატორი"
                }
                PageHeader(title, colors, onBack = back) {
                    if (page == VaultPage.Main) {
                        SquareButton(Icons.Default.HelpOutline, "როგორ არის დაცული", colors) { page = VaultPage.Help }
                        SquareButton(Icons.Default.CloudUpload, "სარეზერვო ასლი", colors) { page = VaultPage.Backup }
                    }
                }
                if (busy || checkingCloud) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.accent)
                message?.let {
                    Surface(
                        color = colors.accent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(it, fontSize = 13.sp, color = colors.text, modifier = Modifier.padding(12.dp))
                    }
                }

                }
            }
        ) { insets ->
            val top = insets.calculateTopPadding()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = insets.calculateBottomPadding())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompositionLocalProvider(LocalHeaderHeight provides top) {
                val list = entries
                when (val current = page) {
                    VaultPage.Help -> Body { HelpPage(colors) }
                    VaultPage.Backup -> Body { BackupPage(viewModel, exists, list != null, colors) { pickingFile = it } }
                    VaultPage.Main -> when {
                        !exists && checkingCloud -> Text(
                            "ღრუბელში ვამოწმებ საცავს…",
                            fontSize = 14.sp,
                            color = colors.muted,
                            modifier = Modifier.padding(top = LocalHeaderHeight.current)
                        )
                        !exists -> CreatePage(viewModel, busy, colors) { page = it }
                        list == null -> LockedPage(viewModel, busy, colors)
                        pageUrl != null -> Body {
                            FillList(list, pageUrl, colors) {
                                onFill(it)
                                close()
                            }
                        }
                        else -> ListPage(
                            viewModel,
                            list,
                            colors,
                            onOpen = { page = VaultPage.Entry(it) },
                            onAdd = { edit(null) },
                            onGenerate = {
                                draft = Draft(null)
                                page = VaultPage.Generate(null, fromList = true)
                            }
                        )
                    }
                    is VaultPage.Entry -> EntryPage(current.entry, colors, onEdit = { edit(current.entry) }) {
                        viewModel.delete(current.entry)
                        page = VaultPage.Main
                    }
                    is VaultPage.Edit -> EditPage(
                        draft,
                        colors,
                        onGenerate = { page = VaultPage.Generate(current.entry, fromList = false) }
                    ) {
                        val base = current.entry ?: VaultEntry(site = "", login = "", password = "")
                        viewModel.save(
                            base.copy(
                                site = draft.site.trim(),
                                login = draft.login.trim(),
                                password = draft.password,
                                note = draft.note.trim()
                            )
                        )
                        page = VaultPage.Main
                    }
                    is VaultPage.Generate -> GeneratorPage(colors) {
                        draft.password = it
                        page = VaultPage.Edit(current.editing)
                    }
                }
                }
            }
        }
    }
}

/** How far a vault page must start below the top, to clear the frosted header. */
private val LocalHeaderHeight = compositionLocalOf { 0.dp }

/** Scrolling content with the page's buttons held at the bottom. */
@Composable
private fun ColumnScope.Body(bottom: (@Composable ColumnScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = LocalHeaderHeight.current),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
    if (bottom != null) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = bottom)
    }
}

/** Asks the system to confirm the owner: fingerprint, face, PIN or pattern. */
private fun confirmOwner(context: Context, title: String, onSuccess: () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    if (!keyguard.isDeviceSecure) {
        Toast.makeText(context, "ჯერ ტელეფონზე დააყენეთ ეკრანის ჩაკეტვა", Toast.LENGTH_LONG).show()
        return
    }
    BiometricPrompt.Builder(context)
        .setTitle(title)
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        .build()
        .authenticate(
            CancellationSignal(),
            context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = onSuccess()
            }
        )
}

@Composable
private fun ColumnScope.CreatePage(viewModel: VaultViewModel, busy: Boolean, colors: LauncherColors, go: (VaultPage) -> Unit) {
    var master by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }

    Body(bottom = {
        FilledChoice("საცავის შექმნა", colors, enabled = !busy && master.length >= MIN_MASTER_LENGTH && master == repeated) {
            viewModel.create(master)
        }
        OutlinedChoice("უკვე მაქვს ასლი: აღდგენა", colors) { go(VaultPage.Backup) }
    }) {
        Text("შექმენით მთავარი პაროლი. მით იშიფრება ყველა დანარჩენი.", fontSize = 14.sp, color = colors.muted)
        DesignField("მთავარი პაროლი", master, { master = it }, colors, secret = true)
        DesignField("გაიმეორეთ", repeated, { repeated = it }, colors, secret = true)
        Text(
            "მინიმუმ $MIN_MASTER_LENGTH სიმბოლო. თუ დაგავიწყდათ, პაროლებს ვეღარავინ აღადგენს, ვერც ჩვენ.",
            fontSize = 12.sp,
            color = colors.muted
        )
        TextButton(onClick = { go(VaultPage.Help) }) { Text("როგორ არის დაცული?", color = colors.accent) }
    }
}

@Composable
private fun ColumnScope.LockedPage(viewModel: VaultViewModel, busy: Boolean, colors: LauncherColors) {
    val context = LocalContext.current
    var master by remember { mutableStateOf("") }
    val byDevice = remember(busy) { viewModel.hasDeviceUnlock() }
    var typing by remember { mutableStateOf(false) }
    val ask = { confirmOwner(context, "პაროლების გახსნა") { viewModel.unlockWithDevice() } }
    val withPassword = typing || !byDevice

    LaunchedEffect(Unit) { if (viewModel.hasDeviceUnlock()) ask() }

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = LocalHeaderHeight.current),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(color = colors.card, shape = RoundedCornerShape(28.dp), modifier = Modifier.size(88.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = colors.accent, modifier = Modifier.size(40.dp))
            }
        }
        Text("ჩაკეტილია", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.text)
        Text(
            if (withPassword) "გახსენით მთავარი პაროლით." else "გახსენით თითის ანაბეჭდით ან ტელეფონის PIN-ით.",
            fontSize = 14.sp,
            color = colors.muted,
            textAlign = TextAlign.Center
        )
        if (withPassword) DesignField("მთავარი პაროლი", master, { master = it }, colors, secret = true)
    }
    if (withPassword) {
        FilledChoice("გახსნა", colors, enabled = !busy && master.isNotEmpty()) { viewModel.unlock(master) }
        if (byDevice) OutlinedChoice("თითის ანაბეჭდით ან PIN-ით", colors, onClick = ask)
    } else {
        FilledChoice("გახსნა", colors, enabled = !busy, onClick = ask)
        OutlinedChoice("მთავარი პაროლით", colors) { typing = true }
    }
}

@Composable
private fun ColumnScope.ListPage(
    viewModel: VaultViewModel,
    entries: List<VaultEntry>,
    colors: LauncherColors,
    onOpen: (VaultEntry) -> Unit,
    onAdd: () -> Unit,
    onGenerate: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val shown = entries.filter { it.site.contains(query, true) || it.login.contains(query, true) }

    Body(bottom = {
        OutlinedChoice("ძლიერი პაროლის გენერატორი", colors, onClick = onGenerate)
        FilledChoice("პაროლის დამატება", colors, onClick = onAdd)
    }) {
        DesignField("", query, { query = it }, colors, hint = "საიტი ან ლოგინი")
        if (viewModel.deviceUnlockSupported && !viewModel.hasDeviceUnlock()) {
            OutlinedChoice("ჩართე გახსნა თითის ანაბეჭდით", colors, color = colors.accent) {
                confirmOwner(context, "სწრაფი გახსნის ჩართვა") { viewModel.enableDeviceUnlock() }
            }
        }
        if (entries.isEmpty()) Text("ჯერ არცერთი პაროლი არ გაქვთ.", fontSize = 14.sp, color = colors.muted)
        shown.forEach { entry ->
            EntryRow(entry, colors, onClick = { onOpen(entry) }) {
                SquareButton(Icons.Default.ContentCopy, "პაროლის კოპირება", colors, container = colors.canvas) {
                    copySecret(context, entry.password)
                }
            }
        }
    }
}

@Composable
private fun FillList(entries: List<VaultEntry>, pageUrl: String, colors: LauncherColors, onFill: (VaultEntry) -> Unit) {
    val matching = entries.filter { mayFill(it.site, pageUrl) }
    Text(hostOf(pageUrl), fontSize = 14.sp, color = colors.muted)
    if (matching.isEmpty()) {
        Text(
            "ამ საიტისთვის შენახული ლოგინი არ არის. შევსება მხოლოდ იმავე მისამართზე და HTTPS-ით მუშაობს.",
            fontSize = 14.sp,
            color = colors.muted
        )
    }
    matching.forEach { entry -> EntryRow(entry, colors, onClick = { onFill(entry) }) {} }
}

@Composable
private fun EntryRow(entry: VaultEntry, colors: LauncherColors, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    val name = hostOf(entry.site).ifBlank { entry.site }
    Surface(onClick = onClick, color = colors.card, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.heightIn(min = 68.dp).padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(badgeColor(name)),
                contentAlignment = Alignment.Center
            ) {
                Text(name.take(1).uppercase(), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text, maxLines = 1)
                Text(entry.login, fontSize = 12.sp, color = colors.muted, maxLines = 1)
            }
            trailing()
        }
    }
}

@Composable
private fun ColumnScope.EntryPage(entry: VaultEntry, colors: LauncherColors, onEdit: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    var visible by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }

    Body(bottom = {
        FilledChoice("რედაქტირება", colors, onClick = onEdit)
        OutlinedChoice("წაშლა", colors, color = Color(0xFFC4302B)) { confirming = true }
    }) {
        ValueRow("საიტი", entry.site, colors) {
            SquareButton(Icons.Default.Language, "საიტის გახსნა", colors, container = colors.canvas) {
                openInBrowser(context, if (entry.site.contains("://")) entry.site else "https://${entry.site}")
            }
        }
        ValueRow("ლოგინი", entry.login, colors) {
            SquareButton(Icons.Default.ContentCopy, "ლოგინის კოპირება", colors, container = colors.canvas) {
                copyPlain(context, entry.login)
            }
        }
        ValueRow("პაროლი", if (visible) entry.password else "••••••••••••", colors) {
            SquareButton(
                if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                if (visible) "პაროლის დამალვა" else "პაროლის ჩვენება",
                colors,
                container = colors.canvas
            ) { visible = !visible }
            SquareButton(Icons.Default.ContentCopy, "პაროლის კოპირება", colors, container = colors.canvas) {
                copySecret(context, entry.password)
            }
        }
        if (entry.note.isNotBlank()) ValueRow("შენიშვნა", entry.note, colors) {}
        Text("კოპირებული პაროლი 30 წამში წაიშლება ბუფერიდან.", fontSize = 12.sp, color = colors.muted)
    }
    if (confirming) {
        LauncherDialog(
            title = "წავშალოთ ეს პაროლი?",
            text = "დაბრუნება ვეღარ მოხერხდება.",
            colors = colors,
            primary = DialogChoice("წაშლა", onDelete),
            onDismiss = { confirming = false },
            DialogChoice("დატოვება") { confirming = false }
        )
    }
}

@Composable
private fun ValueRow(label: String, value: String, colors: LauncherColors, actions: @Composable () -> Unit) {
    Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.heightIn(min = 68.dp).padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.muted)
                Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            }
            actions()
        }
    }
}

@Composable
private fun ColumnScope.EditPage(draft: Draft, colors: LauncherColors, onGenerate: () -> Unit, onSave: () -> Unit) {
    val context = LocalContext.current
    Body(bottom = {
        FilledChoice("შენახვა", colors, enabled = draft.site.isNotBlank() && draft.password.isNotEmpty(), onClick = onSave)
    }) {
        DesignField("საიტი", draft.site, { draft.site = it }, colors, hint = "მაგ: github.com", type = KeyboardType.Uri)
        DesignField("ლოგინი", draft.login, { draft.login = it }, colors, hint = "ელ-ფოსტა ან სახელი", type = KeyboardType.Email)
        DesignField(
            "პაროლი",
            draft.password,
            { draft.password = it },
            colors,
            secret = true,
            onCopy = { copySecret(context, draft.password) }
        )
        OutlinedChoice("ძლიერი პაროლის შექმნა", colors, color = colors.accent, onClick = onGenerate)
        DesignField("შენიშვნა", draft.note, { draft.note = it }, colors, hint = "არასავალდებულო")
    }
}

@Composable
private fun ColumnScope.GeneratorPage(colors: LauncherColors, onUse: (String) -> Unit) {
    var length by remember { mutableFloatStateOf(16f) }
    var upper by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var plain by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) }
    val count = length.roundToInt()
    val context = LocalContext.current
    val result = remember(count, upper, digits, symbols, plain, round) {
        PasswordGenerator.generate(count, upper, digits, symbols, plain)
    }
    // Rough entropy: the length times the bits one character of the chosen set carries
    val pool = 26 + (if (upper) 26 else 0) + (if (digits) 10 else 0) + (if (symbols) 13 else 0)
    val bits = count * kotlin.math.log2(pool.toFloat())

    Body(bottom = {
        FilledChoice("გამოყენება", colors) { onUse(result) }
        OutlinedChoice("სხვა ვარიანტი", colors) { round++ }
    }) {
        Surface(color = colors.card, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
            ) {
                Text(
                    result,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = colors.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                SquareButton(Icons.Default.ContentCopy, "პაროლის კოპირება", colors, container = colors.canvas) {
                    copySecret(context, result)
                }
            }
        }
        Text(
            when {
                bits >= 90 -> "ძალიან ძლიერი"
                bits >= 65 -> "ძლიერი"
                else -> "საშუალო"
            },
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = colors.accent
        )
        Text("სიგრძე: $count", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
        Slider(
            value = length,
            onValueChange = { length = it },
            valueRange = 10f..40f,
            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
        )
        Surface(color = colors.card, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column {
                Option("დიდი ასოები", "A–Z", upper, colors) { upper = it }
                Option("ციფრები", "0–9", digits, colors) { digits = it }
                Option("სიმბოლოები", "! # $ %", symbols, colors) { symbols = it }
                Option("მსგავსის გარეშე", "0 O, 1 l I", plain, colors) { plain = it }
            }
        }
    }
}

@Composable
private fun Option(label: String, detail: String, checked: Boolean, colors: LauncherColors, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 8.dp)) {
        Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            Text(detail, fontSize = 12.sp, color = colors.muted)
        }
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(checkedColor = colors.accent)
        )
    }
}

@Composable
private fun BackupPage(
    viewModel: VaultViewModel,
    exists: Boolean,
    unlocked: Boolean,
    colors: LauncherColors,
    picking: (Boolean) -> Unit
) {
    var master by remember { mutableStateOf("") }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        picking(false)
        if (uri != null) viewModel.exportToFile(uri)
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        picking(false)
        if (uri != null) viewModel.restoreFromFile(uri, master)
    }

    Text("ასლი ყოველთვის დაშიფრულია. გასახსნელად მთავარი პაროლი სჭირდება.", fontSize = 14.sp, color = colors.muted)
    if (exists) {
        FilledChoice("დაშიფრული ასლის შენახვა", colors) {
            picking(true)
            save.launch("pwa-launcher-passwords.json")
        }
        Text("ფანჯარაში აირჩიეთ Google Drive, რომ ასლი ტელეფონის დაკარგვასაც გადაურჩეს.", fontSize = 12.sp, color = colors.muted)
    }
    Text(
        when {
            viewModel.cloudReady -> "ღრუბელი: ჩართულია. ყოველი ცვლილება დაშიფრული იტვირთება."
            viewModel.cloudConfigured -> "ღრუბელი: შედით ანგარიშში (პარამეტრები), და ასლი ავტომატურად აიტვირთება."
            else -> "ავტომატური ღრუბელი ამ ვერსიაში ჯერ არ არის გამართული. ისარგებლეთ ფაილის ასლით."
        },
        fontSize = 12.sp,
        color = colors.muted
    )
    if (!exists || unlocked) {
        HorizontalDivider(color = colors.line)
        Text("აღდგენა", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.text)
        DesignField("ასლის მთავარი პაროლი", master, { master = it }, colors, secret = true)
        OutlinedChoice("ფაილიდან", colors) {
            if (master.isNotEmpty()) {
                picking(true)
                load.launch(arrayOf("*/*"))
            }
        }
        if (viewModel.cloudReady) {
            OutlinedChoice("ღრუბლიდან", colors) { if (master.isNotEmpty()) viewModel.restoreFromCloud(master) }
        }
    }
}

@Composable
private fun HelpPage(colors: LauncherColors) {
    listOf(
        "რა იშიფრება" to "საიტები, ლოგინები, პაროლები და შენიშვნები ერთად იშიფრება (AES-256). ტელეფონზე, ფაილშიც და ღრუბელშიც მხოლოდ დაშიფრული ვერსია ინახება.",
        "მთავარი პაროლი" to "ის არსად ინახება და არსად იგზავნება. მისგან იქმნება გასაღები, რომლის გარეშე ასლი უბრალოდ უაზრო სიმბოლოებია.",
        "თუ დაგავიწყდათ" to "აღდგენა შეუძლებელია. ჩაიწერეთ ქაღალდზე და შეინახეთ უსაფრთხო ადგილას.",
        "თუ ტელეფონი დაიკარგა" to "ახალ ტელეფონზე დააყენეთ აპი და აღადგინეთ ასლიდან (ფაილი ან ღრუბელი) იმავე მთავარი პაროლით. ასლის გარეშე პაროლები დაიკარგება.",
        "თითის ანაბეჭდი" to "მხოლოდ ამ ტელეფონზე ხსნის საცავს. ახალ ტელეფონზე მთავარი პაროლი დაგჭირდებათ.",
        "კიდევ" to "საცავის ეკრანის სურათს ტელეფონი არ იღებს, აპიდან გასვლისას საცავი იკეტება, კოპირებული პაროლი 30 წამში იშლება. საიტზე შევსება მხოლოდ იმავე მისამართზე და HTTPS-ით ხდება."
    ).forEach { (title, body) ->
        Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
                Text(body, fontSize = 13.sp, lineHeight = 20.sp, color = colors.muted)
            }
        }
    }
}

private fun copyPlain(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("login", text))
    Toast.makeText(context, "კოპირებულია", Toast.LENGTH_SHORT).show()
}

/** Marked as sensitive, so the keyboard does not preview it, and removed after 30 seconds. */
private fun copySecret(context: Context, secret: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("password", secret)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        clip.description.extras = PersistableBundle().apply {
            val key = if (Build.VERSION.SDK_INT >= 33) {
                ClipDescription.EXTRA_IS_SENSITIVE
            } else {
                "android.content.extra.IS_SENSITIVE"
            }
            putBoolean(key, true)
        }
    }
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "პაროლი კოპირებულია", Toast.LENGTH_SHORT).show()
    Handler(Looper.getMainLooper()).postDelayed({
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            clipboard.clearPrimaryClip()
        } else {
            clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }, 30_000)
}
