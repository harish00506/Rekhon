package com.aicfo.domain.engines.ownership.types

/**
 * What kind of thing an owned item is (ADR-0090).
 *
 * Why:  a headset and a refrigerator age at different speeds, and the kind is what selects the
 *       usual life in `ai/knowledge/ownership-kb.json`.
 * What: the kinds the add form offers. AC, REFRIGERATOR, WASHING_MACHINE, WATER_PURIFIER and GEYSER
 *       are spelled exactly as AI-APP's `ApplianceClass`, so those items also get service dates.
 * Result: one definition of the set; the stored text is [name].
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
enum class ItemKind {
    PHONE,
    LAPTOP,
    TABLET,
    HEADPHONES,
    SMARTWATCH,
    TV,
    CAMERA,
    PRINTER,
    ROUTER,
    AC,
    REFRIGERATOR,
    WASHING_MACHINE,
    WATER_PURIFIER,
    GEYSER,
    KITCHEN_APPLIANCE,
    FURNITURE,
    BICYCLE,

    /** Anything else. */
    OTHER,
}
