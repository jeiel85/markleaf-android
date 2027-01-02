package com.markleaf.notes.core.markdown.preview

import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.splineBasedDecay
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.markleaf.notes.core.font.SystemFaces
import com.markleaf.notes.util.AttachmentManager
import com.markleaf.notes.util.WikilinkExtractor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.isSpecified
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.sp
import com.markleaf.notes.R
import com.markleaf.notes.core.markdown.CalloutKind
import com.markleaf.notes.core.markdown.CommonMarkPreviewAdapter
import com.markleaf.notes.core.markdown.PreviewInlineSegment
import com.markleaf.notes.core.markdown.PreviewInlineType
import com.markleaf.notes.core.markdown.PreviewLine
import com.markleaf.notes.core.markdown.PreviewLineType
import com.markleaf.notes.core.markdown.TableAlignment
import com.markleaf.notes.core.markdown.TableData
import com.markleaf.notes.core.markdown.syntax.SyntaxHighlighter
import com.markleaf.notes.util.LocalMarkdownLink
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

// Vertical rhythm of the rendered preview (#340).
//
// Before this, every block carried an ad-hoc 2/4/6/8dp padding and a blank line
// in the source produced no row at all, so two paragraphs sat 4dp apart while
// the lines *inside* one paragraph were 26sp apart — the gap between paragraphs
// was smaller than the gap between two lines of the same paragraph. These
// values put the ordering back: line < list row < paragraph < heading.
private val ListRowSpacing = 3.dp
// 8dp rather than something smaller because the body line height is a generous
// 26sp: with less, the space between two paragraphs stays close enough to the
// space between two lines of one paragraph that the break does not read.
private val ParagraphSpacing = 8.dp

// Indentation per nesting level for rows inside a list (#339 gives them their
// depth). Shallower than the outline sheet's 24dp per level, because a list can
// nest far deeper than the six heading levels that sheet ever shows, and the
// cap keeps a pathological note from squeezing its own text off the screen.
private val ListIndentPerLevel = 16.dp
private const val MaxIndentDepth = 6

// One bar per quote level down the left of every row a quote holds, so a list
// or a code block inside a quote reads as part of it. Capped like list indent.
private val QuoteBarWidth = 3.dp
private val QuoteBarStep = 12.dp
private const val MaxQuoteBars = 4

// A callout is drawn as one box across the rows it holds: rounded at the
// header's top and the last row's bottom, square where rows meet.
private val CalloutCorner = 8.dp
private val CalloutMargin = 6.dp
private val CalloutPaddingHorizontal = 12.dp
private val CalloutPaddingVertical = 10.dp

/**
 * A heading's top margin separates it from the block above it. The first block
 * in the preview has nothing above it, so that margin would read as dead space
 * at the top of every note instead — and most notes open with a heading.
 */
private fun headingTop(isFirstBlock: Boolean, margin: Dp): Dp =
    if (isFirstBlock) 0.dp else margin

/**
 * A list whose items are separated by blank lines in the source is *loose* in
 * CommonMark's sense — the author spaced it out deliberately — so its rows get
 * the paragraph rhythm rather than the compact one. Without this the blank
 * lines disappear and a loose list is indistinguishable from a tight one.
 */
private fun listRowSpacing(line: PreviewLine): Dp =
    if (line.looseList) ParagraphSpacing else ListRowSpacing

/**
 * Renders a list of [PreviewLine]s as a scrollable Markdown preview.
 * Pulled out of [com.markleaf.notes.feature.editor.EditorScreen] so the same
 * rendering can be exercised by snapshot tests independently of the editor
 * scaffolding.
 *
 * @param onWikilinkClick called when the user taps a `[[Title]]` segment.
 *   The argument is the target text inside the brackets (already trimmed).
 *   Default is a no-op so existing snapshot tests don't need to wire navigation.
 * @param fontScale multiplier for the rendered type scale (#346). Growing the
 *   text grows the checkbox glyphs and the link tap targets with it — the
 *   whole point of the setting. At the default 1f the lines list renders
 *   byte-identically to before.
 * @param lineSpacing multiplier for the body line height (#561), on top of
 *   [fontScale]. At the default 1f, likewise unchanged.
 */
@Composable
fun MarkdownPreviewList(
    lines: List<PreviewLine>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    listState: LazyListState = rememberLazyListState(),
    onWikilinkClick: (String) -> Unit = {},
    onLocalLinkClick: ((String) -> Unit)? = null,
    onImageLongPress: (path: String, currentAlt: String) -> Unit = { _, _ -> },
    onToggleTask: ((sourceLine: Int) -> Unit)? = null,
    fontScale: Float = 1f,
    lineSpacing: Float = 1f,
    /**
     * A `<details>` section's [PreviewLine.collapsibleId] is in this set when
     * the user has toggled it *away* from its parsed default (#403) — not the
     * set of currently-collapsed ids. Tracking the delta instead of the
     * absolute state means a section with no `open` attribute reads as
     * collapsed the moment it is typed, with nothing needing to seed the set
     * up front; see [isSectionExpanded].
     */
    toggledSectionIds: Set<Int> = emptySet(),
    onToggleSection: (Int) -> Unit = {},
    /**
     * Find-in-note in preview (#417): every occurrence of this is highlighted,
     * and [currentFindMatch] — whose index is into [lines], not the visible
     * rows — is drawn more strongly. Empty means find is closed.
     */
    findQuery: String = "",
    currentFindMatch: PreviewFindMatch? = null,
    /** Bumped after each find step so the current match is scrolled into view again. */
    findRevealKey: Int = 0,
    /**
     * 0-based source lines of tasks currently in the ~1 s cancellation window
     * before moving into a `Completed` section (#776).
     */
    pendingCompletedLines: Set<Int> = emptySet(),
    /** Whether pending task strikethrough animates (false when system animator scale is 0). */
    pendingStrikeAnimated: Boolean = true
) {
    val scope = rememberCoroutineScope()
    // The scale rides the PreviewLine rather than a CompositionLocal:
    // material3's LocalTypography is internal, and threading it through would
    // also resize the pieces of this file that are NOT body text (callout
    // labels, code blocks, frontmatter, table cells), which the setting does
    // not promise. PreviewLine is this preview's own model, so the scale can
    // live there with no public API change. Line spacing (#561) rides along
    // for the same reasons.
    val scaledLines = remember(lines, fontScale, lineSpacing) {
        if (fontScale == 1f && lineSpacing == 1f) {
            lines
        } else {
            lines.map { it.copy(fontScale = fontScale, lineSpacing = lineSpacing) }
        }
    }
    // Rows inside a currently-collapsed `<details>` section (#403) are left
    // out of the LazyColumn entirely rather than rendered-and-hidden, so a
    // long collapsed section costs nothing while it stays closed. Recomputed
    // from scratch on every toggle rather than incrementally — cheap even for
    // a large note, since it is one filter pass over rows already in memory.
    val visibleIndices = remember(scaledLines, toggledSectionIds) {
        visiblePreviewLineIndices(scaledLines, toggledSectionIds)
    }
    val defaultSummaryLabel = stringResource(R.string.collapsible_section_default_summary)
    // Over every section, not just the visible ones: "2 of 3" names a
    // section's place in the note, which collapsing another must not change.
    val summaryPositions = remember(scaledLines, defaultSummaryLabel) {
        collidingSummaryPositions(scaledLines, defaultSummaryLabel)
    }
    val visibleLines = remember(scaledLines, visibleIndices) {
        visibleIndices.map { scaledLines[it] }
    }
    // Footnote ref → def and `[text](#heading)` anchor jumps: both look up
    // targets in the full [scaledLines] list so a target inside a collapsed
    // `<details>` or `Completed` section can be expanded first and scrolled
    // into view once the LazyColumn lays out the newly visible rows.
    // Remembered: `onAnchorClick` is handed down through a CompositionLocal,
    // and a fresh lambda on every recomposition would re-run every row that
    // reads it.
    val jumpToLine: (Int) -> Unit = remember(
        scaledLines,
        toggledSectionIds,
        onToggleSection,
        listState,
        scope
    ) {
        jumpToLine@{ lineIndex ->
            val jump = resolveCollapsedJump(scaledLines, toggledSectionIds, lineIndex)
                ?: return@jumpToLine
            jump.idsToToggle.forEach(onToggleSection)
            scope.launch {
                if (jump.idsToToggle.isNotEmpty()) {
                    withTimeoutOrNull(1_000) {
                        snapshotFlow { listState.layoutInfo.totalItemsCount }
                            .first { it == jump.expectedTotalItems }
                    }
                }
                listState.animateScrollToItem(jump.visibleIndex)
            }
        }
    }
    val onAnchorClick: (String) -> Unit = remember(scaledLines, jumpToLine) {
        { fragment ->
            jumpToLine(findHeadingAnchorIndex(scaledLines, fragment))
        }
    }
    val onFootnoteRefClick: (String) -> Unit = remember(scaledLines, jumpToLine) {
        { label ->
            jumpToLine(findFootnoteDefIndex(scaledLines, label))
        }
    }
    // Preview text is selectable (#386). Before this, copying a sentence out of
    // a rendered note meant switching back to the editor and bringing the
    // keyboard up for it. A long press starts a selection; the taps the preview
    // already handles — links, wikilinks, checkbox markers — are untouched,
    // since none of them begin with a long press.
    //
    // A long press on a *link* is the one collision, since that copies the
    // address: the same press is a long press to selection as well, and
    // selection cannot be called off once it starts — only restarted.
    // Rebuilding the rows' containers under a new epoch is that restart. It is also
    // why [linkPressGestures] consumes nothing until it is certain rather than
    // claiming the press early: a consumed pointer reads as a cancelled
    // gesture to the scrolling container too, which left a drag that began on
    // a link unable to scroll at all. `listState` lives outside the key, so the
    // scroll position survives the rebuild.
    //
    // A selection stays inside one block (#696): each row has its own
    // SelectionContainer. One container over the whole LazyColumn let a
    // selection reach across rows, but a row that scrolled out of composition
    // while a handle was being dragged left the selection pointing at a
    // selectable that no longer existed, and Compose's SelectionManager threw
    // `NoSuchElementException: Cannot find value for key N` while ordering
    // them — a crash, not a lost selection. Spanning rows was already limited
    // to the rows currently composed; composing the whole note at once to keep
    // it is the cost this preview exists to avoid.
    var selectionEpoch by remember { mutableIntStateOf(0) }
    // Outside the selection-epoch key, so rebuilding the list does not forget
    // which find step was already revealed (#417).
    val consumedFindRevealKey = remember { mutableIntStateOf(findRevealKey) }
    val resetSelection: () -> Unit = remember { { selectionEpoch++ } }
    CompositionLocalProvider(
        LocalPreviewSelectionReset provides resetSelection,
        LocalNoteLinkHandler provides onLocalLinkClick,
        LocalAnchorHandler provides onAnchorClick,
        LocalConsumedFindRevealKey provides consumedFindRevealKey,
        LocalSummaryPositions provides summaryPositions
    ) {
        key(selectionEpoch) {
            // True 1:1 magnification (#423), not the four-step reflow
            // `fontScale` already does — the accessibility gap this closes is
            // specifically for a reader who wants the *rendered* note bigger,
            // formatting and line breaks untouched, the way a browser's pinch
            // zoom works. Scale and pan are visual only: a `graphicsLayer`
            // transform on the already-laid-out content, so hit-testing (link
            // taps, checkbox taps, text selection) keeps working against the
            // real layout Compose maps screen coordinates back through.
            var zoomScale by remember { mutableFloatStateOf(1f) }
            var zoomTranslationX by remember { mutableFloatStateOf(0f) }
            var viewportWidthPx by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .onSizeChanged { viewportWidthPx = it.width.toFloat() }
                    .previewZoomGesture(
                        scale = zoomScale,
                        translationX = zoomTranslationX,
                        viewportWidth = { viewportWidthPx },
                        listState = listState,
                        onScaleChange = { zoomScale = it },
                        onTranslationXChange = { zoomTranslationX = it }
                    )
            ) {
            // Copying a selection gives back the newlines that list rows draw
            // as ITEM_BREAK (see withHangingIndent). The code and link copy
            // buttons inside copy source text and keep the real clipboard.
            val sourceClipboard = LocalClipboardManager.current
            val selectionClipboard = remember(sourceClipboard) { ItemBreakRestoringClipboard(sourceClipboard) }
            CompositionLocalProvider(
                LocalClipboardManager provides selectionClipboard,
                LocalSourceClipboard provides sourceClipboard
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // Measuring at full size and only scaling the *drawing* left
                    // LazyColumn computing a scroll range for the unscaled
                    // content, so at 2x only the top half of even a short note
                    // was ever reachable — scrollBy has nothing further to give
                    // once the unscaled list thinks it is already at the
                    // bottom. Instead, measure the child at height / scale (a
                    // shorter "camera window") and magnify what that produces
                    // back up to the real height when placing it. LazyColumn
                    // then has the scroll range a smaller viewport actually
                    // needs, and scrolling through all of it — already exactly
                    // what a pan drives — reveals the full magnified content.
                    // Width is left alone: shrinking it too would feed rows a
                    // narrower measurement and reflow their text, which is the
                    // one thing this feature promised not to do.
                    .layout { measurable, constraints ->
                        val shrunkHeight = (constraints.maxHeight / zoomScale)
                            .roundToInt()
                            .coerceIn(1, constraints.maxHeight)
                        val placeable = measurable.measure(
                            constraints.copy(minHeight = 0, maxHeight = shrunkHeight)
                        )
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.placeWithLayer(0, 0) {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = zoomTranslationX
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                        }
                    }
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = contentPadding
                ) {
                    itemsIndexed(visibleLines) { index, line ->
                        val lineIndex = visibleIndices[index]
                        val highlight = findQuery.takeIf { it.isNotEmpty() }?.let { query ->
                            PreviewFindHighlight(
                                query = query,
                                current = currentFindMatch
                                    ?.takeIf { it.lineIndex == lineIndex }
                                    ?.occurrence,
                                revealKey = findRevealKey
                            )
                        }
                        // Per row, not around the list: see the note at
                        // selectionEpoch above (#696).
                        SelectionContainer {
                            CompositionLocalProvider(LocalPreviewFindHighlight provides highlight) {
                                PreviewLineRenderer(
                                    line = line,
                                    // Only a block with something above it needs
                                    // separating from it; see [headingTop].
                                    isFirstBlock = index == 0,
                                    onWikilinkClick = onWikilinkClick,
                                    onImageLongPress = onImageLongPress,
                                    onFootnoteRefClick = onFootnoteRefClick,
                                    onToggleTask = onToggleTask,
                                    isSectionToggled = { id -> id in toggledSectionIds },
                                    onToggleSection = onToggleSection,
                                    pendingCompletedLines = pendingCompletedLines,
                                    pendingStrikeAnimated = pendingStrikeAnimated
                                )
                            }
                        }
                    }
                }
            }
            }
            }
        }
    }
}

