package com.example.ui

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

private enum class SettingsPage { MAIN, SIGN_IN, RESET, ACCOUNT }

private enum class AccountSheet { NONE, EMAIL, PASSWORD }

/** Full-screen settings, with the account pages one step deeper. */
@Composable
fun SettingsScreen(
    viewModel: PwaViewModel,
    categoriesCount: Int,
    onReorder: () -> Unit,
    onManageCategories: () -> Unit,
    onRestore: () -> Unit,
    onPickLayout: () -> Unit,
    onClose: () -> Unit,
    colors: LauncherColors
) {
    val loggedIn by viewModel.isFirebaseLoggedIn.collectAsStateWithLifecycle()
    val email by viewModel.firebaseEmail.collectAsStateWithLifecycle()
    val darkChoice by viewModel.darkTheme.collectAsStateWithLifecycle()
    var page by remember { mutableStateOf(SettingsPage.MAIN) }

    fun go(next: SettingsPage) {
        viewModel.clearAuthError()
        viewModel.clearSyncSuccessMessage()
        page = next
    }

    // Signing in or out moves between the two account pages
    LaunchedEffect(loggedIn) {
        if (loggedIn && (page == SettingsPage.SIGN_IN || page == SettingsPage.RESET)) page = SettingsPage.ACCOUNT
        if (!loggedIn && page == SettingsPage.ACCOUNT) page = SettingsPage.SIGN_IN
    }

    val back: () -> Unit = {
        when (page) {
            SettingsPage.MAIN -> {
                go(SettingsPage.MAIN)
                onClose()
            }
            SettingsPage.RESET -> go(SettingsPage.SIGN_IN)
            else -> go(SettingsPage.MAIN)
        }
    }
    BackHandler(onBack = back)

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = back) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "უკან", tint = colors.text)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when (page) {
                        SettingsPage.MAIN -> "პარამეტრები"
                        SettingsPage.SIGN_IN -> "ანგარიში"
                        SettingsPage.RESET -> "პაროლის აღდგენა"
                        SettingsPage.ACCOUNT -> "ანგარიში და სინქრონი"
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (page) {
                    SettingsPage.MAIN -> {
                        Group(colors) {
                            NavRow(
                                Icons.Default.AccountCircle,
                                "ანგარიში და სინქრონი",
                                if (loggedIn) email ?: "შესული ხართ" else "შესული არ ხართ",
                                colors
                            ) { go(if (loggedIn) SettingsPage.ACCOUNT else SettingsPage.SIGN_IN) }
                        }
                        Label("იერსახე", colors)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("სისტემის" to null, "ღია" to false, "მუქი" to true).forEach { (label, value) ->
                                FilterChip(
                                    selected = darkChoice == value,
                                    onClick = { viewModel.setDarkTheme(value) },
                                    label = { Text(label) }
                                )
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
                        Label("სარეზერვო ასლი", colors)
                        BackupRows(viewModel, colors)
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
                    SettingsPage.SIGN_IN -> SignInPage(viewModel, colors) { go(SettingsPage.RESET) }
                    SettingsPage.RESET -> ResetPage(viewModel, colors)
                    SettingsPage.ACCOUNT -> AccountPage(viewModel, email, colors, onRestore)
                }
            }
        }
    }
}

