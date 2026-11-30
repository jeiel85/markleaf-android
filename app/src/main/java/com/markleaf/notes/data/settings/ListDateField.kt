package com.markleaf.notes.data.settings

/**
 * Which of a note's two dates the notes list shows under each row (#631).
 * [UPDATED] by default, which is what the list always showed.
 */
enum class ListDateField {
    UPDATED,
    CREATED;

    companion object {
        fun fromStored(value: String?): ListDateField =
            entries.firstOrNull { it.name == value } ?: UPDATED
    }
}
