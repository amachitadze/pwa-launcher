package com.example.ui

import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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

/** Asks for the name of a new category. */
@Composable
fun NewCategoryDialog(colors: LauncherColors, onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.canvas,
        title = { Text("ახალი კატეგორია", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.text) },
        text = { DesignField("", name, { name = it }, colors, hint = "სახელი") },
        confirmButton = {
            TextButton(onClick = { onCreate(name.trim()) }, enabled = name.isNotBlank()) { Text("დამატება") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("გაუქმება", color = colors.muted) } }
    )
}

/** The square button of the headers: back, search, settings and the like. */
@Composable
fun SquareButton(
    icon: ImageVector,
    label: String,
    colors: LauncherColors,
    container: Color = colors.card,
    tint: Color = colors.text,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp), color = container, modifier = Modifier.size(44.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

/** Back button and page title. */
@Composable
fun PageHeader(title: String, colors: LauncherColors, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SquareButton(Icons.Default.ArrowBack, "უკან", colors, onClick = onBack)
        Text(
            title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.text,
            maxLines = 1,
            modifier = Modifier.weight(1f).padding(start = 4.dp)
        )
        actions()
    }
}

/** A white field with its name above it. */
@Composable
fun DesignField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    colors: LauncherColors,
    hint: String = "",
    type: KeyboardType = KeyboardType.Text,
    secret: Boolean = false,
    onCopy: (() -> Unit)? = null
) {
    var shown by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label.isNotEmpty()) Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.muted)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            placeholder = { Text(hint, fontSize = 14.sp, color = colors.muted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else type),
            visualTransformation = if (secret && !shown) PasswordVisualTransformation() else VisualTransformation.None,
            trailingIcon = if (secret) {
                {
                    Row {
                        if (onCopy != null && value.isNotEmpty()) {
                            IconButton(onClick = onCopy) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "კოპირება", tint = colors.muted)
                            }
                        }
                        IconButton(onClick = { shown = !shown }) {
                            Icon(
                                if (shown) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (shown) "დამალვა" else "ჩვენება",
                                tint = colors.muted
                            )
                        }
                    }
                }
            } else {
                null
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.card,
                unfocusedContainerColor = colors.card,
                focusedTextColor = colors.text,
                unfocusedTextColor = colors.text,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.line
            ),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label.ifEmpty { hint } }
        )
    }
}

/** A choice pill; the chosen one is filled dark. */
@Composable
fun DesignChip(label: String, selected: Boolean, colors: LauncherColors, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) colors.text else colors.card,
        border = if (selected) null else BorderStroke(1.dp, colors.line),
        modifier = modifier.height(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (selected) colors.canvas else colors.text)
        }
    }
}
