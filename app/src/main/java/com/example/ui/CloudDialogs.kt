package com.example.ui

import androidx.compose.runtime.Composable

/** Shown before a manual restore replaces the local data. */
@Composable
fun RestoreConfirmDialog(colors: LauncherColors, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    LauncherDialog(
        title = "აღვადგინოთ ღრუბლიდან?",
        text = "ამ ტელეფონის აპები და კატეგორიები ღრუბელში შენახული ვერსიით შეიცვლება.",
        colors = colors,
        primary = DialogChoice("ჩანაცვლება", onConfirm),
        onDismiss = onDismiss,
        DialogChoice("გაუქმება", onDismiss)
    )
}

/** Shown after sign-in when both sides hold apps. Closing it changes nothing and leaves auto sync off. */
@Composable
fun CloudConflictDialog(
    colors: LauncherColors,
    onMerge: () -> Unit,
    onUseCloud: () -> Unit,
    onUsePhone: () -> Unit,
    onDismiss: () -> Unit
) {
    LauncherDialog(
        title = "რომელი სია დავტოვოთ?",
        text = "ტელეფონსა და ღრუბელში სხვადასხვა აპებია. გაერთიანება ორივეს შეინახავს. თუ დახურავთ, არაფერი შეიცვლება.",
        colors = colors,
        primary = DialogChoice("ორივეს გაერთიანება", onMerge),
        onDismiss = onDismiss,
        DialogChoice("ტელეფონის", onUsePhone),
        DialogChoice("ღრუბლის", onUseCloud)
    )
}
