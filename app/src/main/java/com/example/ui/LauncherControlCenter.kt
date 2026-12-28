package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LauncherTopHeader(
    isDarkTheme: Boolean,
    isSearchActive: Boolean,
    isReorderMode: Boolean,
    isControlCenterOpen: Boolean,
    isFirebaseLoggedIn: Boolean,
    firebaseEmail: String?,
    totalAppsCount: Int,
    selectedCategory: String,
    onOpenCategoriesDrawer: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleControlCenter: () -> Unit,
    onReorderDone: () -> Unit,
    textPrimary: Color,
    textSecondary: Color,
    cardSurfaceBg: Color,
    borderColor: Color,
    accentColor: Color
) {
    if (isReorderMode) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFEF4444).copy(alpha = 0.2f),
            border = BorderStroke(1.dp, Color(0xFFEF4444)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = null,
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "გადაათრიეთ ბარათები",
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444)
                        )
                    )
                }
                Button(
                    onClick = onReorderDone,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("დასრულება", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedCategory != "ყველა") accentColor.copy(alpha = 0.14f) else cardSurfaceBg,
                    border = BorderStroke(
                        1.dp,
                        if (selectedCategory != "ყველა") accentColor.copy(alpha = 0.4f) else borderColor
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { onOpenCategoriesDrawer() }
                        .testTag("categories_drawer_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "კატეგორიები",
                            tint = if (selectedCategory != "ყველა") accentColor else textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "PWA Hub",
                            style = TextStyle(
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentColor.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = "$totalAppsCount აპი",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (selectedCategory != "ყველა") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accentColor,
                                modifier = Modifier.clickable { onOpenCategoriesDrawer() }
                            ) {
                                Text(
                                    text = selectedCategory,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (isFirebaseLoggedIn && !firebaseEmail.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clickable { onToggleControlCenter() }
                                .padding(top = 1.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = "ავტორიზებული ელ-ფოსტა",
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = firebaseEmail,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    color = Color(0xFF16A34A),
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = "სმარტფონის გამშვები",
                            style = TextStyle(
                                fontSize = 11.sp,
                                color = textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }

            // Action buttons: Search + Top-Down Control Center Trigger
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSearchActive) accentColor else cardSurfaceBg,
                    border = BorderStroke(1.dp, if (isSearchActive) accentColor else borderColor),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { onToggleSearch() }
                        .testTag("search_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "ძიება",
                            tint = if (isSearchActive) Color.White else textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isControlCenterOpen) accentColor else cardSurfaceBg,
                    border = BorderStroke(1.dp, if (isControlCenterOpen) accentColor else borderColor),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { onToggleControlCenter() }
                        .testTag("control_center_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isControlCenterOpen) Icons.Default.Close else Icons.Default.Tune,
                            contentDescription = "მართვის პანელი",
                            tint = if (isControlCenterOpen) Color.White else textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private enum class AccountEditPanel {
    NONE, CHANGE_EMAIL, CHANGE_PASSWORD
}

@Composable
fun LauncherControlCenter(
    isDarkTheme: Boolean,
    isFirebaseLoggedIn: Boolean,
    firebaseEmail: String?,
    authLoading: Boolean,
    authError: String?,
    isSyncing: Boolean,
    syncSuccessMessage: String?,
    isSignUpTab: Boolean,
    onTabChange: (Boolean) -> Unit,
    authEmailInput: String,
    onEmailChange: (String) -> Unit,
    authPasswordInput: String,
    onPasswordChange: (String) -> Unit,
    onSignIn: () -> Unit,
    onSignUp: () -> Unit,
    onLogout: () -> Unit,
    onUpload: () -> Unit,
    onDownload: () -> Unit,
    onChangeEmail: (newEmail: String, currentPassword: String, onSuccess: () -> Unit) -> Unit,
    onChangePassword: (currentPassword: String, newPassword: String, onSuccess: () -> Unit) -> Unit,
    onSendPasswordReset: (email: String, onSuccess: () -> Unit) -> Unit,
    onClearMessages: () -> Unit,
    isReorderMode: Boolean,
    categoriesCount: Int,
    totalAppsCount: Int,
    onToggleTheme: () -> Unit,
    onManageCategories: () -> Unit,
    onAddApp: () -> Unit,
    onToggleReorder: () -> Unit,
    onClose: () -> Unit,
    canvasBg: Color,
    cardSurfaceBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderColor: Color,
    accentColor: Color
) {
    val haptic = LocalHapticFeedback.current
    val fieldBg = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    var cumulativeDragY by remember { mutableFloatStateOf(0f) }

    // Inline sub-panel states inside Control Center
    var activeEditPanel by remember { mutableStateOf(AccountEditPanel.NONE) }
    var newEmailInput by remember { mutableStateOf("") }
    var emailConfirmPassInput by remember { mutableStateOf("") }

    var currentPassInput by remember { mutableStateOf("") }
    var newPassInput by remember { mutableStateOf("") }
    var confirmNewPassInput by remember { mutableStateOf("") }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    var isForgotPasswordMode by remember { mutableStateOf(false) }
    var resetEmailInput by remember { mutableStateOf("") }

    // Reset sub-panels cleanly when auth login status changes
    LaunchedEffect(isFirebaseLoggedIn) {
        activeEditPanel = AccountEditPanel.NONE
        isForgotPasswordMode = false
        localValidationError = null
        newEmailInput = ""
        emailConfirmPassInput = ""
        currentPassInput = ""
        newPassInput = ""
        confirmNewPassInput = ""
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = textPrimary,
        unfocusedTextColor = textPrimary,
        focusedBorderColor = accentColor,
        unfocusedBorderColor = borderColor,
        focusedContainerColor = fieldBg,
        unfocusedContainerColor = fieldBg
    )

    Surface(
        color = canvasBg,
        modifier = Modifier
            .fillMaxSize()
            .testTag("launcher_control_center")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Bar of Full-Screen Control Center
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "მართვის პანელი",
                            style = TextStyle(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                        )
                        Text(
                            text = "$totalAppsCount აპლიკაცია • $categoriesCount კატეგორია",
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("control_center_close_button")
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cardSurfaceBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "დახურვა",
                                tint = textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = borderColor)

            // Vertical Scrollable List Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Main Launcher Menu List
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "მენიუ და პარამეტრები",
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        ),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardSurfaceBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 1. Add New App
                            ControlCenterListRow(
                                icon = Icons.Default.AddCircleOutline,
                                iconTint = accentColor,
                                iconBg = accentColor.copy(alpha = 0.14f),
                                title = "ახალი საიტის დამატება",
                                subtitle = "ვებ-აპლიკაციის დამატება დაფაზე",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                trailing = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = textSecondary
                                    )
                                },
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddApp()
                                },
                                modifier = Modifier.testTag("menu_add_app_row")
                            )

                            HorizontalDivider(color = borderColor.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 14.dp))

                            // 2. Manage Categories
                            ControlCenterListRow(
                                icon = Icons.Default.Category,
                                iconTint = Color(0xFF8B5CF6),
                                iconBg = Color(0xFF8B5CF6).copy(alpha = 0.14f),
                                title = "კატეგორიების მართვა",
                                subtitle = if (categoriesCount == 0) "კატეგორიები ჯერ არ არის" else "$categoriesCount კატეგორია • რიგითობა და რედაქტირება",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (categoriesCount > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFF8B5CF6).copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = categoriesCount.toString(),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF8B5CF6),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = textSecondary
                                        )
                                    }
                                },
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onManageCategories()
                                },
                                modifier = Modifier.testTag("menu_manage_categories_row")
                            )

                            HorizontalDivider(color = borderColor.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 14.dp))

                            // 3. Theme Toggle
                            ControlCenterListRow(
                                icon = if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                                iconTint = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFF59E0B),
                                iconBg = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                title = if (isDarkTheme) "მუქი თემა" else "ღია თემა",
                                subtitle = "აპლიკაციის ვიზუალური იერსახე",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                trailing = {
                                    Switch(
                                        checked = isDarkTheme,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleTheme()
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = accentColor
                                        )
                                    )
                                },
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleTheme()
                                },
                                modifier = Modifier.testTag("menu_theme_toggle_row")
                            )

                            HorizontalDivider(color = borderColor.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 14.dp))

                            // 4. Reorder Cards Mode
                            ControlCenterListRow(
                                icon = Icons.Default.DragIndicator,
                                iconTint = if (isReorderMode) Color(0xFFEF4444) else Color(0xFF10B981),
                                iconBg = if (isReorderMode) Color(0xFFEF4444).copy(alpha = 0.14f) else Color(0xFF10B981).copy(alpha = 0.14f),
                                title = "ბარათების გადალაგება",
                                subtitle = "ბარათების გადაადგილება Drag & Drop-ით",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                trailing = {
                                    Switch(
                                        checked = isReorderMode,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleReorder()
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = Color(0xFFEF4444)
                                        )
                                    )
                                },
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleReorder()
                                },
                                modifier = Modifier.testTag("menu_reorder_toggle_row")
                            )
                        }
                    }
                }

                // Section 2: Integrated Firebase Auth, Account Security & Cloud Sync
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ღრუბლოვანი ანგარიში და სინქრონიზაცია",
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        ),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardSurfaceBg,
                        border = BorderStroke(
                            1.dp,
                            if (isFirebaseLoggedIn) Color(0xFF16A34A).copy(alpha = 0.45f) else borderColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Inline Error & Success Feedback Banners
                            val shownError = localValidationError ?: authError
                            AnimatedVisibility(visible = shownError != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFEF4444).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = shownError ?: "",
                                            color = Color(0xFFEF4444),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = syncSuccessMessage != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF16A34A).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircleOutline,
                                            contentDescription = null,
                                            tint = Color(0xFF16A34A),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = syncSuccessMessage ?: "",
                                            color = Color(0xFF16A34A),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            if (isFirebaseLoggedIn) {
                                // Authorized Account Email Banner
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF16A34A).copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFF16A34A),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.VerifiedUser,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "ავტორიზებული ელ-ფოსტა",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF16A34A)
                                            )
                                            Text(
                                                text = firebaseEmail ?: "აქტიური ანგარიში",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("authorized_email_text")
                                            )
                                        }
                                    }
                                }

                                // Change Email & Change Password Action Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isEmailTab = activeEditPanel == AccountEditPanel.CHANGE_EMAIL
                                    OutlinedButton(
                                        onClick = {
                                            localValidationError = null
                                            onClearMessages()
                                            activeEditPanel = if (isEmailTab) AccountEditPanel.NONE else AccountEditPanel.CHANGE_EMAIL
                                            if (!isEmailTab) {
                                                newEmailInput = ""
                                                emailConfirmPassInput = ""
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isEmailTab) accentColor else borderColor
                                        ),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isEmailTab) accentColor.copy(alpha = 0.12f) else Color.Transparent,
                                            contentColor = if (isEmailTab) accentColor else textPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("open_change_email_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AlternateEmail,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "ელ-ფოსტის შეცვლა",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    val isPassTab = activeEditPanel == AccountEditPanel.CHANGE_PASSWORD
                                    OutlinedButton(
                                        onClick = {
                                            localValidationError = null
                                            onClearMessages()
                                            activeEditPanel = if (isPassTab) AccountEditPanel.NONE else AccountEditPanel.CHANGE_PASSWORD
                                            if (!isPassTab) {
                                                currentPassInput = ""
                                                newPassInput = ""
                                                confirmNewPassInput = ""
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isPassTab) accentColor else borderColor
                                        ),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isPassTab) accentColor.copy(alpha = 0.12f) else Color.Transparent,
                                            contentColor = if (isPassTab) accentColor else textPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("open_change_password_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Password,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "პაროლის შეცვლა",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Expandable Change Email Form
                                AnimatedVisibility(visible = activeEditPanel == AccountEditPanel.CHANGE_EMAIL) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = fieldBg,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "ელ-ფოსტის შეცვლა",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = textPrimary
                                            )
                                            OutlinedTextField(
                                                value = newEmailInput,
                                                onValueChange = {
                                                    newEmailInput = it
                                                    localValidationError = null
                                                },
                                                label = { Text("ახალი ელ-ფოსტა", color = accentColor) },
                                                placeholder = { Text("new@example.com", color = textSecondary.copy(alpha = 0.7f)) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Email,
                                                    imeAction = ImeAction.Next
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = fieldColors,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("change_email_input")
                                            )
                                            OutlinedTextField(
                                                value = emailConfirmPassInput,
                                                onValueChange = {
                                                    emailConfirmPassInput = it
                                                    localValidationError = null
                                                },
                                                label = { Text("მიმდინარე პაროლი", color = accentColor) },
                                                placeholder = { Text("დასადასტურებლად", color = textSecondary.copy(alpha = 0.7f)) },
                                                singleLine = true,
                                                visualTransformation = PasswordVisualTransformation(),
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Password,
                                                    imeAction = ImeAction.Done
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = fieldColors,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("change_email_password_input")
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        activeEditPanel = AccountEditPanel.NONE
                                                        localValidationError = null
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, borderColor),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                ) {
                                                    Text("გაუქმება", color = textSecondary)
                                                }
                                                Button(
                                                    onClick = {
                                                        onChangeEmail(newEmailInput, emailConfirmPassInput) {
                                                            activeEditPanel = AccountEditPanel.NONE
                                                            newEmailInput = ""
                                                            emailConfirmPassInput = ""
                                                        }
                                                    },
                                                    enabled = !authLoading && newEmailInput.isNotBlank() && emailConfirmPassInput.isNotBlank(),
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                        .testTag("change_email_submit_button")
                                                ) {
                                                    if (authLoading) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(18.dp),
                                                            color = Color.White,
                                                            strokeWidth = 2.dp
                                                        )
                                                    } else {
                                                        Text("შენახვა", color = Color.White, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Expandable Change Password Form
                                AnimatedVisibility(visible = activeEditPanel == AccountEditPanel.CHANGE_PASSWORD) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = fieldBg,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "პაროლის შეცვლა",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = textPrimary
                                            )
                                            OutlinedTextField(
                                                value = currentPassInput,
                                                onValueChange = {
                                                    currentPassInput = it
                                                    localValidationError = null
                                                },
                                                label = { Text("მიმდინარე პაროლი", color = accentColor) },
                                                singleLine = true,
                                                visualTransformation = PasswordVisualTransformation(),
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Password,
                                                    imeAction = ImeAction.Next
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = fieldColors,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("change_password_current_input")
                                            )
                                            OutlinedTextField(
                                                value = newPassInput,
                                                onValueChange = {
                                                    newPassInput = it
                                                    localValidationError = null
                                                },
                                                label = { Text("ახალი პაროლი", color = accentColor) },
                                                placeholder = { Text("მინიმუმ 6 სიმბოლო", color = textSecondary.copy(alpha = 0.7f)) },
                                                singleLine = true,
                                                visualTransformation = PasswordVisualTransformation(),
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Password,
                                                    imeAction = ImeAction.Next
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = fieldColors,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("change_password_new_input")
                                            )
                                            OutlinedTextField(
                                                value = confirmNewPassInput,
                                                onValueChange = {
                                                    confirmNewPassInput = it
                                                    localValidationError = null
                                                },
                                                label = { Text("გაიმეორეთ ახალი პაროლი", color = accentColor) },
                                                singleLine = true,
                                                visualTransformation = PasswordVisualTransformation(),
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Password,
                                                    imeAction = ImeAction.Done
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = fieldColors,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("change_password_confirm_input")
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        activeEditPanel = AccountEditPanel.NONE
                                                        localValidationError = null
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, borderColor),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                ) {
                                                    Text("გაუქმება", color = textSecondary)
                                                }
                                                Button(
                                                    onClick = {
                                                        if (newPassInput.trim() != confirmNewPassInput.trim()) {
                                                            localValidationError = "ახალი პაროლები არ ემთხვევა"
                                                        } else {
                                                            onChangePassword(currentPassInput, newPassInput) {
                                                                activeEditPanel = AccountEditPanel.NONE
                                                                currentPassInput = ""
                                                                newPassInput = ""
                                                                confirmNewPassInput = ""
                                                            }
                                                        }
                                                    },
                                                    enabled = !authLoading && currentPassInput.isNotBlank() && newPassInput.isNotBlank() && confirmNewPassInput.isNotBlank(),
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                        .testTag("change_password_submit_button")
                                                ) {
                                                    if (authLoading) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(18.dp),
                                                            color = Color.White,
                                                            strokeWidth = 2.dp
                                                        )
                                                    } else {
                                                        Text("შენახვა", color = Color.White, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Sync List Rows (Upload, Restore, Logout)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onUpload,
                                        enabled = !isSyncing && !authLoading,
                                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("cloud_upload_button")
                                    ) {
                                        if (isSyncing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.CloudUpload,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "ატვირთვა ღრუბელში (Upload)",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = onDownload,
                                        enabled = !isSyncing && !authLoading,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFF0F172A)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("cloud_restore_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudDownload,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "ჩამოტვირთვა ღრუბლიდან (Restore)",
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onLogout,
                                        enabled = !isSyncing && !authLoading,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFEF4444)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("cloud_logout_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = null,
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "ანგარიშიდან გამოსვლა",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            } else if (isForgotPasswordMode) {
                                // Forgot Password / Recovery View
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            isForgotPasswordMode = false
                                            localValidationError = null
                                            onClearMessages()
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "უკან",
                                            tint = textPrimary
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "პაროლის აღდგენა (გახსენება)",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary
                                        )
                                        Text(
                                            text = "აღდგენის ბმული გაიგზავნება თქვენს ელ-ფოსტაზე",
                                            fontSize = 11.sp,
                                            color = textSecondary
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = resetEmailInput,
                                    onValueChange = {
                                        resetEmailInput = it
                                        localValidationError = null
                                    },
                                    placeholder = { Text("user@example.com", color = textSecondary.copy(alpha = 0.7f)) },
                                    label = { Text("თქვენი ელ-ფოსტა", color = accentColor) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Email,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("forgot_password_email_input")
                                )

                                Button(
                                    onClick = {
                                        onSendPasswordReset(resetEmailInput) {}
                                    },
                                    enabled = !authLoading && resetEmailInput.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("forgot_password_submit_button")
                                ) {
                                    if (authLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.MarkEmailRead,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "აღდგენის ბმულის გაგზავნა",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            } else {
                                // Logged-Out Inline Auth Form
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = accentColor.copy(alpha = 0.14f),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.CloudQueue,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "ავტორიზაცია ღრუბელში",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary
                                        )
                                        Text(
                                            text = "შეინახეთ აპები და მოახდინეთ სინქრონიზაცია",
                                            fontSize = 11.sp,
                                            color = textSecondary
                                        )
                                    }
                                }

                                // Segmented Sign In / Sign Up Tabs
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(fieldBg, RoundedCornerShape(12.dp))
                                        .padding(4.dp)
                                ) {
                                    Button(
                                        onClick = { onTabChange(false) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (!isSignUpTab) accentColor else Color.Transparent,
                                            contentColor = if (!isSignUpTab) Color.White else textSecondary
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .testTag("auth_tab_signin")
                                    ) {
                                        Text("შესვლა", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = { onTabChange(true) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isSignUpTab) accentColor else Color.Transparent,
                                            contentColor = if (isSignUpTab) Color.White else textSecondary
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .testTag("auth_tab_signup")
                                    ) {
                                        Text("რეგისტრაცია", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                OutlinedTextField(
                                    value = authEmailInput,
                                    onValueChange = onEmailChange,
                                    placeholder = { Text("user@example.com", color = textSecondary.copy(alpha = 0.7f)) },
                                    label = { Text("ელ-ფოსტა", color = accentColor) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Email,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_email_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = fieldColors
                                )

                                OutlinedTextField(
                                    value = authPasswordInput,
                                    onValueChange = onPasswordChange,
                                    placeholder = { Text("მინიმუმ 6 სიმბოლო", color = textSecondary.copy(alpha = 0.7f)) },
                                    label = { Text("პაროლი", color = accentColor) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (!authLoading && authEmailInput.isNotBlank() && authPasswordInput.isNotBlank()) {
                                                if (isSignUpTab) onSignUp() else onSignIn()
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_password_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = fieldColors
                                )

                                if (!isSignUpTab) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = {
                                                resetEmailInput = authEmailInput
                                                localValidationError = null
                                                onClearMessages()
                                                isForgotPasswordMode = true
                                            },
                                            modifier = Modifier.testTag("forgot_password_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.HelpOutline,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "პაროლი დაგავიწყდათ? გახსენება",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentColor
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = { if (isSignUpTab) onSignUp() else onSignIn() },
                                    enabled = !authLoading && authEmailInput.isNotBlank() && authPasswordInput.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("auth_submit_button")
                                ) {
                                    if (authLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text(
                                            text = if (isSignUpTab) "რეგისტრაცია და შესვლა" else "შესვლა",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Swipe-Up Drag Handle to close the top-down panel naturally
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClose() }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { cumulativeDragY = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                cumulativeDragY += dragAmount
                                if (cumulativeDragY < -70f) {
                                    cumulativeDragY = 0f
                                    onClose()
                                }
                            }
                        )
                    }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(5.dp)
                            .background(textSecondary.copy(alpha = 0.45f), RoundedCornerShape(50))
                    )
                    Text(
                        text = "ასწიეთ ზემოთ დასახურად",
                        fontSize = 11.sp,
                        color = textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlCenterListRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    textPrimary: Color,
    textSecondary: Color,
    trailing: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = iconBg,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontSize = 11.sp,
                    color = textSecondary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        trailing()
    }
}
