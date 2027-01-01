package com.markleaf.notes.core.markdown.preview

import com.markleaf.notes.core.markdown.CommonMarkPreviewAdapter
import com.markleaf.notes.core.markdown.CompletedTasksConfig
import com.markleaf.notes.core.markdown.CompletedTasksFrontmatter
import com.markleaf.notes.core.markdown.CompletedTasksGrouping
import com.markleaf.notes.core.markdown.CompletedTasksInsertOrder
import com.markleaf.notes.core.markdown.CompletedTasksMode
import com.markleaf.notes.core.markdown.PreviewLine
import com.markleaf.notes.core.markdown.PreviewLineType
import com.markleaf.notes.core.markdown.TaskReorganizer

/**
 * Pure transformation over parsed [PreviewLine] rows for completed-tasks
 * grouping in Preview.
 *
 * - In [CompletedTasksMode.PREVIEW_ONLY], movable checked top-level tasks (and
 *   their nested descendant rows) are visually grouped under their matching
 *   existing `Completed` heading or a synthetic virtual `Completed` block,
 *   preserving every checkbox's real [PreviewLine.sourceLine] and
 *   [PreviewLine.startLine] without modifying the underlying Markdown.
 * - In both [CompletedTasksMode.PREVIEW_ONLY] and [CompletedTasksMode.MODIFY_FILE]
 *   (whenever the effective config is enabled), `Completed` sections with at
 *   least one top-level task are wrapped as [PreviewLineType.COLLAPSIBLE_SUMMARY]
 *   rows carrying a unique [PreviewLine.collapsibleId] and visual
 *   [PreviewLine.completedTaskCount]. All `Completed` headers are marked with
 *   [PreviewLine.isCompletedSection] so they stay excluded from the TOC.
 */
object PreviewCompletedTasksTransformer {

    private data class AnchoredRow(
        val line: PreviewLine,
        val anchorLine: Int?
    )

    private data class VirtualSectionKey(
        val insertBeforeLine: Int,
        val level: Int,
        val title: String,
        val parentSectionHeadingIndex: Int?
    )