/**
 * Pinch-to-magnify and pan for the preview (#423). Deliberately conservative
 * about when it takes over a gesture, checked on [PointerEventPass.Initial] —
 * the same pass [linkPressGestures] uses below, for the same reason: claiming
 * a pointer here removes it from every gesture detector further down the
 * tree (the list's own scroll, text selection, link taps), so this only
 * consumes when the gesture is unambiguously a zoom/pan, leaving a plain
 * single-finger touch at rest (scale 1) completely untouched.
 *
 * Two pointers is always a pinch. One pointer only becomes a pan once the
 * content is already zoomed in — at scale 1 a single finger is the list's own
 * scroll, exactly as before this existed.
 *
 * Vertical movement is applied through [listState] (see [PreviewZoom]'s
 * class doc for why); horizontal movement and the scale itself are plain
 * state this composable owns and applies via `graphicsLayer`.
 *
 * A pan has momentum (#500). The list's own fling can never run for it: while
 * zoomed this handler consumes the single-finger drag on the Initial pass, so
 * the list never sees the gesture it would measure a velocity from. The handler
 * therefore measures the velocity itself, sampled exactly as the list would
 * sample it, and on release keeps the content moving with [flingZoomedPan]. A touch that lands on content still gliding
 * stops it. It does not also tick the checkbox or follow the link under the
 * finger: the glide runs inside the list's own `scroll`, and a lazy list that is
 * mid-scroll consumes a touch before its rows see it. That is what
 * `PreviewZoomGestureTest` observed, and it is not something this handler does
 * (taking this handler's own consume away changed nothing) — the test pins it
 * from the outside, so a Compose change that stops it fails there.
 *
 * [scale] and [translationX] are read through [rememberUpdatedState] rather
 * than captured directly: `pointerInput(Unit)` never restarts this coroutine
 * (the key never changes, deliberately — restarting mid-gesture would drop
 * whatever the fingers were doing), so a plain parameter capture would freeze
 * both values at whatever they were on the very first composition. Every
 * *later* pinch — a second one, after the fingers lifted and came back —
 * would then start from that stale baseline instead of where the first one
 * left off. [awaitEachGesture]'s own loop calls back in for each new gesture,
 * which is exactly when the fresh value needs to be read.
 */
@Composable
internal fun Modifier.previewZoomGesture(
    scale: Float,
    translationX: Float,
    viewportWidth: () -> Float,
    listState: LazyListState,
    onScaleChange: (Float) -> Unit,
    onTranslationXChange: (Float) -> Unit
): Modifier {
    val scope = rememberCoroutineScope()
    val latestScale = rememberUpdatedState(scale)
    val latestTranslationX = rememberUpdatedState(translationX)
    // The platform's own fling limits, so a flick has to be as fast as it does
    // in any other scrolling surface on this device before it glides.
    val platformConfig = android.view.ViewConfiguration.get(LocalContext.current)
    val minimumFlingVelocity = platformConfig.scaledMinimumFlingVelocity.toFloat()
    val maximumFlingVelocity = platformConfig.scaledMaximumFlingVelocity.toFloat()
    return this.pointerInput(Unit) {
        var flingJob: Job? = null
        // The translation this handler last wrote. A fling writes it every frame,
        // and `latestTranslationX` only catches up after the next recomposition —
        // a touch that stops the fling in between would otherwise start from a
        // baseline a frame stale and make the content jump back.
        var writtenTranslationX = Float.NaN
        val publishTranslationX: (Float) -> Unit = {
            writtenTranslationX = it
            onTranslationXChange(it)
        }
        awaitEachGesture {
            val firstDown = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            // A touch on a gliding preview stops the glide.
            flingJob?.cancel()
            flingJob = null
            var currentScale = latestScale.value
            var currentTranslationX =
                if (writtenTranslationX.isNaN()) latestTranslationX.value else writtenTranslationX
            // Samples only while one finger pans: a pinch's movement is not a
            // throw, so a second finger joining discards what was collected.
            //
            // Fed through `addPointerInputChange`, the same entry point the
            // list's own scroll uses, so a throw measures the same here as it
            // does at scale 1 (#500, second report). It keeps the batched
            // in-between samples a fast touchscreen delivers, leaves the release
            // position out, and resets when the release comes long after the
            // last move. Adding the release as a sample by hand had made the
            // tracker read every flick as braking: a stationary point a few
            // milliseconds after a fast move pulls a least-squares fit down, and
            // the same flick glided about half as far zoomed as unzoomed.
            val velocityTracker = VelocityTracker()
            velocityTracker.addPointerInputChange(firstDown)
            var panning = false

            // A single finger while already zoomed is ambiguous: it could be
            // the start of a pan, or of a long-press text selection --
            // SelectionContainer's own gesture, which begins exactly the same
            // way. Losing the race is what #423's review caught: consuming
            // every single-finger move as pan the instant the scale passed 1
            // made selection unreachable while zoomed, contradicting the
            // "text selection keeps working" this feature was supposed to
            // keep true.
            //
            // This is a three-way race, not two: a second finger can join
            // before the first has moved or the timeout has fired, which is
            // exactly a pinch starting with staggered finger timing (or,
            // observed while pinning this down, is what a Compose test's
            // synthetic down()-then-down() sequence looks like even for a
            // deliberately simultaneous two-finger gesture).
            // `awaitLongPressOrCancellation` only watches one pointer, so it
            // cannot see that outcome -- it would sit waiting on finger one
            // and either time out into a false "long press" or miss the
            // pinch, which a regression test pinned to a real failure before
            // this was rewritten by hand, the same way `linkPressGestures`
            // below already does its own long-press race.
            if (currentScale > 1.01f) {
                var lifted = false
                try {
                    withTimeout(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) return@withTimeout // a pinch starting
                            val change = pressed.firstOrNull() ?: run {
                                lifted = true
                                return@withTimeout // lifted
                            }
                            // The slop a pan crosses is part of the throw.
                            velocityTracker.addPointerInputChange(change)
                            if ((change.position - firstDown.position).getDistance() > viewConfiguration.touchSlop) {
                                return@withTimeout // moved: a pan, not a long press
                            }
                        }
                    }
                } catch (_: PointerEventTimeoutCancellationException) {
                    // The timeout won: a genuine long press with nothing else
                    // happening. Nothing from this touch has been consumed,
                    // so SelectionContainer sees the same long press and
                    // takes it from here.
                    return@awaitEachGesture
                }
                // A lift is the whole gesture: the release was read by the race
                // above, so the do-while below would wait for an event that
                // belongs to the *next* touch and treat it as a continuation of
                // this one — consuming that touch's first event as a pan and
                // swallowing every second tap on a link or checkbox while zoomed
                // (found while adding #500's glide, which a stopping touch hits
                // immediately). The release itself is left unconsumed, so the
                // tap reaches the row under it either way.
                if (lifted) return@awaitEachGesture
                // Cancelled by a second finger joining (a pinch) or by movement
                // (a pan starting): both fall through to the ordinary per-event
                // handling below, unconsumed so far either way. The do-while
                // loop's next awaitPointerEvent call reads the event *after* the
                // one that ended the race — a few pixels of slop, or one frame
                // of a pinch's start, are all that gets skipped.
            }

            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pressed = event.changes.filter { it.pressed }
                when {
                    pressed.size >= 2 -> {
                        val centroid = event.calculateCentroid(useCurrent = false)
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        val oldScale = currentScale
                        val newScale = PreviewZoom.clampScale(oldScale * zoomChange)
                        if (centroid != Offset.Unspecified && newScale != oldScale) {
                            currentTranslationX = PreviewZoom.pivotTranslationX(
                                centroid.x, currentTranslationX, oldScale, newScale
                            )
                            val scrollDelta = PreviewZoom.pivotScrollDelta(centroid.y, oldScale, newScale)
                            if (scrollDelta != 0f) scope.launch { listState.scrollBy(scrollDelta) }
                        }
                        currentScale = newScale
                        currentTranslationX = PreviewZoom.clampTranslationX(
                            currentTranslationX + panChange.x, currentScale, viewportWidth()
                        )
                        if (panChange.y != 0f) {
                            scope.launch { listState.scrollBy(-panChange.y / currentScale) }
                        }
                        onScaleChange(currentScale)
                        publishTranslationX(currentTranslationX)
                        velocityTracker.resetTracking()
                        panning = false
                        event.changes.forEach { it.consume() }
                    }
                    pressed.size == 1 && currentScale > 1.01f -> {
                        val change = pressed.first()
                        val drag = change.positionChange()
                        currentTranslationX = PreviewZoom.clampTranslationX(
                            currentTranslationX + drag.x, currentScale, viewportWidth()
                        )
                        if (drag.y != 0f) {
                            scope.launch { listState.scrollBy(-drag.y / currentScale) }
                        }
                        publishTranslationX(currentTranslationX)
                        velocityTracker.addPointerInputChange(change)
                        panning = true
                        change.consume()
                    }
                    // The finger that was panning lifts. The tracker is told so
                    // it can tell a finger that rested before lifting from one
                    // that was thrown: a release long after the last move resets
                    // it to zero. The release position itself is not a sample.
                    pressed.isEmpty() && panning -> {
                        event.changes.firstOrNull { it.changedToUpIgnoreConsumed() }?.let {
                            velocityTracker.addPointerInputChange(it)
                        }
                    }
                    // At rest: scale 1, a single pointer. Nothing is consumed,
                    // so the list's own scroll and every row's own tap/link/
                    // selection handling see this exactly as before #423.
                }
            } while (event.changes.any { it.pressed })

            if (panning) {
                val velocity = velocityTracker.calculateVelocity(
                    Velocity(maximumFlingVelocity, maximumFlingVelocity)
                )
                if (hypot(velocity.x, velocity.y) >= minimumFlingVelocity) {
                    val decay = splineBasedDecay<Float>(this)
                    val flingScale = currentScale
                    val flingFrom = currentTranslationX
                    flingJob = scope.launch(GlideMotionDurationScale) {
                        flingZoomedPan(
                            velocity = velocity,
                            decay = decay,
                            scale = flingScale,
                            startTranslationX = flingFrom,
                            viewportWidth = viewportWidth(),
                            listState = listState,
                            onTranslationXChange = publishTranslationX
                        )
                    }
                }
            }
        }
    }
}

