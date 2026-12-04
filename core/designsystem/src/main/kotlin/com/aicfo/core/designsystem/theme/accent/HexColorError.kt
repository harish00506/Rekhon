package com.aicfo.core.designsystem.theme.accent

/**
 * Why a typed hex code was refused (issue UX-HEX; ACC-*).
 *
 * Why:    the settings screen has to tell the user *what* is wrong with what they typed, in their
 *         own language — "use 6 characters" and "only 0–9 and A–F" are different fixes. A closed set
 *         of reasons lets the screen map each one to a string resource instead of showing a parser
 *         message.
 * What:   the three ways a hex code can be malformed.
 * Result: [HexColor.parse] returns one of these inside [HexColorParse.Invalid].
 * Changelog: 2026-11-25 — Created for the user-chosen accent colour.
 */
enum class HexColorError {
    /** Nothing was typed (or only a `#` and spaces). */
    EMPTY,

    /** Not 3 or 6 hex digits after the optional `#`. */
    BAD_LENGTH,

    /** A character outside 0–9 / A–F. */
    BAD_CHARACTER,
}
