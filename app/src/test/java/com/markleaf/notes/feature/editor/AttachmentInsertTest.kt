package com.markleaf.notes.feature.editor

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.markleaf.notes.util.AttachmentManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Attaching any file (#620) and a recording (#619).
 *
 * Before: only images could be attached; a picked `report.docx` would have
 * been stored as `<id>.bin`, and a link to an attachment went to the browser
 * as `https://attachments/…`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AttachmentInsertTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun anImageIsInsertedAsAnImageAndAnyOtherFileAsALinkNamedAfterIt() {
        val image = AttachmentManager.Result("attachments/n/a.png", "a", "photo.png", "image/png")
        val doc = AttachmentManager.Result("attachments/n/b.docx", "b", "Report.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")

        assertEquals("![](attachments/n/a.png)\n", attachmentInsertion(image))
        assertEquals("[Report.docx](attachments/n/b.docx)\n", attachmentInsertion(doc))
    }

    @Test
    fun aFileNameIsEscapedSoItStaysTheLinkText() {
        assertEquals("""notes \[draft\].pdf""", attachmentLinkText("notes [draft].pdf"))
        assertEquals("""a\\b.txt""", attachmentLinkText("a\\b.txt"))
        assertEquals("two lines.m4a", attachmentLinkText(" two\nlines.m4a "))
    }

    @Test
    fun aPickedFileKeepsItsOwnExtensionAndName() = kotlinx.coroutines.test.runTest {
        val source = File(context.cacheDir, "Quarterly report.docx").apply { writeText("not really a docx") }

        val result = AttachmentManager.copyIntoStorage(context, "note-620", Uri.fromFile(source))!!

        assertTrue(result.relativePath, result.relativePath.startsWith("attachments/note-620/"))
        assertTrue(result.relativePath, result.relativePath.endsWith(".docx"))
        assertEquals("Quarterly report.docx", result.displayName)
        assertFalse(result.isImage)
        assertEquals("not really a docx", AttachmentManager.resolveFile(context, result.relativePath)!!.readText())
        AttachmentManager.deleteAllForNote(context, "note-620")
    }

    @Test
    fun theStoredExtensionIsSafeWhateverTheNameSays() {
        assertEquals("mp3", AttachmentManager.storedExtension("audio/mpeg", "Voice 001.MP3"))
        assertEquals("png", AttachmentManager.storedExtension("image/png", "screenshot"))
        // A provider's name can't put a path or a long tail into the stored name.
        assertEquals("bin", AttachmentManager.storedExtension("application/octet-stream", "x.tar/../../evil"))
        assertEquals("bin", AttachmentManager.storedExtension("application/octet-stream", "archive.waytoolongext"))
        assertEquals("bin", AttachmentManager.storedExtension("application/octet-stream", "no extension"))
    }

    @Test
    fun onlyALinkIntoANotesAttachmentsIsOne() {
        assertEquals("attachments/n/a.pdf", AttachmentManager.relativePathOf("attachments/n/a.pdf"))
        assertEquals("attachments/n/a.pdf", AttachmentManager.relativePathOf("./attachments/n/a.pdf"))
        for (href in listOf(
            "https://example.com/attachments/n/a.pdf",
            "attachments/../secret",
            "attachments/n/../../databases/notes.db",
            "attachments/n",
            "attachments/n/deeper/a.pdf",
            "other/n/a.pdf",
            "Note.md"
        )) {
            assertNull(href, AttachmentManager.relativePathOf(href))
        }
    }

    @Test
    fun openingAMissingAttachmentSaysSoInsteadOfOpeningTheBrowser() {
        assertFalse(AttachmentManager.open(context, "attachments/none/missing.pdf"))
    }

    @Test
    fun openingAnAttachmentAsksWhichAppAndGrantsReadOnThatFile() = kotlinx.coroutines.test.runTest {
        val source = File(context.cacheDir, "song.mp3").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val result = AttachmentManager.copyIntoStorage(context, "note-open", Uri.fromFile(source))!!

        assertTrue(AttachmentManager.open(context, result.relativePath))

        val started = org.robolectric.Shadows.shadowOf(context as android.app.Application).nextStartedActivity
        assertEquals(android.content.Intent.ACTION_CHOOSER, started.action)
        @Suppress("DEPRECATION")
        val view = started.getParcelableExtra<android.content.Intent>(android.content.Intent.EXTRA_INTENT)!!
        assertEquals(android.content.Intent.ACTION_VIEW, view.action)
        assertEquals("content", view.data!!.scheme)
        assertTrue(view.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        AttachmentManager.deleteAllForNote(context, "note-open")
    }

    @Test
    fun theRecorderIsAskedForAClipAndItsAnswerIsTheClip() {
        val request = RecordAudioContract.createIntent(context, Unit)
        assertEquals(android.provider.MediaStore.Audio.Media.RECORD_SOUND_ACTION, request.action)

        val clip = Uri.parse("content://recorder/clip/1")
        assertEquals(clip, RecordAudioContract.parseResult(android.app.Activity.RESULT_OK, android.content.Intent().setData(clip)))
        assertNull(RecordAudioContract.parseResult(android.app.Activity.RESULT_CANCELED, android.content.Intent().setData(clip)))
        assertNull(RecordAudioContract.parseResult(android.app.Activity.RESULT_OK, null))
    }

    @Test
    fun recordingIsOfferedOnlyWhenARecorderTakesTheRequest() {
        assertFalse(RecordAudioContract.isAvailable(context))

        val recorder = android.content.pm.ResolveInfo().apply {
            activityInfo = android.content.pm.ActivityInfo().apply {
                packageName = "com.example.recorder"
                name = "RecordActivity"
                applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = "com.example.recorder" }
            }
        }
        org.robolectric.Shadows.shadowOf(context.packageManager)
            .addResolveInfoForIntent(RecordAudioContract.createIntent(context, Unit), recorder)

        assertTrue(RecordAudioContract.isAvailable(context))
    }
}
