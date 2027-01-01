package com.eno33.foulee.domain

/** The favourite sports. Never empty. They only decide list order, never the streak or the minutes. */
@JvmInline
value class FavoriteSports private constructor(val sports: Set<Sport>) {
    /** Adds or removes [sport]; the last favourite is never removed. */
    fun toggling(sport: Sport): FavoriteSports = when {
        sport !in sports -> FavoriteSports(sports + sport)
        sports.size == 1 -> this
        else -> FavoriteSports(sports - sport)
    }

    /** Every Sport, favourites first, each group in Sport.entries order. */
    fun ordered(): List<Sport> = Sport.entries.partition { it in sports }.let { (favourites, rest) -> favourites + rest }

    fun isOnly(sport: Sport): Boolean = sports.size == 1 && sport in sports

    companion object {
        val Default: FavoriteSports = FavoriteSports(setOf(Sport.Walking))

        /** An empty set gives [Default], as iOS reads an empty stored array. */
        fun of(sports: Set<Sport>): FavoriteSports = if (sports.isEmpty()) Default else FavoriteSports(sports.toSet())
    }
}
