package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppCategory
import com.example.data.PwaApp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAppBottomSheet(
    isDarkTheme: Boolean,
    isAdding: Boolean,
    urlInput: String,
    onUrlChange: (String) -> Unit,
    titleInput: String,
    onTitleChange: (String) -> Unit,
    categories: List<AppCategory>,
    selectedCategory: String,
    onCategoryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val sheetBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val fieldBg = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val textPrimary = if (isDarkTheme) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val borderColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    val accentColor = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)

    ModalBottomSheet(
        onDismissRequest = { if (!isAdding) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AddCircleOutline,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = "ახალი ვებ-აპლიკაცია",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }
                IconButton(
                    onClick = { if (!isAdding) onDismiss() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "დახურვა",
                        tint = textSecondary
                    )
                }
            }

            Text(
                text = "შეიყვანეთ ნებისმიერი ვებ-გვერდის მისამართი. სათაური და ხატულა ავტომატურად ჩაიტვირთება.",
                fontSize = 13.sp,
                color = textSecondary,
                lineHeight = 18.sp
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlChange,
                placeholder = { Text("მაგ: notion.so ან youtube.com", color = textSecondary.copy(alpha = 0.7f)) },
                label = { Text("ვებ-მისამართი (URL)", color = accentColor) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_url_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary,
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = borderColor,
                    focusedContainerColor = fieldBg,
                    unfocusedContainerColor = fieldBg
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next)
            )

            OutlinedTextField(
                value = titleInput,
                onValueChange = onTitleChange,
                placeholder = { Text("არასავალდებულო (ავტომატური)", color = textSecondary.copy(alpha = 0.7f)) },
                label = { Text("სახელი (სურვილისამებრ)", color = textSecondary) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_title_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary,
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = borderColor,
                    focusedContainerColor = fieldBg,
                    unfocusedContainerColor = fieldBg
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (urlInput.isNotBlank() && !isAdding) onConfirm()
                    }
                )
            )

            if (categories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "კატეგორია:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = textSecondary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            val isDefault = selectedCategory == "ზოგადი" || selectedCategory == "ყველა"
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDefault) accentColor else fieldBg,
                                border = BorderStroke(1.dp, if (isDefault) accentColor else borderColor),
                                modifier = Modifier.clickable { onCategoryChange("ზოგადი") }
                            ) {
                                Text(
                                    text = "ზოგადი",
                                    fontSize = 12.sp,
                                    fontWeight = if (isDefault) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isDefault) Color.White else textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        items(categories, key = { it.id }) { cat ->
                            val isSel = selectedCategory == cat.name
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) accentColor else fieldBg,
                                border = BorderStroke(1.dp, if (isSel) accentColor else borderColor),
                                modifier = Modifier.clickable { onCategoryChange(cat.name) }
                            ) {
                                Text(
                                    text = cat.name,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) Color.White else textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isAdding) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = accentColor,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "მონაცემები იტვირთება...",
                        fontSize = 13.sp,
                        color = accentColor
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isAdding,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderColor),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = textSecondary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("გაუქმება", fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onConfirm,
                    enabled = !isAdding && urlInput.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_app_confirm_button")
                ) {
                    Text("დამატება", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditAppBottomSheet(
    isDarkTheme: Boolean,
    app: PwaApp,
    categories: List<AppCategory>,
    title: String,
    onTitleChange: (String) -> Unit,
    url: String,
    onUrlChange: (String) -> Unit,
    cardSize: String,
    onCardSizeChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    isFavorite: Boolean,
    onFavoriteChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val sheetBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val fieldBg = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val textPrimary = if (isDarkTheme) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val borderColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    val accentColor = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)

    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Text(
                        text = "აპლიკაციის რედაქტირება",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "დახურვა", tint = textSecondary)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                label = { Text("სახელი", color = accentColor) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_title_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary,
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = borderColor,
                    focusedContainerColor = fieldBg,
                    unfocusedContainerColor = fieldBg
                )
            )

            OutlinedTextField(
                value = url,
                onValueChange = onUrlChange,
                label = { Text("ლინკი (URL)", color = accentColor) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_url_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary,
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = borderColor,
                    focusedContainerColor = fieldBg,
                    unfocusedContainerColor = fieldBg
                )
            )

            // Visual Bento Size Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "ზომა (Bento Size):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("1x1", "1x2", "2x1", "2x2").forEach { size ->
                        val isSel = cardSize == size
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) accentColor else fieldBg,
                            border = BorderStroke(
                                if (isSel) 1.5.dp else 1.dp,
                                if (isSel) accentColor else borderColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(74.dp)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCardSizeChange(size)
                                }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val boxW = if (size == "2x1" || size == "2x2") 22.dp else 12.dp
                                val boxH = if (size == "1x2" || size == "2x2") 22.dp else 12.dp
                                Box(
                                    modifier = Modifier.size(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = boxW, height = boxH)
                                            .background(
                                                if (isSel) Color.White else textSecondary,
                                                RoundedCornerShape(3.dp)
                                            )
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = size,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) Color.White else textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Category Selection
            if (categories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "კატეგორია:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = textSecondary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            val isDefault = category == "ზოგადი" || category == "მთავარი"
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDefault) accentColor else fieldBg,
                                border = BorderStroke(1.dp, if (isDefault) accentColor else borderColor),
                                modifier = Modifier.clickable { onCategoryChange("ზოგადი") }
                            ) {
                                Text(
                                    text = "ზოგადი",
                                    fontSize = 12.sp,
                                    fontWeight = if (isDefault) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isDefault) Color.White else textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        items(categories, key = { it.id }) { cat ->
                            val isSel = category == cat.name
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) accentColor else fieldBg,
                                border = BorderStroke(1.dp, if (isSel) accentColor else borderColor),
                                modifier = Modifier.clickable { onCategoryChange(cat.name) }
                            ) {
                                Text(
                                    text = cat.name,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) Color.White else textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Favorite Toggle
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isFavorite) Color(0xFFFEF3C7) else fieldBg,
                border = BorderStroke(1.dp, if (isFavorite) Color(0xFFF59E0B) else borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFavoriteChange(!isFavorite)
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = null,
                            tint = if (isFavorite) Color(0xFFF59E0B) else textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "ფავორიტი (ჩანს სიის სათავეში)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFavorite) Color(0xFFB45309) else textPrimary
                        )
                    }
                    Switch(
                        checked = isFavorite,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFavoriteChange(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFFF59E0B),
                            checkedTrackColor = Color(0xFFFDE68A)
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("გაუქმება", color = textSecondary, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onConfirm,
                    enabled = title.isNotBlank() && url.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_app_confirm_button")
                ) {
                    Text("შენახვა", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