    fun transform(
        markdown: String,
        parsedLines: List<PreviewLine>,
        config: CompletedTasksConfig
    ): List<PreviewLine> {
        val effective = CompletedTasksFrontmatter.resolveEffectiveConfig(markdown, config)
        if (!effective.enabled || parsedLines.isEmpty() || markdown.isEmpty()) {
            return parsedLines
        }
        val analysis = TaskReorganizer.analyzeDocument(markdown, effective) ?: return parsedLines

        val headingKeys = buildNonCompletedHeadingKeys(analysis.headings)
        val usedCollapsibleIds = parsedLines.mapNotNullTo(HashSet()) { it.collapsibleId }
        val completedCountByOwner = HashMap<String, Int>()
        val rows: MutableList<AnchoredRow>

        if (effective.mode == CompletedTasksMode.PREVIEW_ONLY) {
            val removedIndices = HashSet<Int>()
            val addToExisting = LinkedHashMap<Int, MutableList<List<PreviewLine>>>()
            val virtualSections = LinkedHashMap<VirtualSectionKey, MutableList<List<PreviewLine>>>()

            for (task in analysis.tasks) {
                if (!task.isChecked || task.inCompletedSection) continue
                val rowIdx = findTaskRowIndex(parsedLines, task.startLine) ?: continue
                // Never rip a task out of an enclosing `<details>` block.
                if (parsedLines[rowIdx].collapsibleIds.isNotEmpty()) continue

                val endRowIdx = findTaskSubtreeEnd(
                    lines = parsedLines,
                    startIdx = rowIdx,
                    taskStartLine = task.startLine,
                    taskEndLine = task.endLine
                )
                val slice = extractTaskSlice(parsedLines, rowIdx, endRowIdx)
                for (i in rowIdx..endRowIdx) {
                    removedIndices += i
                }

                when (val dest = TaskReorganizer.resolveDestination(analysis, task, effective)) {
                    is TaskReorganizer.Destination.ExistingHeading -> {
                        addToExisting.getOrPut(dest.heading.index) { mutableListOf() }.add(slice)
                    }

                    is TaskReorganizer.Destination.NewHeading -> {
                        val key = VirtualSectionKey(
                            insertBeforeLine = dest.insertBeforeLine,
                            level = dest.level,
                            title = dest.title,
                            parentSectionHeadingIndex = dest.parentSectionHeadingIndex
                        )
                        virtualSections.getOrPut(key) { mutableListOf() }.add(slice)
                    }
                }
            }

            rows = parsedLines.mapIndexedNotNullTo(mutableListOf()) { idx, line ->
                if (idx in removedIndices) {
                    null
                } else {
                    AnchoredRow(line = line, anchorLine = line.startLine ?: line.sourceLine)
                }
            }

            // Insert moved slices into existing Completed headings in reverse
            // heading order so earlier indices never shift.
            for (heading in analysis.headings.asReversed()) {
                val slices = addToExisting[heading.index] ?: continue
                val hRowIdx = rows.indexOfFirst {
                    it.line.type.isHeading() && it.line.sourceLine == heading.startLine
                }
                if (hRowIdx < 0) continue

                val directEndSourceLine = directContentEndLine(analysis, heading.index)
                val directEndRowIdx = findInsertionIndex(rows, directEndSourceLine, fromIndex = hRowIdx + 1)
                val insertAt = when (effective.insertOrder) {
                    CompletedTasksInsertOrder.END -> directEndRowIdx
                    CompletedTasksInsertOrder.BEGINNING -> {
                        val firstTaskInSection = ((hRowIdx + 1) until directEndRowIdx).firstOrNull { idx ->
                            val row = rows[idx].line
                            row.type.isCheckbox() && row.depth == 0
                        }
                        firstTaskInSection ?: (hRowIdx + 1)
                    }
                }

                val anchoredSlices = slices.flatten().map { line ->
                    AnchoredRow(line = line, anchorLine = heading.endLine)
                }
                rows.addAll(insertAt, anchoredSlices)
            }

            // Insert synthetic virtual Completed sections in descending
            // insertBeforeLine order so earlier anchors never shift.
            val sortedVirtual = virtualSections.entries.sortedByDescending { it.key.insertBeforeLine }
            for ((key, slices) in sortedVirtual) {
                val insertAt = findInsertionIndex(rows, key.insertBeforeLine, fromIndex = 0)
                val ownerKey = if (effective.grouping == CompletedTasksGrouping.SINGLE_BLOCK) {
                    "single_block"
                } else {
                    key.parentSectionHeadingIndex?.let { headingKeys[it] } ?: "preamble"
                }
                val occurrence = completedCountByOwner[ownerKey] ?: 0
                completedCountByOwner[ownerKey] = occurrence + 1
                val sectionId = stableCompletedCollapsibleId("$ownerKey\u001E$occurrence", usedCollapsibleIds)
                val bodyLines = slices.flatten()
                val taskCount = countTopLevelTasks(bodyLines)
                val header = PreviewLine(
                    text = key.title,
                    type = PreviewLineType.COLLAPSIBLE_SUMMARY,
                    extra = if (effective.collapseInPreview) null else CommonMarkPreviewAdapter.OPEN_MARKER,
                    collapsibleId = sectionId,
                    completedTaskCount = taskCount,
                    isCompletedSection = true
                )
                val block = ArrayList<AnchoredRow>(bodyLines.size + 1)
                block += AnchoredRow(line = header, anchorLine = key.insertBeforeLine)
                for (bodyLine in bodyLines) {
                    block += AnchoredRow(
                        line = bodyLine.copy(collapsibleIds = listOf(sectionId) + bodyLine.collapsibleIds),
                        anchorLine = key.insertBeforeLine
                    )
                }
                rows.addAll(insertAt, block)
            }
        } else {
            rows = parsedLines.mapTo(mutableListOf()) { line ->
                AnchoredRow(line = line, anchorLine = line.startLine ?: line.sourceLine)
            }
        }

        // Wrap existing top-level Completed headings (not already enclosed in
        // an outer Completed heading) as collapsible sections with counts.
        for (heading in analysis.headings) {
            if (!heading.isCompleted) continue
            if (isEnclosedByCompletedHeading(analysis.headings, heading.index)) continue

            val hRowIdx = rows.indexOfFirst {
                it.line.type.isHeading() && it.line.sourceLine == heading.startLine
            }
            if (hRowIdx < 0) continue

            val ownerIdx = (heading.index - 1 downTo 0).firstOrNull {
                analysis.headings[it].level <= heading.level && !analysis.headings[it].isCompleted
            }
            val ownerKey = ownerIdx?.let { headingKeys[it] } ?: "preamble"
            val occurrence = completedCountByOwner[ownerKey] ?: 0
            completedCountByOwner[ownerKey] = occurrence + 1

            val sectionEndSourceLine = sectionEndLine(analysis, heading.index)
            val sectionEndRowIdx = findInsertionIndex(rows, sectionEndSourceLine, fromIndex = hRowIdx + 1)
            val bodyLines = ((hRowIdx + 1) until sectionEndRowIdx).map { rows[it].line }
            val taskCount = countTopLevelTasks(bodyLines)

            if (taskCount > 0) {
                val sectionId = stableCompletedCollapsibleId("$ownerKey\u001E$occurrence", usedCollapsibleIds)
                val headingRow = rows[hRowIdx].line
                rows[hRowIdx] = rows[hRowIdx].copy(
                    line = headingRow.copy(
                        type = PreviewLineType.COLLAPSIBLE_SUMMARY,
                        extra = if (effective.collapseInPreview) null else CommonMarkPreviewAdapter.OPEN_MARKER,
                        collapsibleId = sectionId,
                        completedTaskCount = taskCount,
                        isCompletedSection = true
                    )
                )
                for (i in (hRowIdx + 1) until sectionEndRowIdx) {
                    val existing = rows[i].line
                    rows[i] = rows[i].copy(
                        line = existing.copy(collapsibleIds = listOf(sectionId) + existing.collapsibleIds)
                    )
                }
            } else {
                rows[hRowIdx] = rows[hRowIdx].copy(
                    line = rows[hRowIdx].line.copy(isCompletedSection = true)
                )
            }
        }

        return rows.map { it.line }
    }

