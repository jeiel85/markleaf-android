package com.markleaf.notes.feature.editor

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The formatting panel and the `/` menu are two doors onto one set of
 * constructs, and the app has now twice shipped a construct with only the
 * slash door open: tables and callouts until #390, wikilinks and today's date
 * until #424. Both were found by a user hunting the panel, failing, and
 * reporting a feature the app already had.
 *
 * `panelEquivalent` makes the omission a compile error for a *new* command;
 * this pins the other half — that the row it names is really in the panel, and
 * that both doors insert the same thing once it is.
 */
class EditorFormattingParityTest {

    private val today = LocalDate.of(2026, 9, 20)

    /**
     * Input: every `/` command. Output: the panel row each one names is really
     * in the panel.
     *
     * This is the half `panelEquivalent` cannot enforce — the compiler makes
     * someone name a row, not put one there.
     */
    @Test
    fun everyQuickInsertCommandIsReachableFromTheFormattingPanel() {
        val reachable = formattingPanelActions
        val missing = QuickInsertCommand.entries
            .filterNot { it.panelEquivalent() in reachable }
            .map { "${it.name} -> ${it.panelEquivalent().name}" }

        assertTrue(
            "these slash commands name a formatting panel row that is not in the panel: $missing",
            missing.isEmpty()
        )
    }

    /**
     * The #424 regression, pinned by name rather than only by the loop above:
     * deleting either row should fail a test that says what was lost.
     */
    @Test
    fun theWikilinkAndDateRowsAreInThePanel() {
        assertTrue(
            "the panel lost its \"link to note\" row — that is what #424 reported",
            EditorFormattingAction.WIKILINK in formattingPanelActions
        )
        assertTrue(
            "the panel lost its date row — that is what #424 reported",
            EditorFormattingAction.DATE in formattingPanelActions
        )
    }

    /**
     * #608: `==text==` had a renderer but no button, so a user looked for one
     * in this panel and asked whether typing it by hand was intentional.
     */
    @Test
    fun theHighlightRowIsInThePanel() {
        assertTrue(
            "the panel lost its highlight row — that is what #608 asked for",
            EditorFormattingAction.HIGHLIGHT in formattingPanelActions
        )
    }

    /**
     * Input: every `/` command and the panel row it names. Output: both show
     * the same Markdown beside them (#667), so one construct does not read
     * differently depending on which door it is reached through. `/h2` and
     * `/h3` are left out: the panel has one heading row, which shows `/h1`'s.
     */
    @Test
    fun bothDoorsShowTheSameSyntax() {
        val dateExample = "05.12.2026"
        val different = QuickInsertCommand.entries
            .filterNot { it == QuickInsertCommand.HEADING_2 || it == QuickInsertCommand.HEADING_3 }
            .filterNot { quickInsertSyntax(it, dateExample) == formattingActionSyntax(it.panelEquivalent(), dateExample) }
            .map { "${it.name}: ${quickInsertSyntax(it, dateExample)} vs ${formattingActionSyntax(it.panelEquivalent(), dateExample)}" }

        assertTrue("the panel and the `/` menu show different syntax for: $different", different.isEmpty())
    }

    /** Every panel row shows something, the date row in the user's Date format. */
    @Test
    fun everyPanelRowShowsItsSyntax() {
        val blank = formattingPanelActions.filter { formattingActionSyntax(it, "05.12.2026").isBlank() }
        assertTrue("these panel rows show no syntax: $blank", blank.isEmpty())
        assertEquals("05.12.2026", formattingActionSyntax(EditorFormattingAction.DATE, "05.12.2026"))
    }

