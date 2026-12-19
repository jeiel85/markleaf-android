package com.markleaf.notes.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TagParserTest {

    @Test
    fun `parseTags returns empty list for content without tags`() {
        val content = "This is a note without any tags"
        val tags = TagParser.parseTags(content)
        assertEquals(emptyList<String>(), tags)
    }

    @Test
    fun `parseTags extracts single tag`() {
        val content = "This is a note #tag1"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("tag1"), tags)
    }

    @Test
    fun `parseTags extracts multiple tags`() {
        val content = "Note with #tag1 and #tag2 here"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("tag1", "tag2"), tags)
    }

    @Test
    fun `parseTags does not extract heading as tag`() {
        val content = "# Heading not a tag\nThis is a note #realTag"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("realTag"), tags)
    }

    @Test
    fun `parseTags does not extract URL fragment as tag`() {
        val content = "Link: https://example.com#fragment and #realTag"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("realTag"), tags)
    }

    @Test
    fun `parseTags supports Korean tags`() {
        val content = "노트 #태그1 and #한글태그"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("태그1", "한글태그"), tags)
    }

    @Test
    fun `parseTags handles multiple hash symbols correctly`() {
        val content = "Note with ##notATag and #realTag"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("realTag"), tags)
    }

    @Test
    fun `parseTags excludes empty tag names`() {
        val content = "Note with # and #realTag"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("realTag"), tags)
    }

    @Test
    fun `parseTags works at start of content`() {
        val content = "#firstTag is the first word"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("firstTag"), tags)
    }

    @Test
    fun `normalizeTagName lowercases and trims`() {
        val tag = "  TagName  "
        val normalized = TagParser.normalizeTagName(tag)
        assertEquals("tagname", normalized)
    }

    @Test
    fun `parseTags supports nested tags with slash`() {
        val content = "Sermon #project/site and #meeting/team-a"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("project/site", "meeting/team-a"), tags)
    }

    @Test
    fun `parseTags supports deeply nested tags`() {
        val content = "Build #a/b/c"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("a/b/c"), tags)
    }

    @Test
    fun `parseTags rejects trailing slash`() {
        val content = "Note #project/ end"
        val tags = TagParser.parseTags(content)
        assertEquals(emptyList<String>(), tags)
    }

    @Test
    fun `parseTags rejects empty intermediate segment`() {
        val content = "Note #a//b end"
        val tags = TagParser.parseTags(content)
        assertEquals(emptyList<String>(), tags)
    }

    @Test
    fun `parseTags supports nested Korean tags`() {
        val content = "노트 #프로젝트/현장"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("프로젝트/현장"), tags)
    }

    @Test
    fun `parseTags extracts tag inside a bulleted list item`() {
        val content = "- Buy milk #shopping\n- Buy eggs #groceries"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("shopping", "groceries"), tags)
    }

    @Test
    fun `parseTags extracts tag that is the only token in a bullet`() {
        val content = "- #important\n- #todo"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("important", "todo"), tags)
    }

    @Test
    fun `parseTags ignores trailing punctuation on a tag`() {
        // Tags at the end of a sentence or list item must not absorb the
        // punctuation and get rejected wholesale.
        val content = "- Errand #shopping.\n- Note #work; later"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("shopping", "work"), tags)
    }

    @Test
    fun `parseTags handles comma-separated tags in a list`() {
        val content = "- task #work, #personal, #urgent"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("work", "personal", "urgent"), tags)
    }

    @Test
    fun `parseTags keeps a tag that also appears in a heading`() {
        // A tag used inside a heading must not be banned everywhere else in the
        // note — the bullet occurrence is a legitimate tag.
        val content = "## Tasks #work\n- finish report #work"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("work"), tags)
    }

    @Test
    fun `parseTags supports German tags with umlauts`() {
        val content = "- Termin #Größe und #Tür"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("Größe", "Tür"), tags)
    }

    @Test
    fun `parseTags supports Japanese tags`() {
        val content = "- メモ #仕事 #重要"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("仕事", "重要"), tags)
    }

    @Test
    fun `parseTags supports Chinese tags`() {
        val content = "- 笔记 #工作"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("工作"), tags)
    }

    @Test
    fun `parseTags does not treat URL fragment in list as a tag`() {
        val content = "- See https://example.com#section and #realTag"
        val tags = TagParser.parseTags(content)
        assertEquals(listOf("realTag"), tags)
    }

    @Test
    fun `parseTags ignores a hash inside a fenced code block`() {
        val content = "Snippet #c\n\n```c\n#include <stdio.h>\n #define MAX 10\n```\n\n#after"
        assertEquals(listOf("c", "after"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags ignores a hash inside a tilde fence`() {
        val content = "~~~\n#notATag\n~~~\n#tag"
        assertEquals(listOf("tag"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags ignores a hash inside inline code`() {
        val content = "Set the colour to ` #fff ` or `#header` then #styling"
        assertEquals(listOf("styling"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags reads tags right after an inline code span`() {
        // The mask covers only the span, so a tag after it is still found.
        val content = "Run `make` #build"
        assertEquals(listOf("build"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags treats an unclosed fence as code to the end, as the preview does`() {
        val content = "#before\n```\n#inside"
        assertEquals(listOf("before"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags keeps a tag between escaped backticks, which are text`() {
        val content = "Literal \\` #work \\` markers"
        assertEquals(listOf("work"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags treats a backtick after an escaped backslash as code`() {
        // `\\` is one literal backslash, so the backtick after it opens a span.
        val content = "C:\\\\ `#notATag` #tag"
        assertEquals(listOf("tag"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags ends a span at a backtick right after a backslash inside it`() {
        // Inside code a backslash is literal: `a\` is the whole span.
        val content = "`a\\` #after"
        assertEquals(listOf("after"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags pairs backtick runs of the same length`() {
        // ``a`b`` and `c` are two spans; #work sits between them.
        val content = "``a`b`` #work `c`"
        assertEquals(listOf("work"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags masks a tag inside a double-backtick span`() {
        val content = "``x #inside `y`` #outside"
        assertEquals(listOf("outside"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags reads a run with no partner as text`() {
        // `` opens nothing here: no other run of two follows on the line.
        val content = "``x` #tag"
        assertEquals(listOf("tag"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags reads a tag when backticks never pair into a span`() {
        val content = "A lone ` backtick #tag"
        assertEquals(listOf("tag"), TagParser.parseTags(content))
    }

    // ---- tags starting with a digit (#761) ----

    @Test
    fun `parseTags reads a tag that starts with a digit`() {
        assertEquals(listOf("2hello"), TagParser.parseTags("Note #2hello"))
    }

    @Test
    fun `parseTags reads digit-led tags with hyphens and hierarchy`() {
        val content = "#2024-plan #3d/models #project/2024"
        assertEquals(listOf("2024-plan", "3d/models", "project/2024"), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags leaves bare numbers as text`() {
        // Rankings, issue numbers, years and ranges are not tags.
        val content = "#1 priority, see #42 from #2024 and steps #1-2 or #3/4"
        assertEquals(emptyList<String>(), TagParser.parseTags(content))
    }

    @Test
    fun `parseTags still needs a letter or underscore somewhere`() {
        assertEquals(listOf("_1", "1_"), TagParser.parseTags("#_1 #1_ #12"))
    }

    @Test
    fun `parseTags does not read a digit-led tag mid-word or as a heading`() {
        assertEquals(emptyList<String>(), TagParser.parseTags("a#2b\n# 2hello"))
    }

    /**
     * U+2000B is a Chinese character outside the Basic Multilingual Plane, so
     * it is two `Char`s in a Kotlin string. Such a tag was read before #761,
     * and the "needs a letter" rule must count it as a letter too.
     */
    @Test
    fun `parseTags counts a letter outside the BMP as a letter`() {
        val rare = "\uD840\uDC0B"
        assertEquals(listOf(rare, "2$rare"), TagParser.parseTags("#$rare #2$rare"))
    }
}