@Composable
private fun BackupRows(viewModel: PwaViewModel, colors: LauncherColors) {
    val message by viewModel.backupMessage.collectAsStateWithLifecycle()
    var chosen by remember { mutableStateOf<android.net.Uri?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportToFile(uri)
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { chosen = it }

    Group(colors) {
        NavRow(Icons.Default.Download, "ფაილში შენახვა", "აპები და კატეგორიები, ანგარიშის გარეშეც", colors) {
            save.launch("pwa-launcher-apps.json")
        }
        NavRow(Icons.Default.Upload, "ფაილიდან აღდგენა", null, colors) { load.launch(arrayOf("*/*")) }
    }
    message?.let { Notice(it, isError = false) }
    chosen?.let { uri ->
        LauncherDialog(
            title = "აღვადგინოთ ფაილიდან?",
            text = "ამ ტელეფონის აპები და კატეგორიები ფაილში შენახულით შეიცვლება.",
            colors = colors,
            primary = DialogChoice("ჩანაცვლება") {
                viewModel.importFromFile(uri)
                chosen = null
            },
            onDismiss = { chosen = null },
            DialogChoice("გაუქმება") { chosen = null }
        )
    }
}

@Composable
private fun SignInPage(viewModel: PwaViewModel, colors: LauncherColors, onForgot: () -> Unit) {
    val loading by viewModel.authLoading.collectAsStateWithLifecycle()
    var register by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    val mismatch = register && repeated.isNotEmpty() && repeated.trim() != password.trim()

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("შესვლა" to false, "ანგარიშის შექმნა" to true).forEach { (label, value) ->
            FilterChip(
                selected = register == value,
                onClick = {
                    register = value
                    viewModel.clearAuthError()
                },
                label = { Text(label) }
            )
        }
    }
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
        if (register) viewModel.firebaseSignUp(email, password) else viewModel.firebaseSignIn(email, password)
    }
    if (!register) {
        TextButton(onClick = onForgot, modifier = Modifier.fillMaxWidth()) {
            Text("დაგავიწყდათ პაროლი?", color = colors.accent)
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
private fun AccountPage(viewModel: PwaViewModel, email: String?, colors: LauncherColors, onRestore: () -> Unit) {
    val loading by viewModel.authLoading.collectAsStateWithLifecycle()
    val syncing by viewModel.isSyncing.collectAsStateWithLifecycle()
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
            Text(email.orEmpty(), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
        }
    }
    if (sheet == AccountSheet.NONE) Messages(viewModel)
    PrimaryButton("ღრუბელში შენახვა", idle, syncing, colors) { viewModel.syncToCloud() }
    SecondaryButton("ღრუბლიდან აღდგენა", idle, colors.text, colors, onRestore)
    Group(colors) {
        NavRow(Icons.Default.Email, "ელ-ფოსტის შეცვლა", null, colors) { open(AccountSheet.EMAIL) }
        NavRow(Icons.Default.Lock, "პაროლის შეცვლა", null, colors) { open(AccountSheet.PASSWORD) }
    }
    SecondaryButton("გამოსვლა", idle, MaterialTheme.colorScheme.error, colors) { viewModel.firebaseLogout() }

    if (sheet != AccountSheet.NONE) {
        AccountChangeSheet(viewModel, sheet, colors) { sheet = AccountSheet.NONE }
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
                if (changingEmail) "ელ-ფოსტის შეცვლა" else "პაროლის შეცვლა",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text
            )
            if (changingEmail) Field("ახალი ელ-ფოსტა", newEmail, { newEmail = it }, colors, KeyboardType.Email)
            Field("მიმდინარე პაროლი", current, { current = it }, colors, KeyboardType.Password)
            if (!changingEmail) {
                Field("ახალი პაროლი", next, { next = it }, colors, KeyboardType.Password, "მინიმუმ 6 სიმბოლო")
                Field("გაიმეორეთ ახალი პაროლი", repeated, { repeated = it }, colors, KeyboardType.Password)
                if (mismatch) Notice("ახალი პაროლები არ ემთხვევა", isError = true)
            }
            Messages(viewModel)
            val filled = current.isNotBlank() && if (changingEmail) {
                newEmail.isNotBlank()
            } else {
                next.isNotBlank() && repeated.trim() == next.trim()
            }
            PrimaryButton("შენახვა", !loading && filled, loading, colors) {
                val onSuccess = {
                    succeeded = true
                    onDone()
                }
                if (changingEmail) {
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
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = hint?.let { { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = type),
        visualTransformation = if (type == KeyboardType.Password) PasswordVisualTransformation() else VisualTransformation.None,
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
