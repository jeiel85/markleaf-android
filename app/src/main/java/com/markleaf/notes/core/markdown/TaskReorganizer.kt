package com.markleaf.notes.core.markdown

import com.markleaf.notes.core.text.NoteTitleSource
import com.markleaf.notes.core.text.TitleExtractor
import org.commonmark.ext.footnotes.FootnoteDefinition
import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.node.BulletList
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.ListItem
import org.commonmark.node.Node

/**
 * AST-backed engine that moves completed top-level checklist items to (and
 * unchecked items back out of) a `Completed` section in `MODIFY_FILE` mode,
 * and exposes structural analysis reused by Preview rendering.
 *
 * Uses [CommonMarkPreviewAdapter.parseBlocks] and block source spans rather
 * than line regexes, so code fences, block quotes, tables, ordered lists,
 * subtasks, and YAML frontmatter follow the preview's exact structure.
 */
object TaskReorganizer {

    /**
     * Outcome of attempting to reorganize a toggled task line.
     *
     * When [moved] is `false`, [markdown] is guaranteed byte-for-byte identical
     * to the input.
     */
    data class Result(
        val markdown: String,
        val moved: Boolean,
        val targetSectionHeading: String? = null,
        val newLineIndex: Int? = null
    )

    internal data class HeadingInfo(
        val index: Int,
        val level: Int,
        val startLine: Int,
        val endLine: Int,
        val rawTitle: String,
        val isCompleted: Boolean
    )

    internal data class MovableTaskInfo(
        val startLine: Int,
        val endLine: Int,
        val isChecked: Boolean,
        val sectionHeadingIndex: Int?,
        val inCompletedSection: Boolean,
        val completedHeadingIndex: Int?,
        val isSoleListItem: Boolean = false
    )

    internal data class DocumentAnalysis(
        val frontmatterRange: IntRange?,
        val titleLineIndex: Int,
        val headings: List<HeadingInfo>,
        val tasks: List<MovableTaskInfo>,
        val trailingFootnoteStartLine: Int?,
        val totalLines: Int,
        val htmlBlockRanges: List<IntRange> = emptyList()
    )

    internal sealed interface Destination {
        data class ExistingHeading(val heading: HeadingInfo) : Destination
        data class NewHeading(
            val insertBeforeLine: Int,
            val level: Int,
            val title: String,
            val parentSectionHeadingIndex: Int?
        ) : Destination
    }

    private data class RawLine(val text: String, val eol: String)

    private data class RawDocument(
        val lines: List<RawLine>,
        val defaultEol: String,
        val hasTrailingNewline: Boolean
    )

    private data class ProvisionalTask(
        val startLine: Int,
        val endLine: Int,
        val isChecked: Boolean,
        val isSoleListItem: Boolean
    )

    /**
     * Reorganizes [markdown] after the checkbox on 0-based [lineIndex] has been
     * toggled, applying frontmatter overrides from [markdown] over [config].
     *
     * Returns [markdown] unchanged when the effective feature is disabled, in
     * [CompletedTasksMode.PREVIEW_ONLY], or when the task should not move.
     */
    fun reorganizeAfterToggle(
        markdown: String,
        lineIndex: Int,
        config: CompletedTasksConfig
    ): Result {
        val effective = CompletedTasksFrontmatter.resolveEffectiveConfig(markdown, config)
        if (!effective.enabled || effective.mode != CompletedTasksMode.MODIFY_FILE) {
            return Result(markdown = markdown, moved = false)
        }
        if (markdown.isEmpty() || lineIndex < 0) {
            return Result(markdown = markdown, moved = false)
        }
        val analysis = analyzeDocument(markdown, effective)
            ?: return Result(markdown = markdown, moved = false)
        val task = analysis.tasks.firstOrNull { it.startLine == lineIndex }
            ?: return Result(markdown = markdown, moved = false)

        return when {
            task.isChecked && !task.inCompletedSection ->
                moveIntoCompleted(markdown, analysis, task, effective)

            !task.isChecked && task.inCompletedSection ->
                moveOutOfCompleted(markdown, analysis, task, effective)

            else -> Result(markdown = markdown, moved = false)
        }
    }

