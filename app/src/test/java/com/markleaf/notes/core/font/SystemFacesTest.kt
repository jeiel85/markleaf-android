package com.markleaf.notes.core.font

import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * When the Font setting stops asking the phone for "serif" and "monospace" by
 * name (#772). A phone that answers every name with its own system font can't be
 * had here, so [Typeface.DEFAULT] is handed in as the answer to the name — which
 * is what such a phone does.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
class SystemFacesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var serifFiles: List<FaceFile>
    private lateinit var monoFiles: List<FaceFile>

    @Before
    fun unpackFonts() {
        serifFiles = listOf("NotoSerif-Bold.ttf", "NotoSerif-Italic.ttf", "NotoSerif-Regular.ttf").map(::fontFile)
        monoFiles = listOf(fontFile("DroidSansMono.ttf"))
    }

    @Test
    fun `a phone whose names are right keeps the named families`() {
        assertSame(FontFamily.Serif, SystemFaces.serif)
        assertSame(FontFamily.Monospace, SystemFaces.monospace)
    }

    @Test
    fun `the files are not looked for when the name draws the face`() {
        val notAsked = { fail("asked for files"); emptyList<FaceFile>() }
        assertEquals(
            emptyList<FaceFile>(),
            replacementFiles(SystemFace.SERIF, Typeface.SERIF, Typeface.DEFAULT, notAsked)
        )
        assertEquals(
            emptyList<FaceFile>(),
            replacementFiles(SystemFace.MONOSPACE, Typeface.MONOSPACE, Typeface.DEFAULT, notAsked)
        )
    }

    @Test
    fun `serif answered with the system font is drawn from the serif files`() {
        val files = replacementFiles(SystemFace.SERIF, Typeface.DEFAULT, Typeface.DEFAULT) { serifFiles }
        assertEquals(
            listOf("NotoSerif-Regular.ttf", "NotoSerif-Bold.ttf", "NotoSerif-Italic.ttf"),
            files.map { it.file.name }
        )
    }

    @Test
    fun `monospace answered with the system font is drawn from the monospace file`() {
        val files = replacementFiles(SystemFace.MONOSPACE, Typeface.DEFAULT, Typeface.DEFAULT) { monoFiles }
        assertEquals(monoFiles, files)
    }

    @Test
    fun `a file that is no better than the name is not used`() {
        val sans = listOf(fontFile("Roboto-Regular.ttf"))
        assertTrue(replacementFiles(SystemFace.MONOSPACE, Typeface.DEFAULT, Typeface.DEFAULT) { sans }.isEmpty())
        assertTrue(replacementFiles(SystemFace.SERIF, Typeface.DEFAULT, Typeface.DEFAULT) { emptyList() }.isEmpty())
    }

    @Test
    fun `only the faces themselves match, not their neighbours for other scripts`() {
        val serif = SystemFace.SERIF.fileNames
        assertTrue(serif.matches("NotoSerif-Regular.ttf"))
        assertTrue(!serif.matches("NotoSerifCJK-Regular.ttc"))
        assertTrue(!serif.matches("NotoSerifThai-Regular.ttf"))
        assertTrue(SystemFace.MONOSPACE.fileNames.matches("DroidSansMono.ttf"))
    }

    private fun fontFile(name: String): FaceFile {
        val target = File(folder.root, name)
        requireNotNull(javaClass.classLoader?.getResourceAsStream("fonts/$name")) {
            "$name is expected on the test classpath (Robolectric native runtime)"
        }.use { input -> target.outputStream().use(input::copyTo) }
        return FaceFile(target)
    }
}