    @Test
    fun noActionIsOfferedTwiceInThePanel() {
        val duplicates = formattingPanelActions
            .groupingBy { it }
            .eachCount()
            .filterValues { it > 1 }
            .keys

        assertTrue("these actions appear in more than one panel row: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun bothDoorsInsertTheSameWikilink() {
        assertEquals(slashResultOf("/wiki", QuickInsertCommand.WIKILINK), panelResultOf(EditorFormattingAction.WIKILINK))
    }

    @Test
    fun bothDoorsInsertTheSameDate() {
        assertEquals(slashResultOf("/date", QuickInsertCommand.DATE), panelResultOf(EditorFormattingAction.DATE))
    }

    /**
     * What the slash command leaves behind when it is the only thing on the
     * line — text plus caret, so a template that agrees but lands the caret
     * somewhere else still fails.
     */
    private fun slashResultOf(typed: String, command: QuickInsertCommand): Pair<String, Int> {
        val value = TextFieldValue(typed, TextRange(typed.length))
        val query = checkNotNull(detectQuickInsertQuery(value)) { "$typed is not a quick-insert query" }
        val applied = applyQuickInsertCommand(value, query, command, today)
        return applied.text to applied.selection.start
    }

    /** The same, for the panel row, starting from the empty note the slash query reduces to. */
    private fun panelResultOf(action: EditorFormattingAction): Pair<String, Int> {
        val result = action.applyTo(TextFieldValue(""), today)
        val edited = result as? EditorFormattingResult.Edited
            ?: error("$action does not edit the text")
        return edited.value.text to edited.value.selection.start
    }

    // #262: the panel's callout row declines to nest a callout in a callout,
    // and says so rather than doing nothing visible.
    @Test
    fun theCalloutRowRefusesOutLoudOverASelectionThatHoldsACallout() {
        val holding = TextFieldValue("intro\n> [!NOTE]\n> body", selection = TextRange(0, 22))
        assertEquals(
            EditorFormattingResult.Refused(com.markleaf.notes.R.string.callout_already_in_selection),
            EditorFormattingAction.CALLOUT.applyTo(holding, today)
        )

        // A caret inside a callout still inserts a fresh one; only wrapping refuses.
        val caret = TextFieldValue("> [!NOTE]\n> body", selection = TextRange(14))
        assertTrue(EditorFormattingAction.CALLOUT.applyTo(caret, today) is EditorFormattingResult.Edited)

        val prose = TextFieldValue("one\ntwo", selection = TextRange(0, 7))
        assertTrue(EditorFormattingAction.CALLOUT.applyTo(prose, today) is EditorFormattingResult.Edited)
    }

    /**
     * Input: the inline rows (#709). Output: each shows a sample between its
     * marks, and only that sample takes the effect, so `~~Aa~~` reads as the
     * marks around struck-through text rather than as two bare pairs.
     */
    @Test
    fun inlineRowsShowASampleBetweenTheirMarks() {
        assertEquals("**Aa**", formattingActionSyntax(EditorFormattingAction.BOLD, ""))
        assertEquals("*Aa*", formattingActionSyntax(EditorFormattingAction.ITALIC, ""))
        assertEquals("~~Aa~~", formattingActionSyntax(EditorFormattingAction.STRIKETHROUGH, ""))
        assertEquals("==Aa==", formattingActionSyntax(EditorFormattingAction.HIGHLIGHT, ""))
        assertEquals("`Aa`", formattingActionSyntax(EditorFormattingAction.INLINE_CODE, ""))

        val strike = SpanStyle(textDecoration = TextDecoration.LineThrough)
        val styled = styledFormattingSyntax("~~Aa~~", strike)
        assertEquals("~~Aa~~", styled.text)
        assertEquals(1, styled.spanStyles.size)
        assertEquals(strike, styled.spanStyles.single().item)
        assertEquals(2, styled.spanStyles.single().start)
        assertEquals(4, styled.spanStyles.single().end)

        // Rows without a sample, or without a style, stay plain.
        assertTrue(styledFormattingSyntax("- [ ]", strike).spanStyles.isEmpty())
        assertTrue(styledFormattingSyntax("~~Aa~~", null).spanStyles.isEmpty())
    }
}