/**
 * The time scale a zoomed glide runs under: always real time, as the list's own
 * fling does (Compose's `DefaultFlingBehavior` runs under a scale fixed at 1).
 *
 * Without it the glide inherited the device's animator duration scale through
 * the composition's coroutine context — Developer options, Accessibility's
 * "Remove animations", some battery savers. At 0.5 the glide played twice as
 * fast; at 0 it jumped to where it would end in a single frame. That is the
 * "very quick movements that come to an instant halt" of #500's fourth report,
 * on a phone where the unzoomed list, immune to the setting, glided normally.
 * A glide is the content following a throw, not a decorative animation, so it
 * keeps the finger's own speed whatever that setting says.
 */
private object GlideMotionDurationScale : MotionDurationScale {
    override val scaleFactor: Float = 1f
}

/**
 * Keeps a zoomed preview moving after the finger that panned it lifts (#500).
 *
 * Input: the release [velocity] in screen px/s, the [decay] curve, the [scale]
 * and horizontal translation the pan ended at, the [viewportWidth] that clamps
 * the translation, and the [listState] that owns the vertical axis.
 * Output: nothing returned; each frame moves the content through
 * [onTranslationXChange] (horizontal) and [listState] (vertical), and the call
 * returns when the glide has stopped on its own or been cancelled.
 *
 * Core logic: one decay over the throw's speed, spread along the direction it
 * was thrown — the way `android.widget.Scroller` flings in two dimensions, and
 * the way a zoomed page in a browser glides. Each frame is applied
 * with the same arithmetic a drag uses — x as a clamped translation, y as a scroll
 * of `-dy / scale` list pixels. Reusing the drag's conversion is the point: a
 * glide must cover the distance a finger covering it would have, or the content
 * would visibly change speed at the moment of release.
 *
 * One decay rather than one per axis (#500, third report). The spline's distance
 * grows faster than its speed, so decaying x and y separately cut the smaller
 * component short: a mostly vertical flick's sideways part stopped after a
 * fraction of the glide, bending the path, and a diagonal flick covered well
 * under half the sideways distance a browser gives the same throw.
 *
 * It stops early only when a frame moved nothing on either axis, i.e. the content
 * has hit the corner it was thrown toward. Stopping when one axis reaches its edge
 * would cut a diagonal throw short — the other axis keeps the rest of the glide,
 * as a browser's does — and never stopping would spend frames on a decay that
 * can no longer show.
 *
 * The scroll runs inside [listState]'s own `scroll` block rather than through
 * `dispatchRawDelta`, so it takes the list's scroll lock and a later drag, find
 * jump or outline jump interrupts it the way it interrupts any other scroll
 * instead of fighting it for the position.
 */
internal suspend fun flingZoomedPan(
    velocity: Velocity,
    decay: DecayAnimationSpec<Float>,
    scale: Float,
    startTranslationX: Float,
    viewportWidth: Float,
    listState: LazyListState,
    onTranslationXChange: (Float) -> Unit
) {
    val speed = hypot(velocity.x, velocity.y)
    if (speed == 0f) return
    val directionX = velocity.x / speed
    val directionY = velocity.y / speed
    var translationX = startTranslationX
    var previous = 0f
    listState.scroll {
        AnimationState(initialValue = 0f, initialVelocity = speed)
            .animateDecay(decay) {
                val travelled = value - previous
                previous = value
                val stepX = travelled * directionX
                val stepY = travelled * directionY
                val nextX = PreviewZoom.clampTranslationX(translationX + stepX, scale, viewportWidth)
                val movedX = nextX != translationX
                translationX = nextX
                if (movedX) onTranslationXChange(nextX)
                val consumedY = if (stepY != 0f) scrollBy(-stepY / scale) else 0f
                if (travelled != 0f && !movedX && consumedY == 0f) cancelAnimation()
            }
    }
}

@Composable
fun PreviewLineRenderer(
    line: PreviewLine,
    isFirstBlock: Boolean = false,
    onWikilinkClick: (String) -> Unit = {},
    onImageLongPress: (path: String, currentAlt: String) -> Unit = { _, _ -> },
    onFootnoteRefClick: (String) -> Unit = {},
    onToggleTask: ((sourceLine: Int) -> Unit)? = null,
    /** Whether [PreviewLine.collapsibleId] has been toggled away from its parsed default (#403). */
    isSectionToggled: (Int) -> Boolean = { false },
    onToggleSection: (Int) -> Unit = {},
    pendingCompletedLines: Set<Int> = emptySet(),
    pendingStrikeAnimated: Boolean = true
) {
    if (line.blankLinesAbove > 0) {
        // One body line of space per extra blank line in the source (#658),
        // at the user's text size and line spacing.
        val bodyLine = MaterialTheme.typography.bodyLarge.lineHeight
        val gap = with(LocalDensity.current) {
            (bodyLine * line.fontScale * line.lineSpacing).toDp()
        } * line.blankLinesAbove
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.height(gap))
            PreviewLineRenderer(
                line = line.copy(blankLinesAbove = 0),
                isFirstBlock = isFirstBlock,
                onWikilinkClick = onWikilinkClick,
                onImageLongPress = onImageLongPress,
                onFootnoteRefClick = onFootnoteRefClick,
                onToggleTask = onToggleTask,
                isSectionToggled = isSectionToggled,
                onToggleSection = onToggleSection,
                pendingCompletedLines = pendingCompletedLines,
                pendingStrikeAnimated = pendingStrikeAnimated
            )
        }
        return
    }
    val inQuoteOrCallout = line.quoteDepth > 0 || line.callout != null
    val indent = ListIndentPerLevel * min(line.depth, MaxIndentDepth)
    val content: @Composable () -> Unit = {
        PreviewLineContent(
            line = line,
            isFirstBlock = isFirstBlock,
            onWikilinkClick = onWikilinkClick,
            onImageLongPress = onImageLongPress,
            onFootnoteRefClick = onFootnoteRefClick,
            onToggleTask = onToggleTask,
            isSectionToggled = isSectionToggled,
            onToggleSection = onToggleSection,
            pendingCompletedLines = pendingCompletedLines,
            pendingStrikeAnimated = pendingStrikeAnimated
        )
    }
    if (!inQuoteOrCallout) {
        if (indent == 0.dp) {
            // The common case pays for no extra layout node.
            content()
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = indent)
            ) {
                content()
            }
        }
        return
    }
    // Inside a quote or callout the list indent splits in two: the part the
    // container starts at moves the bars and the box, and only the rest
    // indents the row inside them (see PreviewLine.containerDepth).
    val outerIndent = ListIndentPerLevel * min(line.containerDepth, MaxIndentDepth)
    val innerIndent = ListIndentPerLevel * min((line.depth - line.containerDepth).coerceAtLeast(0), MaxIndentDepth)
    val bars = min(line.quoteDepth, MaxQuoteBars)
    val barColor = MaterialTheme.colorScheme.outlineVariant
    val calloutKind = line.callout?.let { CalloutKind.parse(it) }
    val callout = line.callout?.let { calloutVisuals(calloutKind, it) }
    var modifier = Modifier
        .fillMaxWidth()
        .padding(start = outerIndent)
    if (bars > 0) {
        modifier = modifier
            .drawBehind {
                val width = QuoteBarWidth.toPx()
                val step = QuoteBarStep.toPx()
                for (level in 0 until bars) {
                    drawRect(
                        color = barColor,
                        topLeft = Offset(level * step, 0f),
                        size = Size(width, size.height)
                    )
                }
            }
            .padding(start = QuoteBarStep * bars)
    }
    if (callout != null) {
        val isHeader = line.type == PreviewLineType.CALLOUT
        val top = if (isHeader) CalloutCorner else 0.dp
        val bottom = if (line.calloutEnd) CalloutCorner else 0.dp
        modifier = modifier
            .padding(top = if (isHeader) CalloutMargin else 0.dp, bottom = if (line.calloutEnd) CalloutMargin else 0.dp)
            .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
            .background(callout.containerColor)
            .padding(
                start = CalloutPaddingHorizontal,
                end = CalloutPaddingHorizontal,
                top = if (isHeader) CalloutPaddingVertical else 0.dp,
                bottom = if (line.calloutEnd) CalloutPaddingVertical else 0.dp
            )
    }
    Column(modifier = modifier.padding(start = innerIndent)) {
        if (callout != null) {
            CompositionLocalProvider(LocalPreviewBodyColor provides callout.contentColor) { content() }
        } else {
            content()
        }
    }
}

/**
 * The colour body text takes when nothing more specific is asked for. Unset
 * outside a callout; inside one it is the box's own content colour, the only
 * colour a scheme promises stays legible on that fill (#473).
 */
private val LocalPreviewBodyColor = compositionLocalOf { Color.Unspecified }

/**
 * "Strike through checked items" (#616): a checked task's text gets a line
 * through it as well as the muted colour. A local rather than a parameter
 * because only the editor's preview offers the setting; the file viewer and
 * every other caller keep the plain muted row.
 */
val LocalPreviewStrikeCheckedTasks = compositionLocalOf { false }

/**
 * [default] outside a callout; inside one, the box's own content colour.
 * Headings, completed tasks, links, inline code, footnote labels, a
 * `<details>` summary and a missing image's fallback text pick their own accent
 * colour, and an accent that reads on the page can vanish on a callout's fill
 * — the Monochrome scheme's NOTE fill is as dark as its primary (#473). Inside
 * a callout everything takes the one colour the fill is paired with; links
 * keep their underline.
 */
@Composable
private fun previewAccent(default: Color): Color = LocalPreviewBodyColor.current.takeOrElse { default }

