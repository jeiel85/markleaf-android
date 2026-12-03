package com.markleaf.notes.core.security

/**
 * How the "Locked notes" passcode is entered (#643). A pattern is not a second
 * secret: it is another way of typing the one passcode, so it goes through the
 * same [PasscodeHasher] digest and the same [PasscodeBackoff] attempt limit, and
 * only this kind travels alongside them.
 */
enum class LockPasscodeKind { PASSWORD, PATTERN }

/**
 * The unlock pattern grid: three columns by four rows, twelve dots (#643). Dots
 * are numbered row by row from the top-left, 0 to 11.
 */
object LockPattern {
    const val COLUMNS = 3
    const val ROWS = 4
    const val DOT_COUNT = COLUMNS * ROWS
    const val MIN_DOTS = 4

    /** True when [dots] is a pattern that can be saved: at least [MIN_DOTS]
     *  dots, each on the grid and used once. */
    fun isValid(dots: List<Int>): Boolean =
        dots.size >= MIN_DOTS &&
            dots.all { it in 0 until DOT_COUNT } &&
            dots.toSet().size == dots.size

    /**
     * The passcode string a pattern stands for, hashed like a typed passcode.
     * The dots in the order drawn, joined with `-`, so `0-1-2-5` and `0-1-5-2`
     * differ and no two patterns share a string.
     */
    fun encode(dots: List<Int>): String = dots.joinToString("-")
}
