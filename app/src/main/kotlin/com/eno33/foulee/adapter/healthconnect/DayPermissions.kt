package com.eno33.foulee.adapter.healthconnect

import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import com.eno33.foulee.usecase.DayType

/** The one place a day type becomes a Health Connect read permission. */
internal fun readPermission(type: DayType): String = when (type) {
    DayType.Exercise -> HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    DayType.Steps -> HealthPermission.getReadPermission(StepsRecord::class)
    DayType.Distance -> HealthPermission.getReadPermission(DistanceRecord::class)
    DayType.Calories -> HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
}

/** Exercise gates the home; the other three feed the day figures and may be refused (ADR 0011, answer 7). */
internal fun dayPermissions(): Set<String> = DayType.entries.map(::readPermission).toSet()