@Composable
private fun PreviewLineContent(
    line: PreviewLine,
    isFirstBlock: Boolean,
    onWikilinkClick: (String) -> Unit,
    onImageLongPress: (path: String, currentAlt: String) -> Unit,
    onFootnoteRefClick: (String) -> Unit,
    onToggleTask: ((sourceLine: Int) -> Unit)?,
    isSectionToggled: (Int) -> Boolean = { false },
    onToggleSection: (Int) -> Unit = {},
    pendingCompletedLines: Set<Int> = emptySet(),
    pendingStrikeAnimated: Boolean = true
) {
    // Only a row that knows its own source line can be toggled; see
    // PreviewLine.sourceLine for why we refuse to guess (#219).
    val toggle: (() -> Unit)? = line.sourceLine?.let { source ->
        onToggleTask?.let { handler -> { handler(source) } }
    }
    val scale = line.fontScale
    val spacing = line.lineSpacing
    val scaled = scale != 1f || spacing != 1f
    when (line.type) {
        PreviewLineType.H1 -> FindableText(
            text = line.text,
            style = if (scaled) MaterialTheme.typography.headlineMedium.scaledBy(scale, spacing)
            else MaterialTheme.typography.headlineMedium,
            color = previewAccent(MaterialTheme.colorScheme.primary),
            modifier = Modifier.padding(top = headingTop(isFirstBlock, 24.dp), bottom = 8.dp)
        )
        PreviewLineType.H2 -> FindableText(
            text = line.text,
            style = if (scaled) MaterialTheme.typography.headlineSmall.scaledBy(scale, spacing)
            else MaterialTheme.typography.headlineSmall,
            color = previewAccent(MaterialTheme.colorScheme.secondary),
            modifier = Modifier.padding(top = headingTop(isFirstBlock, 20.dp), bottom = 6.dp)
        )
        PreviewLineType.H3 -> FindableText(
            text = line.text,
            style = if (scaled) MaterialTheme.typography.titleLarge.scaledBy(scale, spacing)
            else MaterialTheme.typography.titleLarge,
            color = previewAccent(MaterialTheme.colorScheme.secondary),
            modifier = Modifier.padding(top = headingTop(isFirstBlock, 16.dp), bottom = 4.dp)
        )
        // H4–H6 continue down the same type scale rather than getting a
        // treatment of their own. The last two also drop to the muted colour:
        // by that depth the heading is closer to a label than a section title,
        // and six visually distinct heading styles in one note is noise.
        PreviewLineType.H4 -> FindableText(
            text = line.text,
            style = if (scaled) MaterialTheme.typography.titleMedium.scaledBy(scale, spacing)
            else MaterialTheme.typography.titleMedium,
            color = previewAccent(MaterialTheme.colorScheme.secondary),
            modifier = Modifier.padding(top = headingTop(isFirstBlock, 12.dp), bottom = 4.dp)
        )
        PreviewLineType.H5 -> FindableText(
            text = line.text,
            style = if (scaled) MaterialTheme.typography.titleSmall.scaledBy(scale, spacing)
            else MaterialTheme.typography.titleSmall,
            color = previewAccent(MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.padding(top = headingTop(isFirstBlock, 10.dp), bottom = 2.dp)
        )
        PreviewLineType.H6 -> FindableText(
            text = line.text,
            style = if (scaled) MaterialTheme.typography.labelLarge.scaledBy(scale, spacing)
            else MaterialTheme.typography.labelLarge,
            color = previewAccent(MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.padding(top = headingTop(isFirstBlock, 8.dp), bottom = 2.dp)
        )
        PreviewLineType.BULLET -> InlineMarkdownText(
            line = line,
            leadingMarker = "• ",
            verticalPadding = listRowSpacing(line),
            onWikilinkClick = onWikilinkClick,
            onFootnoteRefClick = onFootnoteRefClick
        )
        PreviewLineType.CHECKBOX_DONE -> InlineMarkdownText(
            line = line,
            leadingMarker = taskNumber(line) + "☑ ",
            verticalPadding = listRowSpacing(line),
            color = previewAccent(MaterialTheme.colorScheme.onSurfaceVariant),
            onWikilinkClick = onWikilinkClick,
            onFootnoteRefClick = onFootnoteRefClick,
            onMarkerClick = toggle,
            strikeText = LocalPreviewStrikeCheckedTasks.current
        )
        PreviewLineType.CHECKBOX_TODO -> {
            val isPending = line.sourceLine != null && line.sourceLine in pendingCompletedLines
            InlineMarkdownText(
                line = line,
                leadingMarker = taskNumber(line) + if (isPending) "☑ " else "☐ ",
                verticalPadding = listRowSpacing(line),
                color = if (isPending) {
                    previewAccent(MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LocalPreviewBodyColor.current.takeOrElse { MaterialTheme.colorScheme.onBackground }
                },
                onWikilinkClick = onWikilinkClick,
                onFootnoteRefClick = onFootnoteRefClick,
                onMarkerClick = toggle,
                pendingComplete = isPending,
                animatePendingStrike = pendingStrikeAnimated
            )
        }
        PreviewLineType.CODE_BLOCK -> MarkdownCodeBlock(line.text, line.extra)
        PreviewLineType.BODY -> InlineMarkdownText(
            line = line,
            verticalPadding = ParagraphSpacing,
            onWikilinkClick = onWikilinkClick,
            onFootnoteRefClick = onFootnoteRefClick
        )
        // The bar down the left is drawn by PreviewLineRenderer, for every row
        // the quote holds; this row is only the quoted paragraph's text.
        PreviewLineType.BLOCKQUOTE -> InlineMarkdownText(
            line = line,
            verticalPadding = 4.dp,
            onWikilinkClick = onWikilinkClick,
            onFootnoteRefClick = onFootnoteRefClick
        )
        PreviewLineType.CALLOUT -> CalloutHeader(line)
        PreviewLineType.FRONTMATTER -> FrontmatterBlock(line.text)
        PreviewLineType.FOOTNOTE_DEF -> FootnoteDefRow(line)
        PreviewLineType.IMAGE -> AttachmentImage(line, onLongPress = onImageLongPress)
        PreviewLineType.TABLE -> line.tableData?.let {
            MarkdownTable(
                data = it,
                onWikilinkClick = onWikilinkClick,
                onFootnoteRefClick = onFootnoteRefClick
            )
        }
        PreviewLineType.ORDERED_LIST -> InlineMarkdownText(
            line = line,
            leadingMarker = "${line.extra ?: "1"}. ",
            verticalPadding = listRowSpacing(line),
            onWikilinkClick = onWikilinkClick,
            onFootnoteRefClick = onFootnoteRefClick
        )
        PreviewLineType.HORIZONTAL_RULE -> HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )
        PreviewLineType.COLLAPSIBLE_SUMMARY -> {
            val id = line.collapsibleId
            val defaultOpen = line.extra == CommonMarkPreviewAdapter.OPEN_MARKER
            val expanded = if (id != null && isSectionToggled(id)) !defaultOpen else defaultOpen
            // The default label for an empty <summary> is not the note's text, so
            // find neither counts nor highlights it (#417).
            val highlight = LocalPreviewFindHighlight.current.takeIf { line.text.isNotEmpty() }
            CompositionLocalProvider(LocalPreviewFindHighlight provides highlight) {
                CollapsibleSummaryRow(
                    text = line.text.ifEmpty { stringResource(R.string.collapsible_section_default_summary) },
                    completedTaskCount = line.completedTaskCount,
                    expanded = expanded,
                    position = id?.let { LocalSummaryPositions.current[it] },
                    onClick = { id?.let(onToggleSection) }
                )
            }
        }
        // Internal bookkeeping only -- stripped by CommonMarkPreviewAdapter
        // .applyCollapsibleRanges before a PreviewLine list ever reaches this
        // renderer. See PreviewLineType.COLLAPSIBLE_END's own doc comment.
        PreviewLineType.COLLAPSIBLE_END -> Unit
    }
}

@Composable
private fun CollapsibleSummaryRow(
    text: String,
    completedTaskCount: Int? = null,
    expanded: Boolean,
    position: SummaryPosition?,
    onClick: () -> Unit
) {
    // The ▾/▸ glyph is a visual-only cue; without this a screen reader
    // announces "double tap to activate" with no way to tell whether
    // activating it will open or close the section (a Codex review finding).
    val expandedLabel = stringResource(if (expanded) R.string.expanded else R.string.collapsed)
    // Two sections under the same title (often two with no <summary>, both
    // "Details") read identically otherwise, so the user can't tell which one
    // a double tap will open (#262). Sighted users have the layout for that.
    val stateLabel = if (position == null) {
        expandedLabel
    } else {
        stringResource(R.string.collapsible_section_state_position, expandedLabel, position.index, position.count)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .semantics { stateDescription = stateLabel }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // A plain glyph rather than a Material icon, matching how this file
        // already marks a checkbox (☑/☐) and a callout (ℹ/💡/…) instead of
        // reaching for the icon library.
        Text(
            text = if (expanded) "▾" else "▸",
            color = previewAccent(MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier
                .padding(end = 8.dp)
                .clearAndSetSemantics {}
        )
        FindableText(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = previewAccent(MaterialTheme.colorScheme.onSurface)
        )
        if (completedTaskCount != null) {
            val countSuffix = " ($completedTaskCount)"
            Text(
                text = countSuffix,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = previewAccent(MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
    }
}

@Composable
internal fun InlineMarkdownText(
    line: PreviewLine,
    onWikilinkClick: (String) -> Unit = {},
    onFootnoteRefClick: (String) -> Unit = {},
    /**
     * Plain prefix drawn before the inline content — used by list rows to put
     * the bullet / number / checkbox glyph ahead of the formatted text. Kept as
     * part of the same [androidx.compose.ui.text.AnnotatedString] (rather than a
     * separate Text) so wrapping and click offsets stay aligned.
     */
    leadingMarker: String = "",
    /**
     * Space above and below the row. Defaults to the tighter list rhythm; a
     * standalone paragraph passes [ParagraphSpacing] so prose breathes without
     * pulling list items apart from each other.
     */
    verticalPadding: Dp = ListRowSpacing,
    color: Color = LocalPreviewBodyColor.current.takeOrElse { MaterialTheme.colorScheme.onBackground },
    /**
     * When set, [leadingMarker] becomes a clickable region. Carried inside the
     * same AnnotatedString as the text rather than split into its own composable
     * so the row lays out exactly as before — the checklist goldens must not
     * move for a change that only adds an interaction (#219).
     */
    onMarkerClick: (() -> Unit)? = null,
    /** A line through the text, not the marker: a checked task with "Strike
     *  through checked items" on (#616). */
    strikeText: Boolean = false,
    /** True while this unchecked task is in the ~1 s cancellation window (#776). */
    pendingComplete: Boolean = false,
    /** Whether the pending strikethrough animates across the text (false when animator scale is 0). */
    animatePendingStrike: Boolean = true
) {
    val strikeProgress = if (!pendingComplete) {
        null
    } else if (!animatePendingStrike) {
        1f
    } else {
        val anim = remember(line.sourceLine) { Animatable(0f) }
        LaunchedEffect(line.sourceLine) {
            anim.snapTo(0f)
            anim.animateTo(1f, animationSpec = tween(durationMillis = PENDING_STRIKE_ANIMATION_MS))
        }
        anim.value
    }
    // Some line types (and the legacy hand-rolled parser) can leave segments
    // empty even when text is present — fall back to the raw text so we never
    // silently drop content.
    val segments = line.segments.ifEmpty {
        listOf(PreviewInlineSegment(line.text, PreviewInlineType.TEXT))
    }
    // Where a break inside a list item falls, counted in the row's text (marker
    // included). Those breaks become paragraph boundaries in withHangingIndent,
    // and the newline itself a zero-width space: a newline at a boundary would
    // draw an empty line there (#606). Same length, so every offset into the
    // text — find, links, the marker — stays where it was.
    val itemBreaks = if (leadingMarker.isEmpty()) emptyList() else buildList {
        var offset = leadingMarker.length
        for (segment in segments) {
            segment.text.forEachIndexed { i, c -> if (c == '\n') add(offset + i) }
            offset += segment.text.length
        }
    }
    val rowSegments = if (itemBreaks.isEmpty()) segments
    else segments.map { if ('\n' in it.text) it.copy(text = it.text.replace('\n', ITEM_BREAK)) else it }
    val unhighlighted = inlineAnnotatedString(
        segments = rowSegments,
        leadingMarker = leadingMarker,
        onWikilinkClick = onWikilinkClick,
        onFootnoteRefClick = onFootnoteRefClick,
        onMarkerClick = onMarkerClick,
        fontScale = line.fontScale
    ).let { text ->
        val bodyLength = text.length - leadingMarker.length
        if (bodyLength <= 0) {
            text
        } else if (strikeProgress != null) {
            val struckChars = (bodyLength * strikeProgress).roundToInt().coerceIn(0, bodyLength)
            if (struckChars <= 0) {
                text
            } else {
                AnnotatedString.Builder(text).apply {
                    addStyle(
                        SpanStyle(textDecoration = TextDecoration.LineThrough),
                        leadingMarker.length,
                        leadingMarker.length + struckChars
                    )
                }.toAnnotatedString()
            }
        } else if (strikeText) {
            AnnotatedString.Builder(text).apply {
                addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), leadingMarker.length, text.length)
            }.toAnnotatedString()
        } else {
            text
        }
    }
    val highlight = LocalPreviewFindHighlight.current
    val baseStyle = MaterialTheme.typography.bodyLarge
    val textStyle = (
        if (line.fontScale == 1f && line.lineSpacing == 1f) baseStyle
        else baseStyle.scaledBy(line.fontScale, line.lineSpacing)
        ).copy(color = color)
    val annotated = unhighlighted
        .withFindHighlights(highlight, searchStart = leadingMarker.length)
        .withHangingIndent(leadingMarker.length, hangingIndentFor(leadingMarker, textStyle), itemBreaks, textStyle.lineHeightStyle)
    val spacingPadding = lineSpacingPadding(line, baseStyle.lineHeight)
    val layout = remember { TextLayoutHolder() }
    // Links are now embedded as LinkAnnotations in `annotated`, so a plain Text
    // handles styling, clicks, and accessibility — no offset-mapped onClick.
    // The layout result is kept because copying a link's address on long press
    // has to map a touch back to a text offset (#386).
    Text(
        text = annotated,
        style = textStyle,
        onTextLayout = { layout.value = it },
        modifier = Modifier
            .padding(vertical = (verticalPadding + spacingPadding).coerceAtLeast(0.dp))
            .linkPressGestures(annotated, layout)
            .revealCurrentFindMatch(unhighlighted.text, highlight, layout, searchStart = leadingMarker.length)
    )
}

/**
 * How far a list row's wrapped lines start from its left edge: the width of
 * [marker] (`• `, `3. `, `☐ ` …) in [style], so they line up under the first
 * letter of the item rather than under the bullet (#606). Unspecified for a
 * row without a marker.
 *
 * Measured as the offset of a character placed after the marker, not as the
 * marker's own width, so the trailing space is counted the way the row itself
 * lays it out.
 */
@Composable
private fun hangingIndentFor(marker: String, style: androidx.compose.ui.text.TextStyle): TextUnit {
    if (marker.isEmpty()) return TextUnit.Unspecified
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(measurer, density, marker, style) {
        val result = measurer.measure(marker + "x", style)
        with(density) { result.getHorizontalPosition(marker.length, usePrimaryDirection = true).toSp() }
    }
}

/**
 * Indents every line of this row but its first by [indent], the width of the
 * leading marker that takes up the first [markerLength] characters (#606).
 *
 * [breaks] are the offsets of breaks inside the item (each now an [ITEM_BREAK]).
 * Each starts a new paragraph right after it, and those paragraphs take the
 * indent on their first line as well, so the item's text stays in one column.
 * The boundary itself is the line break, which is why the character there
 * must not be a newline: a newline at a boundary adds an empty line.
 *
 * Compose trims line-height padding at the top and bottom of every paragraph
 * ([lineHeightStyle]'s trim). Inside one item that would pull the lines on
 * either side of a break closer than the item's other lines, so only the row's
 * outer edges keep the trim; the boundaries inside it get none.
 */
internal fun AnnotatedString.withHangingIndent(
    markerLength: Int,
    indent: TextUnit,
    breaks: List<Int> = emptyList(),
    lineHeightStyle: LineHeightStyle? = null
): AnnotatedString {
    if (markerLength == 0 || !indent.isSpecified || length <= markerLength) return this
    val ends = breaks.map { it + 1 }.filter { it in 1 until length }.distinct().sorted() + length
    if (ends.size == 1) {
        return buildAnnotatedString {
            append(this@withHangingIndent)
            addStyle(ParagraphStyle(textIndent = TextIndent(firstLine = 0.sp, restLine = indent)), 0, length)
        }
    }
    val base = lineHeightStyle ?: LineHeightStyle.Default
    val trimsTop = base.trim == LineHeightStyle.Trim.Both || base.trim == LineHeightStyle.Trim.FirstLineTop
    val trimsBottom = base.trim == LineHeightStyle.Trim.Both || base.trim == LineHeightStyle.Trim.LastLineBottom
    return buildAnnotatedString {
        append(this@withHangingIndent)
        var start = 0
        ends.forEachIndexed { i, end ->
            val top = i == 0 && trimsTop
            val bottom = i == ends.lastIndex && trimsBottom
            val trim = when {
                top && bottom -> LineHeightStyle.Trim.Both
                top -> LineHeightStyle.Trim.FirstLineTop
                bottom -> LineHeightStyle.Trim.LastLineBottom
                else -> LineHeightStyle.Trim.None
            }
            addStyle(
                ParagraphStyle(
                    textIndent = TextIndent(firstLine = if (i == 0) 0.sp else indent, restLine = indent),
                    lineHeightStyle = LineHeightStyle(alignment = base.alignment, trim = trim)
                ),
                start,
                end
            )
            start = end
        }
    }
}

/** The clipboard outside the preview's selection wrapper, for copies of source text. */
private val LocalSourceClipboard = compositionLocalOf<ClipboardManager?> { null }

/**
 * Hands a copied selection to [delegate] with each [ITEM_BREAK] turned back
 * into the newline it stands for, so a list item copied from the preview
 * pastes on the lines it showed (Codex on #612). A zero-width space the note
 * itself contained becomes a newline too; that trade is accepted, as such a
 * character is rare and invisible either way.
 */
internal class ItemBreakRestoringClipboard(private val delegate: ClipboardManager) : ClipboardManager by delegate {
    override fun setText(annotatedString: AnnotatedString) {
        delegate.setText(
            if (ITEM_BREAK in annotatedString.text) AnnotatedString(annotatedString.text.replace(ITEM_BREAK, '\n'))
            else annotatedString
        )
    }
}

/** What a break inside a list item becomes: a zero-width space, see [withHangingIndent]. */
internal const val ITEM_BREAK = '\u200B'

/**
 * Returns this style with its font size and line height multiplied by [scale]
 * (#346), and the line height by [lineSpacing] as well (#561). Only called when
 * one of them is not 1f, so the default rendering keeps using the theme styles
 * untouched.
 */
private fun androidx.compose.ui.text.TextStyle.scaledBy(
    scale: Float,
    lineSpacing: Float
): androidx.compose.ui.text.TextStyle =
    copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale * lineSpacing)

/**
 * The padding a body-text row adds above and below itself for the line-spacing
 * setting (#561): half of what the setting adds to, or takes from, one line.
 *
 * Compose trims a text's line height above its first line and below its last,
 * so on its own the setting would move the wrapped lines of a paragraph but not
 * a one-line row — most list items. As padding, the gap between two rows
 * changes by as much as the gap between two lines, and the preview keeps its
 * rhythm (#340) at every setting.
 */
@Composable
private fun lineSpacingPadding(line: PreviewLine, lineHeight: TextUnit): Dp {
    if (line.lineSpacing == 1f) return 0.dp
    return with(LocalDensity.current) {
        (lineHeight * line.fontScale * (line.lineSpacing - 1f) / 2f).toDp()
    }
}

/**
 * Builds the [AnnotatedString] for a list of [PreviewInlineSegment]s, embedding
 * clickable [LinkAnnotation]s for links, wikilinks, and footnote refs. Shared by
 * [InlineMarkdownText] and the table-cell renderer so links behave the same
 * inside tables as anywhere else (#197).
 */
@Composable
private fun inlineAnnotatedString(
    segments: List<PreviewInlineSegment>,
    leadingMarker: String = "",
    onWikilinkClick: (String) -> Unit = {},
    onFootnoteRefClick: (String) -> Unit = {},
    onMarkerClick: (() -> Unit)? = null,
    /** Scales the only absolute size in here — the footnote ref (#346). */
    fontScale: Float = 1f
): AnnotatedString {
    // Captured by the LinkAnnotation click listeners built below, so it must be
    // resolved before buildAnnotatedString rather than at the Text call site.
    val context = LocalContext.current
    val onLocalLinkClick = LocalNoteLinkHandler.current
    val onAnchorClick = LocalAnchorHandler.current
    return buildAnnotatedString {
        if (leadingMarker.isNotEmpty()) {
            if (onMarkerClick == null) {
                append(leadingMarker)
            } else {
                // No styles: the checkbox already looks like a control, and
                // link colouring here would read as a hyperlink and change
                // every checklist golden.
                withLink(
                    LinkAnnotation.Clickable(
                        tag = TASK_MARKER_TAG,
                        linkInteractionListener = { onMarkerClick() }
                    )
                ) {
                    append(leadingMarker)
                }
            }
        }
        segments.forEach { segment ->
            when (segment.type) {
                PreviewInlineType.TEXT -> append(segment.text)
                PreviewInlineType.BOLD -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(segment.text)
                }
                PreviewInlineType.ITALIC -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(segment.text)
                }
                PreviewInlineType.BOLD_ITALIC -> withStyle(
                    SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
                ) {
                    append(segment.text)
                }
                PreviewInlineType.STRIKETHROUGH -> withStyle(
                    SpanStyle(textDecoration = TextDecoration.LineThrough)
                ) {
                    append(segment.text)
                }
                // `==text==` (#608): a marker-pen band behind the words. The
                // container/on-container pair keeps the text readable on it in
                // both themes and under Material You.
                PreviewInlineType.HIGHLIGHT -> withStyle(
                    highlightStyle(segment.highlightColor, MaterialTheme.colorScheme)
                ) {
                    append(segment.text)
                }
                PreviewInlineType.INLINE_CODE -> withStyle(
                    SpanStyle(
                        fontFamily = SystemFaces.monospace,
                        color = previewAccent(MaterialTheme.colorScheme.tertiary),
                        background = inlineCodeBackground(MaterialTheme.typography, MaterialTheme.colorScheme)
                    )
                ) {
                    append(segment.text)
                }
                PreviewInlineType.FOOTNOTE_REF -> {
                    val label = segment.text
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = FOOTNOTE_REF_TAG,
                            styles = TextLinkStyles(
                                SpanStyle(
                                    color = previewAccent(MaterialTheme.colorScheme.primary),
                                    // Superscript refs scale with the text-size
                                    // setting (#346); 11.sp is the theme's own
                                    // labelSmall, so the default is unchanged.
                                    fontSize = 11.sp * fontScale,
                                    baselineShift = BaselineShift.Superscript
                                )
                            ),
                            linkInteractionListener = { onFootnoteRefClick(label) }
                        )
                    ) {
                        append(segment.text)
                    }
                }
                PreviewInlineType.WIKILINK -> {
                    val target = segment.href ?: segment.text
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = WIKILINK_TAG,
                            styles = TextLinkStyles(
                                SpanStyle(
                                    color = previewAccent(MaterialTheme.colorScheme.primary),
                                    textDecoration = TextDecoration.Underline
                                )
                            ),
                            linkInteractionListener = {
                                // `[[#Heading]]` names a heading in this note (#608):
                                // scroll to it like `[text](#heading)` does, rather
                                // than create a note called "#Heading".
                                val heading = WikilinkExtractor.heading(target)
                                if (target.trimStart().startsWith('#') && heading != null && onAnchorClick != null) {
                                    onAnchorClick(headingSlug(heading))
                                } else {
                                    onWikilinkClick(target)
                                }
                            }
                        )
                    ) {
                        append(segment.text)
                    }
                }
                PreviewInlineType.LINK -> {
                    val href = segment.href.orEmpty()
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = LINK_TAG,
                            styles = TextLinkStyles(
                                SpanStyle(
                                    color = previewAccent(MaterialTheme.colorScheme.primary),
                                    textDecoration = TextDecoration.Underline
                                )
                            ),
                            linkInteractionListener = {
                                val localName = LocalMarkdownLink.fileName(href)
                                val attachment = AttachmentManager.relativePathOf(href)
                                if (href.startsWith("#")) {
                                    // In-note anchor: never a web address.
                                    onAnchorClick?.invoke(href.substring(1))
                                } else if (attachment != null) {
                                    // A file attached to the note (#620): the system
                                    // asks which app opens it. Before, this went to
                                    // the browser as `https://attachments/…`.
                                    if (!AttachmentManager.open(context, attachment)) {
                                        Toast.makeText(context, R.string.attachment_open_failed, Toast.LENGTH_LONG).show()
                                    }
                                } else if (localName != null && onLocalLinkClick != null) {
                                    onLocalLinkClick(localName)
                                } else {
                                    openExternalLink(context, href)
                                }
                            }
                        )
                    ) {
                        if (href.isBlank()) {
                            append(segment.text)
                        } else {
                            // Inside the LinkAnnotation the address is reachable
                            // only from the click listener's closure, and the
                            // long press that copies it (#386) has to find it by
                            // text offset instead — so it also rides along as a
                            // plain string annotation.
                            pushStringAnnotation(tag = LINK_HREF_TAG, annotation = href)
                            append(segment.text)
                            pop()
                        }
                    }
                }
            }
        }
    }
}

