package com.eno33.foulee.adapter.healthconnect

import com.eno33.foulee.usecase.DayType
import org.junit.Assert.assertEquals
import org.junit.Test

class DayPermissionsTest {
    @Test
    fun `each day type maps to its read permission`() {
        assertEquals("android.permission.health.READ_EXERCISE", readPermission(DayType.Exercise))
        assertEquals("android.permission.health.READ_STEPS", readPermission(DayType.Steps))
        assertEquals("android.permission.health.READ_DISTANCE", readPermission(DayType.Distance))
        assertEquals("android.permission.health.READ_ACTIVE_CALORIES_BURNED", readPermission(DayType.Calories))
    }

    @Test
    fun `the requested set is the four permissions of today`() {
        assertEquals(DayType.entries.map(::readPermission).toSet(), dayPermissions())
        assertEquals(4, dayPermissions().size)
    }
}
