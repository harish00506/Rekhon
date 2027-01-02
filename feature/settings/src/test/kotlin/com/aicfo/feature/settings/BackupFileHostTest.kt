package com.aicfo.feature.settings

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.app.ActivityOptionsCompat
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What the user is told about the encrypted backup's file (SEC-005, P-02).
 * Why:    an empty file nobody mentions is a backup the user believes in until they need it.
 * Changelog: 2027-01-02 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class BackupFileHostTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val folder = TemporaryFolder()

    private var status by mutableStateOf<BackupStatus>(BackupStatus.Idle)
    private val events = mutableListOf<SettingsEvent>()
    private val picker = Picker()

    /** Input: none — reads the test's state. Output: the composition. */
    @Composable
    private fun Host() =
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides picker) {
            BackupFileHost(status, events::add) { }
        }

    /** Result: the open picker answers. Input: [uri] — `null` when the user backs out. */
    private fun answer(uri: Uri?) = compose.runOnUiThread { picker.answer(uri) }

    /** Result: a sealed backup is waiting and its picker is open. */
    private fun sealed() {
        status = BackupStatus.ReadyToWrite(BYTES)
        compose.waitForIdle()
    }

    @Test
    fun `a backup is written, and backing out is not a failure`() {
        compose.setContent { Host() }
        val file = folder.newFile()
        sealed()
        answer(Uri.fromFile(file))
        assertArrayEquals(BYTES, file.readBytes())

        status = BackupStatus.Idle
        compose.waitForIdle()
        sealed()
        answer(null)

        assertEquals(listOf(SettingsEvent.BackupWritten(true), SettingsEvent.BackupDismissed), events)
    }

    /** Android closed the app behind the picker: the file was made, and the backup is gone. */
    @Test
    fun `a file left empty is reported as a failed backup`() {
        compose.setContent { Host() }
        sealed()
        status = BackupStatus.Idle
        compose.waitForIdle()

        answer(Uri.fromFile(folder.newFile()))

        assertEquals(listOf<SettingsEvent>(SettingsEvent.BackupWritten(false)), events)
    }

    /** Turning the phone rebuilds the screen while the picker is still open over it. */
    @Test
    fun `turning the phone does not open a second picker`() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Host() }
        sealed()

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        assertEquals(1, picker.openCount)
    }

    /** Stands in for the system's "save as" picker. */
    private class Picker : ActivityResultRegistryOwner {
        var openCount = 0
        private var waiting = 0

        override val activityResultRegistry =
            object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(
                    requestCode: Int,
                    contract: ActivityResultContract<I, O>,
                    input: I,
                    options: ActivityOptionsCompat?,
                ) {
                    openCount++
                    waiting = requestCode
                }
            }

        /** Result: the picker closes with [uri]. Input: [uri]. Output: none. */
        fun answer(uri: Uri?) {
            activityResultRegistry.dispatchResult(waiting, uri)
        }
    }

    private companion object {
        val BYTES = byteArrayOf(1, 2, 3)
    }
}
