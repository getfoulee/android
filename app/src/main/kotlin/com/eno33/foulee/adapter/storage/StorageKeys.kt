package com.eno33.foulee.adapter.storage

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey

/** Keys read by more than one store: the goal's minutes and the access "day types asked" flag. */
internal val GoalMinutesKey = intPreferencesKey("minutes")
internal val DayTypesAskedKey = booleanPreferencesKey("dayTypesAsked")
