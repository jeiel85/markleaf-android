package com.markleaf.notes.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LockPatternTest {

    @Test
    fun aPatternNeedsAtLeastFourDots() {
        assertFalse(LockPattern.isValid(listOf(0, 1, 2)))
        assertTrue(LockPattern.isValid(listOf(0, 1, 2, 5)))
    }

    @Test
    fun everyDotOfTheTwelveIsUsableButNoneOffTheGrid() {
        assertTrue(LockPattern.isValid(listOf(0, 4, 8, 11)))
        assertFalse(LockPattern.isValid(listOf(0, 1, 2, 12)))
        assertFalse(LockPattern.isValid(listOf(-1, 0, 1, 2)))
    }

    @Test
    fun aDotCanBeUsedOnlyOnce() {
        assertFalse(LockPattern.isValid(listOf(0, 1, 2, 1)))
    }

    @Test
    fun theOrderOfTheDotsIsPartOfThePattern() {
        assertEquals("0-1-2-5", LockPattern.encode(listOf(0, 1, 2, 5)))
        assertNotEquals(LockPattern.encode(listOf(0, 1, 2, 5)), LockPattern.encode(listOf(0, 1, 5, 2)))
    }

    @Test
    fun twoDigitDotsDoNotRunTogether() {
        // Without a separator 1,10 and 11,0 would both read "110".
        assertNotEquals(LockPattern.encode(listOf(1, 10, 2, 3)), LockPattern.encode(listOf(11, 0, 2, 3)))
    }
}
