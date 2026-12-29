package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppUpdate

@Composable
fun UpdateDialog(update: AppUpdate, onLater: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = { if (!update.required) onLater() },
        properties = DialogProperties(
            dismissOnBackPress = !update.required,
            dismissOnClickOutside = !update.required
        ),
        title = { Text("ახალი ვერსია ${update.versionName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (update.notes.isNotBlank()) Text(update.notes, fontSize = 14.sp)
                Text(
                    if (update.required) {
                        "ეს ვერსია აღარ არის მხარდაჭერილი, განახლება აუცილებელია. თქვენი აპები არ წაიშლება."
                    } else {
                        "განახლება არ წაშლის თქვენს აპებს."
                    },
                    fontSize = 13.sp
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                // The browser downloads the APK; opening the file installs it over this app
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl)))
                }
            }) {
                Text("განახლება")
            }
        },
        dismissButton = if (update.required) {
            null
        } else {
            { TextButton(onClick = onLater) { Text("მოგვიანებით") } }
        }
    )
}
