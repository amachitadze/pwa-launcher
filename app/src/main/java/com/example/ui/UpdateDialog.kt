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
import com.example.data.AppUpdate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateDialog(update: AppUpdate, onLater: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    // A required update cannot be swiped, tapped or backed away
    val sheet = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !update.required || it != SheetValue.Hidden }
    )
    ModalBottomSheet(
        onDismissRequest = { if (!update.required) onLater() },
        sheetState = sheet,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !update.required),
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ახალი ვერსია ${update.versionName}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Column(
                modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (update.notes.isNotBlank()) {
                    Text("რა შეიცვალა", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(update.notes, fontSize = 14.sp)
                }
                Text(
                    if (update.required) {
                        "ეს ვერსია აღარ არის მხარდაჭერილი, განახლება აუცილებელია. თქვენი აპები არ წაიშლება."
                    } else {
                        "განახლება არ წაშლის თქვენს აპებს."
                    },
                    fontSize = 13.sp
                )
            }
            Button(
                onClick = {
                    // The browser downloads the APK; opening the file installs it over this app
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl)))
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("განახლება")
            }
            if (!update.required) {
                TextButton(onClick = onLater, modifier = Modifier.fillMaxWidth()) { Text("მოგვიანებით") }
            }
        }
    }
}
