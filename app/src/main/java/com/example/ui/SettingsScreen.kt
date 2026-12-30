package com.example.ui

import androidx.compose.foundation.selection.toggleable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

private enum class SettingsPage { MAIN, ACCOUNT, BACKUP }

private enum class AuthSheet { NONE, SIGN_IN, RESET }

private enum class AccountSheet { NONE, NAME, EMAIL, PASSWORD, SIGN_OUT }

private enum class BackupSheet { NONE, CLOUD, FILE, RESTORE }

/** Full-screen settings, with the account pages one step deeper. */
@Composable
fun SettingsScreen(
    viewModel: PwaViewModel,
    categoriesCount: Int,
    onReorder: () -> Unit,
    onManageCategories: () -> Unit,
    onSignedOut: () -> Unit,
    onPickLayout: () -> Unit,
    onClose: () -> Unit,
    colors: LauncherColors
) {
    val loggedIn by viewModel.isFirebaseLoggedIn.collectAsStateWithLifecycle()
    val email by viewModel.firebaseEmail.collectAsStateWithLifecycle()
    val darkChoice by viewModel.darkTheme.collectAsStateWithLifecycle()
    var page by remember { mutableStateOf(SettingsPage.MAIN) }
    var auth by remember { mutableStateOf(AuthSheet.NONE) }
    val name by viewModel.firebaseName.collectAsStateWithLifecycle()
    val signOutNote by viewModel.signOutNote.collectAsStateWithLifecycle()

    fun go(next: SettingsPage) {
        viewModel.clearAuthError()
        viewModel.clearSyncSuccessMessage()
        page = next
    }

    // Signing in closes the sheet and shows the account; signing out returns to the list
    LaunchedEffect(loggedIn) {
        if (loggedIn && auth != AuthSheet.NONE) {
            auth = AuthSheet.NONE
            if (page == SettingsPage.MAIN) page = SettingsPage.ACCOUNT
        }
        if (!loggedIn && page == SettingsPage.ACCOUNT) page = SettingsPage.MAIN
    }

    fun openAuth(next: AuthSheet) {
        viewModel.clearAuthError()
        viewModel.clearSyncSuccessMessage()
        auth = next
    }

    val back: () -> Unit = {
        if (page == SettingsPage.MAIN) {
            go(SettingsPage.MAIN)
            onClose()
        } else {
            go(SettingsPage.MAIN)
        }
    }
    BackHandler(onBack = back)

    if (auth != AuthSheet.NONE) {
        AuthSheetContent(viewModel, auth, colors) { if (it == AuthSheet.NONE) auth = it else openAuth(it) }
    }

    Surface(color = colors.canvas, modifier = Modifier.fillMaxSize().testTag("settings_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PageHeader(
                when (page) {
                    SettingsPage.MAIN -> "პარამეტრები"
                    SettingsPage.ACCOUNT -> "ანგარიში"
                    SettingsPage.BACKUP -> "სინქრონიზაცია და რეზერვი"
                },
                colors,
                onBack = back
            )
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (page) {
                    SettingsPage.MAIN -> {
                        signOutNote?.let { Notice(it, isError = false) }
                        Group(colors) {
                            NavRow(
                                Icons.Default.AccountCircle,
                                "ანგარიში",
                                if (loggedIn) name ?: email ?: "შესული ხართ" else "შესული არ ხართ",
                                colors
                            ) { if (loggedIn) go(SettingsPage.ACCOUNT) else openAuth(AuthSheet.SIGN_IN) }
                        }
                        Label("იერსახე", colors)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("სისტემის" to null, "ღია" to false, "მუქი" to true).forEach { (label, value) ->
                                DesignChip(label, darkChoice == value, colors) { viewModel.setDarkTheme(value) }
                            }
                        }
                        Group(colors) {
                            NavRow(Icons.Default.Dashboard, "განლაგება", "თითო კატეგორიას თავისი აქვს", colors, onPickLayout)
                        }
                        Label("აპები", colors)
                        Group(colors) {
                            NavRow(Icons.Default.OpenWith, "ბარათების გადალაგება", null, colors, onReorder)
                            NavRow(Icons.Default.Folder, "კატეგორიები", "$categoriesCount კატეგორია", colors, onManageCategories)
                        }
                        Label("მონაცემები", colors)
                        Group(colors) {
                            NavRow(Icons.Default.Sync, "სინქრონიზაცია და რეზერვი", "ღრუბელში და ლოკალურად", colors) {
                                go(SettingsPage.BACKUP)
                            }
                        }
                        val context = LocalContext.current
                        val version = remember {
                            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
                        }
                        val updateStatus by viewModel.updateStatus.collectAsStateWithLifecycle()
                        Group(colors) {
                            NavRow(
                                Icons.Default.Refresh,
                                "განახლების შემოწმება",
                                updateStatus?.let { "ვერსია $version · $it" } ?: "ვერსია $version",
                                colors
                            ) { viewModel.checkForUpdate(askedByUser = true) }
                        }
                    }
                    SettingsPage.ACCOUNT -> AccountPage(viewModel, name, email, colors, onSignedOut)
                    SettingsPage.BACKUP -> BackupPage(viewModel, loggedIn, email, colors) { openAuth(AuthSheet.SIGN_IN) }
                }
            }
        }
    }
}

