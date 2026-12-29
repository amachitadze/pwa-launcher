package com.example.ui

import android.app.Activity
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
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val exists by viewModel.exists.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()

    val close = {
        viewModel.lock()
        onClose()
    }
    val back = {
        viewModel.clearMessage()
        when (val current = page) {
            VaultPage.Main -> close()
            is VaultPage.Edit -> page = current.entry?.let { VaultPage.Entry(it) } ?: VaultPage.Main
            else -> page = VaultPage.Main
        }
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
        if (entries == null && (page is VaultPage.Entry || page is VaultPage.Edit)) page = VaultPage.Main
    }

    Dialog(
        onDismissRequest = back,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        SecureWindow()
        BackHandler(onBack = back)
        Surface(color = colors.canvas, modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = back) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "უკან", tint = colors.text)
                    }
                    Text(
                        text = when (val current = page) {
                            VaultPage.Main -> "პაროლები"
                            VaultPage.Help -> "როგორ არის დაცული"
                            VaultPage.Backup -> "სარეზერვო ასლი"
                            is VaultPage.Entry -> hostOf(current.entry.site).ifBlank { current.entry.site }
                            is VaultPage.Edit -> if (current.entry == null) "ახალი პაროლი" else "რედაქტირება"
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                        modifier = Modifier.weight(1f).padding(start = 8.dp)
                    )
                    if (page == VaultPage.Main) {
                        IconButton(onClick = { page = VaultPage.Help }) {
                            Icon(Icons.Default.HelpOutline, contentDescription = "როგორ არის დაცული", tint = colors.text)
                        }
                        IconButton(onClick = { page = VaultPage.Backup }) {
                            Icon(Icons.Default.CloudUpload, contentDescription = "სარეზერვო ასლი", tint = colors.text)
                        }
                    }
                }
                if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.accent)
                message?.let {
                    Surface(
                        color = colors.accent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(it, fontSize = 13.sp, color = colors.text, modifier = Modifier.padding(12.dp))
                    }
                }
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val list = entries
                    when (val current = page) {
                        VaultPage.Help -> HelpPage(colors)
                        VaultPage.Backup -> BackupPage(viewModel, exists, list != null, colors) { pickingFile = it }
                        VaultPage.Main -> when {
                            !exists -> CreatePage(viewModel, busy, colors) { page = it }
                            list == null -> LockedPage(viewModel, busy, colors)
                            pageUrl != null -> FillList(list, pageUrl, colors) {
                                onFill(it)
                                close()
                            }
                            else -> EntryList(viewModel, list, colors) { page = it }
                        }
                        is VaultPage.Entry -> EntryPage(current.entry, colors, onEdit = { page = VaultPage.Edit(current.entry) }) {
                            viewModel.delete(current.entry)
                            page = VaultPage.Main
                        }
                        is VaultPage.Edit -> EditPage(current.entry, colors) {
                            viewModel.save(it)
                            page = VaultPage.Main
                        }
                    }
                }
            }
        }
    }
}

/** Blocks screenshots and the preview in the recent apps list. */
@Composable
private fun SecureWindow() {
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(view) {
        val window = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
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
private fun CreatePage(viewModel: VaultViewModel, busy: Boolean, colors: LauncherColors, go: (VaultPage) -> Unit) {
    var master by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }

    Text(
        "შექმენით მთავარი პაროლი. მით იშიფრება ყველა დანარჩენი.",
        fontSize = 14.sp,
        color = colors.muted
    )
    VaultField("მთავარი პაროლი", master, { master = it }, colors, secret = true)
    VaultField("გაიმეორეთ", repeated, { repeated = it }, colors, secret = true)
    Text(
        "მინიმუმ $MIN_MASTER_LENGTH სიმბოლო. თუ დაგავიწყდათ, პაროლებს ვეღარავინ აღადგენს, ვერც ჩვენ.",
        fontSize = 12.sp,
        color = colors.muted
    )
    MainButton("საცავის შექმნა", !busy && master.length >= MIN_MASTER_LENGTH && master == repeated, colors) {
        viewModel.create(master)
    }
    TextButton(onClick = { go(VaultPage.Backup) }, modifier = Modifier.fillMaxWidth()) {
        Text("უკვე მაქვს ასლი: აღდგენა", color = colors.accent)
    }
    TextButton(onClick = { go(VaultPage.Help) }, modifier = Modifier.fillMaxWidth()) {
        Text("როგორ არის დაცული?", color = colors.accent)
    }
}

@Composable
private fun LockedPage(viewModel: VaultViewModel, busy: Boolean, colors: LauncherColors) {
    val context = LocalContext.current
    var master by remember { mutableStateOf("") }
    val byDevice = remember(busy) { viewModel.hasDeviceUnlock() }
    val ask = { confirmOwner(context, "პაროლების გახსნა") { viewModel.unlockWithDevice() } }

    LaunchedEffect(Unit) { if (viewModel.hasDeviceUnlock()) ask() }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = colors.accent, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(8.dp))
        Text("ჩაკეტილია", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.text)
    }
    VaultField("მთავარი პაროლი", master, { master = it }, colors, secret = true)
    MainButton("გახსნა", !busy && master.isNotEmpty(), colors) { viewModel.unlock(master) }
    if (byDevice) {
        OutlinedButton(onClick = ask, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("თითის ანაბეჭდით ან PIN-ით", color = colors.text)
        }
    }
}