private const val WIKILINK_TAG = "wikilink"
private const val LINK_TAG = "link"

/**
 * Carries a link's address alongside its [LinkAnnotation] so [hrefAt] can
 * resolve the address under a long press (#386).
 */
private const val LINK_HREF_TAG = "link_href"
private val LocalNoteLinkHandler = compositionLocalOf<((String) -> Unit)?> { null }

/** Scrolls the preview to the heading a `#fragment` link names. */
private val LocalAnchorHandler = compositionLocalOf<((String) -> Unit)?> { null }

/**
 * The find highlight for the row being drawn (#417), or null while find is
 * closed. Provided per LazyColumn item rather than passed down, because the
 * text it applies to sits several renderers deep (a callout's body line, a
 * footnote definition) and none of those signatures otherwise need to know.
 */
private val LocalPreviewFindHighlight = compositionLocalOf<PreviewFindHighlight?> { null }

/**
 * A plain-text row piece that takes part in find (#417): its occurrences are
 * highlighted, and the current one is scrolled into view — see
 * [revealCurrentFindMatch]. With find closed it is an ordinary [Text].
 */
@Composable
private fun FindableText(
    text: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = androidx.compose.material3.LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null
) {
    val highlight = LocalPreviewFindHighlight.current
    val layout = remember { TextLayoutHolder() }
    Text(
        text = AnnotatedString(text).withFindHighlights(highlight),
        style = style,
        color = color,
        fontWeight = fontWeight,
        onTextLayout = { layout.value = it },
        modifier = modifier.revealCurrentFindMatch(text, highlight, layout)
    )
}