/** Sign-in, registration and password reset, rising from the bottom like the other sheets. */
@Composable
private fun AuthSheetContent(viewModel: PwaViewModel, step: AuthSheet, colors: LauncherColors, onStep: (AuthSheet) -> Unit) {
    LauncherSheet(if (step == AuthSheet.RESET) "პაროლის აღდგენა" else "ანგარიში", { onStep(AuthSheet.NONE) }, colors) {
        if (step == AuthSheet.RESET) {
            ResetPage(viewModel, colors)
            OutlinedChoice("შესვლაზე დაბრუნება", colors) { onStep(AuthSheet.SIGN_IN) }
        } else {
            SignInPage(viewModel, colors) { onStep(AuthSheet.RESET) }
        }
    }
}

@Composable
private fun BackupPage(
    viewModel: PwaViewModel,
    loggedIn: Boolean,
    email: String?,
    colors: LauncherColors,
    onSignIn: () -> Unit
) {
    val message by viewModel.backupMessage.collectAsStateWithLifecycle()
    val syncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf(BackupSheet.NONE) }
    var chosen by remember { mutableStateOf<android.net.Uri?>(null) }
    var picking by remember { mutableStateOf(false) }
    var exported by remember { mutableStateOf<Set<String>?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportToFile(uri, exported)
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { chosen = it }

    Group(colors) {
        NavRow(Icons.Default.Cloud, "ღრუბელში", if (loggedIn) email else "საჭიროა ანგარიშში შესვლა", colors) {
            viewModel.clearAuthError()
            viewModel.clearSyncSuccessMessage()
            sheet = BackupSheet.CLOUD
        }
        NavRow(Icons.Default.Folder, "ლოკალურად", "ფაილში, ანგარიშის გარეშეც", colors) { sheet = BackupSheet.FILE }
    }
    if (syncing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.accent)
    Messages(viewModel)
    message?.let { Notice(it, isError = false) }

    when (sheet) {
        BackupSheet.CLOUD -> LauncherSheet("ღრუბელში", { sheet = BackupSheet.NONE }, colors) {
            if (loggedIn) {
                ActionRow(Icons.Default.CloudUpload, "ღრუბელში შენახვა", colors.text) {
                    sheet = BackupSheet.NONE
                    viewModel.syncToCloud()
                }
                ActionRow(Icons.Default.CloudDownload, "ღრუბლიდან აღდგენა", colors.text) { sheet = BackupSheet.RESTORE }
                Text("შენახვა ღრუბლის ასლს ამ ტელეფონის სიით ცვლის.", fontSize = 12.sp, color = colors.muted)
            } else {
                Text("ღრუბელში შესანახად შედით ანგარიშში.", fontSize = 14.sp, color = colors.muted)
                FilledChoice("შესვლა", colors) {
                    sheet = BackupSheet.NONE
                    onSignIn()
                }
            }
        }
        BackupSheet.FILE -> LauncherSheet("ლოკალურად", { sheet = BackupSheet.NONE }, colors) {
            ActionRow(Icons.Default.Download, "ფაილში შენახვა", colors.text) {
                sheet = BackupSheet.NONE
                picking = true
            }
            ActionRow(Icons.Default.Upload, "ფაილიდან აღდგენა", colors.text) {
                sheet = BackupSheet.NONE
                load.launch(arrayOf("*/*"))
            }
        }
        BackupSheet.RESTORE -> RestoreChoiceDialog(
            colors,
            onMerge = {
                sheet = BackupSheet.NONE
                viewModel.mergeWithCloud()
            },
            onReplace = {
                sheet = BackupSheet.NONE
                viewModel.syncFromCloud()
            },
            onDismiss = { sheet = BackupSheet.NONE }
        )
        BackupSheet.NONE -> Unit
    }
    if (picking) {
        ExportSheet(viewModel, colors, onDismiss = { picking = false }) { names ->
            picking = false
            exported = names
            save.launch("pwa-launcher-apps.json")
        }
    }
    chosen?.let { uri ->
        LauncherDialog(
            title = "როგორ აღვადგინოთ?",
            text = "გაერთიანება ფაილის ახალ აპებს დაამატებს. ჩანაცვლება ამ ტელეფონის აპებსა და კატეგორიებს წაშლის და ფაილისას ჩაწერს.",
            colors = colors,
            primary = DialogChoice("გაერთიანება") {
                viewModel.importFromFile(uri, merge = true)
                chosen = null
            },
            onDismiss = { chosen = null },
            DialogChoice("ძველის წაშლა და ჩანაცვლება") {
                viewModel.importFromFile(uri, merge = false)
                chosen = null
            },
            DialogChoice("გაუქმება") { chosen = null }
        )
    }
}

