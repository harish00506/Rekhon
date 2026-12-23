package com.aicfo.feature.owned

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.data.repository.BuyListRepository
import com.aicfo.data.repository.OwnershipRepository
import com.aicfo.domain.engines.ownership.types.CareType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The "things you own" screen's state holder (ADR-0090; ARC-004, ARC-005).
 *
 * Why:  it forwards what was typed and shows what the engines answered. It works out no date and no
 *       amount beyond rupees to paise.
 * Result: a form closes only once its write is accepted, so a refusal leaves the typing in place.
 *       A replacement goes on the buy list only when the user asks (P-07).
 * Changelog: 2026-12-23 — Created for ADR-0090.
 * Input:  [repository]; [buyList]; [clock] — only to start a date field at today (TIM-001).
 */
@HiltViewModel
class OwnedViewModel
    @Inject
    constructor(
        private val repository: OwnershipRepository,
        private val buyList: BuyListRepository,
        private val clock: Clock,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(OwnedUiState())

        /** The screen's state. Output: `StateFlow<OwnedUiState>`. */
        val uiState: StateFlow<OwnedUiState> = _uiState.asStateFlow()

        init {
            repository.observeRegister()
                .onEach { result ->
                    _uiState.update { state ->
                        when (result) {
                            is Ok -> state.copy(register = result.value)
                            is Err -> state.copy(hasError = true)
                        }
                    }
                }.launchIn(viewModelScope)
        }

        /** Handles one event. Input: [event]. Output: none. */
        fun onEvent(event: OwnedEvent) {
            when (event) {
                is OwnedEvent.Open -> open(event.form)
                // A changed quote makes the old answer stale, so it goes.
                is OwnedEvent.Change -> _uiState.update { it.copy(form = event.form, verdict = null) }
                OwnedEvent.Close -> _uiState.update { it.copy(form = null, verdict = null, hasError = false) }
                OwnedEvent.Save -> save()
                is OwnedEvent.RemoveItem -> write { repository.removeItem(event.itemId) }
                is OwnedEvent.RemoveCare -> write { repository.removeCare(event.careId) }
                is OwnedEvent.RemoveRenewal -> write { repository.removeRenewal(event.renewalId) }
                is OwnedEvent.MarkRenewed -> write { repository.markRenewed(event.renewalId) }
                is OwnedEvent.PutOnBuyList -> putOnBuyList(event.itemId)
            }
        }

        /** Result: [form] is open; a new service or repair starts at today. Input: [form]. */
        private fun open(form: OwnedForm) {
            val today = clock.today().toString()
            val ready = if (form is OwnedForm.Care && form.doneOn.isBlank()) form.copy(doneOn = today) else form
            _uiState.update { it.copy(form = ready, verdict = null, hasError = false) }
        }

        /** Saves the open form; a quote is asked, not saved. Input: none. Output: none. */
        private fun save() {
            val form = _uiState.value.form?.takeIf { it.canSave } ?: return
            when (form) {
                is OwnedForm.Item -> write(CLOSE) { repository.saveItem(form.toDraft()) }
                is OwnedForm.Renewal -> write(CLOSE) { repository.saveRenewal(form.toDraft()) }
                is OwnedForm.Care -> write(CLOSE) { repository.logCare(form.toDraft()) }
                is OwnedForm.Quote -> ask(form)
            }
        }

        /** Asks AI-OWN about a repair. Result: the verdict, if the same quote is still open. */
        private fun ask(form: OwnedForm.Quote) {
            val quote = rupees(form.cost) ?: return
            viewModelScope.launch {
                val result = repository.checkRepair(form.itemId, quote)
                _uiState.update { state ->
                    when {
                        state.form != form -> state
                        result is Ok -> state.copy(verdict = result.value, hasError = false)
                        else -> state.copy(hasError = true)
                    }
                }
            }
        }

        /** Adds the item at the price paid; with no price there is nothing to add. Input: [itemId]. */
        private fun putOnBuyList(itemId: String) {
            val items = _uiState.value.register?.items.orEmpty()
            val item = items.firstOrNull { it.assessment.item.id == itemId }?.assessment?.item ?: return
            val price = item.price ?: return
            write({ it.copy(buyListedItemId = itemId) }) { buyList.add(name = item.label, price = price) }
        }

        /** Runs a write. Result: [onSuccess] applied, or the refusal shown. Input: [onSuccess]; [block]. */
        private fun write(
            onSuccess: (OwnedUiState) -> OwnedUiState = { it },
            block: suspend () -> Result<*, AppError>,
        ) {
            viewModelScope.launch {
                val isStored = block() is Ok
                _uiState.update { state ->
                    val next = if (isStored) onSuccess(state) else state
                    next.copy(hasError = !isStored)
                }
            }
        }

        internal companion object {
            private val CLOSE: (OwnedUiState) -> OwnedUiState = { it.copy(form = null, verdict = null) }

            /** Result: the repair form for a quote the user accepted, already filled. Input: [quote]. */
            fun repairFrom(quote: OwnedForm.Quote) =
                OwnedForm.Care(itemId = quote.itemId, type = CareType.REPAIR, cost = quote.cost)
        }
    }
