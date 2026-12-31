package com.eno33.foulee.usecase

/** Whether the app may read exercise sessions. */
interface AccessCheck {
    suspend fun state(): AccessState
}

sealed interface AccessState {
    /** `READ_EXERCISE` is granted. */
    data object Granted : AccessState

    /** Health Connect is available but `READ_EXERCISE` is not granted. */
    data object Missing : AccessState

    /** `READ_EXERCISE` is granted but the day types were never asked: drawn as [Missing], once. */
    data object DayTypesNotAsked : AccessState

    data object Unavailable : AccessState

    data object Failed : AccessState
}
