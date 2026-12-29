package com.aicfo.data.repository

import com.aicfo.core.database.entity.TransactionEntity
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the archive's on-disk field names (issue 5.4; §5.10, ADR-0023).
 *
 * Why:  the archive serialises the Room entities directly, which makes a dropped column impossible
 *       and a **property rename** load-bearing: kotlinx keys on Kotlin property names, so renaming
 *       `amountMinor` would silently make every archive already on a user's phone unreadable by the
 *       next build. That is a bigger deal than it sounds — these files are the user's only copy of
 *       their data, kept precisely for the day the app or the phone fails.
 *
 *       So the format is a contract, and this is where it is written down. A rename is not
 *       forbidden; it just has to be a deliberate act that turns the build red and bumps
 *       `CfoArchive.VERSION`, rather than an IDE refactor nobody notices.
 * What: the envelope's own keys, and the field names of the row a user is most likely to care about.
 * Result: renaming a serialised property fails here, naming the field that moved.
 * Changelog: 2026-08-16 — Created for issue 5.4.
 *
 * **Deliberately not every field of every table.** That would be 156 assertions restating the
 * entities, which nobody would maintain and which `ArchiveRepositoryTest`'s round trip already
 * covers for *loss*. This covers the money, the dates and the identity — the fields whose meaning a
 * future reader of an old file has to be able to rely on.
 */
class ArchiveFormatTest {
    private val json = Json { encodeDefaults = true }

    /**
     * Input:  an empty archive.
     * Output: asserts the envelope's four keys are exactly what a reader of an old file expects.
     */
    @Test
    fun `the envelope names its version, its schema and when it was taken`() {
        val encoded = json.encodeToString(CfoArchive(archiveVersion = 1, schemaVersion = 15, exportedAtUtcMillis = 7L))

        listOf("archiveVersion", "schemaVersion", "exportedAtUtcMillis").forEach { key ->
            assertTrue("the archive envelope no longer carries '$key'", encoded.contains("\"$key\""))
        }
    }

    /**
     * Input:  an empty archive.
     * Output: asserts every table's key is present, so a restore can tell "no rows" from "no such
     *         table" — which is why the encoder sets `encodeDefaults`.
     */
    @Test
    fun `every table appears even when it is empty`() {
        val encoded = json.encodeToString(CfoArchive(archiveVersion = 1, schemaVersion = 15, exportedAtUtcMillis = 0L))

        TABLES.forEach { table ->
            assertTrue("the archive no longer carries a '$table' key", encoded.contains("\"$table\""))
        }
    }

    /**
     * Input:  the envelope's own descriptor.
     * Output: asserts it carries exactly the three scalars, the lists and the one setting it has today.
     *
     * Why:  [TABLES] is derived from the serializer, which makes it impossible to go stale but also
     *       unable to notice a field being **removed** — the key and the expectation would vanish
     *       together. Pinning the count puts that back: deleting a list from [CfoArchive] breaks
     *       this test, so dropping a table out of every future backup is a deliberate edit with a
     *       number to change, rather than a quiet one-line deletion. Adding a list breaks it too,
     *       which is the cheap half of the trade — bump the number and say which table arrived.
     */
    @Test
    fun `the envelope carries exactly the keys it is known to carry`() {
        // 42 at schema 33 (ADR-0078), which added `importBatches` — the batches have to travel
        // with the transactions that name them, or a restore recreates the dangling pointer the
        // write path refuses.
        // 38 at issue 13.1; **41 at issue 13.2**, which added `appliances`, `applianceServices`
        // and `applianceConsumables`. Each defaults to an empty list, so an archive written before
        // them still decodes and `archiveVersion` stays 1 — the envelope's shape did not change in
        // a way any reader has to know about.
        // 43 at ADR-0090: `yearlyRenewals`, empty by default for the same reason.
        // 44 at ADR-0094: `emergencyCover`, a setting and not a table; `null` in every older archive.
        assertEquals(
            "a key was added to or removed from CfoArchive: say which table, and why a backup " +
                "taken by an older build still restores",
            44,
            TABLES.size,
        )
        assertEquals(
            "the three scalars are the envelope's header and one key is a setting; the rest are tables",
            40,
            TABLES.size - 4,
        )
    }

