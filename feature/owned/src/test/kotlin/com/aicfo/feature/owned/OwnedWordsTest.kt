package com.aicfo.feature.owned

import com.aicfo.domain.engines.ownership.types.ItemKind
import org.junit.Assert.assertEquals
import org.junit.Test

/** Every kind of thing has its own word (ADR-0090). Changelog: 2026-12-23 — Created. */
class OwnedWordsTest {
    @Test
    fun `no kind is missing a word, and no two share one`() {
        assertEquals(ItemKind.entries.toSet(), KIND_LABELS.keys)
        assertEquals(ItemKind.entries.size, KIND_LABELS.values.toSet().size)
    }
}