/** Which categories go into the file. All are ticked to begin with. */
@Composable
private fun ExportSheet(
    viewModel: PwaViewModel,
    colors: LauncherColors,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    val apps by viewModel.allApps.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val names = (categories.map { it.name } + apps.map { it.category }).distinct()
    var left by remember { mutableStateOf(emptySet<String>()) }
    val chosen = names.filter { it !in left }.toSet()
    val count = apps.count { it.category in chosen }

    LauncherSheet("რა შევინახოთ", onDismiss, colors) {
        names.forEach { name ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = name !in left) { on -> left = if (on) left - name else left + name }
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                    Text("${apps.count { it.category == name }} აპი", fontSize = 12.sp, color = colors.muted)
                }
                Checkbox(checked = name !in left, onCheckedChange = null)
            }
        }
        FilledChoice("შენახვა · $count აპი", colors, enabled = count > 0) { onSave(chosen) }
    }
}

@Composable
private fun SignInPage(viewModel: PwaViewModel, colors: LauncherColors, onForgot: () -> Unit) {
    val loading by viewModel.authLoading.collectAsStateWithLifecycle()
    var register by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mismatch = register && repeated.isNotEmpty() && repeated.trim() != password.trim()

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("შესვლა" to false, "ანგარიშის შექმნა" to true).forEach { (label, value) ->
            DesignChip(label, register == value, colors, Modifier.weight(1f)) {
                register = value
                viewModel.clearAuthError()
            }
        }
    }
    if (register) Field("სახელი", name, { name = it }, colors, KeyboardType.Text, "არასავალდებულო")
    Field("ელ-ფოსტა", email, { email = it }, colors, KeyboardType.Email)
    Field("პაროლი", password, { password = it }, colors, KeyboardType.Password, "მინიმუმ 6 სიმბოლო")
    if (register) Field("გაიმეორეთ პაროლი", repeated, { repeated = it }, colors, KeyboardType.Password)
    if (mismatch) Notice("პაროლები არ ემთხვევა", isError = true)
    Messages(viewModel)
    PrimaryButton(
        text = if (register) "ანგარიშის შექმნა" else "შესვლა",
        enabled = !loading && email.isNotBlank() && password.isNotBlank() &&
            (!register || repeated.trim() == password.trim()),
        busy = loading,
        colors = colors
    ) {
        if (register) viewModel.firebaseSignUp(email, password, name) else viewModel.firebaseSignIn(email, password)
    }
    if (!register) {
        OutlinedChoice("დაგავიწყდათ პაროლი?", colors, onClick = onForgot)
    }
    HorizontalDivider(color = colors.line)
    OutlinedChoice("Google-ით გაგრძელება", colors) {
        if (!loading) {
            viewModel.clearAuthError()
            scope.launch {
                try {
                    requestGoogleIdToken(context)?.let { viewModel.googleSignIn(it) }
                } catch (e: Exception) {
                    viewModel.showAuthError(e.localizedMessage ?: "Google-ით შესვლა ვერ მოხერხდა")
                }
            }
        }
    }
}

