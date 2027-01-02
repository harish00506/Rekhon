package com.aicfo.core.designsystem.component

/** How saving a file ended. Changelog: 2027-01-02 — Created. */
enum class FileSave {
    /** The whole content is in the file the user named. */
    SAVED,

    /** The user named a file, and it does not hold the content. */
    FAILED,

    /** The user backed out of the picker, which is not a failure. */
    CANCELLED,
}