    /**
     * Returns `true` when 0-based [lineIndex] starts a top-level task item
     * eligible for automatic grouping under [titleSource].
     */
    fun isMovableTask(
        markdown: String,
        lineIndex: Int,
        titleSource: NoteTitleSource
    ): Boolean {
        if (lineIndex < 0 || markdown.isEmpty()) return false
        val analysis = analyzeDocument(markdown, CompletedTasksConfig(titleSource = titleSource))
            ?: return false
        return analysis.tasks.any { it.startLine == lineIndex }
    }

    /**
     * Parses [markdown] and extracts headings, movable tasks, frontmatter
     * bounds, title line protection, and trailing footnote definitions.
     */
    internal fun analyzeDocument(
        markdown: String,
        config: CompletedTasksConfig
    ): DocumentAnalysis? {
        if (markdown.isEmpty()) return null
        val rawDoc = parseRawLines(markdown)
        if (rawDoc.lines.isEmpty()) return null
        val lastLineIndex = rawDoc.lines.lastIndex

        val document = CommonMarkPreviewAdapter.parseBlocks(markdown) ?: return null
        val frontmatterRange = CompletedTasksFrontmatter.frontmatterLineRange(markdown)
        val titleLine = TitleExtractor.titleLineIndex(markdown, config.titleSource)

        val headings = mutableListOf<HeadingInfo>()
        val provisionalTasks = mutableListOf<ProvisionalTask>()
        val htmlBlockRanges = mutableListOf<IntRange>()

        var node: Node? = document.firstChild
        while (node != null) {
            when (node) {
                is Heading -> {
                    val range = minMaxLines(node)
                    if (range != null) {
                        val start = range.first.coerceIn(0, lastLineIndex)
                        val end = range.last.coerceIn(start, lastLineIndex)
                        if (frontmatterRange == null || start !in frontmatterRange) {
                            headings += HeadingInfo(
                                index = headings.size,
                                level = node.level,
                                startLine = start,
                                endLine = end,
                                rawTitle = CommonMarkPreviewAdapter.flatText(node),
                                isCompleted = CompletedHeadingMatcher.matches(node, config)
                            )
                        }
                    }
                }

                is HtmlBlock -> {
                    val range = minMaxLines(node)
                    if (range != null) {
                        val start = range.first.coerceIn(0, lastLineIndex)
                        val end = range.last.coerceIn(start, lastLineIndex)
                        if (frontmatterRange == null || start !in frontmatterRange) {
                            htmlBlockRanges += start..end
                        }
                    }
                }

                is BulletList -> {
                    var child: Node? = node.firstChild
                    while (child != null) {
                        if (child is ListItem) {
                            val marker = child.firstChild as? TaskListItemMarker
                            val rawRange = if (marker != null) minMaxLines(child) else null
                            if (marker != null && rawRange != null) {
                                val start = rawRange.first.coerceIn(0, lastLineIndex)
                                var end = rawRange.last.coerceIn(start, lastLineIndex)
                                val maxFenced = maxLineOfFencedCodeBlocks(child)
                                while (
                                    end > start &&
                                    rawDoc.lines[end].text.isBlank() &&
                                    end > maxFenced
                                ) {
                                    end--
                                }
                                val inFrontmatter = frontmatterRange != null && start in frontmatterRange
                                val containsTitle = titleLine in start..end
                                if (!inFrontmatter && !containsTitle) {
                                    val isSoleListItem = node.firstChild === child && child.next == null
                                    provisionalTasks += ProvisionalTask(
                                        startLine = start,
                                        endLine = end,
                                        isChecked = marker.isChecked,
                                        isSoleListItem = isSoleListItem
                                    )
                                }
                            }
                        }
                        child = child.next
                    }
                }
            }
            node = node.next
        }

        var trailingFootnoteStartLine: Int? = null
        var tail: Node? = document.lastChild
        while (tail is FootnoteDefinition) {
            val start = minMaxLines(tail)?.first?.coerceIn(0, lastLineIndex)
            if (start != null) {
                trailingFootnoteStartLine = start
            }
            tail = tail.previous
        }

        val tasks = provisionalTasks.map { task ->
            val sectionIndex = headings.indexOfLast { it.endLine < task.startLine }
                .takeIf { it >= 0 }
            val completedHeadingIndex = findEnclosingCompletedHeading(headings, sectionIndex)
            MovableTaskInfo(
                startLine = task.startLine,
                endLine = task.endLine,
                isChecked = task.isChecked,
                sectionHeadingIndex = sectionIndex,
                inCompletedSection = completedHeadingIndex != null,
                completedHeadingIndex = completedHeadingIndex,
                isSoleListItem = task.isSoleListItem
            )
        }

        return DocumentAnalysis(
            frontmatterRange = frontmatterRange,
            titleLineIndex = titleLine,
            headings = headings,
            tasks = tasks,
            trailingFootnoteStartLine = trailingFootnoteStartLine,
            totalLines = rawDoc.lines.size,
            htmlBlockRanges = htmlBlockRanges
        )
    }

