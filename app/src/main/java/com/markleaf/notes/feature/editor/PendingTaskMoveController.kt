package com.markleaf.notes.feature.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.markleaf.notes.core.markdown.CheckedItemOrder
import com.markleaf.notes.core.markdown.CompletedTasksConfig
import com.markleaf.notes.core.markdown.CompletedTasksFrontmatter
import com.markleaf.notes.core.markdown.CompletedTasksMode
import com.markleaf.notes.core.markdown.MarkdownEditActions
import com.markleaf.notes.core.markdown.PreviewTaskToggle
import com.markleaf.notes.core.markdown.TaskReorganizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Coordinates Preview checkbox taps with the ~1 s cancellation window, FIFO
 * queue, automatic flush, and single-Undo commit contract for completed tasks.
 *
 * - Checking a movable top-level task outside a `Completed` section enters the
 *   cancellation window without touching the note text; tapping the same line
 *   again before [delayMillis] cancels it cleanly.
 * - When the timer fires (or [flushAll] runs on navigation/mode-switch/stop),
 *   pending entries commit in FIFO order against the live text, remapping any
 *   later queued line indices whenever a `MODIFY_FILE` move shifts lines.
 * - Unchecking, non-movable tasks (subtasks, ordered lists, blockquotes, etc.),
 *   or disabled feature runs immediately in a single [commitText] call.
 * - If `syncParentTasks` checks a movable top-level parent when its last
 *   subtask is ticked, that parent is evaluated by [TaskReorganizer] instead
 *   of [CheckedItemOrder.moveToListEnd].
 */
