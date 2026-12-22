package com.aicfo.core.crypto

import android.content.Context
import com.aicfo.core.common.AppError
import com.aicfo.core.common.Err
import com.aicfo.core.common.Ok
import com.aicfo.core.common.Result
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import java.io.File

/**
 * The user's cloud-assistant API key, encrypted on the phone (ADR-0088; SEC-003, P-01).
 *
 * Why:  the user chose to paste their own Sarvam key into Settings rather than have one built into
 *       the APK, where anyone holding the file could take it. A key that spends the user's credit
 *       is a secret, so it gets the same treatment as receipt photos: Tink AES-256-GCM under a
 *       hardware-backed Keystore master key, written to app-private storage, and listed in
 *       [CryptoSecrets] so "Erase everything" destroys it. Tink rather than hand-rolled crypto
 *       (SEC-003, rule 14).
 * What: read, write and erase one short string.
 * Result: the key is never stored in plaintext and never leaves this class except to the caller.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 *
 * Blocking file I/O: call off the main thread. The chat repository and the settings screen's
 * view model both do.
 */
interface CloudKeyStore {
    /**
     * Result: the saved key, or `null` when none is saved or it cannot be decrypted.
     * Input: none. Output: `String?`. Changelog: 2026-12-22 — Created.
     */
    fun read(): String?

    /**
     * Saves the key, replacing any earlier one.
     * Result: `Ok` when written; [AppError.Crypto] otherwise.
     * Input: [key] — already trimmed and validated by the caller. Output: `Result<Unit, AppError>`.
     * Changelog: 2026-12-22 — Created.
     */
    fun write(key: String): Result<Unit, AppError>

    /**
     * Deletes the saved key. Deleting when none is saved is not an error.
     * Result: `Ok`, or [AppError.Storage] when the file could not be removed.
     * Input: none. Output: `Result<Unit, AppError>`. Changelog: 2026-12-22 — Created.
     */
    fun erase(): Result<Unit, AppError>
}

/**
 * Builds the [CloudKeyStore] (ADR-0088).
 * Why:    the implementation is internal; the app and tests reach it through here, the way they
 *         reach [ReceiptImageStoreFactory].
 * Result: a store. Changelog: 2026-12-22 — Created for ADR-0088.
 */
object CloudKeyStoreFactory {
    private const val MASTER_KEY_URI = "android-keystore://${CryptoSecrets.CLOUD_MASTER_KEY_ALIAS}"

    /** Result: the production store. Input: [context]. Output: [CloudKeyStore]. */
    fun create(context: Context): CloudKeyStore {
        val application = context.applicationContext
        AeadConfig.register()
        val aead =
            AndroidKeysetManager
                .Builder()
                .withSharedPref(application, CryptoSecrets.CLOUD_KEYSET_NAME, CryptoSecrets.CLOUD_KEYSET_PREF_FILE)
                .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
                .withMasterKeyUri(MASTER_KEY_URI)
                .build()
                .keysetHandle
                .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        return TinkCloudKeyStore(aead, File(application.filesDir, CryptoSecrets.CLOUD_KEY_FILE))
    }

    /** Result: a store over a given primitive and file, for tests. Input: [aead]; [file]. */
    fun create(
        aead: Aead,
        file: File,
    ): CloudKeyStore = TinkCloudKeyStore(aead, file)
}

/**
 * The Tink-backed store.
 * Why:    the associated data binds the ciphertext to its purpose, so this file cannot be swapped
 *         for another Tink ciphertext made with the same key.
 * Result: an encrypted single-value store. Changelog: 2026-12-22 — Created for ADR-0088.
 * Input:  [aead]; [file]. Output: a store.
 */
internal class TinkCloudKeyStore(
    private val aead: Aead,
    private val file: File,
) : CloudKeyStore {
    override fun read(): String? =
        if (!file.exists()) {
            null
        } else {
            runCatching { aead.decrypt(file.readBytes(), ASSOCIATED).decodeToString() }.getOrNull()
        }

    override fun write(key: String): Result<Unit, AppError> =
        runCatching {
            file.parentFile?.mkdirs()
            file.writeBytes(aead.encrypt(key.toByteArray(), ASSOCIATED))
        }.fold(onSuccess = { Ok(Unit) }, onFailure = { Err(AppError.Crypto(OPERATION_WRITE)) })

    override fun erase(): Result<Unit, AppError> =
        if (!file.exists() || file.delete()) Ok(Unit) else Err(AppError.Storage(OPERATION_ERASE))

    private companion object {
        val ASSOCIATED = "cfo.cloud_llm.api_key".toByteArray()
        const val OPERATION_WRITE = "cloud_key.write"
        const val OPERATION_ERASE = "cloud_key.erase"
    }
}