    /**
     * Resolves where a checked [task] should be placed according to [config].
     *
     * In [CompletedTasksGrouping.PER_HEADING] precedence is:
     * 1. First matching direct child heading of the task's section.
     * 2. Immediately following sibling heading of the same level.
     * 3. A new ATX child heading at the end of the section's direct content.
     */
    internal fun resolveDestination(
        analysis: DocumentAnalysis,
        task: MovableTaskInfo,
        config: CompletedTasksConfig
    ): Destination {
        val displayName = CompletedHeadingMatcher.displaySectionName(config)
        val docEnd = docContentEnd(analysis)

        if (config.grouping == CompletedTasksGrouping.SINGLE_BLOCK) {
            val existing = analysis.headings.lastOrNull { it.isCompleted }
            return if (existing != null) {
                Destination.ExistingHeading(existing)
            } else {
                Destination.NewHeading(
                    insertBeforeLine = docEnd,
                    level = 2,
                    title = displayName,
                    parentSectionHeadingIndex = null
                )
            }
        }

        val sIdx = task.sectionHeadingIndex
        if (sIdx == null) {
            val firstHeading = analysis.headings.firstOrNull()
            return if (firstHeading != null && firstHeading.isCompleted) {
                Destination.ExistingHeading(firstHeading)
            } else {
                Destination.NewHeading(
                    insertBeforeLine = firstHeading?.startLine ?: docEnd,
                    level = 2,
                    title = displayName,
                    parentSectionHeadingIndex = null
                )
            }
        }

        val section = analysis.headings[sIdx]

        // 1. First matching direct child heading of `section`.
        for (j in (sIdx + 1) until analysis.headings.size) {
            val candidate = analysis.headings[j]
            if (candidate.level <= section.level) break
            val isDirectChild = ((sIdx + 1) until j).none { analysis.headings[it].level < candidate.level }
            if (isDirectChild && candidate.isCompleted) {
                return Destination.ExistingHeading(candidate)
            }
        }

        // 2. Immediately following sibling heading of the same level.
        val nextPeerOrHigher = ((sIdx + 1) until analysis.headings.size)
            .firstOrNull { analysis.headings[it].level <= section.level }
        if (nextPeerOrHigher != null) {
            val sibling = analysis.headings[nextPeerOrHigher]
            if (sibling.level == section.level && sibling.isCompleted) {
                return Destination.ExistingHeading(sibling)
            }
        }

        // 3. Create a new ATX child heading at the end of `section`'s direct content.
        // If the immediately following heading belongs to `section` and skips heading
        // levels (e.g. `##` followed by `####` or `######`), match its level so the
        // new `Completed` heading does not absorb that subsection and its open tasks.
        val nextHeading = analysis.headings.getOrNull(sIdx + 1)
        val nextSubheadingLevel = if (nextHeading != null && nextHeading.level > section.level) {
            nextHeading.level
        } else {
            0
        }
        return Destination.NewHeading(
            insertBeforeLine = directContentEnd(analysis, sIdx),
            level = maxOf(section.level + 1, nextSubheadingLevel).coerceAtMost(6),
            title = displayName,
            parentSectionHeadingIndex = sIdx
        )
    }

