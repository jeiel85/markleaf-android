package com.markleaf.notes.core.font

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.fonts.SystemFonts
import android.os.Build
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import java.io.File

/**
 * The system serif and monospace faces the Font setting, a note's own font and
 * code draw with (#772).
 *
 * Input: nothing — it asks the phone. Output: [FontFamily.Serif] and
 * [FontFamily.Monospace] themselves on a phone where those names draw what they
 * say, otherwise a family built from the phone's own Noto Serif / Droid Sans
 * Mono files.
 *
 * Core logic: some manufacturers' builds answer *every* family name with the
 * system font (seen with a font style picked in the phone's settings), so asking
 * for "serif" by name draws sans and the Font setting looks dead. The font files
 * are still there, and a file is drawn as it is. Whether a name was replaced is
 * measured rather than guessed from the brand or version, so a phone that is
 * fine keeps exactly the family it had.
 *
 * Decided once per process: Compose keys its text on the family, and a new
 * instance each time would lay every note out again. Compare against these, not
 * against [FontFamily.Monospace], to ask "is the body monospace?".
 */
object SystemFaces {

    val serif: FontFamily by lazy { familyFor(SystemFace.SERIF, FontFamily.Serif) }

    val monospace: FontFamily by lazy { familyFor(SystemFace.MONOSPACE, FontFamily.Monospace) }

    // Every failure ends at the named family, which is what was drawn before
    // #772: a font is never worth a crash on a build we haven't seen.
    private fun familyFor(face: SystemFace, named: FontFamily): FontFamily = try {
        val files = replacementFiles(
            face = face,
            named = Typeface.create(face.familyName, Typeface.NORMAL),
            default = Typeface.DEFAULT,
            candidates = { systemFiles(face) }
        )
        if (files.isEmpty()) named else FontFamily(files.map { it.toFont() })
    } catch (e: Exception) {
        named
    } catch (e: LinkageError) {
        named
    }

    private fun FaceFile.toFont(): Font = Font(
        file = file,
        weight = if (bold) FontWeight.Bold else FontWeight.Normal,
        style = if (italic) FontStyle.Italic else FontStyle.Normal
    )
}

internal enum class SystemFace(val familyName: String, val fileNames: Regex) {
    // Only the Latin/Greek/Cyrillic file: "NotoSerifThai-…" and "NotoSerifCJK-…"
    // sit beside it and hold no Latin text face of their own.
    SERIF("serif", Regex("""NotoSerif-(Regular|Bold|Italic|BoldItalic)\.ttf""", RegexOption.IGNORE_CASE)),
    MONOSPACE("monospace", Regex("""(DroidSansMono|RobotoMono-Regular)\.ttf""", RegexOption.IGNORE_CASE))
}

internal data class FaceFile(val file: File) {
    val bold: Boolean get() = file.name.contains("Bold", ignoreCase = true)
    val italic: Boolean get() = file.name.contains("Italic", ignoreCase = true)
    val regular: Boolean get() = !bold && !italic
}

/**
 * The files to draw [face] with, or none when [named] already draws it — or
 * when no file would do better, so the reader is never moved from one wrong
 * font to another. [candidates] is only asked for when it is needed.
 */
internal fun replacementFiles(
    face: SystemFace,
    named: Typeface,
    default: Typeface,
    candidates: () -> List<FaceFile>
): List<FaceFile> {
    if (draws(face, named, default)) return emptyList()
    val files = candidates()
    val regular = files.firstOrNull {
        it.regular && draws(face, Typeface.createFromFile(it.file), default)
    } ?: return emptyList()
    // Bold and italic only from beside the regular one, so a family is never
    // put together from two fonts. Compose thickens and slants what is missing.
    return listOf(regular) + files.filter { !it.regular && it.file.parentFile == regular.file.parentFile }
}

/**
 * Whether [typeface] draws [face]. Monospace is told by its own widths. Serif
 * has no such mark, so it is told by not being the default font: two different
 * fonts don't give every one of these strings the same width.
 */
private fun draws(face: SystemFace, typeface: Typeface, default: Typeface): Boolean = when (face) {
    SystemFace.MONOSPACE -> widths(typeface, "i", "W", ".").distinct().size == 1
    SystemFace.SERIF -> widths(typeface, *SERIF_SAMPLES) != widths(default, *SERIF_SAMPLES)
}

private val SERIF_SAMPLES = arrayOf("i", "W", "g", "Hamburgefonstiv", "0123456789")

private fun widths(typeface: Typeface, vararg samples: String): List<Float> {
    val paint = Paint().apply {
        this.typeface = typeface
        textSize = 100f
    }
    return samples.map(paint::measureText)
}

private fun systemFiles(face: SystemFace): List<FaceFile> {
    val usual = File("/system/fonts").listFiles().orEmpty().toList()
    // The folder can be unreadable, or the fonts can live on another partition;
    // the platform's own list knows both.
    val listed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        SystemFonts.getAvailableFonts().mapNotNull { it.file }
    } else {
        emptyList()
    }
    return (usual + listed)
        .distinct()
        .filter { face.fileNames.matches(it.name) }
        .sortedBy { it.name }
        .map(::FaceFile)
}