/**
 * Scrolls the current find match in this text into view (#417). Scrolling the
 * preview to the match's row is not enough on its own: in a row taller than
 * the screen — a long table, code block or paragraph — every match of that row
 * maps to the same LazyColumn item, and only the text's own layout knows where
 * the match sits.
 *
 * A reveal is a one-shot request: it fires only for a [PreviewFindHighlight.revealKey]
 * the list has not consumed yet, which the editor bumps once per step after
 * its own row scroll finishes. Keying on the match position instead would
 * also fire whenever the row is recomposed or recycled — scrolling past it on
 * the way to an outline heading, toggling a section above it, a selection
 * reset rebuilding the list — and pull the view back to the match each time.
 *
 * Must be the last modifier on the Text, so the requester's bounds are the
 * text layout's own coordinates.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.revealCurrentFindMatch(
    text: String,
    highlight: PreviewFindHighlight?,
    layout: TextLayoutHolder,
    searchStart: Int = 0
): Modifier {
    val current = highlight?.current ?: return this
    val start = findOccurrences(text.substring(searchStart.coerceAtMost(text.length)), highlight.query)
        .getOrNull(current)
        ?.plus(searchStart)
        ?: return this
    val end = start + highlight.query.length
    val requester = remember { BringIntoViewRequester() }
    val consumedRevealKey = LocalConsumedFindRevealKey.current
    val revealKey = highlight.revealKey
    LaunchedEffect(revealKey) {
        if (revealKey == consumedRevealKey.intValue) return@LaunchedEffect
        consumedRevealKey.intValue = revealKey
        // The layout can lag the composition that made this the current match
        // by a frame or two; give it a few before giving up.
        var result = layout.value
        var frames = 0
        while ((result == null || result.layoutInput.text.length < end) && frames < RevealLayoutFrames) {
            withFrameNanos { }
            result = layout.value
            frames++
        }
        if (result == null || result.layoutInput.text.length < end) return@LaunchedEffect
        val first = result.getBoundingBox(start)
        val last = result.getBoundingBox(end - 1)
        requester.bringIntoView(
            Rect(
                left = minOf(first.left, last.left),
                top = minOf(first.top, last.top),
                right = maxOf(first.right, last.right),
                bottom = maxOf(first.bottom, last.bottom)
            )
        )
    }
    return bringIntoViewRequester(requester)
}

private const val RevealLayoutFrames = 5

/**
 * The last [PreviewFindHighlight.revealKey] a row has acted on, shared across
 * the whole list so a recomposed or recycled row cannot reveal the same step
 * twice; see [revealCurrentFindMatch]. Starts at the editor's initial key, so
 * nothing is revealed until the first step asks for it.
 */
private val LocalConsumedFindRevealKey = compositionLocalOf { mutableIntStateOf(0) }

/**
 * Marks [highlight]'s occurrences in this text: a quiet background for every
 * match and the primary colour for the current one, the way the editor's
 * selection marks its current match. Returns the text untouched while find is
 * closed, so a preview without a query renders exactly as before.
 */
@Composable
private fun AnnotatedString.withFindHighlights(
    highlight: PreviewFindHighlight?,
    searchStart: Int = 0
): AnnotatedString {
    if (highlight == null) return this
    val scheme = MaterialTheme.colorScheme
    return highlightFindMatches(
        text = this,
        highlight = highlight,
        matchStyle = SpanStyle(background = scheme.tertiaryContainer, color = scheme.onTertiaryContainer),
        currentStyle = SpanStyle(background = scheme.primary, color = scheme.onPrimary),
        searchStart = searchStart
    )
}

/**
 * Lets a link long press restart the preview's selection — every row's
 * [SelectionContainer] sits under the epoch key several composables above the
 * row that handled the press (#696). Passing it down as a parameter would thread one callback through five
 * signatures that have no other reason to know about selection.
 */
private val LocalPreviewSelectionReset = compositionLocalOf<() -> Unit> { {} }

/**
 * Behind inline code: nothing, unless the body font is monospace — then the
 * face no longer sets code apart and colour alone would (#262). Same wash
 * as the editor's ([com.markleaf.notes.core.markdown.markdownSyntaxColors]).
 */
internal fun inlineCodeBackground(typography: Typography, scheme: ColorScheme): Color =
    if (typography.bodyLarge.fontFamily == SystemFaces.monospace) {
        scheme.onSurfaceVariant.copy(alpha = 0.1f)
    } else {
        Color.Unspecified
    }

/** A `<details>` section's place among the sections sharing its title: [index] of [count], 1-based. */
internal data class SummaryPosition(val index: Int, val count: Int)

private val LocalSummaryPositions = compositionLocalOf<Map<Int, SummaryPosition>> { emptyMap() }

/**
 * For every `<details>` summary whose title another summary in [lines] shares,
 * keyed by [PreviewLine.collapsibleId], its position among them in document
 * order. A summary with a title of its own is absent: it needs no cue.
 *
 * Titles are compared as a screen reader would say them — an empty summary
 * as [defaultLabel], case and surrounding space ignored.
 */
internal fun collidingSummaryPositions(
    lines: List<PreviewLine>,
    defaultLabel: String
): Map<Int, SummaryPosition> {
    val groups = lines
        .filter { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY && it.collapsibleId != null }
        .groupBy { it.text.ifEmpty { defaultLabel }.trim().lowercase() }
    val out = HashMap<Int, SummaryPosition>()
    for (group in groups.values) {
        if (group.size < 2) continue
        group.forEachIndexed { index, line ->
            out[line.collapsibleId!!] = SummaryPosition(index + 1, group.size)
        }
    }
    return out
}

/**
 * Holds the latest [TextLayoutResult] for a preview row without making it
 * state. The long-press gesture reads it only once a press arrives, and a row
 * that recomposed on every layout pass would be a real cost in a note that
 * renders hundreds of them.
 */
private class TextLayoutHolder {
    var value: TextLayoutResult? = null
}

/**
 * Owns the press on a link: a tap opens it, a long press copies its address to
 * the clipboard (#386). The preview shows a link's label and never its target,
 * so until now the address was reachable only by leaving preview and reading
 * the raw Markdown.
 *
 * Both halves have to live here together. The press is claimed on the Initial
 * pass, before the two handlers that sit *inside* this Text — the selection
 * detector and the LinkAnnotation's own clickable — get to look at it, because
 * neither can be called off later: a long press that only raced them ended up
 * copying the address while the browser opened over the note and selection
 * handles rose over the link. Claiming it means the tap has to be answered here
 * as well, since the LinkAnnotation will no longer see one. Its listener stays
 * for the accessibility path, which never goes through this gesture.
 *
 * Away from a link nothing is consumed, so ordinary text keeps the selection
 * this preview now offers, and a drag that starts on a link still scrolls: the
 * scrolling container consumes the movement, which reads here as a cancelled
 * press.
 */
@Composable
private fun Modifier.linkPressGestures(
    annotated: AnnotatedString,
    layout: TextLayoutHolder
): Modifier {
    // Most rows carry no link; those pay for no pointer handler at all.
    if (annotated.getStringAnnotations(LINK_HREF_TAG, 0, annotated.length).isEmpty()) {
        return this
    }
    val clipboard = LocalSourceClipboard.current ?: LocalClipboardManager.current
    val context = LocalContext.current
    val copiedMessage = stringResource(R.string.preview_link_address_copied)
    val onAddressCopied = LocalPreviewSelectionReset.current
    return this.pointerInput(annotated) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial
            )
            val href = hrefAt(annotated, layout.value, down.position)
                ?: return@awaitEachGesture
            // Nothing is consumed until the long press is certain. Consuming
            // sooner reaches further than intended: the scrolling container
            // reads a consumed pointer as its gesture being called off, so an
            // early claim here left a drag that started on a link unable to
            // scroll the preview at all.
            var longPressed = false
            try {
                // The platform's own threshold, not a shortened one. Deciding
                // early would make a slow tap — released after 400ms, say, but
                // before Android calls it a long press — copy the address
                // instead of opening the link.
                withTimeout(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: return@withTimeout
                        // Lifted before the timeout: a tap, which belongs to
                        // the LinkAnnotation's own click listener.
                        if (!change.pressed) return@withTimeout
                        // A finger that has travelled is no longer resting on
                        // the link, whether or not anything else claimed the
                        // movement — sliding off a link sideways is not a
                        // vertical scroll, so nothing would consume it, and
                        // without this the address would still be copied when
                        // the timeout came round.
                        if ((change.position - down.position).getDistance() >
                            viewConfiguration.touchSlop
                        ) {
                            return@withTimeout
                        }
                        // Someone else claiming the movement means the press
                        // became a scroll. Only movement counts: the press
                        // itself arrives here already consumed, because the
                        // link's tap detector — inside this Text, so ahead of
                        // this node on the Main pass — consumes every down it
                        // sees.
                        if (change.positionChanged() && change.isConsumed) {
                            return@withTimeout
                        }
                    }
                }
            } catch (_: PointerEventTimeoutCancellationException) {
                longPressed = true
            }
            if (!longPressed) return@awaitEachGesture
            clipboard.setText(AnnotatedString(href))
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                // Android 13 and up shows its own clipboard confirmation, and a
                // toast on top of that says the same thing twice.
                Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
            }
            onAddressCopied()
            // From here the press is this gesture's, and it is claimed on the
            // Initial pass: the LinkAnnotation's own click handling lives
            // *inside* this Text, so on the Main pass it would see the release
            // first and open the link on the way out of a press meant to copy.
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}

