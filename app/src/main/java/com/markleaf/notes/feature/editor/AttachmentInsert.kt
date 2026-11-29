package com.markleaf.notes.feature.editor

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import com.markleaf.notes.R
import com.markleaf.notes.util.AttachmentManager

/**
 * What the editor writes for an attachment it has just copied in: an image as
 * `![](…)`, as it always has, and any other file (#620) or a recording (#619)
 * as a link named after the file, which the preview opens in the app the user
 * picks.
 */
internal fun attachmentInsertion(result: AttachmentManager.Result): String =
    if (result.isImage) {
        "![](${result.relativePath})\n"
    } else {
        "[${attachmentLinkText(result.displayName)}](${result.relativePath})\n"
    }

/**
 * A file's name as link text: on one line, and with the characters that
 * would end or nest the link escaped, so `notes [draft].pdf` stays its name.
 */
internal fun attachmentLinkText(name: String): String {
    val oneLine = name.replace(Regex("\\s+"), " ").trim()
    return buildString {
        for (c in oneLine) {
            if (c == '\\' || c == '[' || c == ']') append('\\')
            append(c)
        }
    }
}

/**
 * "Record audio" (#619). Markleaf has no microphone permission and does not
 * record (spec 6.3); this asks the phone's recorder app to, and the clip it
 * returns is attached like any other file. Recorders that take the request
 * answer with the clip's URI and read access to it.
 */
internal object RecordAudioContract : ActivityResultContract<Unit, Uri?>() {

    private fun request() = Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION)

    override fun createIntent(context: Context, input: Unit): Intent = request()

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        intent?.data?.takeIf { resultCode == Activity.RESULT_OK }

    /**
     * Whether an installed app takes the request. Without one the editor
     * leaves the row out rather than offer a tap that does nothing. The
     * manifest's `<queries>` entry is what lets this see the recorder.
     */
    fun isAvailable(context: Context): Boolean =
        request().resolveActivity(context.packageManager) != null
}

/** Open the recorder, saying so if it went away since the editor looked. */
internal fun launchRecorder(launcher: ActivityResultLauncher<Unit>, context: Context) {
    try {
        launcher.launch(Unit)
    } catch (gone: ActivityNotFoundException) {
        Toast.makeText(context, R.string.record_audio_unavailable, Toast.LENGTH_SHORT).show()
    }
}
