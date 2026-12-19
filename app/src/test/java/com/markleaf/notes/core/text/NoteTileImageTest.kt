package com.markleaf.notes.core.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteTileImageTest {

    @Test
    fun `an image on the first line is the tile image`() {
        assertEquals(
            "attachments/n1/a.jpg",
            NoteTileImage.leadingImage("![](attachments/n1/a.jpg)\nSome text")
        )
    }

    @Test
    fun `an image on the line after the title is the tile image`() {
        assertEquals(
            "attachments/n1/a.jpg",
            NoteTileImage.leadingImage("# Trip\n\n![beach](attachments/n1/a.jpg)")
        )
    }

    @Test
    fun `angle brackets and a title are allowed`() {
        assertEquals(
            "attachments/n1/a.png",
            NoteTileImage.leadingImage("![x](<attachments/n1/a.png> \"Caption\")")
        )
    }

    @Test
    fun `an image below the first two lines is ignored`() {
        assertNull(NoteTileImage.leadingImage("Title\nFirst words\n![](attachments/n1/a.jpg)"))
    }

    @Test
    fun `an image inside text is ignored`() {
        assertNull(NoteTileImage.leadingImage("See ![](attachments/n1/a.jpg) here"))
    }

    @Test
    fun `an image inside a code fence is ignored`() {
        assertNull(NoteTileImage.leadingImage("```\n![](attachments/n1/a.jpg)\n```"))
    }

    @Test
    fun `web addresses and paths outside the app are never loaded`() {
        assertNull(NoteTileImage.leadingImage("![](https://example.com/a.jpg)"))
        assertNull(NoteTileImage.leadingImage("![](/sdcard/a.jpg)"))
        assertNull(NoteTileImage.leadingImage("![](attachments/../../databases/x.db)"))
        assertNull(NoteTileImage.leadingImage("![](content://media/1)"))
    }

    @Test
    fun `a note without an image has none`() {
        assertNull(NoteTileImage.leadingImage(""))
        assertNull(NoteTileImage.leadingImage("Just text\nmore text"))
    }
}
