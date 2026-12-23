package com.aicfo.domain.engines.ownership

import com.aicfo.domain.engines.ownership.types.ItemKind

/**
 * The typed copy of `ai/knowledge/ownership-kb.json` (ADR-0090; CLAUDE.md §6).
 *
 * Why:  the engine is pure Kotlin and cannot read the file. `OwnershipKbDriftTest` fails the build
 *       when the two disagree, so the file stays the place to change a figure.
 * Input:  [version]; [planAheadMonths]; [usualLifeMonths] — per kind; [maxRepairBps] and
 *         [lateMaxRepairBps] — shares of the price paid (MNY-002); [recentRepairMonths];
 *         [renewalDueSoonDays].
 * Output: an immutable value. Changelog: 2026-12-23 — Created for ADR-0090.
 */
internal data class OwnershipKnowledge(
    val version: String,
    val planAheadMonths: Int,
    val usualLifeMonths: Map<ItemKind, Int>,
    val maxRepairBps: Int,
    val lateMaxRepairBps: Int,
    val recentRepairMonths: Int,
    val renewalDueSoonDays: Int,
) {
    companion object {
        /** The figures the app ships with. */
        val BUNDLED =
            OwnershipKnowledge(
                version = "1.0",
                planAheadMonths = 6,
                usualLifeMonths =
                    mapOf(
                        ItemKind.PHONE to 48,
                        ItemKind.LAPTOP to 60,
                        ItemKind.TABLET to 60,
                        ItemKind.HEADPHONES to 36,
                        ItemKind.SMARTWATCH to 48,
                        ItemKind.TV to 96,
                        ItemKind.CAMERA to 84,
                        ItemKind.PRINTER to 60,
                        ItemKind.ROUTER to 60,
                        ItemKind.AC to 120,
                        ItemKind.REFRIGERATOR to 144,
                        ItemKind.WASHING_MACHINE to 120,
                        ItemKind.WATER_PURIFIER to 84,
                        ItemKind.GEYSER to 96,
                        ItemKind.KITCHEN_APPLIANCE to 84,
                        ItemKind.FURNITURE to 120,
                        ItemKind.BICYCLE to 96,
                        ItemKind.OTHER to 60,
                    ),
                maxRepairBps = 5_000,
                lateMaxRepairBps = 2_500,
                recentRepairMonths = 12,
                renewalDueSoonDays = 30,
            )
    }
}
