package com.aicfo.feature.accounts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Clock
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.onOk
import com.aicfo.core.model.Account
import com.aicfo.core.model.MoneyFormatter
import com.aicfo.data.repository.AccountRepository
import com.aicfo.data.repository.CreditCardRepository
import com.aicfo.data.repository.DemoModeRepository
import com.aicfo.data.repository.LoanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Holds the account editor's state (issue 2.5; ARC-003, ARC-004, FR-ACC-001).
 *
 * Why:  one ViewModel serves both create and edit, because the fields, the validation and the save
 *       are identical and the only difference is whether an id arrived. Two screens would drift:
 *       the day a field is added, one of them would get it.
 * What: exposes [uiState] and handles [AccountEditorEvent]s.
 * Result: creating and editing an account are provably the same code path.
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *
 * **The typed amount is parsed once, here, at save** — `MoneyFormatter.parse` (MNY-001). The state
 * carries text while the user is typing, because `"1."` is a legitimate thing to have on screen and
 * is not an amount. Nothing in the UI layer does money arithmetic.
 *
 * Input:  [repository] — the accounts store; [clock] — today, for the balance's day (TIM-001);
 *         [savedState] — carries the route's `accountId`, which
 *         is `null` when creating. Output: an observable screen state.
 */
@HiltViewModel
class AccountEditorViewModel
    @Inject
    constructor(
        private val repository: AccountRepository,
        private val cards: CreditCardRepository,
        private val loans: LoanRepository,
        private val clock: Clock,
        private val savedState: SavedStateHandle,
        private val demoMode: DemoModeRepository,
    ) : ViewModel() {
        /**
         * The account this form writes to, `null` until it exists.
         *
         * Read from [savedState] each time because creating the account sets it: when its card or loan
         * terms are then refused, the next Save must update that account, not create a second one.
         */
        private val accountId: String?
            get() = savedState.get<String>(ACCOUNT_ID_KEY)?.takeIf { it.isNotBlank() }

        private val _uiState = MutableStateFlow(AccountEditorUiState(isLoading = accountId != null))

        /**
         * The screen's state.
         * Result: emits the current [AccountEditorUiState] and every update. Read-only to callers.
         */
        val uiState: StateFlow<AccountEditorUiState> = _uiState.asStateFlow()

        /**
         * Whether this account is known to have card or loan terms on file.
         * Why:    terms that could not be read also leave the section empty, and saving that form must
         *         not remove them. Changelog: 2027-01-02 — Created.
         */
        private var hasTermsOnFile = false

        init {
            val today = clock.today().toString()
            _uiState.update { it.copy(todayIsoDate = today, balanceDateText = today) }
            accountId?.let(::load)
        }

        /**
         * Loads the account being edited.
         * Why:    the form must open on the stored values, not on blanks — an editor that opens
         *         empty and saves would silently clear the account's name.
         * Result: fills the fields, or sets `errorCode` when the account is gone.
         * Input:  [id]. Output: none (launches on `viewModelScope`).
         */
        private fun load(id: String) {
            viewModelScope.launch {
                when (val outcome = repository.find(id)) {
                    is Ok -> {
                        // The card's and the loan's terms are further reads, each only meaningful
                        // for one type. Folding them into the same state update rather than
                        // emitting three times keeps the form from flashing an empty type-specific
                        // section before it fills (ARC-004). Both are read regardless of the type
                        // held: the account's type could have been changed since, and a read that
                        // finds nothing costs one indexed lookup by primary key.
                        val card = (cards.find(id) as? Ok)?.value
                        val loan = (loans.find(id) as? Ok)?.value
                        hasTermsOnFile = card != null || loan != null
                        _uiState.update { outcome.value.toEditorState().withCard(card).withLoan(loan) }
                    }
                    is Err -> _uiState.update { it.copy(isLoading = false, errorCode = outcome.error.code) }
                }
            }
        }

        /**
         * Handles something the user did.
         * Why:    one entry point, so the sealed interface's exhaustiveness guarantees no
         *         interaction is silently unhandled.
         * Result: applies the event. Input: [event]. Output: none.
         */
        fun onEvent(event: AccountEditorEvent) {
            when (event) {
                is AccountEditorEvent.NameChanged ->
                    _uiState.update { it.copy(name = event.value).without(NameField) }
                is AccountEditorEvent.TypeChanged ->
                    _uiState.update { it.withType(event.value).copy(problems = emptyMap(), errorCode = null) }
                is AccountEditorEvent.InstitutionChanged -> _uiState.update { it.copy(institution = event.value) }
                is AccountEditorEvent.OpeningBalanceChanged ->
                    _uiState.update { it.copy(openingBalanceText = event.value).without(BalanceField) }

                is AccountEditorEvent.BalanceDateChanged ->
                    _uiState.update { it.copy(balanceDateText = event.isoDate) }

                is AccountEditorEvent.IncludeInNetWorthChanged ->
                    _uiState.update { it.copy(includeInNetWorth = event.value) }

                is AccountEditorEvent.CardFieldChanged ->
                    _uiState.update { it.withCardField(event.field, event.value).without(event.field) }

                is AccountEditorEvent.LoanFieldChanged ->
                    _uiState.update { it.withLoanField(event.field, event.value).without(event.field) }

                AccountEditorEvent.Save -> save()
                AccountEditorEvent.DismissError -> _uiState.update { it.copy(errorCode = null) }
            }
            if (event is AccountEditorEvent.Edit) _uiState.update { it.copy(hasUnsavedEdits = true) }
        }

        /**
         * Writes the form.
         *
         * Why:    the same call for both cases, chosen by whether an id is held. A blank amount
         *         parses to zero rather than failing, because an account opened at zero is ordinary
         *         and refusing it would make the field feel required when it is not — but a *bad*
         *         amount ("12.345", or something that would overflow) is refused, because guessing
         *         what the user meant about money is the one thing this app must never do (P-03).
         *
         *         **Everything typed is checked before anything is written** (UX review 2026-12-24). The
         *         account used to be created first, so a forgotten statement day left it behind, and
         *         the corrected Save made a second one.
         * Result: sets `isSaved` so the screen leaves, or `problems` and `errorCode` and stays.
         * Input:  none. Output: none (launches on `viewModelScope`).
         */
        private fun save() {
            val state = _uiState.value
            if (!state.canSave) return

            val problems = state.findProblems()
            val balance = state.parsedOpeningBalance()
            if (problems.isNotEmpty() || balance == null) {
                _uiState.update { it.refused(problems) }
                return
            }

            _uiState.update { it.copy(isSaving = true, errorCode = null, problems = emptyMap()) }
            viewModelScope.launch {
                val draft = state.toDraft(balance, demoMode.activeCurrency.first())
                val outcome = accountId?.let { repository.update(it, draft) } ?: repository.create(draft)
                if (outcome is Err) {
                    _uiState.update { it.copy(isSaving = false, errorCode = outcome.error.code) }
                    return@launch
                }

                // The type-specific terms are written **after** the account exists, because they are
                // keyed by its id — and on create that id does not exist until the line above
                // returns.
                val saved = (outcome as Ok).value
                savedState[ACCOUNT_ID_KEY] = saved.id
                val termsOutcome = saveTypeTerms(saved.id, state)
                _uiState.update {
                    when (termsOutcome) {
                        is Err -> it.savedWithoutTerms(saved, termsOutcome.error)
                        else -> it.copy(isSaving = false, isSaved = true)
                    }
                }
            }
        }

        /**
         * Writes whichever type-specific section the form is showing (issue 6.2).
         *
         * Why:    the two sections are mutually exclusive — a card is never a loan — so this reads
         *         as a chain rather than a branch, and each half decides for itself whether it has
         *         anything to do. Written as one call site so [save] keeps a single failure point
         *         and stays inside the 40-line function limit (§21.6).
         * Result: the first `Err` of the two, or `Ok(Unit)` when neither had anything to write.
         * Input:  [id] — the saved account; [state] — the form. Output: `Result<Unit, AppError>`.
         * Changelog: 2026-08-20 — Created for issue 6.2.
         */
        private suspend fun saveTypeTerms(
            id: String,
            state: AccountEditorUiState,
        ): Result<Unit, AppError> =
            when (val card = saveCardTerms(id, state)) {
                is Err -> card
                else -> saveLoanTerms(id, state)
            }

        /**
         * Writes the card's terms, if this is a card and they are complete.
         *
         * Why:    separate from the account write and after it, because `credit_card` is keyed by
         *         `account_id` — on a create, that id does not exist until the account is stored.
         *
         *         **Silence rather than an error when the fields are blank.** A credit-card account
         *         with no terms yet is a supported state: the user made the account and will fill in
         *         the limit later, and refusing the save would make three optional fields feel
         *         mandatory. `hasCardTerms` is all-or-nothing precisely so a *partial* set cannot
         *         reach here and produce a card that computes nothing.
         *
         *         **A partial set never reaches here**: [save] refuses it first, beside the field that
         *         is missing.
         * Result: `Ok(Unit)` when there was nothing to write or the write succeeded; the repository's
         *         `Err` otherwise — including `account.notACreditCard`, which is a real answer if the
         *         type was changed away between typing and saving.
         * Input:  [id] — the saved account; [state] — the form. Output: `Result<Unit, AppError>`.
         * Changelog: 2026-08-17 — Created for issue 6.1.
         *            2026-09-17 — A partial section is a validation error (card APR follow-up).
         */
        private suspend fun saveCardTerms(
            id: String,
            state: AccountEditorUiState,
        ): Result<Unit, AppError> {
            if (!state.showsCardFields) return Ok(Unit)
            // Validation has refused a half-filled section, so this one is empty (2027-01-02).
            if (!state.hasCardTerms) return if (hasTermsOnFile) cards.remove(id) else Ok(Unit)
            val card = state.toCreditCard(id) ?: return Err(AppError.Validation(VALIDATION_ERROR_CODE))
            return cards.save(card).onOk { hasTermsOnFile = true }
        }

        /**
         * Writes the loan's terms, if this is a loan and they are complete (issue 6.2; FR-ACC-003).
         *
         * Why:    the same shape [saveCardTerms] has, and for the same reasons — after the account
         *         write because `loan` is keyed by `account_id`, and silent on a blank section
         *         because a loan account whose terms have not been filled in yet is a supported
         *         state.
         *
         *         **The repository's refusal is surfaced, not swallowed.** Terms whose EMI cannot
         *         cover the first month's interest never amortise, and `LoanRepository.save`
         *         returns `Err(Validation)` for them without writing. Reporting that here is what
         *         keeps the form open with the user's typing intact, rather than sending them to a
         *         loan row that shows nothing and explains nothing.
         * Result: `Ok(Unit)` when there was nothing to write or the write succeeded; the
         *         repository's `Err` otherwise — including `account.notALoan` when the type was
         *         changed away between typing and saving.
         * Input:  [id] — the saved account; [state] — the form. Output: `Result<Unit, AppError>`.
         * Changelog: 2026-08-20 — Created for issue 6.2.
         */
        private suspend fun saveLoanTerms(
            id: String,
            state: AccountEditorUiState,
        ): Result<Unit, AppError> {
            if (!state.showsLoanFields) return Ok(Unit)
            if (!state.hasLoanInput) return if (hasTermsOnFile) loans.remove(id) else Ok(Unit)
            val loan = state.toLoan(id) ?: return Err(AppError.Validation(VALIDATION_ERROR_CODE))
            return loans.save(loan).onOk { hasTermsOnFile = true }
        }

        companion object {
            /** The route argument this ViewModel reads. Must match `CfoRoute.AccountEditor`'s property. */
            const val ACCOUNT_ID_KEY = "accountId"

            /** The `AppError.Validation` code, so the screen can look up wording in `strings.xml`. */
            const val VALIDATION_ERROR_CODE = "validation"
        }
    }

/**
 * Fills the editor from a stored account.
 * Why:    the form shows what the account holds now, the figure the user can check against their
 *         bank. Changing it is saved as an adjustment by the repository, never by rewriting the
 *         past (FR-ACC-006, ADR-0092).
 * Result: an [AccountEditorUiState] showing the stored values.
 * Input:  the receiver. Output: [AccountEditorUiState].
 * Changelog: 2026-07-28 — Created for issue 2.5.
 *            2026-12-24 — Shows the current balance, not the first one.
 */
internal fun Account.toEditorState(): AccountEditorUiState =
    AccountEditorUiState(
        id = id,
        name = name,
        type = type,
        institution = institution.orEmpty(),
        openingBalanceText = MoneyFormatter.editable(type.signed(balance)),
        loadedBalance = balance,
        hasMovement = balance != openingBalance,
        includeInNetWorth = includeInNetWorth,
        isLoading = false,
    )