    /**
     * Input:  one transaction.
     * Output: asserts the field names a user's own file depends on.
     *
     * Why:    `amountMinor` in particular. MNY-001 says money is `Long` paise end to end, and the
     *         archive is where that leaves the app — a reader six months from now has to know that
     *         `-120000` is ₹1,200 and not ₹120,000. Renaming this field, or ever writing rupees into
     *         it, breaks every archive in existence.
     */
    @Test
    fun `a transaction keeps the field names its archive is read by`() {
        val encoded = json.encodeToString(TransactionEntity.serializer(), transaction())

        listOf(
            "id", "profileId", "accountId", "amountMinor", "currencyCode",
            "occurredAtUtcMillis", "bookedOnIsoDate", "type", "deletedAtUtcMillis",
        ).forEach { field ->
            assertTrue("a transaction no longer serialises '$field'", encoded.contains("\"$field\""))
        }
    }

    /**
     * Input:  an amount in paise.
     * Output: asserts it is written as the integer it is stored as — not rescaled, not a decimal.
     *
     * Why:    MNY-001's whole point, at the one boundary where the app hands money to something
     *         else. A `Double` here would reintroduce the drift `Money` exists to prevent, in a file
     *         that outlives the install.
     */
    @Test
    fun `money is written as whole paise`() {
        val encoded = json.encodeToString(TransactionEntity.serializer(), transaction())

        assertTrue(
            "money must serialise as integer paise (MNY-001), was: $encoded",
            encoded.contains("\"amountMinor\":-120000"),
        )
    }

    /**
     * Input:  an archive written by this build.
     * Output: asserts it decodes back to itself — the format is symmetric, which is the property
     *         every other assertion here assumes.
     */
    @Test
    fun `an archive decodes back to what was encoded`() {
        val original =
            CfoArchive(
                archiveVersion = 1,
                schemaVersion = 15,
                exportedAtUtcMillis = 99L,
                transactions = listOf(transaction()),
            )

        assertEquals(original, json.decodeFromString<CfoArchive>(json.encodeToString(original)))
    }

    private fun transaction() =
        TransactionEntity(
            id = "txn:1",
            profileId = "local",
            accountId = "account:1",
            amountMinor = -120_000L,
            currencyCode = "INR",
            occurredAtUtcMillis = 1_786_000_000_000L,
            bookedOnIsoDate = "2026-08-15",
            categoryId = "category:groceries",
            merchant = "Big Bazaar",
            note = null,
            source = "manual",
            type = "expense",
            createdAtUtcMillis = 1_786_000_000_000L,
            updatedAtUtcMillis = 1_786_000_000_000L,
        )

    private companion object {
        /**
         * Every key the envelope carries, taken from the serializer rather than listed by hand.
         *
         * Why:  this was a hand-written list of fourteen names, and by issue 13.1 the envelope had
         *       forty-one keys — so `goals`, `vehicles`, `marketCloses` and two dozen others were
         *       never checked at all. A gate that names what it covers goes stale on exactly the
         *       commits it exists to watch, which is the same failure the class comment in
         *       `Archive.kt` records about `goal` itself. Reading the descriptor means a list added
         *       to [CfoArchive] is covered the moment it is declared, with nobody remembering.
         * Result: the names of every field the archive serialises, scalars included.
         */
        @OptIn(ExperimentalSerializationApi::class)
        val TABLES: List<String> =
            CfoArchive.serializer().descriptor.let { descriptor ->
                (0 until descriptor.elementsCount).map(descriptor::getElementName)
            }
    }
}
