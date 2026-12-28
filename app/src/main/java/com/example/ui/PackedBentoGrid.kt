package com.example.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.AppCategory
import com.example.data.PwaApp
import kotlin.math.hypot

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VibrantPackedBentoGrid(
    apps: List<PwaApp>,
    allCategories: List<AppCategory>,
    isDarkTheme: Boolean,
    isReorderMode: Boolean,
    onAppClick: (PwaApp) -> Unit,
    onOpenAppMenu: (PwaApp) -> Unit,
    onMoveApps: (fromAppId: Int, toAppId: Int) -> Unit,
    onAddSlotClick: () -> Unit,
    cardSurfaceBg: Color,
    borderColor: Color,
    textSecondary: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    // Pack items tightly into the 3-column Bento grid with zero gaps, including the 1x1 add slot
    val (packedItems, addSlot) = remember(apps, isReorderMode) {
        BentoGridPacker.pack(apps, hasAddSlot = !isReorderMode)
    }

    var draggingAppId by remember { mutableStateOf<Int?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var hoveredTargetAppId by remember { mutableStateOf<Int?>(null) }

    // Subtle wiggle animation when Reorder Mode is active (modern launcher feel, no arrows)
    val jiggleTransition = rememberInfiniteTransition(label = "reorder_jiggle")
    val jiggleAngle by jiggleTransition.animateFloat(
        initialValue = -1.1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 160, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jiggle_angle"
    )

    val latestPackedItems by rememberUpdatedState(packedItems)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp)
    ) {
        val totalWidth = maxWidth
        val spacing = 10.dp
        val colWidth = (totalWidth - (spacing * 2)) / 3
        val rowHeight = colWidth // Exact 1x1 square

        val colStepPx = with(density) { (colWidth + spacing).toPx() }
        val rowStepPx = with(density) { (rowHeight + spacing).toPx() }
        val colWidthPx = with(density) { colWidth.toPx() }
        val rowHeightPx = with(density) { rowHeight.toPx() }
        val spacingPx = with(density) { spacing.toPx() }

        val maxRow = (packedItems.maxOfOrNull { it.row + it.rowSpan } ?: 0)
            .coerceAtLeast(addSlot?.let { it.row + it.rowSpan } ?: 0)

        val totalGridHeight = if (maxRow > 0) {
            (rowHeight * maxRow) + (spacing * (maxRow - 1).coerceAtLeast(0))
        } else {
            0.dp
        }

        fun findHoverTarget(sourceItem: PackedBentoItem, dx: Float, dy: Float): Int? {
            val sourceLeft = colStepPx * sourceItem.col
            val sourceTop = rowStepPx * sourceItem.row
            val sourceWidth = (colWidthPx * sourceItem.colSpan) + (spacingPx * (sourceItem.colSpan - 1))
            val sourceHeight = (rowHeightPx * sourceItem.rowSpan) + (spacingPx * (sourceItem.rowSpan - 1))

            val centerX = sourceLeft + (sourceWidth / 2f) + dx
            val centerY = sourceTop + (sourceHeight / 2f) + dy

            val candidates = latestPackedItems.filter { it.app.id != sourceItem.app.id }
            // First check direct hit inside any card's bounding box
            val directHit = candidates.firstOrNull { cand ->
                val left = colStepPx * cand.col
                val top = rowStepPx * cand.row
                val width = (colWidthPx * cand.colSpan) + (spacingPx * (cand.colSpan - 1))
                val height = (rowHeightPx * cand.rowSpan) + (spacingPx * (cand.rowSpan - 1))
                centerX in left..(left + width) && centerY in top..(top + height)
            }
            if (directHit != null) return directHit.app.id

            // Fallback to nearest center within reasonable threshold (handles gap between cards)
            val maxDist = colStepPx * 0.9f
            return candidates.minByOrNull { cand ->
                val left = colStepPx * cand.col
                val top = rowStepPx * cand.row
                val width = (colWidthPx * cand.colSpan) + (spacingPx * (cand.colSpan - 1))
                val height = (rowHeightPx * cand.rowSpan) + (spacingPx * (cand.rowSpan - 1))
                hypot(centerX - (left + width / 2f), centerY - (top + height / 2f))
            }?.let { nearest ->
                val left = colStepPx * nearest.col
                val top = rowStepPx * nearest.row
                val width = (colWidthPx * nearest.colSpan) + (spacingPx * (nearest.colSpan - 1))
                val height = (rowHeightPx * nearest.rowSpan) + (spacingPx * (nearest.rowSpan - 1))
                val dist = hypot(centerX - (left + width / 2f), centerY - (top + height / 2f))
                if (dist <= maxDist) nearest.app.id else null
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalGridHeight)
        ) {
            packedItems.forEach { item ->
                val theme = LUXURY_BENTO_THEMES[item.originalIndex % LUXURY_BENTO_THEMES.size]
                val itemWidth = (colWidth * item.colSpan) + (spacing * (item.colSpan - 1))
                val itemHeight = (rowHeight * item.rowSpan) + (spacing * (item.rowSpan - 1))
                val baseOffsetX = (colWidth + spacing) * item.col
                val baseOffsetY = (rowHeight + spacing) * item.row

                val isDraggingThis = draggingAppId == item.app.id
                val isHoveredDrop = hoveredTargetAppId == item.app.id && !isDraggingThis

                val dragModifier = if (isReorderMode) {
                    Modifier.pointerInput(item.app.id, isReorderMode) {
                        detectDragGestures(
                            onDragStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                draggingAppId = item.app.id
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                                hoveredTargetAppId = null
                            },
                            onDragEnd = {
                                val targetId = hoveredTargetAppId
                                if (targetId != null && targetId != item.app.id) {
                                    onMoveApps(item.app.id, targetId)
                                }
                                draggingAppId = null
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                                hoveredTargetAppId = null
                            },
                            onDragCancel = {
                                draggingAppId = null
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                                hoveredTargetAppId = null
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetX += dragAmount.x
                                dragOffsetY += dragAmount.y
                                val currentItem = latestPackedItems.firstOrNull { it.app.id == item.app.id } ?: item
                                val newTarget = findHoverTarget(currentItem, dragOffsetX, dragOffsetY)
                                if (newTarget != hoveredTargetAppId && newTarget != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                hoveredTargetAppId = newTarget
                            }
                        )
                    }
                } else {
                    Modifier.pointerInput(item.app.id, isReorderMode) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                draggingAppId = item.app.id
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                                hoveredTargetAppId = null
                            },
                            onDragEnd = {
                                val targetId = hoveredTargetAppId
                                if (targetId != null && targetId != item.app.id) {
                                    onMoveApps(item.app.id, targetId)
                                }
                                draggingAppId = null
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                                hoveredTargetAppId = null
                            },
                            onDragCancel = {
                                draggingAppId = null
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                                hoveredTargetAppId = null
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetX += dragAmount.x
                                dragOffsetY += dragAmount.y
                                val currentItem = latestPackedItems.firstOrNull { it.app.id == item.app.id } ?: item
                                val newTarget = findHoverTarget(currentItem, dragOffsetX, dragOffsetY)
                                if (newTarget != hoveredTargetAppId && newTarget != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                hoveredTargetAppId = newTarget
                            }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .offset(x = baseOffsetX, y = baseOffsetY)
                        .size(width = itemWidth, height = itemHeight)
                        .zIndex(if (isDraggingThis) 100f else if (isHoveredDrop) 10f else 1f)
                        .graphicsLayer {
                            if (isDraggingThis) {
                                translationX = dragOffsetX
                                translationY = dragOffsetY
                                scaleX = 1.07f
                                scaleY = 1.07f
                                shadowElevation = 24f
                                alpha = 0.96f
                            } else if (isHoveredDrop) {
                                scaleX = 0.94f
                                scaleY = 0.94f
                                alpha = 0.85f
                            } else if (isReorderMode) {
                                val dir = if (item.originalIndex % 2 == 0) 1f else -1f
                                rotationZ = jiggleAngle * dir
                            }
                        }
                        .then(dragModifier)
                ) {
                    VibrantBentoCard(
                        app = item.app,
                        theme = theme,
                        isDarkTheme = isDarkTheme,
                        isReorderMode = isReorderMode,
                        isDropTarget = isHoveredDrop,
                        onClick = { onAppClick(item.app) },
                        onOpenMenu = { onOpenAppMenu(item.app) }
                    )
                }
            }

            if (addSlot != null) {
                val slotWidth = colWidth
                val slotHeight = rowHeight
                val baseOffsetX = (colWidth + spacing) * addSlot.col
                val baseOffsetY = (rowHeight + spacing) * addSlot.row

                Box(
                    modifier = Modifier
                        .offset(x = baseOffsetX, y = baseOffsetY)
                        .size(width = slotWidth, height = slotHeight)
                ) {
                    VibrantAddSlotCard(
                        onClick = onAddSlotClick,
                        cardSurfaceBg = cardSurfaceBg,
                        borderColor = borderColor,
                        textSecondary = textSecondary,
                        accentColor = accentColor
                    )
                }
            }
        }
    }
}