    private fun moveIntoCompleted(
        markdown: String,
        analysis: DocumentAnalysis,
        task: MovableTaskInfo,
        config: CompletedTasksConfig
    ): Result {
        val rawDoc = parseRawLines(markdown)
        val mutableLines = rawDoc.lines.toMutableList()
        val frontmatterRange = analysis.frontmatterRange
        val dest = resolveDestination(analysis, task, config)

        val taskLines = normalizeTaskIndentation(
            mutableLines.subList(task.startLine, task.endLine + 1).toList()
        )
        val (remStart, remEnd) = taskRemovalRange(mutableLines, task, frontmatterRange)
        val insertSeparator = needsSeparatorAfterRemoval(
            lines = mutableLines,
            remStart = remStart,
            remEnd = remEnd,
            removesEntireBlock = task.isSoleListItem,
            analysis = analysis
        )
        mutableLines.subList(remStart, remEnd + 1).clear()
        if (insertSeparator) {
            mutableLines.add(remStart, RawLine("", rawDoc.defaultEol))
        }

        val shift = { index: Int -> shiftAfterRemoval(index, remStart, remEnd, insertSeparator) }
        val newLineIndex: Int
        val targetHeading: String

        when (dest) {
            is Destination.ExistingHeading -> {
                val cStart = shift(dest.heading.endLine) + 1
                val cEnd = shift(directContentEnd(analysis, dest.heading.index))
                val emptySection = (cStart until cEnd).none { !mutableLines[it].text.isBlank() }
                val insertAt = when (config.insertOrder) {
                    CompletedTasksInsertOrder.END -> {
                        val lastNonBlank = (cEnd - 1 downTo cStart)
                            .firstOrNull { !mutableLines[it].text.isBlank() }
                        insertAfterNonBlankLine(
                            mutableLines = mutableLines,
                            lastNonBlank = lastNonBlank,
                            sectionStart = cStart,
                            sectionEnd = cEnd,
                            taskLines = taskLines,
                            defaultEol = rawDoc.defaultEol,
                            htmlBlockRanges = analysis.htmlBlockRanges,
                            shift = shift
                        )
                    }

                    CompletedTasksInsertOrder.BEGINNING -> {
                        val firstTaskLine = analysis.tasks
                            .firstOrNull { it.sectionHeadingIndex == dest.heading.index }
                            ?.let { shift(it.startLine) }
                        val firstNonBlank = (cStart until cEnd)
                            .firstOrNull { !mutableLines[it].text.isBlank() }
                        val targetAt = firstTaskLine ?: firstNonBlank ?: cStart
                        // At the indent of the line it goes above: a list
                        // written with an indent would otherwise become the
                        // new task's sub-list.
                        val indent = mutableLines.getOrNull(targetAt)?.text
                            ?.takeWhile { it == ' ' }.orEmpty()
                        mutableLines.addAll(targetAt, indentLines(taskLines, indent))
                        targetAt
                    }
                }
                if (
                    emptySection &&
                    insertAt + taskLines.size < mutableLines.size &&
                    !mutableLines[insertAt + taskLines.size].text.isBlank()
                ) {
                    mutableLines.add(insertAt + taskLines.size, RawLine("", rawDoc.defaultEol))
                }
                newLineIndex = insertAt
                targetHeading = dest.heading.rawTitle
            }

            is Destination.NewHeading -> {
                val rawAnchor = shift(dest.insertBeforeLine)
                val lastContentBefore = (rawAnchor - 1 downTo 0)
                    .firstOrNull { !mutableLines[it].text.isBlank() }
                val gapStart = (lastContentBefore?.plus(1)) ?: 0

                val block = mutableListOf<RawLine>()
                if (lastContentBefore != null) {
                    block += RawLine("", rawDoc.defaultEol)
                }
                block += RawLine("#".repeat(dest.level) + " " + dest.title, rawDoc.defaultEol)
                val taskOffsetInBlock = block.size
                block += taskLines
                if (rawAnchor < mutableLines.size) {
                    block += RawLine("", rawDoc.defaultEol)
                }

                mutableLines.subList(gapStart, rawAnchor).clear()
                mutableLines.addAll(gapStart, block)
                newLineIndex = gapStart + taskOffsetInBlock
                targetHeading = dest.title
            }
        }

        val candidateMarkdown = serialize(mutableLines, rawDoc.defaultEol, rawDoc.hasTrailingNewline)
        if (
            dest is Destination.NewHeading &&
            config.titleSource == NoteTitleSource.FIRST_HEADING &&
            TitleExtractor.extractTitle(candidateMarkdown, NoteTitleSource.FIRST_HEADING) !=
                TitleExtractor.extractTitle(markdown, NoteTitleSource.FIRST_HEADING)
        ) {
            return Result(markdown = markdown, moved = false)
        }

        return Result(
            markdown = candidateMarkdown,
            moved = true,
            targetSectionHeading = targetHeading,
            newLineIndex = newLineIndex
        )
    }

