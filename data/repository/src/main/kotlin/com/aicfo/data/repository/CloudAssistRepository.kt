package com.aicfo.data.repository

import com.aicfo.core.common.AppError
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.aicfo.core.common.map
import com.aicfo.core.crypto.CloudKeyStore
import com.aicfo.core.model.AuditEvent
import com.aicfo.core.model.CloudKeyCheck
import com.aicfo.core.network.SarvamChatApi
import com.aicfo.core.network.SarvamPrompt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

/**
 * The cloud assistant (Sarvam): its key, whether it may be used, the call, and the call log
 * (ADR-0088; P-01, CHT-005, ARC-005).
 *
 * Why:  a repository is the only class that may touch the network (ARC-005), and the cloud call is
 *       the one place financial figures can leave the phone, so the conditions for it are decided
 *       here: no call without the user's own saved key (consent is checked by the app's gate before
 *       the verbaliser asks). Nothing about the user other than the verbalisation prompt is sent.
 * What: save and remove the key, make one call, count calls for the audit log.
 * Result: the settings screen and the chat verbaliser share one source of truth for the cloud.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
interface CloudAssistRepository : CloudCallLog {
    /**
     * Result: whether a key is saved. The key itself is never exposed to a screen.
     * Input: none. Output: `Flow<Boolean>`. Changelog: 2026-12-22 — Created.
     */
    fun observeKeySaved(): Flow<Boolean>

    /**
     * Checks the user's key with the provider, then saves it, encrypted.
     * Why:    the user's tap on "Save key" is what permits this one call; it carries fixed text and
     *         no user data, and it is counted like every other call (P-01, CHT-005).
     * Result: `Ok(check)`; a [CloudKeyCheck.REJECTED] key is **not** stored, every other one is, so
     *         saving still works offline (P-04). [AppError.Validation] (`cloud.key`) for a blank or
     *         malformed key, which is never sent.
     * Input: [key] — as pasted. Output: `Result<CloudKeyCheck, AppError>`.
     * Changelog: 2026-12-22 — Created; the check added by ADR-0089.
     */
    suspend fun saveKey(key: String): Result<CloudKeyCheck, AppError>

    /**
     * Deletes the saved key. Result: `Ok` or a storage error. Input: none.
     * Output: `Result<Unit, AppError>`. Changelog: 2026-12-22 — Created.
     */
    suspend fun removeKey(): Result<Unit, AppError>

    /**
     * Result: how many prompts have ever been sent to the cloud, from the audit log (CHT-005).
     * Input: none. Output: `Result<Int, AppError>`. Changelog: 2026-12-22 — Created.
     */
    suspend fun callCount(): Result<Int, AppError>

    /**
     * Sends one prompt. Blocking — call on the IO dispatcher.
     * Result: the reply text, or an error ([AppError.FeatureDisabled] with no key saved).
     * Input: [request]. Output: `Result<String, AppError>`. Changelog: 2026-12-22 — Created.
     */
    fun complete(request: SarvamPrompt): Result<String, AppError>
}

/**
 * Builds the [CloudAssistRepository] (ADR-0088; P-01, CHT-005).
 * Why:    the implementation is internal, and `RepositoryFactory` is already past detekt's size
 *         limit, so the cloud assistant gets a factory of its own beside its repository.
 * Result: a repository. Changelog: 2026-12-22 — Created for ADR-0088.
 */
object CloudAssistFactory {
    /**
     * Result: the repository. Input: [keys] — the encrypted key store; [client] — the pinned Sarvam
     * client; [keyCheck] — asks whether a key works; [audit]; [dispatchers].
     * Output: [CloudAssistRepository].
     */
    fun create(
        keys: CloudKeyStore,
        client: SarvamChatApi,
        keyCheck: (String) -> CloudKeyCheck,
        audit: AuditLogRepository,
        dispatchers: DispatcherProvider,
    ): CloudAssistRepository = SarvamCloudAssistRepository(keys, client, keyCheck, audit, dispatchers)
}

/**
 * The production [CloudAssistRepository].
 * Result: a repository over the key store, the Sarvam client and the audit log.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 * Input:  [keys]; [client]; [keyCheck]; [audit]; [dispatchers]. Output: a repository.
 */
internal class SarvamCloudAssistRepository(
    private val keys: CloudKeyStore,
    private val client: SarvamChatApi,
    private val keyCheck: (String) -> CloudKeyCheck,
    private val audit: AuditLogRepository,
    private val dispatchers: DispatcherProvider,
) : CloudAssistRepository {
    /** `null` until first read from disk, so nothing reads the file on the main thread. */
    private val keySaved = MutableStateFlow<Boolean?>(null)

    private val pendingCalls = AtomicInteger(0)

    override fun observeKeySaved(): Flow<Boolean> =
        keySaved
            .onStart {
                if (keySaved.value == null) {
                    keySaved.compareAndSet(null, withContext(dispatchers.io) { keys.read() != null })
                }
            }.filterNotNull()

    override suspend fun saveKey(key: String): Result<CloudKeyCheck, AppError> {
        val cleaned = CloudKeyRules.cleaned(key) ?: return Err(AppError.Validation(CloudKeyRules.FIELD))
        pendingCalls.incrementAndGet()
        val check = withContext(dispatchers.io) { keyCheck(cleaned) }
        flush()
        if (check == CloudKeyCheck.REJECTED) return Ok(check)
        return withContext(dispatchers.io) { keys.write(cleaned) }.map {
            keySaved.value = true
            check
        }
    }

    override suspend fun removeKey(): Result<Unit, AppError> {
        val erased = withContext(dispatchers.io) { keys.erase() }
        if (erased is Ok) keySaved.value = false
        return erased
    }

    override suspend fun callCount(): Result<Int, AppError> = audit.countSince(AuditEvent.CLOUD_LLM_CALL, 0L)

    override fun complete(request: SarvamPrompt): Result<String, AppError> {
        val key = keys.read() ?: return Err(AppError.FeatureDisabled)
        // Counted before the call: a timed-out request may still have reached Sarvam, and CHT-005
        // promises a count of times data left the phone, not of answers that came back.
        pendingCalls.incrementAndGet()
        return client.complete(key, request)
    }

    override suspend fun flush(): Result<Unit, AppError> {
        val calls = pendingCalls.getAndSet(0)
        repeat(calls) { done ->
            val written = audit.record(AuditEvent.CLOUD_LLM_CALL)
            if (written is Err) {
                pendingCalls.addAndGet(calls - done)
                return written
            }
        }
        return Ok(Unit)
    }
}

/**
 * What counts as a plausible API key (ADR-0088).
 * Why:    a pure rule, so it is testable alone. Deliberately loose: Sarvam's `sk_` prefix is a
 *         convention its docs mention, not a contract, so a key is refused only when it cannot be
 *         one — blank, with spaces inside (a pasted sentence), or implausibly long.
 * Result: the trimmed key, or `null`. Changelog: 2026-12-22 — Created.
 */
internal object CloudKeyRules {
    const val FIELD = "cloud.key"
    private const val MAX_LENGTH = 256

    /** Result: the trimmed key or `null`. Input: [raw] — as pasted. Output: `String?`. */
    fun cleaned(raw: String): String? {
        val key = raw.trim()
        return key.takeIf { it.isNotEmpty() && it.length <= MAX_LENGTH && it.none(Char::isWhitespace) }
    }
}
