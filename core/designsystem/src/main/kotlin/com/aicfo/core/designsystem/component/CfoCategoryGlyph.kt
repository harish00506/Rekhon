package com.aicfo.core.designsystem.component

import androidx.compose.ui.graphics.vector.ImageVector
import com.aicfo.core.model.Category

/**
 * Which picture a category tile shows (2026-12-11; FR-TXN-002).
 *
 * Why:  categories carry no icon of their own — `Category` is id, name, nature — and adding a
 *       column would mean a migration for what is purely a display choice. Two things identify a
 *       category well enough without one:
 *       1. **A seeded category's id ends in its `category_defaults` key** (`<profile>:category:fuel`,
 *          see `CategoryRepository`), so a seeded category keeps its icon even after a rename.
 *       2. **A user-made category's name** usually says what it is — "Dining out", "Petrol",
 *          "Kids school fees". Matched word by word — a short stem must be the whole word — so
 *          "Coffee" is not caught by "fee", "Premium" not by "emi", "Business" not by "bus".
 *       Anything else gets no glyph and the tile falls back to the name's initial: a wrong picture
 *       would mislead, a letter only fails to help.
 * What: one entry per glyph, with the seed key it stands for and the name stems that point to it.
 *       Entries are tried in order, so a more specific meaning sits above a broader one.
 * Result: [forCategory] gives the icon, or `null`.
 * Changelog: 2026-12-11 — Created.
 *            2026-12-19 — Moved from :feature:transactions to :core:designsystem and made public:
 *            Home's recent-activity rows draw the same icons (used by two features, so shared).
 *
 * Input:  [seedKey] — the `category_defaults` key, `null` for a glyph with no seeded category;
 *         [stems] — lowercase word prefixes; [icon] — the glyph.
 */
enum class CfoCategoryGlyph(
    val seedKey: String?,
    val stems: List<String>,
    val icon: ImageVector,
) {
    RENT("rent", listOf("rent", "house", "housing", "pg", "hostel"), CfoCategoryIcons.Rent),
    GROCERIES("groceries", listOf("grocer", "kirana", "vegetable", "supermarket"), CfoCategoryIcons.Groceries),
    UTILITIES("utilities", listOf("utilit", "electric", "water", "gas", "bill", "power"), CfoCategoryIcons.Utilities),
    FUEL("fuel", listOf("fuel", "petrol", "diesel", "cng"), CfoCategoryIcons.Fuel),
    TRANSPORT(
        "transport",
        listOf("transport", "cab", "taxi", "auto", "bus", "metro", "train", "commute", "parking", "toll"),
        CfoCategoryIcons.Transport,
    ),
    HEALTH("health", listOf("health", "medic", "doctor", "hospital", "pharma", "clinic"), CfoCategoryIcons.Health),
    INSURANCE("insurance", listOf("insur"), CfoCategoryIcons.Insurance),
    EDUCATION(
        "education",
        listOf("educat", "school", "college", "tuition", "course", "fee", "book"),
        CfoCategoryIcons.Education,
    ),
    DINING(
        "dining",
        listOf("dining", "dine", "food", "restaurant", "eat", "cafe", "coffee", "snack", "lunch", "dinner"),
        CfoCategoryIcons.Dining,
    ),
    SHOPPING("shopping", listOf("shop", "cloth", "apparel"), CfoCategoryIcons.Shopping),
    ENTERTAINMENT(
        "entertainment",
        listOf("entertain", "movie", "film", "cinema", "game", "party"),
        CfoCategoryIcons.Entertainment,
    ),
    TRAVEL("travel", listOf("travel", "trip", "flight", "hotel", "holiday", "vacation"), CfoCategoryIcons.Travel),
    SUBSCRIPTIONS("subscriptions", listOf("subscri", "ott", "streaming"), CfoCategoryIcons.Subscriptions),
    INVESTMENT(
        "investment",
        listOf("invest", "sip", "mutual", "stock", "fd", "rd", "ppf", "saving"),
        CfoCategoryIcons.Investment,
    ),
    EMI("emi", listOf("emi", "loan", "repay"), CfoCategoryIcons.Emi),
    RECHARGE(
        null,
        listOf("recharge", "mobile", "phone", "internet", "broadband", "wifi", "dth"),
        CfoCategoryIcons.Recharge,
    ),
    GIFTS(null, listOf("gift", "donat", "charity"), CfoCategoryIcons.Gifts),
    PERSONAL_CARE(null, listOf("salon", "groom", "beauty", "spa", "haircut"), CfoCategoryIcons.PersonalCare),
    ;

    companion object {
        /**
         * The glyph for a category.
         * Why:    the seed key is checked first because it is exact; the name only when the id says
         *         nothing (a category the user made).
         * Result: the matching glyph's icon, or `null` when nothing matches.
         * Input:  [category]. Output: `ImageVector?`.
         * Changelog: 2026-12-11 — Created.
         */
        fun forCategory(category: Category): ImageVector? = forCategory(category.id, category.name)

        /**
         * The same glyph for a caller that holds only an id and a name, such as a ledger row.
         * Result: the matching glyph's icon, or `null`. Input: [id]; [name]. Output: `ImageVector?`.
         * Changelog: 2026-12-25 — Created for the ledger's rows.
         */
        fun forCategory(
            id: String,
            name: String,
        ): ImageVector? = (bySeedKey(id) ?: byName(name))?.icon

        /**
         * Result: the glyph whose seed key ends the id after `:category:`, or `null`.
         * Input: [id] — a category id. Output: `CfoCategoryGlyph?`.
         * Changelog: 2026-12-11 — Created.
         */
        fun bySeedKey(id: String): CfoCategoryGlyph? {
            val key = id.substringAfterLast(SEED_MARKER, missingDelimiterValue = "")
            return entries.firstOrNull { it.seedKey != null && it.seedKey == key }
        }

        /**
         * Result: the first glyph, in declaration order, with a stem matching a word of [name].
         * Input: [name] — any language; only Latin-letter words can match. Output: `CfoCategoryGlyph?`.
         * Changelog: 2026-12-11 — Created.
         */
        fun byName(name: String): CfoCategoryGlyph? {
            val words = name.lowercase().split(NON_LETTERS).filter { it.isNotEmpty() }
            return entries.firstOrNull { glyph -> words.any { word -> glyph.stems.any { word.matches(it) } } }
        }

        /**
         * Whether a word means what a stem means.
         * Why:    a short stem as a prefix catches unrelated words — "bus" would take "business",
         *         "eat" would take "eaten" — so a stem of [SHORT_STEM] letters or fewer must be the
         *         whole word or its plural; a longer one may start the word ("grocer" → "groceries").
         * Result: true when [stem] stands for the receiver. Input: [stem]. Output: [Boolean].
         * Changelog: 2026-12-11 — Created.
         */
        private fun String.matches(stem: String): Boolean =
            if (stem.length <= SHORT_STEM) this == stem || this == stem + "s" else startsWith(stem)

        /** Stems this short must match a whole word. */
        private const val SHORT_STEM = 3

        /** What `CategoryRepository` puts between the profile and the seed key. */
        private const val SEED_MARKER = ":category:"

        private val NON_LETTERS = Regex("[^a-z]+")
    }
}