    private fun moveOutOfCompleted(
        markdown: String,
        analysis: DocumentAnalysis,
        task: MovableTaskInfo,
        config: CompletedTasksConfig
    ): Result {
        val cIdx = task.completedHeadingIndex ?: return Result(markdown = markdown, moved = false)
        val completedHeading = analysis.headings[cIdx]
        val rawDoc = parseRawLines(markdown)
        val mutableLines = rawDoc.lines.toMutableList()
        val frontmatterRange = analysis.frontmatterRange

        val originHeadingIdx: Int? = if (config.grouping == CompletedTasksGrouping.SINGLE_BLOCK) {
            (cIdx - 1 downTo 0).firstOrNull { !analysis.headings[it].isCompleted }
        } else {
            (cIdx - 1 downTo 0).firstOrNull {
                analysis.headings[it].level <= completedHeading.level &&
                    !analysis.headings[it].isCompleted
            }
        }

        val cContentStart = completedHeading.endLine + 1
        val cContentEnd = directContentEnd(analysis, cIdx)
        val hasChildHeading = cIdx + 1 < analysis.headings.size &&
            analysis.headings[cIdx + 1].level > completedHeading.level
        val hasOtherContent = (cContentStart until cContentEnd).any {
            it !in task.startLine..task.endLine && !mutableLines[it].text.isBlank()
        }
        val removeCompletedHeading = !hasChildHeading && !hasOtherContent

        val taskLines = normalizeTaskIndentation(
            mutableLines.subList(task.startLine, task.endLine + 1).toList()
        )
        val (remStart, remEnd) = if (removeCompletedHeading) {
            var start = completedHeading.startLine
            var end = (cContentEnd - 1 downTo completedHeading.startLine)
                .first { !mutableLines[it].text.isBlank() }
            while (
                start > 0 &&
                mutableLines[start - 1].text.isBlank() &&
                canTouch(start - 1, frontmatterRange)
            ) {
                if (end + 1 >= mutableLines.size || mutableLines[end + 1].text.isBlank()) {
                    start--
                } else {
                    break
                }
            }
            if (start == 0) {
                while (
                    end + 1 < mutableLines.size &&
                    mutableLines[end + 1].text.isBlank() &&
                    canTouch(end + 1, frontmatterRange)
                ) {
                    end++
                }
            }
            start to end
        } else {
            taskRemovalRange(mutableLines, task, frontmatterRange)
        }
        val insertSeparator = needsSeparatorAfterRemoval(
            lines = mutableLines,
            remStart = remStart,
            remEnd = remEnd,
            removesEntireBlock = removeCompletedHeading || task.isSoleListItem,
            analysis = analysis
        )
        mutableLines.subList(remStart, remEnd + 1).clear()
        if (insertSeparator) {
            mutableLines.add(remStart, RawLine("", rawDoc.defaultEol))
        }

        val shift = { index: Int -> shiftAfterRemoval(index, remStart, remEnd, insertSeparator) }
        val (oStart, oEnd) = if (originHeadingIdx != null) {
            (analysis.headings[originHeadingIdx].endLine + 1) to directContentEnd(analysis, originHeadingIdx)
        } else {
            val preStart = (frontmatterRange?.last?.plus(1)) ?: 0
            val preEnd = analysis.headings.firstOrNull()?.startLine ?: docContentEnd(analysis)
            preStart to preEnd
        }

        val sStart = shift(oStart)
        val sEnd = shift(oEnd)
        val lastNonBlank = (sEnd - 1 downTo sStart)
            .firstOrNull { !mutableLines[it].text.isBlank() }
        val insertAt = insertAfterNonBlankLine(
            mutableLines = mutableLines,
            lastNonBlank = lastNonBlank,
            sectionStart = sStart,
            sectionEnd = sEnd,
            taskLines = taskLines,
            defaultEol = rawDoc.defaultEol,
            htmlBlockRanges = analysis.htmlBlockRanges,
            shift = shift
        )
        if (
            lastNonBlank == null &&
            insertAt + taskLines.size < mutableLines.size &&
            !mutableLines[insertAt + taskLines.size].text.isBlank()
        ) {
            mutableLines.add(insertAt + taskLines.size, RawLine("", rawDoc.defaultEol))
        }

        return Result(
            markdown = serialize(mutableLines, rawDoc.defaultEol, rawDoc.hasTrailingNewline),
            moved = true,
            targetSectionHeading = originHeadingIdx?.let { analysis.headings[it].rawTitle },
            newLineIndex = insertAt
        )
    }

