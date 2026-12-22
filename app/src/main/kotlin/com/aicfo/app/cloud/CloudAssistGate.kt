package com.aicfo.app.cloud

import com.aicfo.core.common.Ok
import com.aicfo.core.datastore.ConsentFeature
import com.aicfo.core.datastore.ConsentStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Whether the user has consented to the cloud assistant, held in memory (ADR-0088; P-01).
 *
 * Why:  the chat verbaliser is synchronous and must decide per turn whether the cloud is allowed,
 *       but consent lives in DataStore, which is read asynchronously, and `runBlocking` is banned
 *       outside tests. So, like `SmsConsentWatcher`, this watches the consent for the life of the
 *       app and keeps the answer in a volatile field the verbaliser reads instantly. A withdrawal
 *       takes effect on the next question, as the consents screen promises.
 *
 *       It watches the consent only, not the key: the key store needs the Android Keystore and the
 *       call log needs the database, and neither may be opened at app start, before the lock. The
 *       key is checked when a prompt is about to be sent; with none saved, nothing is sent.
 * What: one boolean, `false` until the first emission, so nothing is sent before consent is known;
 *       an unreadable ledger reads as not granted (absence is never consent).
 * Result: [consented] mirrors the `CLOUD_LLM` consent.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 *
 * Input:  [consents]; [scope] — the application scope. Output: a gate.
 */
@Singleton
class CloudAssistGate
    @Inject
    constructor(
        private val consents: ConsentStore,
        private val scope: CoroutineScope,
    ) {
        @Volatile
        var consented: Boolean = false
            private set

        /**
         * Starts watching. Called once from `CfoApplication.onCreate`.
         * Result: [consented] tracks the consent from now on. Input: none. Output: none.
         * Changelog: 2026-12-22 — Created.
         */
        fun start() {
            consents
                .observe(ConsentFeature.CLOUD_LLM)
                .onEach { state -> consented = (state as? Ok)?.value?.granted == true }
                .launchIn(scope)
        }
    }
