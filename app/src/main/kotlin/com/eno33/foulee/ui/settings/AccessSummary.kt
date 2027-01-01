package com.eno33.foulee.ui.settings

import android.content.res.Resources
import android.icu.text.ListFormatter
import com.eno33.foulee.R
import com.eno33.foulee.usecase.DayType
import com.eno33.foulee.usecase.DayTypesRead
import java.util.Locale

/** The Autorisations row summary, as iOS `SettingsSummary.access`; null while unknown, unavailable or failed. */
internal fun accessSummary(read: DayTypesRead?, locale: Locale, resources: Resources): String? {
    val missing = (read as? DayTypesRead.Read)?.missing ?: return null
    if (missing.isEmpty()) return resources.getString(R.string.settings_access_all)
    val names = DayType.entries.filter { it in missing }.map { resources.getString(it.nameRes()) }
    return resources.getString(R.string.settings_access_missing, ListFormatter.getInstance(locale).format(names))
}

private fun DayType.nameRes() = when (this) {
    DayType.Exercise -> R.string.day_type_exercise
    DayType.Steps -> R.string.day_type_steps
    DayType.Distance -> R.string.day_type_distance
    DayType.Calories -> R.string.day_type_calories
}
