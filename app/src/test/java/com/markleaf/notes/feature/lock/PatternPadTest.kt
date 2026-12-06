package com.markleaf.notes.feature.lock

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which dots a stroke on the 3x4 pattern pad passes over (#643). */
class PatternPadTest {

    // 300x400: cells of 100, dot centres at 50, 150, 250 across and 50..350 down,
    // a reach of 32 around each.
    private val size = Size(300f, 400f)

    @Test
    fun aTouchOnADotIsThatDot() {
        assertEquals(listOf(4), dotsAlong(Offset(150f, 150f), Offset(150f, 150f), size))
    }

    @Test
    fun aTouchBetweenDotsIsNone() {
        assertEquals(emptyList<Int>(), dotsAlong(Offset(100f, 100f), Offset(100f, 100f), size))
    }

    @Test
    fun aFastStrokeKeepsTheDotItCrossedBetweenTwoEvents() {
        // Neither end is near dot 1 at (150, 50), but the stroke runs through it.
        assertEquals(listOf(1), dotsAlong(Offset(100f, 50f), Offset(200f, 50f), size))
    }

    @Test
    fun dotsComeInTheOrderTheStrokeReachesThem() {
        assertEquals(listOf(0, 1, 2), dotsAlong(Offset(40f, 50f), Offset(260f, 50f), size))
        assertEquals(listOf(2, 1, 0), dotsAlong(Offset(260f, 50f), Offset(40f, 50f), size))
    }
}
