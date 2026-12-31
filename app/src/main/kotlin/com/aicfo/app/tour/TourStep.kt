package com.aicfo.app.tour

import androidx.annotation.StringRes
import com.aicfo.app.R
import com.aicfo.core.designsystem.component.CfoTourTarget

/**
 * The Home tour's steps, in the order they are shown. **Edit the tour here**; the words are the
 * `tour_*` strings.
 *
 * Why:  what the tour says is kept apart from how it is drawn ([TourOverlay]).
 * What: one entry per control, with its title and one sentence.
 * Result: adding a step is one entry, its strings, and `cfoTourTarget` on the control.
 * Changelog: 2026-12-31 — Created for the Home tour.
 *
 * Input:  [target] — the control; [titleRes]; [textRes]. Output: the enum.
 */
internal enum class TourStep(
    val target: CfoTourTarget,
    @StringRes val titleRes: Int,
    @StringRes val textRes: Int,
) {
    CREATE(CfoTourTarget.CREATE, R.string.tour_create_title, R.string.tour_create_text),

    /** Left out until there is a transaction: Home's way to the searchable list appears with the first one. */
    SEARCH(CfoTourTarget.SEARCH, R.string.tour_search_title, R.string.tour_search_text),
    REPORTS(CfoTourTarget.REPORTS, R.string.tour_reports_title, R.string.tour_reports_text),
    SETTINGS(CfoTourTarget.SETTINGS, R.string.tour_settings_title, R.string.tour_settings_text),
}
