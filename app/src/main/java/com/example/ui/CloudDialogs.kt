package com.example.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/** Shown before a manual restore replaces the local data. */
@Composable
fun RestoreConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("აღვადგინოთ ღრუბლიდან?") },
        text = { Text("ამ ტელეფონის აპები და კატეგორიები ღრუბელში შენახული ვერსიით შეიცვლება.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("ჩანაცვლება") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("გაუქმება") } }
    )
}

/** Shown after sign-in when both sides hold apps. Closing it changes nothing and leaves auto sync off. */
@Composable
fun CloudConflictDialog(onUseCloud: () -> Unit, onUsePhone: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("რომელი სია დავტოვოთ?") },
        text = {
            Text("ტელეფონსა და ღრუბელში სხვადასხვა აპებია. არჩეული სია მეორეს ჩაანაცვლებს. თუ დახურავთ, არაფერი შეიცვლება.")
        },
        confirmButton = { TextButton(onClick = onUsePhone) { Text("ტელეფონის") } },
        dismissButton = { TextButton(onClick = onUseCloud) { Text("ღრუბლის") } }
    )
}
