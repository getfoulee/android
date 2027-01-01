package com.eno33.foulee.domain

/** A version name, "1.59" or "1.59.0". Compared number by number, a missing or non-numeric part is 0. */
@JvmInline
value class AppVersion(val name: String) : Comparable<AppVersion> {
    private val numbers: List<Int> get() = name.split('.').map { it.toIntOrNull() ?: 0 }

    override fun compareTo(other: AppVersion): Int {
        val left = numbers
        val right = other.numbers
        for (index in 0 until maxOf(left.size, right.size)) {
            val byPart = (left.getOrElse(index) { 0 }).compareTo(right.getOrElse(index) { 0 })
            if (byPart != 0) return byPart
        }
        return 0
    }
}

/** A notable version. Items are app data (drawables, strings): the domain keeps them opaque. */
data class Release<T>(val version: AppVersion, val items: List<T>)

/**
 * iOS `WhatsNewRelease.toShow`: the newest release above [lastSeen] and up to [current].
 * A null [lastSeen] is an install from before the screen existed: every release up to [current] is new.
 */
fun <T> List<Release<T>>.toShow(current: AppVersion, lastSeen: AppVersion?): Release<T>? =
    filter { it.version <= current && (lastSeen == null || it.version > lastSeen) }.maxByOrNull { it.version }