@Composable
private fun ResetPage(viewModel: PwaViewModel, colors: LauncherColors) {
    val loading by viewModel.authLoading.collectAsStateWithLifecycle()
    var email by remember { mutableStateOf("") }

    Text("მიუთითეთ ელ-ფოსტა და აღდგენის ბმულს გამოგიგზავნით.", fontSize = 14.sp, color = colors.muted)
    Field("ელ-ფოსტა", email, { email = it }, colors, KeyboardType.Email)
    Messages(viewModel)
    PrimaryButton("ბმულის გაგზავნა", !loading && email.isNotBlank(), loading, colors) {
        viewModel.sendPasswordReset(email)
    }
}

@Composable
private fun AccountPage(
    viewModel: PwaViewModel,
    name: String?,
    email: String?,
    colors: LauncherColors,
    onSignedOut: () -> Unit
) {
    val loading by viewModel.authLoading.collectAsStateWithLifecycle()
    val syncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val problem by viewModel.signOutProblem.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf(AccountSheet.NONE) }
    val idle = !loading && !syncing

    fun open(next: AccountSheet) {
        viewModel.clearAuthError()
        viewModel.clearSyncSuccessMessage()
        sheet = next
    }

    Group(colors) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AccountCircle, contentDescription = null, tint = colors.accent, modifier = Modifier.size(40.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                name?.let { Text(it, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.text) }
                Text(email.orEmpty(), fontSize = 13.sp, color = colors.muted)
            }
        }
    }
    if (sheet == AccountSheet.NONE) Messages(viewModel)
    Group(colors) {
        NavRow(Icons.Default.Person, "სახელი", name ?: "არ არის მითითებული", colors) { open(AccountSheet.NAME) }
        if (viewModel.firebaseService.signedInWithPassword) {
            NavRow(Icons.Default.Email, "ელ-ფოსტის შეცვლა", null, colors) { open(AccountSheet.EMAIL) }
            NavRow(Icons.Default.Lock, "პაროლის შეცვლა", null, colors) { open(AccountSheet.PASSWORD) }
        }
    }
    if (syncing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.accent)
    SecondaryButton("გამოსვლა", idle, MaterialTheme.colorScheme.error, colors) { open(AccountSheet.SIGN_OUT) }

    when (sheet) {
        AccountSheet.NONE -> Unit
        AccountSheet.SIGN_OUT -> LauncherDialog(
            title = "გამოხვალთ ანგარიშიდან?",
            text = "აპები და კატეგორიები ჯერ ღრუბელში შეინახება, შემდეგ ამ ტელეფონიდან წაიშლება. " +
                "საიტებზე შესვლებიც გაუქმდება. ისევ შესვლისას სია დაბრუნდება, პაროლები კი " +
                "მთავარი პაროლით გაიხსნება.",
            colors = colors,
            primary = DialogChoice("გამოსვლა") {
                sheet = AccountSheet.NONE
                viewModel.signOut(force = false, onDone = onSignedOut)
            },
            onDismiss = { sheet = AccountSheet.NONE },
            DialogChoice("გაუქმება") { sheet = AccountSheet.NONE }
        )
        else -> AccountChangeSheet(viewModel, sheet, colors) { sheet = AccountSheet.NONE }
    }

    problem?.let {
        LauncherDialog(
            title = "ღრუბელში ვერ შეინახა",
            text = "$it. თუ მაინც გახვალთ, ღრუბელში ჯერ აუტვირთავი ცვლილებები დაიკარგება.",
            colors = colors,
            primary = DialogChoice("დარჩენა") { viewModel.dismissSignOutProblem() },
            onDismiss = { viewModel.dismissSignOutProblem() },
            DialogChoice("მაინც გამოსვლა") {
                viewModel.dismissSignOutProblem()
                viewModel.signOut(force = true, onDone = onSignedOut)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountChangeSheet(
    viewModel: PwaViewModel,
    kind: AccountSheet,
    colors: LauncherColors,
    onDone: () -> Unit
) {
    val loading by viewModel.authLoading.collectAsStateWithLifecycle()
    var newEmail by remember { mutableStateOf("") }
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    val changingEmail = kind == AccountSheet.EMAIL
    val naming = kind == AccountSheet.NAME
    var name by remember { mutableStateOf(viewModel.firebaseName.value.orEmpty()) }
    val mismatch = repeated.isNotEmpty() && repeated.trim() != next.trim()
    // The result message must stay visible on the account page after the sheet closes
    var succeeded by remember { mutableStateOf(false) }
    val close: () -> Unit = { if (!succeeded) viewModel.clearAuthError(); onDone() }

    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                when {
                    naming -> "სახელი"
                    changingEmail -> "ელ-ფოსტის შეცვლა"
                    else -> "პაროლის შეცვლა"
                },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text
            )
            if (naming) Field("სახელი", name, { name = it }, colors, KeyboardType.Text)
            if (changingEmail) Field("ახალი ელ-ფოსტა", newEmail, { newEmail = it }, colors, KeyboardType.Email)
            if (!naming) Field("მიმდინარე პაროლი", current, { current = it }, colors, KeyboardType.Password)
            if (!changingEmail && !naming) {
                Field("ახალი პაროლი", next, { next = it }, colors, KeyboardType.Password, "მინიმუმ 6 სიმბოლო")
                Field("გაიმეორეთ ახალი პაროლი", repeated, { repeated = it }, colors, KeyboardType.Password)
                if (mismatch) Notice("ახალი პაროლები არ ემთხვევა", isError = true)
            }
            Messages(viewModel)
            val filled = when {
                naming -> name.isNotBlank()
                changingEmail -> current.isNotBlank() && newEmail.isNotBlank()
                else -> current.isNotBlank() && next.isNotBlank() && repeated.trim() == next.trim()
            }
            PrimaryButton("შენახვა", !loading && filled, loading, colors) {
                val onSuccess = {
                    succeeded = true
                    onDone()
                }
                if (naming) {
                    viewModel.changeName(name, onSuccess)
                } else if (changingEmail) {
                    viewModel.changeEmail(newEmail, current, onSuccess)
                } else {
                    viewModel.changePassword(current, next, onSuccess)
                }
            }
        }
    }
}



