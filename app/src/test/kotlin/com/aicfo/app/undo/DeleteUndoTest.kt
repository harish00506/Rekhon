package com.aicfo.app.undo

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.data.repository.DeletedItem
import com.aicfo.data.repository.DeletedItemKind
import com.aicfo.data.repository.DeletedItemRepository
import com.aicfo.data.repository.RepositoryFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * "Account deleted · Undo", from the announcement to the restore (ADR-0091).
 *
 * Why:  each half is simple and the join is where it can fail: the wrong item restored, an Undo that
 *       reports success when the store refused, or a second delete whose offer never appears.
 * What: the words for each kind; the tap; a refusal; two deletes in a row; and no restore untapped.
 * Result: Undo does what it says, to the thing it names.
 * Changelog: 2026-12-24 — Created (ADR-0091).
 */
@RunWith(RobolectricTestRunner::class)
class DeleteUndoTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val channel = RepositoryFactory.recentDeletes()
    private val store = RecordingDeletedItemRepository()

    /** Input: none. Output: the snackbar's delete half, listening. */
    @Before
    fun setUp() {
        val viewModel = UndoDeleteViewModel(channel, store)
        compose.setContent {
            CfoTheme {
                val host = remember { SnackbarHostState() }
                DeleteUndoEffect(host, viewModel)
                SnackbarHost(host)
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `undo restores the item that was announced and says so`() {
        announce(DeletedItemKind.ACCOUNT, "account:7")
        compose.onNodeWithText("Account deleted").assertIsDisplayed()

        compose.onNodeWithText("Undo").performClick()

        assertEquals(listOf(DeletedItem(DeletedItemKind.ACCOUNT, "account:7")), store.restored)
        compose.onNodeWithText("Put back as it was.").assertIsDisplayed()
    }

    @Test
    fun `a refused undo is reported, not claimed`() {
        store.result = Err(AppError.NotFound)
        announce(DeletedItemKind.GOAL, "goal:1")

        compose.onNodeWithText("Undo").performClick()

        compose.onNodeWithText("Could not put it back.").assertIsDisplayed()
    }

    @Test
    fun `a second delete takes over the offer at once`() {
        announce(DeletedItemKind.BUDGET, "budget:1")
        announce(DeletedItemKind.HOLDING, "holding:1")

        compose.onNodeWithText("Budget removed").assertDoesNotExist()
        compose.onNodeWithText("Investment deleted").assertIsDisplayed()
        compose.onNodeWithText("Undo").performClick()

        assertEquals(listOf(DeletedItem(DeletedItemKind.HOLDING, "holding:1")), store.restored)
    }

    @Test
    fun `nothing is restored unless the action is tapped`() {
        announce(DeletedItemKind.GOAL, "goal:1")

        compose.onNodeWithText("Goal deleted").assertIsDisplayed()
        assertTrue(store.restored.isEmpty())
    }

    /** Result: the delete is announced and the snackbar settles. Input: [kind], [id]. Output: none. */
    private fun announce(
        kind: DeletedItemKind,
        id: String,
    ) {
        channel.announce(DeletedItem(kind, id))
        compose.waitForIdle()
    }
}

/** A store that records what it was asked to restore. Changelog: 2026-12-24 — Created (ADR-0091). */
private class RecordingDeletedItemRepository : DeletedItemRepository {
    /** Every item asked for. */
    val restored: MutableList<DeletedItem> = mutableListOf()

    /** What [restore] returns. */
    var result: Result<Unit, AppError> = Ok(Unit)

    override suspend fun restore(item: DeletedItem): Result<Unit, AppError> {
        restored += item
        return result
    }
}