/**
 * The link address under [position] in the laid-out text, or null when the
 * point falls outside the text or onto a stretch that is not a link.
 */
private fun hrefAt(
    annotated: AnnotatedString,
    layout: TextLayoutResult?,
    position: Offset
): String? {
    val result = layout ?: return null
    if (position.y < 0f || position.y > result.size.height.toFloat()) return null
    val line = result.getLineForVerticalPosition(position.y)
    // Without this, a press past the end of a short line would be pulled back
    // onto that line's last character by getOffsetForPosition.
    if (position.x < result.getLineLeft(line) || position.x > result.getLineRight(line)) {
        return null
    }
    // getOffsetForPosition returns a *cursor* offset, rounding to whichever side
    // of the glyph is nearer, so the character actually under the finger is
    // whichever of the two candidates has the press inside its box.
    val cursor = result.getOffsetForPosition(position)
    val index = intArrayOf(cursor, cursor - 1).firstOrNull { candidate ->
        candidate >= 0 && candidate < annotated.length &&
            result.getBoundingBox(candidate).let {
                position.x >= it.left && position.x <= it.right
            }
    } ?: return null
    return annotated.getStringAnnotations(LINK_HREF_TAG, index, index).firstOrNull()?.item
}
private const val FOOTNOTE_REF_TAG = "footnote_ref"
private const val TASK_MARKER_TAG = "task_marker"
private const val PENDING_STRIKE_ANIMATION_MS = 280

/** `"3. "` for a numbered task (`3. [ ] …`), nothing for a bulleted one. */
private fun taskNumber(line: PreviewLine): String = line.extra?.let { "$it. " }.orEmpty()

/**
 * The index in [lines] of the heading a `#fragment` link points at, or -1.
 *
 * Headings are named the way GitHub names them ([headingSlug]), numbering
 * repeats in document order (`intro`, `intro-1`, …), so a link written for a
 * README on GitHub lands on the same heading here. The fragment may arrive
 * percent-encoded (`#%ED%95%9C`), and is compared case-insensitively.
 *
 * The note's own headings are numbered first. A `Completed` section that exists
 * only in Preview has no source line and is not in the file, so it counts only
 * when no written heading answers to the link.
 */
internal fun findHeadingAnchorIndex(lines: List<PreviewLine>, fragment: String): Int {
    val wanted = percentDecode(fragment).lowercase()
    if (wanted.isEmpty()) return -1
    val written = anchorIndexAmong(lines, wanted) { !it.isCompletedSection || it.sourceLine != null }
    return if (written >= 0) written else anchorIndexAmong(lines, wanted) { true }
}

private fun anchorIndexAmong(
    lines: List<PreviewLine>,
    wanted: String,
    counts: (PreviewLine) -> Boolean
): Int {
    val seen = HashMap<String, Int>()
    lines.forEachIndexed { index, line ->
        if (line.type !in HEADING_TYPES && !line.isCompletedSection) return@forEachIndexed
        if (!counts(line)) return@forEachIndexed
        val base = headingSlug(line.text)
        val count = seen[base] ?: 0
        seen[base] = count + 1
        val slug = if (count == 0) base else "$base-$count"
        if (slug == wanted) return index
    }
    return -1
}

private val HEADING_TYPES = setOf(
    PreviewLineType.H1, PreviewLineType.H2, PreviewLineType.H3,
    PreviewLineType.H4, PreviewLineType.H5, PreviewLineType.H6
)

/**
 * GitHub's anchor for a heading: lower-cased, every character that is not a
 * letter, digit, mark, space, `-` or `_` dropped, and each space turned into
 * `-` (runs are not collapsed — `a  b` is `a--b` there too).
 */
internal fun headingSlug(text: String): String = buildString {
    for (c in text.trim().lowercase()) {
        when {
            c == ' ' -> append('-')
            c == '-' || c == '_' || c.isLetterOrDigit() -> append(c)
            Character.getType(c) == Character.NON_SPACING_MARK.toInt() ||
                Character.getType(c) == Character.COMBINING_SPACING_MARK.toInt() -> append(c)
        }
    }
}