@Composable
private fun EntryList(
    viewModel: VaultViewModel,
    entries: List<VaultEntry>,
    colors: LauncherColors,
    go: (VaultPage) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val shown = entries.filter { it.site.contains(query, true) || it.login.contains(query, true) }

    if (viewModel.deviceUnlockSupported && !viewModel.hasDeviceUnlock()) {
        OutlinedButton(
            onClick = { confirmOwner(context, "სწრაფი გახსნის ჩართვა") { viewModel.enableDeviceUnlock() } },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("ჩართე გახსნა თითის ანაბეჭდით", color = colors.accent)
        }
    }
    if (entries.isNotEmpty()) VaultField("საიტი ან ლოგინი", query, { query = it }, colors)
    if (entries.isEmpty()) {
        Text("ჯერ არცერთი პაროლი არ გაქვთ.", fontSize = 14.sp, color = colors.muted)
    }
    shown.forEach { entry ->
        EntryRow(entry, colors, onClick = { go(VaultPage.Entry(entry)) }) {
            IconButton(onClick = { copySecret(context, entry.password) }) {
                Icon(Icons.Default.ContentCopy, contentDescription = "პაროლის კოპირება", tint = colors.muted)
            }
        }
    }
    MainButton("პაროლის დამატება", true, colors) { go(VaultPage.Edit(null)) }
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
    Surface(onClick = onClick, color = colors.card, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(hostOf(entry.site).ifBlank { entry.site }, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
                Text(entry.login, fontSize = 12.sp, color = colors.muted)
            }
            trailing()
        }
    }
}

@Composable
private fun EntryPage(entry: VaultEntry, colors: LauncherColors, onEdit: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    var visible by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }

    ValueRow("საიტი", entry.site, colors) {}
    ValueRow("ლოგინი", entry.login, colors) {
        IconButton(onClick = { copyPlain(context, entry.login) }) {
            Icon(Icons.Default.ContentCopy, contentDescription = "ლოგინის კოპირება", tint = colors.text)
        }
    }
    ValueRow("პაროლი", if (visible) entry.password else "••••••••••", colors) {
        IconButton(onClick = { visible = !visible }) {
            Icon(
                if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = if (visible) "პაროლის დამალვა" else "პაროლის ჩვენება",
                tint = colors.text
            )
        }
        IconButton(onClick = { copySecret(context, entry.password) }) {
            Icon(Icons.Default.ContentCopy, contentDescription = "პაროლის კოპირება", tint = colors.text)
        }
    }
    if (entry.note.isNotBlank()) ValueRow("შენიშვნა", entry.note, colors) {}
    Text("კოპირებული პაროლი 30 წამში წაიშლება ბუფერიდან.", fontSize = 12.sp, color = colors.muted)
    MainButton("რედაქტირება", true, colors, onEdit)
    OutlinedButton(onClick = { confirming = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text("წაშლა", color = MaterialTheme.colorScheme.error)
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("წავშალოთ ეს პაროლი?") },
            text = { Text("დაბრუნება ვეღარ მოხერხდება.") },
            confirmButton = { Button(onClick = onDelete) { Text("წაშლა") } },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("დატოვება") } }
        )
    }
}

