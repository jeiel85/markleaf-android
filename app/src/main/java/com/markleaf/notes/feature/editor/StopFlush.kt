package com.markleaf.notes.feature.editor

/**
 * The text an editor handed to [EditorPendingSaves] when the app stopped.
 *
 * That save runs off the main thread, so it cannot move the editor's own record
 * of what the database holds. This keeps the text until the row comes back with
 * it. Main thread only.
 */
internal class StopFlush {
    private var awaitedInRow: String? = null
    private var savedSinceStart: String? = null

    fun onFlushed(text: String) {
        awaitedInRow = text
        savedSinceStart = text
    }

    /** The app is back in front; the text can change again from here. */
    fun onStarted() {
        savedSinceStart = null
    }

    /** True when closing the editor would only queue the same save again. */
    fun alreadySaves(text: String): Boolean = savedSinceStart == text

    /**
     * True when a row holding [rowText] is that save arriving, not a version
     * from the sync folder. True once per flush.
     */
    fun isOwnWrite(rowText: String): Boolean {
        if (awaitedInRow != rowText) return false
        awaitedInRow = null
        return true
    }
}