@Composable
private fun Messages(viewModel: PwaViewModel) {
    val error by viewModel.authError.collectAsStateWithLifecycle()
    val success by viewModel.syncSuccessMessage.collectAsStateWithLifecycle()
    error?.let { Notice(it, isError = true) }
    success?.let { Notice(it, isError = false) }
}

@Composable
private fun Notice(text: String, isError: Boolean) {
    val color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Text(text, fontSize = 13.sp, color = color, modifier = Modifier.padding(12.dp))
    }
}

@Composable
private fun Group(colors: LauncherColors, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = colors.card, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(content = content)
    }
}

@Composable
private fun Label(text: String, colors: LauncherColors) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.muted)
}

@Composable
private fun NavRow(icon: ImageVector, title: String, subtitle: String?, colors: LauncherColors, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = colors.text)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = colors.muted)
            }
            Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = colors.muted)
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    colors: LauncherColors,
    type: KeyboardType,
    hint: String? = null
) {
    DesignField(label, value, onChange, colors, hint = hint.orEmpty(), type = type, secret = type == KeyboardType.Password)
}

@Composable
private fun PrimaryButton(
    text: String,
    enabled: Boolean,
    busy: Boolean,
    colors: LauncherColors,
    onClick: () -> Unit
) {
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

@Composable
private fun SecondaryButton(
    text: String,
    enabled: Boolean,
    textColor: Color,
    colors: LauncherColors,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.line),
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        Text(text, color = textColor, fontWeight = FontWeight.SemiBold)
    }
}
