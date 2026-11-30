package com.markleaf.notes.util

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * The rules that decide which images reach a PDF and how much memory they may
 * take (#474). The decoder is replaced by a counting fake here, so these run on
 * the plain JVM; [PdfImageDownsampleTest] covers the real decode.
 */
class PdfImageInlinerTest {

    @get:Rule
    val temp = TemporaryFolder()

    private lateinit var filesDir: File
    private lateinit var root: File
    private var transcodes = 0

    private fun inliner(
        budget: Long = PdfImageInliner.DOCUMENT_BUDGET_BYTES,
        longSide: (File) -> Int = { 100 },
        result: (File) -> PdfImageInliner.EncodedImage? = {
            PdfImageInliner.EncodedImage("image/jpeg", byteArrayOf(9, 9))
        }
    ): PdfImageInliner {
        filesDir = temp.root.resolve("files").apply { mkdirs() }
        root = File(filesDir, "attachments").apply { mkdirs() }
        File(root, "n1").mkdirs()
        return PdfImageInliner(root, filesDir, budget, longSide) { transcodes++; result(it) }
    }

    @Test
    fun `a small web-safe image is inlined as it is`() {
        val inliner = inliner()
        File(root, "n1/a.png").writeBytes(byteArrayOf(1, 2, 3))

        val address = inliner.source("attachments/n1/a.png")!!
        assertTrue(address, address.startsWith(PdfImageInliner.URL_PREFIX))
        assertEquals(address, inliner.source("./attachments/n1/a.png"))
        assertServes(inliner, address, "image/png", byteArrayOf(1, 2, 3))
        assertEquals(0, transcodes)
    }

    private fun assertServes(inliner: PdfImageInliner, address: String?, mime: String, bytes: ByteArray) {
        val image = inliner.image(requireNotNull(address))
        assertNotNull(address, image)
        assertEquals(mime, image!!.mime)
        assertTrue(image.bytes.contentEquals(bytes))
    }

    /**
     * #634: twenty copies of one screenshot put the file into the page twenty
     * times as base64 and the export ran out of memory. The page now carries
     * one short address per file, however often the note shows it.
     */
    @Test
    fun `a file shown many times gets one address and is held once`() {
        val inliner = inliner(budget = 3)
        File(root, "n1/a.png").writeBytes(byteArrayOf(1, 2, 3))

        val addresses = (1..20).map { inliner.source("attachments/n1/a.png") }

        assertEquals(1, addresses.toSet().size)
        assertNotNull(addresses.first())
        assertEquals(3L, inliner.retainedBytes)
    }

    @Test
    fun `distinct files get distinct addresses, and unknown addresses serve nothing`() {
        val inliner = inliner()
        File(root, "n1/a.png").writeBytes(byteArrayOf(1))
        File(root, "n1/b.png").writeBytes(byteArrayOf(2))

        val a = inliner.source("attachments/n1/a.png")
        val b = inliner.source("attachments/n1/b.png")

        assertTrue(a != b)
        assertServes(inliner, a, "image/png", byteArrayOf(1))
        assertServes(inliner, b, "image/png", byteArrayOf(2))
        assertNull(inliner.image(PdfImageInliner.URL_PREFIX + "99"))
        assertNull(inliner.image("https://markleaf.invalid/custom-font"))
    }

    /** A camera photo goes through the decoder, not straight into the page. */
    @Test
    fun `a large image is re-encoded instead of inlined raw`() {
        val inliner = inliner()
        File(root, "n1/photo.jpg").writeBytes(ByteArray((PdfImageInliner.RAW_MAX_BYTES + 1).toInt()))

        assertServes(inliner, inliner.source("attachments/n1/photo.jpg"), "image/jpeg", byteArrayOf(9, 9))
        assertEquals(1, transcodes)
    }

    /**
     * A flat image compresses to almost nothing at any size, so bytes alone
     * would hand the print WebView a 10000 px PNG to allocate (#262).
     */
    @Test
    fun `a small file with huge pixel dimensions is re-encoded instead of inlined raw`() {
        val inliner = inliner(longSide = { PdfImageInliner.MAX_EDGE_PX + 1 })
        File(root, "n1/flat.png").writeBytes(byteArrayOf(1, 2, 3))

        assertServes(inliner, inliner.source("attachments/n1/flat.png"), "image/jpeg", byteArrayOf(9, 9))
        assertEquals(1, transcodes)
    }

    @Test
    fun `a small file at exactly the edge limit is still inlined raw`() {
        val inliner = inliner(longSide = { PdfImageInliner.MAX_EDGE_PX })
        File(root, "n1/a.png").writeBytes(byteArrayOf(1, 2, 3))

        assertServes(inliner, inliner.source("attachments/n1/a.png"), "image/png", byteArrayOf(1, 2, 3))
        assertEquals(0, transcodes)
    }

    /** Formats the picker accepts but the WebView may not render are decoded too. */
    @Test
    fun `heic, heif, avif and bmp attachments are decoded whatever their size`() {
        val inliner = inliner()
        listOf("heic", "heif", "avif", "bmp").forEach { ext ->
            File(root, "n1/p.$ext").writeBytes(byteArrayOf(1))
            assertNotNull(ext, inliner.source("attachments/n1/p.$ext"))
        }
        assertEquals(4, transcodes)
    }

    /** An image the platform can't decode (HEIC before Android 9) prints as text. */
    @Test
    fun `an image the decoder rejects resolves to nothing`() {
        val inliner = inliner(result = { null })
        File(root, "n1/p.heic").writeBytes(byteArrayOf(1))

        assertNull(inliner.source("attachments/n1/p.heic"))
    }

    @Test
    fun `a file shown several times is decoded once`() {
        val inliner = inliner()
        File(root, "n1/p.heic").writeBytes(byteArrayOf(1))

        repeat(3) { assertNotNull(inliner.source("attachments/n1/p.heic")) }
        assertEquals(1, transcodes)
    }

    /**
     * The budget is for the whole document's distinct files: the one that
     * would go over it prints as text instead. A repeat of a file already
     * held costs nothing more: since #634 the page refers to it by address
     * rather than carrying another copy.
     */
    @Test
    fun `images past the document budget print as text`() {
        val inliner = inliner(budget = 5)
        File(root, "n1/a.png").writeBytes(byteArrayOf(1, 2))
        File(root, "n1/b.png").writeBytes(byteArrayOf(3, 4))
        File(root, "n1/c.png").writeBytes(byteArrayOf(5, 6))

        assertNotNull(inliner.source("attachments/n1/a.png"))
        assertNotNull(inliner.source("attachments/n1/b.png"))
        assertNull(inliner.source("attachments/n1/c.png"))
        assertNotNull("a repeat costs nothing more", inliner.source("attachments/n1/a.png"))
        assertNull("nor does it make room for another", inliner.source("attachments/n1/c.png"))
    }

    /**
     * The budget has to bound what is held, not only what reaches the page: a
     * note with many distinct photos must not keep every rejected one's bytes.
     */
    @Test
    fun `images that don't fit are not kept in memory`() {
        val inliner = inliner(budget = 10, result = {
            PdfImageInliner.EncodedImage("image/jpeg", ByteArray(4))
        })
        repeat(20) { i -> File(root, "n1/p$i.heic").writeBytes(byteArrayOf(1)) }

        val inlined = (0 until 20).count { inliner.source("attachments/n1/p$it.heic") != null }

        assertEquals(2, inlined)
        assertTrue("held ${inliner.retainedBytes} bytes", inliner.retainedBytes <= 10)
        assertNull(inliner.source("attachments/n1/p5.heic"))
        assertEquals("a rejected file is not decoded again", 20, transcodes)
    }

    /** Only the attachment folder, only images, only local paths. */
    @Test
    fun `anything outside the attachment folder or not an image resolves to nothing`() {
        val inliner = inliner()
        File(root, "n1/notes.txt").writeText("secret")
        File(filesDir, "shared_prefs").mkdirs()
        File(filesDir, "shared_prefs/x.png").writeBytes(byteArrayOf(1))

        assertNull(inliner.source("attachments/n1/missing.png"))
        assertNull(inliner.source("attachments/n1/notes.txt"))
        assertNull(inliner.source("attachments/../shared_prefs/x.png"))
        assertNull(inliner.source("shared_prefs/x.png"))
        assertNull(inliner.source("https://example.com/a.png"))
        assertNull(inliner.source("content://x/attachments/a.png"))
        assertNull(inliner.source(""))
        assertEquals("a non-image is never handed to the decoder", 0, transcodes)
    }

    @Test
    fun `the default budget leaves room for dozens of downsampled photos`() {
        // A 2048 px JPEG at quality 85 is typically 0.3–0.8 MB.
        assertTrue(PdfImageInliner.DOCUMENT_BUDGET_BYTES / 800_000 >= 30)
    }
}
