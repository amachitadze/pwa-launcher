package com.example.ui

import androidx.compose.runtime.Composable

/** Restoring by hand: the user says whether to add to what is here or to replace it. */
@Composable
fun RestoreChoiceDialog(colors: LauncherColors, onMerge: () -> Unit, onReplace: () -> Unit, onDismiss: () -> Unit) {
    LauncherDialog(
        title = "როგორ აღვადგინოთ?",
        text = "გაერთიანება ღრუბლის ახალ აპებს დაამატებს. ჩანაცვლება ამ ტელეფონის აპებსა და კატეგორიებს წაშლის და ღრუბლისას ჩაწერს.",
        colors = colors,
        primary = DialogChoice("გაერთიანება", onMerge),
        onDismiss = onDismiss,
        DialogChoice("ძველის წაშლა და ჩანაცვლება", onReplace),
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
