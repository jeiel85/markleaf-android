package com.markleaf.notes.widget

import androidx.annotation.StringRes
import com.markleaf.notes.R

/**
 * Text size of one Single Note widget's body (#351, #783).
 *
 * The first four match the editor's sizes in name, scale and label, so a size
 * stored before #783 (the editor's enum name) reads back unchanged. [HUGE] and
 * [GIANT] go past the editor's largest because a widget is read at arm's length
 * on the home screen; the editor keeps its four sizes.
 */
enum class WidgetTextSize(val scale: Float, @StringRes val label: Int) {
    SMALL(0.875f, R.string.font_size_small),
    MEDIUM(1.0f, R.string.font_size_medium),
    LARGE(1.125f, R.string.font_size_large),
    EXTRA_LARGE(1.25f, R.string.font_size_extra_large),
    HUGE(1.5f, R.string.widget_text_size_huge),
    GIANT(1.75f, R.string.widget_text_size_giant)
}
