package com.aicfo.core.designsystem.component

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Asks the user where to save [content], and writes it there.
 * Why:    the readable export and the encrypted backup each did this, with the same two faults. When
 *         Android closed the app behind the picker, the file was created empty and nothing was said;
 *         and turning the phone opened a second picker. The user chooses the place, so the app needs no
 *         storage permission.
 * What:   the system picker, opened once for each content, and the write.
 * Result: [onDone] hears how it ended.
 * Input:  [content] — `null` until there is something to save; [mimeType]; [fileName] — the suggestion;
 *         [onDone]. Output: no UI of its own.
 * Changelog: 2027-01-02 — Created, from `ArchiveHost` and `BackupFileHost`.
 */
@Composable
fun SaveNewFile(
    content: ByteArray?,
    mimeType: String,
    fileName: String,
    onDone: (FileSave) -> Unit,
) {
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mimeType)) { uri ->
            onDone(
                when {
                    uri == null -> FileSave.CANCELLED
                    // No content here means the app was restarted behind the picker.
                    content != null && context.write(uri, content) -> FileSave.SAVED
                    else -> FileSave.FAILED
                },
            )
        }
    val version = content?.contentHashCode()
    var askedFor by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(version) {
        if (version != null && version != askedFor) picker.launch(fileName)
        askedFor = version
    }
}

/**
 * Writes [bytes] to the file the user picked.
 * Why:    `"wt"` truncates: saving over a longer file would otherwise leave its tail behind, and the
 *         result could not be read back.
 * Result: `true` when written. Input: the receiver; [uri]; [bytes]. Output: [Boolean].
 * Changelog: 2027-01-02 — Moved here from both callers.
 */
private fun Context.write(
    uri: Uri,
    bytes: ByteArray,
): Boolean =
    runCatching {
        contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } != null
    }.getOrDefault(false)
