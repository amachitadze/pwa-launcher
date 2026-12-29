package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.AppCategory

/** The category page: add, rename, delete and drag into order. */
@Composable
fun CategoriesScreen(
    colors: LauncherColors,
    categories: List<AppCategory>,
    detailOf: (AppCategory) -> String,
    onAdd: (String) -> Unit,
    onRename: (AppCategory, String) -> Unit,
    onDelete: (AppCategory) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    var newName by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Int?>(null) }
    var editName by remember { mutableStateOf("") }
    var dragged by remember { mutableStateOf<Int?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val latest by rememberUpdatedState(categories)
    val rowHeight = with(LocalDensity.current) { 72.dp.toPx() }
    val add = {
        if (newName.isNotBlank()) {
            onAdd(newName)
            newName = ""
        }
    }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.text,
        unfocusedTextColor = colors.text,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.line
    )

    Surface(color = colors.canvas, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("category_done_button")) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "უკან", tint = colors.text)
                }
                Spacer(Modifier.width(8.dp))
                Text("კატეგორიები", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.text)
            }
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("ახალი კატეგორია") },
                placeholder = { Text("მაგ: სწავლა", color = colors.muted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("category_new_input")
            )
            FilledChoice("დამატება", colors, enabled = newName.isNotBlank(), onClick = add)
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    key(category.id) {
                        val isDragged = dragged == category.id
                        Surface(
                            color = colors.card,
                            shape = RoundedCornerShape(16.dp),
                            border = if (isDragged) BorderStroke(2.dp, colors.accent) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragged) 1f else 0f)
                                .graphicsLayer { translationY = if (isDragged) dragY else 0f }
                        ) {
                            Row(
                                modifier = Modifier.heightIn(min = 64.dp).padding(end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .pointerInput(category.id) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    dragged = category.id
                                                    dragY = 0f
                                                },
                                                onDragEnd = { dragged = null },
                                                onDragCancel = { dragged = null }
                                            ) { change, amount ->
                                                change.consume()
                                                dragY += amount
                                                val index = latest.indexOfFirst { it.id == category.id }
                                                if (dragY > rowHeight * 0.65f && index in 0 until latest.lastIndex) {
                                                    onMove(index, index + 1)
                                                    dragY -= rowHeight
                                                } else if (dragY < -rowHeight * 0.65f && index > 0) {
                                                    onMove(index, index - 1)
                                                    dragY += rowHeight
                                                }
                                            }
                                        }
                                ) {
                                    Icon(Icons.Default.DragIndicator, contentDescription = "გადატანა", tint = colors.muted)
                                }
                                if (editing == category.id) {
                                    OutlinedTextField(
                                        value = editName,
                                        onValueChange = { editName = it },
                                        singleLine = true,
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                                    )
                                    IconButton(onClick = {
                                        if (editName.isNotBlank()) onRename(category, editName)
                                        editing = null
                                    }) {
                                        Icon(Icons.Default.Check, contentDescription = "შენახვა", tint = colors.accent)
                                    }
                                    IconButton(onClick = { editing = null }) {
                                        Icon(Icons.Default.Close, contentDescription = "გაუქმება", tint = colors.muted)
                                    }
                                } else {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(category.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
                                        Text(detailOf(category), fontSize = 12.sp, color = colors.muted)
                                    }
                                    IconButton(onClick = {
                                        editing = category.id
                                        editName = category.name
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "${category.name}: რედაქტირება", tint = colors.text)
                                    }
                                    IconButton(onClick = { onDelete(category) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "${category.name}: წაშლა",
                                            tint = Color(0xFFC4302B)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
