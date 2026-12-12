package com.aicfo.feature.transactions

import com.aicfo.core.designsystem.component.CfoCategoryIcons
import com.aicfo.core.model.Category
import com.aicfo.core.model.CategoryNature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Which picture each category tile gets (2026-12-11).
 *
 * Why:  a wrong picture misleads more than no picture. These pin the two ways a category is
 *       recognised — its seed key, then its name — and the cases where it must fall back to the
 *       initial instead of guessing.
 * What: [CategoryGlyph.forCategory], [CategoryGlyph.bySeedKey], [CategoryGlyph.byName].
 * Result: a mapping that drifts from the knowledge base or starts over-matching fails here.
 * Changelog: 2026-12-11 — Created.
 */
class CategoryGlyphTest {
    private fun category(
        id: String,
        name: String,
    ) = Category(id = id, name = name, nature = CategoryNature.WANT)

    @Test
    fun `every seeded category key in the knowledge base has a glyph`() {
        // The 15 `category_defaults` keys in ai/knowledge/classification-kb.json.
        val keys =
            listOf(
                "rent", "groceries", "utilities", "fuel", "transport", "health", "insurance", "education",
                "dining", "shopping", "entertainment", "travel", "subscriptions", "investment", "emi",
            )

        keys.forEach { key ->
            assertEquals(key, key, CategoryGlyph.bySeedKey("p1:category:$key")?.seedKey)
        }
    }

    @Test
    fun `a seeded category keeps its picture after the user renames it`() {
        assertEquals(CfoCategoryIcons.Fuel, CategoryGlyph.forCategory(category("p1:category:fuel", "Bike money")))
    }

    @Test
    fun `the seed key wins over a name that points elsewhere`() {
        assertEquals(CfoCategoryIcons.Dining, CategoryGlyph.forCategory(category("p1:category:dining", "Petrol")))
    }

    @Test
    fun `a user-made category is recognised by a word in its name`() {
        val custom = "p1:category:3f2a9c"
        assertEquals(CfoCategoryIcons.Dining, CategoryGlyph.forCategory(category(custom, "Dining out")))
        assertEquals(CfoCategoryIcons.Fuel, CategoryGlyph.forCategory(category(custom, "Petrol & CNG")))
        assertEquals(CfoCategoryIcons.Education, CategoryGlyph.forCategory(category(custom, "Kids school fees")))
        assertEquals(CfoCategoryIcons.Recharge, CategoryGlyph.forCategory(category(custom, "Mobile recharge")))
        assertEquals(CfoCategoryIcons.Groceries, CategoryGlyph.forCategory(category(custom, "GROCERIES")))
    }

    @Test
    fun `short stems match whole words only`() {
        assertNull("bus is not business", CategoryGlyph.byName("Business"))
        assertEquals(CategoryGlyph.TRANSPORT, CategoryGlyph.byName("Bus"))
        assertEquals(CategoryGlyph.TRANSPORT, CategoryGlyph.byName("Cabs"))
        assertEquals(CategoryGlyph.DINING, CategoryGlyph.byName("Coffee"))
        assertEquals(CategoryGlyph.INSURANCE, CategoryGlyph.byName("Premium insurance"))
    }

    @Test
    fun `the first matching glyph in declaration order wins`() {
        // "bill" (utilities) is declared before "mobile" (recharge).
        assertEquals(CategoryGlyph.UTILITIES, CategoryGlyph.byName("Mobile bill"))
    }

    @Test
    fun `nothing recognisable gives no picture, so the tile shows the initial`() {
        assertNull(CategoryGlyph.forCategory(category("p1:category:9b1e", "Pets")))
        assertNull(CategoryGlyph.forCategory(category("p1:category:9b1e", "")))
        assertNull(CategoryGlyph.forCategory(category("p1:category:9b1e", "किराना")))
    }

    @Test
    fun `an id without the seed marker, or with an unknown key, is not a seed`() {
        assertNull(CategoryGlyph.bySeedKey("fuel"))
        assertNull(CategoryGlyph.bySeedKey("p1:category:"))
        assertNull(CategoryGlyph.bySeedKey("p1:category:pets"))
        assertNull("recharge has no seeded category", CategoryGlyph.bySeedKey("p1:category:recharge"))
    }
}
