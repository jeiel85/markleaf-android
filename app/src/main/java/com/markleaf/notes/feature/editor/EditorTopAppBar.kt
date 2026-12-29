package com.markleaf.notes.feature.editor

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Toc
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markleaf.notes.ui.component.IconTooltip
import com.markleaf.notes.R

/** Tint applied to the view-toggle icon while "open notes in preview" is locked
 *  on, signalling the sticky mode. A status colour rather than a theme role, so
 *  it deliberately sits outside the colour scheme (#200) — but one fixed amber
 *  could not carry both backgrounds, which is what "stays legible on both" had
 *  assumed without measuring: Orange 700 is 2.60:1 against the light top bar,
 *  under WCAG 1.4.11's 3:1 for an icon that means something, while clearing
 *  6.36:1 against the dark one. Two ambers keep the signal amber and readable,
 *  and picking by the bar's own luminance rather than a theme flag holds under
 *  Material You, where the background is whatever the wallpaper produced. */
private val ViewModeLockedTintOnLight = Color(0xFFE65100) // 3.65:1 on #F9FBF9
private val ViewModeLockedTintOnDark = Color(0xFFF57C00) // 6.36:1 on #191C19

/** The locked-state amber that stays legible on [background] — the top bar's
 *  own container colour. Pinned by `EditorColorContrastTest`. */
internal fun viewModeLockedTint(background: Color): Color =
    if (background.luminance() < 0.5f) ViewModeLockedTintOnDark else ViewModeLockedTintOnLight

/**
 * Undo and redo for the top bar, used when they would be all that is left on
 * the row above the keyboard (#542). [enabled] is false while the note loads.
 */
internal data class TopBarUndo(
    val canUndo: Boolean,
    val canRedo: Boolean,
    val enabled: Boolean,
    val onUndo: () -> Unit,
    val onRedo: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditorTopAppBar(
    title: String,
    isPreviewMode: Boolean,
    isFocusMode: Boolean,
    showMore: Boolean,
    moreExpanded: Boolean,
    onBack: () -> Unit,
    onTogglePreview: () -> Unit,
    onExitFocusMode: () -> Unit,
    onOpenOutline: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenMore: () -> Unit,
    onDismissMore: () -> Unit,
    moreMenuContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    isViewModeLocked: Boolean = false,
    onToggleLock: () -> Unit = {},
    // The note is in Locked notes: a padlock sits before the overflow button (#646).
    isNoteLocked: Boolean = false,
    // Non-null: undo and redo take the outline and information slots, which
    // the caller then offers in the overflow menu instead.
    undo: TopBarUndo? = null
) {
    TopAppBar(
        title = {
            androidx.compose.material3.Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
            }
        },
        actions = {
            if (isFocusMode) {
                IconTooltip(stringResource(R.string.exit_focus_mode)) {
                    IconButton(onClick = onExitFocusMode) {
                        Icon(
                            Icons.Default.CenterFocusWeak,
                            contentDescription = stringResource(R.string.exit_focus_mode)
                        )
                    }
                }
            } else {
                // IconButton exposes no long-press hook, so the persistent lock
                // rides on a pointerInput watching the Initial pass: it fires the
                // toggle once the press crosses the long-press threshold, then
                // consumes the release so the IconButton's own Main-pass tap
                // (onTogglePreview) never also fires. The matching a11y action is
                // published via semantics.onLongClick. Locking recolours the icon
                // amber to signal the sticky mode (#200).
                val lockLabel = stringResource(R.string.lock_view_mode)
                val currentOnToggleLock by rememberUpdatedState(onToggleLock)
                IconButton(
                    onClick = onTogglePreview,
                    modifier = Modifier
                        .semantics {
                            onLongClick(label = lockLabel) {
                                currentOnToggleLock()
                                true
                            }
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                try {
                                    withTimeout(viewConfiguration.longPressTimeoutMillis) {
                                        waitForUpOrCancellation(PointerEventPass.Initial)
                                    }
                                } catch (_: PointerEventTimeoutCancellationException) {
                                    currentOnToggleLock()
                                    waitForUpOrCancellation(PointerEventPass.Initial)?.consume()
                                }
                            }
                        }
                ) {
                    Icon(
                        imageVector = if (isPreviewMode) Icons.Default.Edit else Icons.Default.Visibility,
                        contentDescription = stringResource(
                            if (isPreviewMode) R.string.edit else R.string.preview
                        ),
                        tint = if (isViewModeLocked) {
                            viewModeLockedTint(MaterialTheme.colorScheme.background)
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
                if (undo != null) {
                    // Same two slots, so the bar keeps its width and the title
                    // keeps its room on a 4a-sized phone (#542).
                    IconTooltip(stringResource(R.string.undo)) {
                        IconButton(onClick = undo.onUndo, enabled = undo.enabled && undo.canUndo) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.undo)
                            )
                        }
                    }
                    IconTooltip(stringResource(R.string.redo)) {
                        IconButton(onClick = undo.onRedo, enabled = undo.enabled && undo.canRedo) {
                            Icon(
                                Icons.AutoMirrored.Filled.Redo,
                                contentDescription = stringResource(R.string.redo)
                            )
                        }
                    }
                } else {
                    // The outline gets a control of its own rather than living
                    // inside the information sheet: a reader looking for "jump to a
                    // section" was never going to look under "information" (#215).
                    IconTooltip(stringResource(R.string.table_of_contents)) {
                        IconButton(onClick = onOpenOutline) {
                            Icon(
                                Icons.AutoMirrored.Filled.Toc,
                                contentDescription = stringResource(R.string.table_of_contents)
                            )
                        }
                    }
                    IconTooltip(stringResource(R.string.note_information)) {
                        IconButton(onClick = onOpenInfo) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = stringResource(R.string.note_information)
                            )
                        }
                    }
                }
                if (isNoteLocked) {
                    // A status mark, not a button, and smaller than the
                    // buttons beside it so it does not read as one. The note
                    // was opened from Locked notes; nothing else in the editor
                    // said so (#646).
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = stringResource(R.string.locked_notes_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(20.dp)
                    )
                }
                if (showMore) {
                    Box {
                        IconTooltip(stringResource(R.string.more_options)) {
                            IconButton(onClick = onOpenMore) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.more_options)
                                )
                            }
                        }
                        // The app's menu in the app's colours, not the
                        // note's background colour (#676).
                        AppColorTheme {
                            DropdownMenu(
                                expanded = moreExpanded,
                                onDismissRequest = onDismissMore,
                                content = moreMenuContent
                            )
                        }
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        ),
        modifier = modifier
    )
}
