package com.aicfo.core.designsystem.component

/**
 * Where a step on a roadmap stands (Rekhon design; the Priorities timeline).
 * Why:  the design draws each step of the order of operations as done, the one to do now, or
 *       waiting; a closed set keeps the marker, colour and words in step everywhere.
 * Result: read by [CfoTimelineStep]. Changelog: 2026-11-25 — Created.
 */
enum class CfoStepStatus {
    /** Finished: a check in the accent. */
    DONE,

    /** The step to act on now: an arrow in ink, title at full strength. */
    ACTIVE,

    /** Not reachable yet: a lock, the whole step muted. */
    WAITING,
}