    private fun taskRemovalRange(
        lines: List<RawLine>,
        task: MovableTaskInfo,
        frontmatterRange: IntRange?
    ): Pair<Int, Int> {
        val remStart = task.startLine
        var remEnd = task.endLine
        val hasBlankBefore = remStart > 0 && lines[remStart - 1].text.isBlank()
        val hasBlankAfter = remEnd + 1 < lines.size && lines[remEnd + 1].text.isBlank()
        if (hasBlankAfter && canTouch(remEnd + 1, frontmatterRange)) {
            if (hasBlankBefore || remStart == 0) {
                remEnd++
            }
        }
        return remStart to remEnd
    }

    private fun normalizeTaskIndentation(taskLines: List<RawLine>): List<RawLine> {
        if (taskLines.isEmpty()) return taskLines
        val leadingIndent = taskLines[0].text.takeWhile { it == ' ' || it == '\t' }
        if (leadingIndent.isEmpty()) return taskLines
        return taskLines.map { line ->
            if (line.text.isNotEmpty() && line.text.startsWith(leadingIndent)) {
                line.copy(text = line.text.removePrefix(leadingIndent))
            } else {
                line
            }
        }
    }

    private fun indentLines(lines: List<RawLine>, indent: String): List<RawLine> =
        if (indent.isEmpty()) lines else lines.map { line ->
            if (line.text.isBlank()) line else line.copy(text = indent + line.text)
        }

    private fun needsSeparatorAfterRemoval(
        lines: List<RawLine>,
        remStart: Int,
        remEnd: Int,
        removesEntireBlock: Boolean,
        analysis: DocumentAnalysis
    ): Boolean {
        if (!removesEntireBlock) return false
        val beforeIdx = remStart - 1
        val afterIdx = remEnd + 1
        if (beforeIdx < 0 || afterIdx >= lines.size) return false
        if (lines[beforeIdx].text.isBlank() || lines[afterIdx].text.isBlank()) return false
        if (!canTouch(beforeIdx, analysis.frontmatterRange)) return false
        if (analysis.headings.any { beforeIdx in it.startLine..it.endLine }) return false
        return true
    }

    private fun insertAfterNonBlankLine(
        mutableLines: MutableList<RawLine>,
        lastNonBlank: Int?,
        sectionStart: Int,
        sectionEnd: Int,
        taskLines: List<RawLine>,
        defaultEol: String,
        htmlBlockRanges: List<IntRange>,
        shift: (Int) -> Int
    ): Int {
        if (lastNonBlank != null) {
            val endsWithHtmlBlock = htmlBlockRanges.any { range ->
                lastNonBlank in shift(range.first)..shift(range.last)
            }
            if (endsWithHtmlBlock) {
                if (
                    lastNonBlank + 1 < sectionEnd &&
                    mutableLines[lastNonBlank + 1].text.isBlank() &&
                    (lastNonBlank + 2 >= mutableLines.size || mutableLines[lastNonBlank + 2].text.isBlank())
                ) {
                    val insertAt = lastNonBlank + 2
                    mutableLines.addAll(insertAt, taskLines)
                    return insertAt
                }
                val insertAt = lastNonBlank + 1
                mutableLines.addAll(insertAt, listOf(RawLine("", defaultEol)) + taskLines)
                return insertAt + 1
            }
            val insertAt = lastNonBlank + 1
            mutableLines.addAll(insertAt, taskLines)
            return insertAt
        }
        mutableLines.addAll(sectionStart, taskLines)
        return sectionStart
    }

