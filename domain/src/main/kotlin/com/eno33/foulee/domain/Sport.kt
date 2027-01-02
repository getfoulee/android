package com.eno33.foulee.domain

/**
 * A sport Foulée can name, one case per iOS `SportID`, in the same order.
 * [isOuting] is the iOS `SportDescriptor.isOuting`: the sport is done outdoors.
 */
enum class Sport(val isOuting: Boolean) {
    Walking(true),
    Running(true),
    Hiking(true),
    TrailRunning(true),
    Strength(false),
    Hiit(false),
    Yoga(false),
    Rowing(false),
    Elliptical(false),
    IndoorRunning(false),
    Cycling(true),
    IndoorCycling(false),
    PoolSwimming(false),
    OpenWaterSwimming(true),
    Triathlon(true),
    DownhillSkiing(true),
    CrossCountrySkiing(true),
    Snowboarding(true),
}

/** The iOS `RecordedActivity` raw value: the case name in lower camel case. */
val Sport.rawValue: String get() = name.replaceFirstChar { it.lowercase() }
