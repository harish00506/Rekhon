package com.aicfo.app.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.aicfo.app.R
import com.aicfo.core.designsystem.component.CfoAccentButton
import com.aicfo.core.designsystem.component.CfoIcons
import com.aicfo.core.designsystem.component.CfoListRow
import com.aicfo.core.designsystem.theme.CfoDimens

/**
 * The design's "What would you like to do?" sheet (ADR-0083).
 *
 * Why:  the design gathers the app's create actions in one sheet behind the add button. Each
 *       action is a destination that already exists — capture, the receipt scanner, bank messages, the account
 *       editor, goals, the assistant — so the sheet is navigation only and holds no rule.
 * What: a modal sheet of rows and the assistant button.
 * Result: one tap from the sheet reaches any create flow.
 * Changelog: 2026-11-25 — Created for the Rekhon redesign.
 *            2026-12-25 — Bank messages, which only the typed form led to.
 *
 * Input:  [onNavigate] — called with the chosen route; the caller closes the sheet;
 *         [onDismiss].
 * Output: the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionsSheet(
    onNavigate: (CfoRoute) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        QuickActionsContent(onNavigate)
    }
}

/**
 * The sheet's rows, without the sheet, so a screenshot test can draw them.
 * Result: the composition. Input: [onNavigate]. Output: none.
 * Changelog: 2026-12-25 — Split out of [QuickActionsSheet].
 */
@Composable
internal fun QuickActionsContent(onNavigate: (CfoRoute) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(CfoDimens.spaceLg).testTag(TAG_QUICK_SHEET),
        verticalArrangement = Arrangement.spacedBy(CfoDimens.spaceSm),
    ) {
        Text(stringResource(R.string.quick_actions_title), style = MaterialTheme.typography.titleLarge)
        QuickRow(R.string.add_transaction, CfoIcons.Receipt) { onNavigate(CfoRoute.AddTransaction) }
        QuickRow(R.string.quick_scan_receipt, CfoIcons.Camera) { onNavigate(CfoRoute.ReceiptReview) }
        QuickRow(R.string.quick_bank_messages, CfoIcons.Sms) { onNavigate(CfoRoute.SmsDrafts) }
        QuickRow(R.string.quick_new_account, CfoIcons.Bank) { onNavigate(CfoRoute.AccountEditor()) }
        QuickRow(R.string.quick_set_goal, CfoIcons.Goal) { onNavigate(CfoRoute.Goals) }
        CfoAccentButton(
            text = stringResource(R.string.quick_ask_assistant),
            onClick = { onNavigate(CfoRoute.Chat) },
            modifier = Modifier.fillMaxWidth().padding(top = CfoDimens.spaceSm),
        )
    }
}

/**
 * One action row.
 * Result: a tappable icon row. Input: [labelRes], [icon], [onClick]. Output: the row.
 */
@Composable
private fun QuickRow(
    labelRes: Int,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    CfoListRow(
        title = stringResource(labelRes),
        leadingIcon = icon,
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
    )
}

/** Test tag for the sheet's content. */
internal const val TAG_QUICK_SHEET = "cfo_quick_actions"
