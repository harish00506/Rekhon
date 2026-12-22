package com.aicfo.core.crypto

import com.aicfo.core.common.Ok
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * The encrypted Sarvam key store (ADR-0088; SEC-003).
 *
 * Why:  the key spends the user's credit, so the tests pin that it round-trips, that the file on
 *       disk is not the key, that a tampered or foreign file reads as "no key" rather than garbage,
 *       and that erase really removes it.
 * Result: every operation of [CloudKeyStore] is covered, including its failure paths.
 * Changelog: 2026-12-22 — Created for ADR-0088.
 */
class CloudKeyStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var file: File
    private lateinit var store: CloudKeyStore

    /** Input: none. Output: a store over a fresh in-memory keyset. */
    @Before
    fun setUp() {
        AeadConfig.register()
        file = File(folder.root, CryptoSecrets.CLOUD_KEY_FILE)
        store = CloudKeyStoreFactory.create(newAead(), file)
    }

    @Test
    fun `nothing saved reads as no key`() {
        assertNull(store.read())
    }

    @Test
    fun `a saved key reads back`() {
        assertTrue(store.write("sk_live_abc123") is Ok)

        assertEquals("sk_live_abc123", store.read())
    }

    @Test
    fun `the file on disk is not the key`() {
        store.write("sk_live_abc123")

        assertFalse(String(file.readBytes(), Charsets.ISO_8859_1).contains("sk_live_abc123"))
    }

    @Test
    fun `a second save replaces the first`() {
        store.write("sk_one")
        store.write("sk_two")

        assertEquals("sk_two", store.read())
    }

    @Test
    fun `erase removes the key`() {
        store.write("sk_live_abc123")

        assertTrue(store.erase() is Ok)

        assertNull(store.read())
        assertFalse(file.exists())
    }

    @Test
    fun `erasing with nothing saved is not an error`() {
        assertTrue(store.erase() is Ok)
    }

    @Test
    fun `a tampered file reads as no key, not as garbage`() {
        store.write("sk_live_abc123")
        val bytes = file.readBytes()
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 1).toByte()
        file.writeBytes(bytes)

        assertNull(store.read())
    }

    @Test
    fun `a file written under another key cannot be read`() {
        CloudKeyStoreFactory.create(newAead(), file).write("sk_other")

        assertNull(store.read())
    }

    @Test
    fun `the key's files are in the erase inventory`() {
        val inventory = CryptoSecrets.inventory

        assertTrue(CryptoSecrets.CLOUD_MASTER_KEY_ALIAS in inventory.keystoreAliases)
        assertTrue(CryptoSecrets.CLOUD_KEYSET_PREF_FILE in inventory.sharedPrefsNames)
        assertTrue(CryptoSecrets.CLOUD_KEY_FILE in inventory.filePaths)
    }

    private fun newAead(): Aead =
        KeysetHandle.generateNew(
            KeyTemplates.get("AES256_GCM"),
        ).getPrimitive(RegistryConfiguration.get(), Aead::class.java)
}
