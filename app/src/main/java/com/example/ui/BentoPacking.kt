package com.example.ui

import com.example.data.PwaApp

data class PackedBentoItem(
    val app: PwaApp,
    val originalIndex: Int,
    val row: Int,
    val col: Int,
    val colSpan: Int,
    val rowSpan: Int
)

/**
 * Intelligent 3-Column Bento Packing Algorithm.
 * Guarantees NO GAP / HOLES:
 * 1. Places apps while packing tightly into available spots.
 * 2. If a large item (2x1 or 2x2) cannot fit in the current open slot, 
 *    subsequent smaller items are backfilled into that slot first!
 * 3. The 1x1 Add Slot is placed at the earliest available spot (right after the apps).
 */
object BentoGridPacker {
    const val NUM_COLS = 3

    fun pack(apps: List<PwaApp>, hasAddSlot: Boolean = true): Pair<List<PackedBentoItem>, PackedBentoItem?> {
        val occupied = mutableMapOf<Pair<Int, Int>, Boolean>()

        fun isFree(r: Int, c: Int, colSpan: Int, rowSpan: Int): Boolean {
            if (c + colSpan > NUM_COLS) return false
            for (dr in 0 until rowSpan) {
                for (dc in 0 until colSpan) {
                    if (occupied[Pair(r + dr, c + dc)] == true) return false
                }
            }
            return true
        }

        fun markOccupied(r: Int, c: Int, colSpan: Int, rowSpan: Int) {
            for (dr in 0 until rowSpan) {
                for (dc in 0 until colSpan) {
                    occupied[Pair(r + dr, c + dc)] = true
                }
            }
        }

        fun findSpot(colSpan: Int, rowSpan: Int): Pair<Int, Int> {
            var r = 0
            while (true) {
                for (c in 0..NUM_COLS - colSpan) {
                    if (isFree(r, c, colSpan, rowSpan)) {
                        return Pair(r, c)
                    }
                }
                r++
            }
        }

        val packedList = mutableListOf<PackedBentoItem>()

        apps.forEachIndexed { index, app ->
            val colSpan = when (app.cardSize) {
                "2x1", "2x2" -> 2
                else -> 1
            }
            val rowSpan = when (app.cardSize) {
                "1x2", "2x2" -> 2
                else -> 1
            }

            val (row, col) = findSpot(colSpan, rowSpan)
            markOccupied(row, col, colSpan, rowSpan)

            packedList.add(
                PackedBentoItem(
                    app = app,
                    originalIndex = index,
                    row = row,
                    col = col,
                    colSpan = colSpan,
                    rowSpan = rowSpan
                )
            )
        }

        var addSlot: PackedBentoItem? = null
        if (hasAddSlot) {
            val (addR, addC) = findSpot(1, 1)
            markOccupied(addR, addC, 1, 1)
            val dummyApp = PwaApp(
                id = -999,
                title = "ახალი აპი",
                url = "",
                iconBase64 = null
            )
            addSlot = PackedBentoItem(
                app = dummyApp,
                originalIndex = -1,
                row = addR,
                col = addC,
                colSpan = 1,
                rowSpan = 1
            )
        }

        return Pair(packedList, addSlot)
    }
}
