package com.aicfo.app.di

import android.content.Context
import com.aicfo.app.cloud.CloudAssistGate
import com.aicfo.app.cloud.SarvamCloudCompletion
import com.aicfo.core.common.DispatcherProvider
import com.aicfo.core.crypto.CloudKeyStore
import com.aicfo.core.crypto.CloudKeyStoreFactory
import com.aicfo.core.network.SarvamChatFactory
import com.aicfo.core.network.SarvamPrompt
import com.aicfo.data.repository.AuditLogRepository
import com.aicfo.data.repository.CloudAssistFactory
import com.aicfo.data.repository.CloudAssistRepository
import com.aicfo.ml.llm.CloudCompletion
import com.aicfo.ml.llm.LlmRouting
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton

/**
 * The cloud assistant's object graph (ADR-0088; P-01, CHT-005).
 *
 * Why:  a module of its own, so everything that can send data off the phone is listed in one file
 *       a reviewer can read: the encrypted key, the pinned client, the repository and the adapter.
 * What: four providers, all singletons.
 * Result: the chat verbaliser and the consents screen share one [CloudAssistRepository].
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
@Module
@InstallIn(SingletonComponent::class)
object CloudAssistModule {
    /** Result: the encrypted key store. Input: [context]. Output: [CloudKeyStore]. */
    @Provides
    @Singleton
    fun provideCloudKeyStore(
        @ApplicationContext context: Context,
    ): CloudKeyStore = CloudKeyStoreFactory.create(context)

    /**
     * Result: the repository over the key, the pinned Sarvam client and the audit log.
     * Input: [keys]; [audit]; [dispatchers]. Output: [CloudAssistRepository].
     */
    @Provides
    @Singleton
    fun provideCloudAssistRepository(
        keys: CloudKeyStore,
        audit: AuditLogRepository,
        dispatchers: DispatcherProvider,
    ): CloudAssistRepository {
        val sarvam = SarvamChatFactory.create()
        return CloudAssistFactory.create(
            keys = keys,
            client = sarvam,
            keyCheck = { key -> sarvam.check(key, SarvamPrompt.keyCheck(LlmRouting.BUNDLED.cloudModel)) },
            audit = audit,
            dispatchers = dispatchers,
        )
    }

    /**
     * Result: Sarvam as the verbaliser's cloud model. Input: [gate]; [repository] — a provider, so
     * the Keystore-backed key store is not built at app start. Output: [CloudCompletion].
     */
    @Provides
    @Singleton
    fun provideCloudCompletion(
        gate: CloudAssistGate,
        repository: Provider<CloudAssistRepository>,
    ): CloudCompletion = SarvamCloudCompletion(gate, repository)
}