    private fun findTaskRowIndex(lines: List<PreviewLine>, sourceLine: Int): Int? {
        val idx = lines.indexOfFirst { row ->
            row.sourceLine == sourceLine && row.type.isCheckbox()
        }
        return idx.takeIf { it >= 0 }
    }

    private fun findTaskSubtreeEnd(
        lines: List<PreviewLine>,
        startIdx: Int,
        taskStartLine: Int,
        taskEndLine: Int
    ): Int {
        val baseDepth = lines[startIdx].depth
        var end = startIdx
        while (end + 1 < lines.size) {
            val next = lines[end + 1]
            val nextLine = next.sourceLine ?: next.startLine
            val belongsToTask = if (nextLine != null) {
                nextLine in taskStartLine..taskEndLine
            } else {
                next.depth > baseDepth
            }
            if (!belongsToTask) break
            end++
        }
        return end
    }

    private fun extractTaskSlice(
        lines: List<PreviewLine>,
        startIdx: Int,
        endIdx: Int
    ): List<PreviewLine> {
        val slice = ArrayList<PreviewLine>(endIdx - startIdx + 1)
        for (i in startIdx..endIdx) {
            val row = lines[i]
            slice += if (i == startIdx && row.blankLinesAbove > 0) {
                row.copy(blankLinesAbove = 0)
            } else {
                row
            }
        }
        return slice
    }