@Composable
private fun ValueRow(label: String, value: String, colors: LauncherColors, actions: @Composable () -> Unit) {
    Surface(color = colors.card, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(label, fontSize = 12.sp, color = colors.muted)
                Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            }
            actions()
        }
    }
}

@Composable
private fun EditPage(entry: VaultEntry?, colors: LauncherColors, onSave: (VaultEntry) -> Unit) {
    var site by remember { mutableStateOf(entry?.site.orEmpty()) }
    var login by remember { mutableStateOf(entry?.login.orEmpty()) }
    var password by remember { mutableStateOf(entry?.password.orEmpty()) }
    var note by remember { mutableStateOf(entry?.note.orEmpty()) }
    var generating by remember { mutableStateOf(false) }

    VaultField("საიტი", site, { site = it }, colors, hint = "მაგ: github.com", type = KeyboardType.Uri)
    VaultField("ლოგინი", login, { login = it }, colors, type = KeyboardType.Email)
    VaultField("პაროლი", password, { password = it }, colors, secret = true)
    OutlinedButton(onClick = { generating = !generating }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
        Text("ძლიერი პაროლის გენერატორი", color = colors.accent)
    }
    if (generating) {
        Generator(colors) {
            password = it
            generating = false
        }
    }
    VaultField("შენიშვნა", note, { note = it }, colors, hint = "არასავალდებულო")
    MainButton("შენახვა", site.isNotBlank() && password.isNotEmpty(), colors) {
        val base = entry ?: VaultEntry(site = "", login = "", password = "")
        onSave(base.copy(site = site.trim(), login = login.trim(), password = password, note = note.trim()))
    }
}

@Composable
private fun Generator(colors: LauncherColors, onUse: (String) -> Unit) {
    var length by remember { mutableFloatStateOf(16f) }
    var upper by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var plain by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) }
    val result = remember(length.roundToInt(), upper, digits, symbols, plain, round) {
        PasswordGenerator.generate(length.roundToInt(), upper, digits, symbols, plain)
    }

    Surface(color = colors.card, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                result,
                fontSize = 20.sp,
                fontFamily = FontFamily.Monospace,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text("სიგრძე: ${length.roundToInt()}", fontSize = 14.sp, color = colors.text)
            Slider(value = length, onValueChange = { length = it }, valueRange = 10f..40f)
            Option("დიდი ასოები", upper, colors) { upper = it }
            Option("ციფრები", digits, colors) { digits = it }
            Option("სიმბოლოები", symbols, colors) { symbols = it }
            Option("მსგავსის გარეშე (0 O, 1 l I)", plain, colors) { plain = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { round++ }, modifier = Modifier.weight(1f)) {
                    Text("სხვა", color = colors.text)
                }
                Button(onClick = { onUse(result) }, modifier = Modifier.weight(1f)) { Text("გამოყენება") }
            }
        }
    }
}

@Composable
private fun Option(label: String, checked: Boolean, colors: LauncherColors, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, color = colors.text, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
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
        MainButton("დაშიფრული ასლის შენახვა", true, colors) {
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
        VaultField("ასლის მთავარი პაროლი", master, { master = it }, colors, secret = true)
        OutlinedButton(
            onClick = {
                picking(true)
                load.launch(arrayOf("*/*"))
            },
            enabled = master.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("ფაილიდან", color = colors.text) }
        if (viewModel.cloudReady) {
            OutlinedButton(
                onClick = { viewModel.restoreFromCloud(master) },
                enabled = master.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("ღრუბლიდან", color = colors.text) }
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

@Composable
private fun VaultField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    colors: LauncherColors,
    secret: Boolean = false,
    hint: String = "",
    type: KeyboardType = KeyboardType.Text
) {
    var shown by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { Text(hint, color = colors.muted) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else type),
        visualTransformation = if (secret && !shown) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (secret) {
            {
                IconButton(onClick = { shown = !shown }) {
                    Icon(
                        if (shown) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (shown) "დამალვა" else "ჩვენება",
                        tint = colors.muted
                    )
                }
            }
        } else {
            null
        },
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
private fun MainButton(text: String, enabled: Boolean, colors: LauncherColors, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        Text(text, fontWeight = FontWeight.Bold)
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
