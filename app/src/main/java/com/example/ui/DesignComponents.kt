package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/** One choice under a dialog's main button. */
class DialogChoice(val label: String, val onClick: () -> Unit)

/** The dialog of the design: title, explanation, a filled button and outlined ones below it. */
@Composable
fun LauncherDialog(
    title: String,
    text: String,
    colors: LauncherColors,
    primary: DialogChoice,
    onDismiss: () -> Unit,
    vararg others: DialogChoice
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(color = colors.card, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.text)
                Text(text, fontSize = 14.sp, lineHeight = 21.sp, color = colors.muted)
                Spacer(Modifier.height(4.dp))
                FilledChoice(primary.label, colors, onClick = primary.onClick)
                others.forEach { OutlinedChoice(it.label, colors, onClick = it.onClick) }
            }
        }
    }
}

@Composable
fun FilledChoice(label: String, colors: LauncherColors, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
        modifier = Modifier.fillMaxWidth().height(50.dp)
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun OutlinedChoice(label: String, colors: LauncherColors, color: Color = colors.text, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.line),
        modifier = Modifier.fillMaxWidth().height(48.dp)
    ) {
        Text(label, color = color, fontWeight = FontWeight.SemiBold)
    }
}