    private fun findInsertionIndex(
        rows: List<AnchoredRow>,
        targetSourceLine: Int,
        fromIndex: Int
    ): Int {
        for (i in fromIndex until rows.size) {
            val row = rows[i]
            if (row.line.type == PreviewLineType.FRONTMATTER) continue
            val anchor = row.anchorLine ?: continue
            if (anchor >= targetSourceLine) return i
        }
        return rows.size
    }

    private fun directContentEndLine(
        analysis: TaskReorganizer.DocumentAnalysis,
        headingIndex: Int
    ): Int = if (headingIndex + 1 < analysis.headings.size) {
        analysis.headings[headingIndex + 1].startLine
    } else {
        analysis.trailingFootnoteStartLine ?: analysis.totalLines
    }

    private fun sectionEndLine(
        analysis: TaskReorganizer.DocumentAnalysis,
        headingIndex: Int
    ): Int {
        val level = analysis.headings[headingIndex].level
        val nextPeerOrHigher = ((headingIndex + 1) until analysis.headings.size)
            .firstOrNull { analysis.headings[it].level <= level }
        return if (nextPeerOrHigher != null) {
            analysis.headings[nextPeerOrHigher].startLine
        } else {
            analysis.trailingFootnoteStartLine ?: analysis.totalLines
        }
    }

    private fun isEnclosedByCompletedHeading(
        headings: List<TaskReorganizer.HeadingInfo>,
        headingIndex: Int
    ): Boolean {
        var currentLevel = headings[headingIndex].level
        for (i in (headingIndex - 1) downTo 0) {
            val candidate = headings[i]
            if (candidate.level < currentLevel) {
                if (candidate.isCompleted) return true
                currentLevel = candidate.level
            }
        }
        return false
    }

    private fun countTopLevelTasks(lines: List<PreviewLine>): Int =
        lines.count { row ->
            row.type.isCheckbox() && row.depth == 0 && row.quoteDepth == 0 && row.callout == null
        }

    /**
     * Builds a stable identity key for every non-Completed heading in
     * [headings], ignoring `Completed` headings so creating or removing a
     * `Completed` section elsewhere in the note never shifts another section's
     * key. Duplicate heading paths are disambiguated by occurrence count.
     */
    private fun buildNonCompletedHeadingKeys(
        headings: List<TaskReorganizer.HeadingInfo>
    ): Map<Int, String> {
        val stack = ArrayDeque<TaskReorganizer.HeadingInfo>()
        val pathCounts = HashMap<String, Int>()
        val keys = HashMap<Int, String>()
        for (heading in headings) {
            if (heading.isCompleted) continue
            while (stack.isNotEmpty() && stack.last().level >= heading.level) {
                stack.removeLast()
            }
            stack.addLast(heading)
            val path = stack.joinToString(separator = "\u001F") { "${it.level}:${it.rawTitle}" }
            val occurrence = pathCounts[path] ?: 0
            pathCounts[path] = occurrence + 1
            keys[heading.index] = "$path#$occurrence"
        }
        return keys
    }

    private fun stableCompletedCollapsibleId(key: String, usedIds: MutableSet<Int>): Int {
        // Negative IDs <= -2 stay strictly disjoint from `<details>` positional
        // IDs (0, 1, ...) and from the `-1` null-id fallback in PreviewFind /
        // visiblePreviewLineIndices.
        var candidate = -2 - (key.hashCode() and 0x3FFF_FFFF)
        while (!usedIds.add(candidate)) {
            candidate = if (candidate == Int.MIN_VALUE) -2 else candidate - 1
        }
        return candidate
    }

    private fun PreviewLineType.isHeading(): Boolean = when (this) {
        PreviewLineType.H1,
        PreviewLineType.H2,
        PreviewLineType.H3,
        PreviewLineType.H4,
        PreviewLineType.H5,
        PreviewLineType.H6 -> true

        else -> false
    }

    private fun PreviewLineType.isCheckbox(): Boolean =
        this == PreviewLineType.CHECKBOX_DONE || this == PreviewLineType.CHECKBOX_TODO
}
