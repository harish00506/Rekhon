package com.aicfo.domain.engines.ownership.types

/**
 * What a yearly renewal pays for (ADR-0090).
 *
 * Why:  the list is easier to read when a domain and a club membership say what they are.
 * Result: one definition of the set; the stored text is [name]. The rules treat every kind alike.
 * Changelog: 2026-12-23 — Created for ADR-0090.
 */
enum class RenewalKind {
    DOMAIN,
    HOSTING,
    SOFTWARE,
    MEMBERSHIP,

    /** An annual maintenance contract or an extended warranty. */
    MAINTENANCE_CONTRACT,
    OTHER,
}
