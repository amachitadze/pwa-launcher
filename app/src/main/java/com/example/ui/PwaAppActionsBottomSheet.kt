package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppCategory
import com.example.data.PwaApp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PwaAppActionsBottomSheet(
    app: PwaApp,
    allCategories: List<AppCategory>,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onChangeSize: (String) -> Unit,
    onChangeCategory: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    cardSurfaceBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderColor: Color,
    accentColor: Color
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cardSurfaceBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // App Info Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.size(52.dp)
                ) {
                    PwaCustomIcon(
                        iconBase64 = app.iconBase64,
                        title = app.title,
                        onColor = textPrimary,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = app.title,
                            style = TextStyle(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (app.isFavorite) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = app.url,
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = accentColor
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "დახურვა", tint = textSecondary)
                }
            }

            HorizontalDivider(color = borderColor)

            // Bento Size Selector with Mini Visual Layouts
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ზომის შეცვლა (Bento Grid):",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = textSecondary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val sizes = listOf("1x1", "1x2", "2x1", "2x2")
                    sizes.forEach { sizeKey ->
                        val isSelected = app.cardSize == sizeKey
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) accentColor else if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.4f) else Color(0xFFF1F5F9),
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) accentColor else borderColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(74.dp)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onChangeSize(sizeKey)
                                }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                // Fixed preview container keeps outer cards uniform while preserving inner Bento shapes
                                val boxWidth = when (sizeKey) {
                                    "2x1", "2x2" -> 22.dp
                                    else -> 12.dp
                                }
                                val boxHeight = when (sizeKey) {
                                    "1x2", "2x2" -> 22.dp
                                    else -> 12.dp
                                }
                                Box(
                                    modifier = Modifier.size(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = boxWidth, height = boxHeight)
                                            .background(
                                                if (isSelected) Color.White else textSecondary,
                                                RoundedCornerShape(3.dp)
                                            )
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = sizeKey,
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else textPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Favorite Toggle Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (app.isFavorite) Color(0xFFFEF3C7) else if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.4f) else Color(0xFFF1F5F9),
                border = BorderStroke(
                    1.dp,
                    if (app.isFavorite) Color(0xFFF59E0B) else borderColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleFavorite()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (app.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = null,
                            tint = if (app.isFavorite) Color(0xFFF59E0B) else textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (app.isFavorite) "ფავორიტი (დაფის სათავეშია)" else "ფავორიტებში დამატება (ზემოთ)",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (app.isFavorite) Color(0xFFB45309) else textPrimary
                            )
                        )
                    }
                    Switch(
                        checked = app.isFavorite,
                        onCheckedChange = { onToggleFavorite() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFFF59E0B),
                            checkedTrackColor = Color(0xFFFDE68A)
                        )
                    )
                }
            }

            // Category Selection Chips
            if (allCategories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "კატეგორიაში გადატანა:",
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        )
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            val isDefault = app.category == "ზოგადი" || app.category == "მთავარი"
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDefault) accentColor else if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9),
                                border = BorderStroke(1.dp, if (isDefault) accentColor else borderColor),
                                modifier = Modifier.clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onChangeCategory("ზოგადი")
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isDefault) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        text = "ზოგადი",
                                        fontSize = 12.sp,
                                        fontWeight = if (isDefault) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isDefault) Color.White else textSecondary
                                    )
                                }
                            }
                        }

                        items(allCategories) { cat ->
                            val isSelected = app.category == cat.name
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) accentColor else if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9),
                                border = BorderStroke(1.dp, if (isSelected) accentColor else borderColor),
                                modifier = Modifier.clickable { onChangeCategory(cat.name) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        text = cat.name,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = borderColor)

            // Quick Actions: Open in Browser, Share, Copy
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Open in External Browser
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(app.url)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "ბრაუზერი ვერ გაიხსნა", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = textPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ბრაუზერი", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                }

                // Share link
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        try {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, app.url)
                                putExtra(Intent.EXTRA_SUBJECT, app.title)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "გაზიარება"))
                        } catch (e: Exception) {}
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = textPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("გაზიარება", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                }

                // Copy link
                OutlinedButton(
                    onClick = {
                        try {
                            val clipService = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipService.setPrimaryClip(ClipData.newPlainText("URL", app.url))
                            Toast.makeText(context, "ლინკი კოპირებულია!", Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {}
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = textPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("კოპირება", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                }
            }

            // Delete (left) & Edit (right) row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Delete (placed on the left to avoid accidental thumb taps)
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onDelete()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFFEF4444).copy(alpha = 0.08f),
                        contentColor = Color(0xFFEF4444)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("app_sheet_delete_button")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("წაშლა", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                }

                // Edit (placed on the right)
                Button(
                    onClick = {
                        onDismiss()
                        onEdit()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("app_sheet_edit_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("რედაქტირება", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
