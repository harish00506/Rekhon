package com.aicfo.feature.dashboard

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.app.ActivityOptionsCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What the two file pickers answer, and what the user is told (§5.10, P-02).
 * Why:    a backup nobody wrote, or a file nobody could read, has to be said: the user deletes the app
 *         believing the backup exists.
 * Changelog: 2027-01-02 — Created.
 */
@RunWith(RobolectricTestRunner::class)
class ArchiveHostTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val folder = TemporaryFolder()

    private var state by mutableStateOf<ArchiveUiState>(ArchiveUiState.Idle)
    private val events = mutableListOf<DashboardEvent>()
    private val pickers = Pickers()

    /** Result: the host over scripted pickers, with a button that picks a file. Input: [restoration]. */
    private fun show(restoration: StateRestorationTester? = null) {
        if (restoration == null) compose.setContent { Host() } else restoration.setContent { Host() }
    }

    /** Input: none — reads the test's state. Output: the composition. */
    @Composable
    private fun Host() =
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides pickers) {
            ArchiveHost(state, events::add) { pick -> Button(onClick = pick) { Text("pick") } }
        }

    @Test
    fun `a backup is written to the file the user named`() {
        val file = folder.newFile()
        pickers.created = Uri.fromFile(file)
        show()

        state = ArchiveUiState.ReadyToWrite(JSON)
        compose.waitForIdle()

        assertEquals(JSON, file.readText())
        assertEquals(listOf<DashboardEvent>(DashboardEvent.ExportWritten(true)), events)
    }

    /** Backing out of the picker is a choice, not a failure. */
    @Test
    fun `backing out of the picker says nothing`() {
        show()
        state = ArchiveUiState.ReadyToWrite(JSON)
        compose.waitForIdle()

        assertEquals(listOf<DashboardEvent>(DashboardEvent.ArchiveMessageDismissed), events)
    }

    /** Android closed the app behind the picker: the file was made, and the backup is gone. */
    @Test
    fun `a file left empty is reported as a failed backup`() {
        pickers.holds = true
        show()
        state = ArchiveUiState.ReadyToWrite(JSON)
        compose.waitForIdle()
        state = ArchiveUiState.Idle
        compose.waitForIdle()

        compose.runOnUiThread { pickers.answer(Uri.fromFile(folder.newFile())) }

        assertEquals(listOf<DashboardEvent>(DashboardEvent.ExportWritten(false)), events)
    }

    /** Turning the phone rebuilds the screen while the picker is still open over it. */
    @Test
    fun `turning the phone does not open a second picker`() {
        pickers.holds = true
        val restoration = StateRestorationTester(compose)
        show(restoration)
        state = ArchiveUiState.ReadyToWrite(JSON)
        compose.waitForIdle()

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        assertEquals(1, pickers.createCount)
    }

    @Test
    fun `a file that cannot be read says so`() {
        pickers.opened = Uri.fromFile(folder.root.resolve("gone.json"))
        show()

        compose.onNodeWithText("pick").performClick()

        assertEquals(1, events.size)
        assertTrue("$events", events.single() !is DashboardEvent.ImportPicked)
    }

    /** Stands in for the system pickers. Input: what each answers. */
    private class Pickers : ActivityResultRegistryOwner {
        var created: Uri? = null
        var opened: Uri? = null
        var holds = false
        var createCount = 0
        private var waiting = 0

        override val activityResultRegistry =
            object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(
                    requestCode: Int,
                    contract: ActivityResultContract<I, O>,
                    input: I,
                    options: ActivityOptionsCompat?,
                ) {
                    val isCreate = contract is ActivityResultContracts.CreateDocument
                    if (isCreate) createCount++
                    waiting = requestCode
                    if (!holds) dispatchResult(requestCode, if (isCreate) created else opened)
                }
            }

        /** Result: the open picker answers. Input: [uri]. Output: none. */
        fun answer(uri: Uri?) {
            activityResultRegistry.dispatchResult(waiting, uri)
        }
    }

    private companion object {
        const val JSON = """{"archiveVersion":1}"""
    }
}
