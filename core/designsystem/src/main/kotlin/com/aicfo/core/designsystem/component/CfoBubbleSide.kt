package com.aicfo.core.designsystem.component

/**
 * Who said a chat message (Rekhon design; the Assistant).
 * Why:  the design puts the user's words on the right in ink and the assistant's on the left in
 *       a white card; naming the two sides keeps the screen from passing colours around.
 * Result: read by [CfoChatBubble]. Changelog: 2026-11-25 — Created.
 */
enum class CfoBubbleSide {
    /** The user: right-aligned ink bubble. */
    USER,

    /** The assistant: left-aligned white card beside the accent mark. */
    ASSISTANT,
}
