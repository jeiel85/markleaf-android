package com.markleaf.notes.feature.settings

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import com.markleaf.notes.R
import com.markleaf.notes.data.settings.CustomTheme
import com.markleaf.notes.data.settings.CustomThemeCodec
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Reading and writing theme files picked with the system file picker (#679).
 * No storage permission and nothing leaves the device: the reader chooses
 * where a file comes from and where Export puts it. Blocking I/O — call off
 * the main thread.
 */
internal object CustomThemeFile {

    /** What the picker offers: providers often report `.json` as plain text or bytes. */
    val MIME_TYPES = arrayOf("application/json", "text/plain", "application/octet-stream")

    const val SUGGESTED_NAME = "markleaf-theme.json"

    sealed interface ImportResult {
        data class Imported(val theme: CustomTheme) : ImportResult

        /** Not a theme: [message] says why, [detail] fills its `%1$s` when it has one. */
        data class Rejected(@StringRes val message: Int, val detail: String? = null) : ImportResult
    }

    fun read(context: Context, uri: Uri): ImportResult {
        val bytes = try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return ImportResult.Rejected(R.string.font_custom_unreadable)
            input.use { readAtMost(it, CustomThemeCodec.MAX_BYTES) }
                ?: return ImportResult.Rejected(R.string.custom_theme_too_large)
        } catch (e: IOException) {
            return ImportResult.Rejected(R.string.font_custom_unreadable)
        } catch (e: SecurityException) {
            // The grant behind a picked document can be revoked before we read it.
            return ImportResult.Rejected(R.string.font_custom_unreadable)
        }
        // A byte-order mark is common in files saved by Windows editors. Built
        // from its code point: a literal one in this source fails lint
        // (ByteOrderMark) and is invisible when read.
        val text = bytes.toString(Charsets.UTF_8).removePrefix(Char(0xFEFF).toString())
        return when (val result = CustomThemeCodec.parse(text)) {
            is CustomThemeCodec.ParseResult.Valid -> ImportResult.Imported(result.theme)
            CustomThemeCodec.ParseResult.NotJson -> ImportResult.Rejected(R.string.custom_theme_not_json)
            CustomThemeCodec.ParseResult.NotATheme -> ImportResult.Rejected(R.string.custom_theme_not_a_theme)
            CustomThemeCodec.ParseResult.Newer -> ImportResult.Rejected(R.string.custom_theme_newer)
            is CustomThemeCodec.ParseResult.Invalid ->
                ImportResult.Rejected(R.string.custom_theme_invalid_format, result.at)
        }
    }

    /** Whether [text] was written to [uri] in full. */
    fun write(context: Context, uri: Uri, text: String): Boolean = try {
        // "wt" truncates: a shorter file chosen over a longer one must not keep its tail.
        val output = context.contentResolver.openOutputStream(uri, "wt")
        output?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
    } catch (e: IOException) {
        false
    } catch (e: SecurityException) {
        false
    } catch (e: IllegalArgumentException) {
        // A provider that doesn't support the "wt" mode.
        false
    }

    /** The whole stream, or null when it holds more than [maxBytes]. */
    private fun readAtMost(input: InputStream, maxBytes: Int): ByteArray? {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return output.toByteArray()
            if (output.size() + count > maxBytes) return null
            output.write(buffer, 0, count)
        }
    }
}