internal class PendingTaskMoveController(
    private val scope: CoroutineScope,
    private val delayMillis: Long = DEFAULT_DELAY_MILLIS,
    private val readMarkdown: () -> String,
    private val readConfig: () -> CompletedTasksConfig,
    private val readSyncParentTasks: () -> Boolean,
    private val readMoveCheckedToBottom: () -> Boolean,
    private val commitText: (String) -> Unit,
    private val onTaskMoved: (targetSectionHeading: String) -> Unit = {}
) {
    private data class PendingEntry(
        val id: Long,
        var sourceLine: Int,
        var expectedLineText: String,
        var job: Job? = null
    )

    private data class ToggleOutcome(
        val text: String,
        val movedToSection: String?,
        val oldRange: IntRange?,
        val newRange: IntRange?
    )

    private val queue = ArrayDeque<PendingEntry>()
    private var nextId: Long = 1L

    /** 0-based source lines currently inside the ~1 s cancellation window. */
    var pendingLines: Set<Int> by mutableStateOf(emptySet())
        private set

    val hasPending: Boolean
        get() = queue.isNotEmpty()

    /** Handles a checkbox tap on 0-based [sourceLine] from Preview. */
    fun onToggleTask(sourceLine: Int) {
        val existingIdx = queue.indexOfFirst { it.sourceLine == sourceLine }
        if (existingIdx >= 0) {
            val removed = queue.removeAt(existingIdx)
            removed.job?.cancel()
            syncPendingLines()
            return
        }

        val markdown = readMarkdown()
        val effective = CompletedTasksFrontmatter.resolveEffectiveConfig(markdown, readConfig())
        if (shouldDelayTask(markdown, sourceLine, effective)) {
            val rawLine = markdown.split('\n').getOrNull(sourceLine)?.trimEnd('\r') ?: return
            val id = nextId++
            val entry = PendingEntry(
                id = id,
                sourceLine = sourceLine,
                expectedLineText = rawLine
            )
            queue.addLast(entry)
            syncPendingLines()
            entry.job = scope.launch {
                delay(delayMillis)
                commitPendingById(id)
            }
            return
        }

        applyImmediateToggle(markdown, sourceLine, effective)
    }

    /**
     * Immediately commits every queued task in FIFO order and cancels all
     * pending timers. Returns `true` when at least one entry changed the text.
     */
    fun flushAll(): Boolean {
        if (queue.isEmpty()) return false
        var changed = false
        while (queue.isNotEmpty()) {
            val head = queue.removeFirst()
            head.job?.cancel()
            if (applyQueuedEntry(head)) {
                changed = true
            }
        }
        syncPendingLines()
        return changed
    }

    /** Cancels all queued moves without modifying the note text. */
    fun cancelAll() {
        if (queue.isEmpty()) return
        while (queue.isNotEmpty()) {
            queue.removeFirst().job?.cancel()
        }
        syncPendingLines()
    }

    private fun shouldDelayTask(
        markdown: String,
        sourceLine: Int,
        effective: CompletedTasksConfig
    ): Boolean {
        if (!effective.enabled || sourceLine < 0 || markdown.isEmpty()) return false
        val analysis = TaskReorganizer.analyzeDocument(markdown, effective) ?: return false
        val task = analysis.tasks.firstOrNull { it.startLine == sourceLine }
        if (task != null) {
            if (task.isChecked || task.inCompletedSection) return false
            if (effective.mode == CompletedTasksMode.PREVIEW_ONLY) return true

            // In MODIFY_FILE, skip the 1 s delay when a structural guard (such as
            // title preservation under FIRST_HEADING) prevents moving the task.
            val toggled = MarkdownEditActions.toggleTaskAtLine(markdown, sourceLine) ?: return false
            return TaskReorganizer.reorganizeAfterToggle(toggled, sourceLine, effective).moved
        }

        if (!readSyncParentTasks()) return false
        val toggled = MarkdownEditActions.toggleTaskAtLine(markdown, sourceLine) ?: return false
        val synced = PreviewTaskToggle.syncParents(toggled, sourceLine)
        val topParentLine = synced.changedLines.lastOrNull { parentLine ->
            val parent = analysis.tasks.firstOrNull { it.startLine == parentLine }
            parent != null && !parent.isChecked && !parent.inCompletedSection
        } ?: return false
        if (effective.mode == CompletedTasksMode.PREVIEW_ONLY) return true
        return TaskReorganizer.reorganizeAfterToggle(synced.text, topParentLine, effective).moved
    }

    private fun commitPendingById(entryId: Long) {
        val targetIdx = queue.indexOfFirst { it.id == entryId }
        if (targetIdx < 0) return
        repeat(targetIdx + 1) {
            val head = queue.removeFirst()
            if (head.id != entryId) {
                head.job?.cancel()
            }
            applyQueuedEntry(head)
        }
        syncPendingLines()
    }

    private fun applyQueuedEntry(entry: PendingEntry): Boolean {
        val oldMarkdown = readMarkdown()
        val currentLine = oldMarkdown.split('\n').getOrNull(entry.sourceLine)?.trimEnd('\r')
        if (currentLine != entry.expectedLineText) {
            return false
        }
        val effective = CompletedTasksFrontmatter.resolveEffectiveConfig(oldMarkdown, readConfig())
        val outcome = computeToggleOutcome(oldMarkdown, entry.sourceLine, effective) ?: return false
        if (outcome.text == oldMarkdown) return false

        remapQueue(oldMarkdown, outcome.text, outcome.oldRange, outcome.newRange)
        commitText(outcome.text)
        outcome.movedToSection?.let(onTaskMoved)
        return true
    }

    private fun applyImmediateToggle(
        oldMarkdown: String,
        sourceLine: Int,
        effective: CompletedTasksConfig
    ) {
        val outcome = computeToggleOutcome(oldMarkdown, sourceLine, effective) ?: return
        if (outcome.text == oldMarkdown) return

        if (queue.isNotEmpty()) {
            remapQueue(oldMarkdown, outcome.text, outcome.oldRange, outcome.newRange)
            syncPendingLines()
        }
        commitText(outcome.text)
        outcome.movedToSection?.let(onTaskMoved)
    }

    private fun computeToggleOutcome(
        oldMarkdown: String,
        sourceLine: Int,
        effective: CompletedTasksConfig
    ): ToggleOutcome? {
        val syncParents = readSyncParentTasks()
        val moveCheckedToBottom = readMoveCheckedToBottom()

        if (!effective.enabled) {
            val toggled = PreviewTaskToggle.toggle(
                markdown = oldMarkdown,
                lineIndex = sourceLine,
                syncParentTasks = syncParents,
                moveCheckedToBottom = moveCheckedToBottom
            ) ?: return null
            return ToggleOutcome(
                text = toggled,
                movedToSection = null,
                oldRange = null,
                newRange = null
            )
        }

        val toggled = MarkdownEditActions.toggleTaskAtLine(oldMarkdown, sourceLine) ?: return null
        val synced = if (syncParents) {
            PreviewTaskToggle.syncParents(toggled, sourceLine)
        } else {
            PreviewTaskToggle.Synced(toggled, emptyList())
        }

        val postAnalysis = TaskReorganizer.analyzeDocument(synced.text, effective)
        val handledByCompletedTasks = HashSet<Int>()
        if (postAnalysis != null) {
            if (postAnalysis.tasks.any { it.startLine == sourceLine }) {
                handledByCompletedTasks += sourceLine
            }
            for (parentLine in synced.changedLines) {
                if (postAnalysis.tasks.any { it.startLine == parentLine }) {
                    handledByCompletedTasks += parentLine
                }
            }
        }

        var text = synced.text
        if (moveCheckedToBottom) {
            if (sourceLine !in handledByCompletedTasks) {
                text = CheckedItemOrder.moveToListEnd(text, sourceLine)?.text ?: text
            }
            for (parentLine in synced.changedLines) {
                if (parentLine !in handledByCompletedTasks) {
                    text = CheckedItemOrder.moveToListEnd(text, parentLine)?.text ?: text
                }
            }
        }

        val reorganizeLine = when {
            sourceLine in handledByCompletedTasks -> sourceLine
            else -> synced.changedLines.lastOrNull { it in handledByCompletedTasks }
        }
        if (reorganizeLine == null) {
            return ToggleOutcome(
                text = text,
                movedToSection = null,
                oldRange = null,
                newRange = null
            )
        }

        val currentAnalysis = if (text == synced.text) {
            postAnalysis
        } else {
            TaskReorganizer.analyzeDocument(text, effective)
        }
        val currentTask = currentAnalysis?.tasks?.firstOrNull { it.startLine == reorganizeLine }
        val oldRange = currentTask?.let { it.startLine..it.endLine }

        return when (effective.mode) {
            CompletedTasksMode.MODIFY_FILE -> {
                val reorganized = TaskReorganizer.reorganizeAfterToggle(text, reorganizeLine, effective)
                val movedIntoCompleted = reorganized.moved &&
                    currentTask != null &&
                    currentTask.isChecked &&
                    !currentTask.inCompletedSection
                val newRange = if (reorganized.moved && oldRange != null && reorganized.newLineIndex != null) {
                    reorganized.newLineIndex..(reorganized.newLineIndex + (oldRange.last - oldRange.first))
                } else {
                    oldRange
                }
                ToggleOutcome(
                    text = reorganized.markdown,
                    movedToSection = if (movedIntoCompleted) reorganized.targetSectionHeading else null,
                    oldRange = oldRange,
                    newRange = newRange
                )
            }

            CompletedTasksMode.PREVIEW_ONLY -> {
                val movedToSection = if (
                    currentAnalysis != null &&
                    currentTask != null &&
                    currentTask.isChecked &&
                    !currentTask.inCompletedSection
                ) {
                    when (val dest = TaskReorganizer.resolveDestination(currentAnalysis, currentTask, effective)) {
                        is TaskReorganizer.Destination.ExistingHeading -> dest.heading.rawTitle
                        is TaskReorganizer.Destination.NewHeading -> dest.title
                    }
                } else {
                    null
                }
                ToggleOutcome(
                    text = text,
                    movedToSection = movedToSection,
                    oldRange = oldRange,
                    newRange = oldRange
                )
            }
        }
    }

    /**
     * Updates queued [PendingEntry.sourceLine] indices after [oldMarkdown]
     * changed to [newMarkdown]: by offset inside the moved task block, and by
     * matching each queued line's ordinal occurrence outside it.
     */
    private fun remapQueue(
        oldMarkdown: String,
        newMarkdown: String,
        oldMovedRange: IntRange?,
        newMovedRange: IntRange?
    ) {
        if (queue.isEmpty()) return
        val oldLines = oldMarkdown.split('\n').map { it.trimEnd('\r') }
        val newLines = newMarkdown.split('\n').map { it.trimEnd('\r') }

        val iterator = queue.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val oldIdx = entry.sourceLine
            if (oldIdx !in oldLines.indices) {
                entry.job?.cancel()
                iterator.remove()
                continue
            }
            if (oldMovedRange != null && oldIdx in oldMovedRange) {
                // A sub-task tapped while its parent was pending moves with the
                // parent's block, at the same offset in it. The block may have
                // lost its indent on the way, so the text is compared without
                // it. A line that changed otherwise (the parent's own box) has
                // been dealt with, and its tap is dropped.
                val target = newMovedRange?.let { it.first + (oldIdx - oldMovedRange.first) }
                val moved = target?.let { newLines.getOrNull(it) }
                if (target != null && moved != null && moved.trimStart() == entry.expectedLineText.trimStart()) {
                    entry.sourceLine = target
                    entry.expectedLineText = moved
                } else {
                    entry.job?.cancel()
                    iterator.remove()
                }
                continue
            }
            val targetText = oldLines[oldIdx]
            if (targetText != entry.expectedLineText) {
                entry.job?.cancel()
                iterator.remove()
                continue
            }
            var occurrence = 0
            for (i in 0 until oldIdx) {
                if (oldMovedRange != null && i in oldMovedRange) continue
                if (oldLines[i] == targetText) occurrence++
            }

            var seen = 0
            var found = -1
            for (i in newLines.indices) {
                if (newMovedRange != null && i in newMovedRange) continue
                if (newLines[i] == targetText) {
                    if (seen == occurrence) {
                        found = i
                        break
                    }
                    seen++
                }
            }
            if (found >= 0) {
                entry.sourceLine = found
            } else {
                entry.job?.cancel()
                iterator.remove()
            }
        }
    }

    private fun syncPendingLines() {
        pendingLines = queue.mapTo(LinkedHashSet(queue.size)) { it.sourceLine }
    }

    companion object {
        const val DEFAULT_DELAY_MILLIS: Long = 1_000L
    }
}
