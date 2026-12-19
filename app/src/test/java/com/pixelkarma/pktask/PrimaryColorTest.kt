package com.pixelkarma.pktask

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test

class PrimaryColorTest {
    @Test fun olderBoardsUseMint() {
        assertEquals(PrimaryColor.Mint, Board.decode("""{"entries":[]}""").primaryColor)
    }

    @Test fun colorsPersistAcrossCategoryChangesAndReload() {
        for (color in PrimaryColor.entries) {
            val board = Board(primaryColor = color).addCategory("Home").add(Entry("Laundry"))
            assertEquals(board, Board.decode(board.encode()))
        }
    }

    @Test fun primaryTextRemainsReadableInBothModes() {
        for (color in PrimaryColor.entries) for (night in listOf(false, true)) {
            val scheme = color.scheme(night)
            fun checkContrast(a: Color, b: Color) {
                val x = a.luminance()
                val y = b.luminance()
                val contrast = (maxOf(x, y) + .05f) / (minOf(x, y) + .05f)
                assertTrue("$color night=$night contrast=$contrast", contrast >= 4.5f)
            }
            checkContrast(scheme.primary, scheme.onPrimary)
            checkContrast(scheme.primary, scheme.surface)
            checkContrast(scheme.primary, scheme.background)
        }
    }
}
