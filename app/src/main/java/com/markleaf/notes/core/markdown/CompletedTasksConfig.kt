package com.markleaf.notes.core.markdown

import com.markleaf.notes.core.text.NoteTitleSource

/**
 * Where completed tasks are grouped when automatic completion grouping is active.
 */
enum class CompletedTasksMode {
    /** Group completed tasks only in Preview without reordering the Markdown file. */
    PREVIEW_ONLY,

    /** Move the full source block of completed tasks inside the Markdown file. */
    MODIFY_FILE
}

/**
 * Whether completed tasks are grouped under each section heading or in a single block.
 */
enum class CompletedTasksGrouping {
    PER_HEADING,
    SINGLE_BLOCK
}

/**
 * Where newly moved tasks are inserted inside the destination `Completed` section.
 */
enum class CompletedTasksInsertOrder {
    END,
    BEGINNING
}

/**
 * Effective configuration for grouping completed tasks.
 *
 * Pure Kotlin contract shared across the core engine, Preview transformation,
 * and Settings mapping without depending on Android or Compose.
 */
data class CompletedTasksConfig(
    val enabled: Boolean = false,
    val mode: CompletedTasksMode = CompletedTasksMode.PREVIEW_ONLY,
    val grouping: CompletedTasksGrouping = CompletedTasksGrouping.PER_HEADING,
    val sectionName: String = DEFAULT_SECTION_NAME,
    val insertOrder: CompletedTasksInsertOrder = CompletedTasksInsertOrder.END,
    val collapseInPreview: Boolean = true,
    val localizedAliases: Set<String> = emptySet(),
    val titleSource: NoteTitleSource = NoteTitleSource.FIRST_HEADING
) {
    companion object {
        const val DEFAULT_SECTION_NAME = "Completed"
    }
}