    private fun canTouch(index: Int, frontmatterRange: IntRange?): Boolean =
        frontmatterRange == null || index !in frontmatterRange

    private fun shiftAfterRemoval(
        index: Int,
        remStart: Int,
        remEnd: Int,
        insertedBlank: Boolean = false
    ): Int {
        val delta = (remEnd - remStart + 1) - if (insertedBlank) 1 else 0
        return when {
            index <= remStart -> index
            index > remEnd -> index - delta
            else -> remStart + if (insertedBlank) 1 else 0
        }
    }

    private fun docContentEnd(analysis: DocumentAnalysis): Int =
        analysis.trailingFootnoteStartLine ?: analysis.totalLines

    private fun directContentEnd(analysis: DocumentAnalysis, headingIndex: Int): Int =
        if (headingIndex + 1 < analysis.headings.size) {
            analysis.headings[headingIndex + 1].startLine
        } else {
            docContentEnd(analysis)
        }

    private fun findEnclosingCompletedHeading(
        headings: List<HeadingInfo>,
        sectionIndex: Int?
    ): Int? {
        var current = sectionIndex
        while (current != null) {
            val heading = headings[current]
            if (heading.isCompleted) return current
            current = (current - 1 downTo 0).firstOrNull { headings[it].level < heading.level }
        }
        return null
    }

    private fun minMaxLines(node: Node): IntRange? {
        var minLine = Int.MAX_VALUE
        var maxLine = Int.MIN_VALUE

        fun walk(current: Node) {
            for (span in current.sourceSpans) {
                if (span.lineIndex < minLine) minLine = span.lineIndex
                if (span.lineIndex > maxLine) maxLine = span.lineIndex
            }
            var child = current.firstChild
            while (child != null) {
                walk(child)
                child = child.next
            }
        }

        walk(node)
        return if (minLine <= maxLine) minLine..maxLine else null
    }

    private fun maxLineOfFencedCodeBlocks(node: Node): Int {
        var maxLine = -1

        fun walk(current: Node) {
            if (current is FencedCodeBlock) {
                val range = minMaxLines(current)
                if (range != null && range.last > maxLine) {
                    maxLine = range.last
                }
            }
            var child = current.firstChild
            while (child != null) {
                walk(child)
                child = child.next
            }
        }

        walk(node)
        return maxLine
    }

    private fun parseRawLines(markdown: String): RawDocument {
        if (markdown.isEmpty()) {
            return RawDocument(emptyList(), defaultEol = "\n", hasTrailingNewline = false)
        }
        val lines = mutableListOf<RawLine>()
        var pos = 0
        var hasTrailingNewline = false
        while (true) {
            val nl = markdown.indexOf('\n', pos)
            if (nl < 0) {
                lines += RawLine(markdown.substring(pos), "")
                hasTrailingNewline = false
                break
            }
            if (nl > pos && markdown[nl - 1] == '\r') {
                lines += RawLine(markdown.substring(pos, nl - 1), "\r\n")
            } else {
                lines += RawLine(markdown.substring(pos, nl), "\n")
            }
            pos = nl + 1
            if (pos == markdown.length) {
                hasTrailingNewline = true
                break
            }
        }
        val defaultEol = if (lines.any { it.eol == "\r\n" }) "\r\n" else "\n"
        return RawDocument(
            lines = lines,
            defaultEol = defaultEol,
            hasTrailingNewline = hasTrailingNewline
        )
    }

    private fun serialize(
        lines: List<RawLine>,
        defaultEol: String,
        hasTrailingNewline: Boolean
    ): String {
        if (lines.isEmpty()) return ""
        val sb = StringBuilder()
        for (i in lines.indices) {
            sb.append(lines[i].text)
            if (i < lines.lastIndex) {
                sb.append(lines[i].eol.ifEmpty { defaultEol })
            } else if (hasTrailingNewline) {
                sb.append(lines[i].eol.ifEmpty { defaultEol })
            }
        }
        return sb.toString()
    }
}