/** `%XX` sequences as UTF-8; anything malformed is left as written. */
private fun percentDecode(text: String): String {
    if ('%' !in text) return text
    val bytes = java.io.ByteArrayOutputStream()
    var i = 0
    while (i < text.length) {
        val c = text[i]
        val hex = if (c == '%' && i + 2 < text.length) {
            text.substring(i + 1, i + 3)
                .takeIf { pair -> pair.all { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' } }
                ?.toInt(16)
        } else {
            null
        }
        if (hex != null) {
            bytes.write(hex)
            i += 3
        } else {
            bytes.write(c.toString().toByteArray(Charsets.UTF_8))
            i++
        }
    }
    return bytes.toString(Charsets.UTF_8.name())
}

internal data class CollapsedJumpTarget(
    val visibleIndex: Int,
    val idsToToggle: Set<Int>,
    val expectedTotalItems: Int
)

/**
 * Resolves a jump to [lineIndex] in the full [lines] list, computing which
 * enclosing `<details>` or `Completed` sections must be toggled open first so
 * the target row becomes visible. Returns null when [lineIndex] is out of
 * bounds or unreachable.
 */
internal fun resolveCollapsedJump(
    lines: List<PreviewLine>,
    toggledSectionIds: Set<Int>,
    lineIndex: Int
): CollapsedJumpTarget? {
    if (lineIndex !in lines.indices) return null
    val expandedEnclosing = expandSectionsFor(lines, toggledSectionIds, lineIndex)
    val targetLine = lines[lineIndex]
    val expanded = if (
        targetLine.type == PreviewLineType.COLLAPSIBLE_SUMMARY &&
        targetLine.isCompletedSection &&
        targetLine.collapsibleId != null
    ) {
        val id = targetLine.collapsibleId
        val defaultOpen = targetLine.extra == CommonMarkPreviewAdapter.OPEN_MARKER
        val isOpen = if (id in expandedEnclosing) !defaultOpen else defaultOpen
        if (isOpen) {
            expandedEnclosing
        } else if (id in expandedEnclosing) {
            expandedEnclosing - id
        } else {
            expandedEnclosing + id
        }
    } else {
        expandedEnclosing
    }
    val targetVisibleIndices = visiblePreviewLineIndices(lines, expanded)
    val visibleIndex = targetVisibleIndices.indexOf(lineIndex)
    if (visibleIndex < 0) return null
    val idsToToggle = (expanded - toggledSectionIds) + (toggledSectionIds - expanded)
    return CollapsedJumpTarget(
        visibleIndex = visibleIndex,
        idsToToggle = idsToToggle,
        expectedTotalItems = targetVisibleIndices.size
    )
}

/**
 * Returns the index of the first `FOOTNOTE_DEF` line whose label matches [label],
 * or -1 if none. Lifted out of [MarkdownPreviewList] so it can be unit-tested.
 */
internal fun findFootnoteDefIndex(lines: List<PreviewLine>, label: String): Int =
    lines.indexOfFirst { line ->
        line.type == PreviewLineType.FOOTNOTE_DEF && line.extra == label
    }

/**
 * Whether [id] (a [PreviewLine.collapsibleId]) is currently expanded (#403):
 * its parsed default (`<details open>` or not, carried on the summary row's
 * own [PreviewLine.extra]) flipped once if the user has toggled it. Tracking
 * the toggle as a delta rather than storing the absolute open/closed set is
 * what lets a `<details>` typed into the note default to collapsed with
 * nothing having to seed the set first.
 */
internal fun isSectionExpanded(
    defaultOpenById: Map<Int, Boolean>,
    toggledSectionIds: Set<Int>,
    id: Int
): Boolean {
    val defaultOpen = defaultOpenById[id] ?: true
    return if (id in toggledSectionIds) !defaultOpen else defaultOpen
}

/**
 * [lines] filtered down to what is actually visible with [toggledSectionIds]
 * applied — every row still shows unless one of its enclosing `<details>`
 * sections ([PreviewLine.collapsibleIds]) is currently collapsed. Used both
 * for what [MarkdownPreviewList] actually lays out in its `LazyColumn` and
 * for [extractHeadings]/[findFootnoteDefIndex] callers outside this file
 * (`EditorScreen`'s outline) to compute indices into the *same* list that is
 * actually on screen, since a heading inside a collapsed section is not a
 * jump target until it is expanded.
 */
internal fun visiblePreviewLines(lines: List<PreviewLine>, toggledSectionIds: Set<Int>): List<PreviewLine> =
    visiblePreviewLineIndices(lines, toggledSectionIds).map { lines[it] }

/**
 * The indices into [lines] of the rows [visiblePreviewLines] keeps, in order.
 * Find-in-note (#417) needs these to map a match in the full list onto the
 * LazyColumn item that draws it.
 */
internal fun visiblePreviewLineIndices(lines: List<PreviewLine>, toggledSectionIds: Set<Int>): List<Int> {
    val summaries = lines.filter { it.type == PreviewLineType.COLLAPSIBLE_SUMMARY }
    if (summaries.isEmpty()) return lines.indices.toList()
    val defaultOpenById = summaries.associate { (it.collapsibleId ?: -1) to (it.extra == CommonMarkPreviewAdapter.OPEN_MARKER) }
    return lines.indices.filter { index ->
        lines[index].collapsibleIds.all { id -> isSectionExpanded(defaultOpenById, toggledSectionIds, id) }
    }
}

/**
 * A heading entry for the table of contents: its [index] into the rendered
 * [PreviewLine] list (so the same `animateScrollToItem` used for footnote jumps
 * lands on the heading), the display [text], and the [level] (1..6).
 *
 * [sourceLine] is the 0-based line the heading occupies in the note's own text.
 * The rendered index can only ever scroll the preview; jumping while the user
 * is *editing* needs a caret position, which is what this resolves to (#215).
 * Null when the parser could not attribute a line — the jump is then dropped
 * rather than aimed at a guess.
 */
data class TocHeading(
    val index: Int,
    val text: String,
    val level: Int,
    val sourceLine: Int? = null
)

/**
 * Extracts the H1–H6 outline from rendered [lines] for the table of contents.
 * The index matches the LazyColumn item index, so tapping an entry can scroll the
 * preview to that heading. Lifted out of the UI so it can be unit-tested.
 */
internal fun extractHeadings(lines: List<PreviewLine>): List<TocHeading> =
    lines.mapIndexedNotNull { index, line ->
        if (line.isCompletedSection) return@mapIndexedNotNull null
        val level = when (line.type) {
            PreviewLineType.H1 -> 1
            PreviewLineType.H2 -> 2
            PreviewLineType.H3 -> 3
            PreviewLineType.H4 -> 4
            PreviewLineType.H5 -> 5
            PreviewLineType.H6 -> 6
            else -> null
        }
        level?.let {
            TocHeading(
                index = index,
                text = line.text,
                level = it,
                sourceLine = line.sourceLine
            )
        }
    }

/**
 * A highlight's band and text colour (#608). With no colour of its own it is
 * the theme's container/on-container pair, which keeps the text readable in
 * both themes and under Material You. A coloured one is laid over the page
 * first, so a translucent colour (`#FFB8EBA6`, `==🔴 …==`) shows the way it
 * does in Obsidian, and the text is black or white, whichever stands out more
 * on what the band became: one of the two always clears 4.5:1.
 */
internal fun highlightStyle(color: Long?, colors: androidx.compose.material3.ColorScheme): SpanStyle {
    if (color == null) {
        return SpanStyle(background = colors.tertiaryContainer, color = colors.onTertiaryContainer)
    }
    val band = Color(color).compositeOver(colors.background)
    // Black's contrast is (L + 0.05) / 0.05 and white's 1.05 / (L + 0.05);
    // they are equal where (L + 0.05)² = 0.0525.
    val light = (band.luminance() + 0.05f).let { it * it } > 0.0525f
    return SpanStyle(background = band, color = if (light) Color.Black else Color.White)
}

/**
 * Launch the system browser (or whatever else handles the URI scheme) for an
 * external markdown link. Silent no-op for empty or malformed targets so
 * tapping never crashes — there's no INTERNET permission in our app, so we're
 * just handing the URI off to another app via the standard intent.
 */
private fun openExternalLink(context: android.content.Context, href: String) {
    if (href.isBlank()) return
    val normalized = if (
        href.startsWith("http://") || href.startsWith("https://") ||
        href.startsWith("mailto:") || href.startsWith("tel:")
    ) {
        href
    } else if (href.contains("://")) {
        href // any other explicit scheme — leave to the system
    } else {
        // Bare hostname like "markleaf.app" — assume https.
        "https://$href"
    }
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(normalized))
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

/**
 * A callout's header: its icon and label. The box around it and around the
 * body rows below is drawn by [PreviewLineRenderer], so the body is ordinary
 * rows — links, lists and code inside a callout render as they do anywhere.
 */
@Composable
private fun CalloutHeader(line: PreviewLine) {
    val raw = line.extra.orEmpty()
    val visuals = calloutVisuals(CalloutKind.parse(raw), raw)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = if (line.calloutEnd) 0.dp else 4.dp)
    ) {
        Text(text = visuals.icon, color = visuals.contentColor)
        Spacer(Modifier.width(8.dp))
        if (line.text.isNotBlank()) {
            // A title the author wrote (`> [!TIP] Title`) replaces the type's
            // label, as in Obsidian. It is the note's text, so find sees it.
            FindableText(
                text = line.text,
                style = MaterialTheme.typography.labelLarge,
                color = visuals.contentColor,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Text(
                text = visuals.label,
                style = MaterialTheme.typography.labelLarge,
                color = visuals.contentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun calloutVisuals(kind: CalloutKind?, raw: String): CalloutVisuals {
    val colors = calloutColors(kind, MaterialTheme.colorScheme)
    val (label, icon) = when (kind) {
        CalloutKind.NOTE -> stringResource(R.string.callout_note) to "ℹ"
        CalloutKind.TIP -> stringResource(R.string.callout_tip) to "💡"
        CalloutKind.IMPORTANT -> stringResource(R.string.callout_important) to "★"
        CalloutKind.WARNING -> stringResource(R.string.callout_warning) to "⚠"
        CalloutKind.CAUTION -> stringResource(R.string.callout_caution) to "⛔"
        null -> raw to "•"
    }
    return CalloutVisuals(colors.container, colors.content, label, icon)
}

/**
 * The fill of a callout and the colour of everything drawn on it — icon, label
 * and body. The content colour is always the fill's own `on…Container` role,
 * the only pairing a colour scheme promises to keep legible. The label used to
 * take the accent (`primary`, `error`, …) and the body the page's
 * `onBackground`, which happen to contrast in Markleaf green and the usual
 * Material You schemes but not in the Monochrome one: there `primaryContainer`
 * is dark in light mode and light in dark mode, so the body read dark-on-dark
 * or light-on-light (#473).
 */
internal fun calloutColors(kind: CalloutKind?, scheme: ColorScheme): CalloutColors = when (kind) {
    CalloutKind.NOTE -> CalloutColors(scheme.primaryContainer, scheme.onPrimaryContainer)
    CalloutKind.TIP -> CalloutColors(scheme.secondaryContainer, scheme.onSecondaryContainer)
    CalloutKind.IMPORTANT -> CalloutColors(scheme.tertiaryContainer, scheme.onTertiaryContainer)
    CalloutKind.WARNING, CalloutKind.CAUTION ->
        CalloutColors(scheme.errorContainer, scheme.onErrorContainer)
    null -> CalloutColors(scheme.surfaceVariant, scheme.onSurfaceVariant)
}

internal data class CalloutColors(val container: Color, val content: Color)

private data class CalloutVisuals(
    val containerColor: Color,
    val contentColor: Color,
    val label: String,
    val icon: String
)

@Composable
private fun MarkdownTable(
    data: TableData,
    onWikilinkClick: (String) -> Unit = {},
    onFootnoteRefClick: (String) -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(scheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        // Find highlights (#417) count occurrences across every cell, header
        // first and then row by row, in the order previewFindParts lists them;
        // each row starts counting after the cells above it.
        val highlight = LocalPreviewFindHighlight.current
        val occurrencesBeforeRow = remember(data, highlight?.query) {
            val query = highlight?.query ?: return@remember emptyList<Int>()
            val cellCounts = previewFindParts(PreviewLine("", PreviewLineType.TABLE, tableData = data))
                .map { findOccurrences(it, query).size }
            // One pass: occurrences before each row, header first. Summing a
            // growing prefix per row would be quadratic in a large table.
            val rowSizes = listOf(data.headers.size) + data.rows.map { it.size }
            var cell = 0
            var occurrences = 0
            buildList {
                add(0)
                rowSizes.forEach { size ->
                    repeat(size) { occurrences += cellCounts.getOrElse(cell++) { 0 } }
                    add(occurrences)
                }
            }
        }
        // Header row
        TableRow(
            cells = data.headers,
            cellSegments = data.headerSegments,
            alignments = data.alignments,
            background = scheme.surfaceVariant,
            textColor = scheme.onSurface,
            bold = true,
            highlight = highlight?.after(occurrencesBeforeRow.getOrElse(0) { 0 }),
            onWikilinkClick = onWikilinkClick,
            onFootnoteRefClick = onFootnoteRefClick
        )
        // Body rows — divider between each, slight zebra-stripe via alpha
        data.rows.forEachIndexed { index, row ->
            HorizontalDivider(
                color = scheme.outlineVariant.copy(alpha = 0.4f),
                thickness = 1.dp
            )
            TableRow(
                cells = row,
                cellSegments = data.rowSegments.getOrElse(index) { emptyList() },
                alignments = data.alignments,
                background = if (index % 2 == 0) {
                    androidx.compose.ui.graphics.Color.Transparent
                } else {
                    scheme.surfaceVariant.copy(alpha = 0.3f)
                },
                textColor = scheme.onBackground,
                bold = false,
                highlight = highlight?.after(occurrencesBeforeRow.getOrElse(index + 1) { 0 }),
                onWikilinkClick = onWikilinkClick,
                onFootnoteRefClick = onFootnoteRefClick
            )
        }
    }
}

@Composable
private fun TableRow(
    cells: List<String>,
    cellSegments: List<List<PreviewInlineSegment>>,
    alignments: List<TableAlignment>,
    background: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
    bold: Boolean,
    highlight: PreviewFindHighlight?,
    onWikilinkClick: (String) -> Unit,
    onFootnoteRefClick: (String) -> Unit
) {
    var consumed = 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .padding(vertical = 6.dp)
    ) {
        cells.forEachIndexed { col, cell ->
            val alignment = alignments.getOrElse(col) { TableAlignment.LEFT }
            // Cells with parsed segments go through the same LinkAnnotation
            // machinery as body text so links stay tappable (#197); cells
            // without segment data (hand-built TableData) render the plain
            // string exactly as before.
            val segments = cellSegments.getOrElse(col) { emptyList() }
            val plain = if (segments.isEmpty()) {
                AnnotatedString(cell)
            } else {
                inlineAnnotatedString(
                    segments = segments,
                    onWikilinkClick = onWikilinkClick,
                    onFootnoteRefClick = onFootnoteRefClick
                )
            }
            val cellHighlight = highlight?.after(consumed)
            val content = plain.withFindHighlights(cellHighlight)
            if (highlight != null) consumed += findOccurrences(plain.text, highlight.query).size
            val layout = remember { TextLayoutHolder() }
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                color = textColor,
                fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = when (alignment) {
                    TableAlignment.LEFT -> androidx.compose.ui.text.style.TextAlign.Start
                    TableAlignment.CENTER -> androidx.compose.ui.text.style.TextAlign.Center
                    TableAlignment.RIGHT -> androidx.compose.ui.text.style.TextAlign.End
                },
                onTextLayout = { layout.value = it },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
                    // A link in a table cell copies its address like any other
                    // (#386), same as it became tappable like any other (#197).
                    .linkPressGestures(content, layout)
                    .revealCurrentFindMatch(plain.text, cellHighlight, layout)
            )
        }
    }
}

@Composable
private fun FrontmatterBlock(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        FindableText(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = SystemFaces.monospace),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AttachmentImage(
    line: PreviewLine,
    onLongPress: (path: String, currentAlt: String) -> Unit
) {
    val context = LocalContext.current
    val destination = line.extra.orEmpty()
    val resolved = remember(destination) {
        AttachmentManager.resolveFile(context, destination)
    }
    if (resolved != null) {
        // Opted out of the preview's selection (#386): there is no text here to
        // select, and the long press this image already owns — editing its alt
        // text — must not have to win a race against the selection gesture.
        DisableSelection {
            AsyncImage(
                model = ImageRequest.Builder(context).data(resolved).build(),
                contentDescription = line.text.ifEmpty { destination },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        onClick = {},
                        onLongClick = { onLongPress(destination, line.text) }
                    )
            )
        }
    } else {
        FindableText(
            text = unresolvedImageText(line.text, destination),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = SystemFaces.monospace),
            color = previewAccent(MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.padding(vertical = 4.dp)
        )
    }
}

@Composable
private fun FootnoteDefRow(line: PreviewLine) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            text = "[^${line.extra}]",
            style = MaterialTheme.typography.labelMedium,
            color = previewAccent(MaterialTheme.colorScheme.primary),
            modifier = Modifier.padding(end = 6.dp)
        )
        InlineMarkdownText(line.copy(type = PreviewLineType.BODY))
    }
}

@Composable
private fun MarkdownCodeBlock(text: String, language: String?) {
    val scheme = MaterialTheme.colorScheme
    val clipboard = LocalSourceClipboard.current ?: LocalClipboardManager.current
    val context = LocalContext.current
    val copiedMessage = stringResource(R.string.preview_code_copied)
    val copyLabel = stringResource(R.string.copy_code_block)
    val displayLanguage = language?.trim()?.takeIf { it.isNotEmpty() }
    // Token-type → color. Reuses the theme palette so dark / light / Material You
    // all coordinate. Unknown languages fall through to TEXT (onSurfaceVariant).
    val annotated = remember(text, language, scheme) {
        val tokens = SyntaxHighlighter.tokenize(text, language)
        buildAnnotatedString {
            tokens.forEach { token ->
                val color = when (token.type) {
                    SyntaxHighlighter.TokenType.KEYWORD -> scheme.primary
                    SyntaxHighlighter.TokenType.STRING -> scheme.secondary
                    SyntaxHighlighter.TokenType.NUMBER -> scheme.tertiary
                    SyntaxHighlighter.TokenType.COMMENT -> scheme.onSurfaceVariant.copy(alpha = 0.6f)
                    SyntaxHighlighter.TokenType.FUNCTION -> scheme.primary
                    SyntaxHighlighter.TokenType.TYPE -> scheme.tertiary
                    SyntaxHighlighter.TokenType.PUNCTUATION -> scheme.onSurfaceVariant
                    SyntaxHighlighter.TokenType.TEXT -> scheme.onSurfaceVariant
                }
                val italic = token.type == SyntaxHighlighter.TokenType.COMMENT
                withStyle(
                    SpanStyle(
                        color = color,
                        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal
                    )
                ) {
                    append(token.text)
                }
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (displayLanguage != null || text.isNotEmpty()) {
            DisableSelection {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (displayLanguage != null) {
                        Text(
                            text = displayLanguage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (text.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(text))
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = copyLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        val highlight = LocalPreviewFindHighlight.current
        val layout = remember { TextLayoutHolder() }
        Text(
            text = annotated.withFindHighlights(highlight),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = SystemFaces.monospace),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            onTextLayout = { layout.value = it },
            modifier = Modifier.revealCurrentFindMatch(text, highlight, layout)
        )
    }
}
