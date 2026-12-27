package io.github.robertflorin15.altius.gym

import io.github.robertflorin15.altius.core.data.SetRecord
import io.github.robertflorin15.altius.core.data.SetType

const val WEIGHT_STEP = 2.5

/** Estimated one-rep max (Epley). */
fun e1rm(weight: Double, reps: Int): Double = weight * (1 + reps / 30.0)

enum class Record { WEIGHT, REPS, E1RM, VOLUME }

/** Warm-ups do not count for records. */
private fun List<SetRecord>.working() = filter { it.type != SetType.WARMUP }

/**
 * Records a working set beats. [past] are sets of earlier workouts and [earlier] the
 * working sets already done in this one, as weight to reps, both of the same exercise.
 * Without a past workout there is nothing to beat.
 */
fun setRecords(
    weight: Double,
    reps: Int,
    past: List<SetRecord>,
    earlier: List<Pair<Double, Int>>,
): Set<Record> {
    val history = past.working()
    if (history.isEmpty() || reps <= 0) return emptySet()
    val all = history.map { it.weight to it.reps } + earlier
    return buildSet {
        if (weight > all.maxOf { it.first }) add(Record.WEIGHT)
        val sameWeight = all.filter { it.first == weight }
        if (sameWeight.isNotEmpty() && reps > sameWeight.maxOf { it.second }) add(Record.REPS)
        if (weight > 0 && e1rm(weight, reps) > all.maxOf { e1rm(it.first, it.second) }) add(Record.E1RM)
    }
}

/** Kilograms times reps of the working sets. */
fun volume(sets: List<Pair<Double, Int>>): Double = sets.sumOf { it.first * it.second }

/** More volume on this exercise than in any earlier workout. */
fun isVolumeRecord(current: Double, past: List<SetRecord>): Boolean {
    val earlier = past.working().groupBy { it.sessionId }.values.map { sets -> volume(sets.map { it.weight to it.reps }) }
    return earlier.isNotEmpty() && current > earlier.max()
}

/** The sets of the latest workout that had this exercise. */
fun lastSets(records: List<SetRecord>, exerciseId: Long): List<SetRecord> {
    val mine = records.filter { it.exerciseId == exerciseId }
    val latest = mine.maxByOrNull { it.startedAt }?.sessionId ?: return emptyList()
    return mine.filter { it.sessionId == latest }
}

data class PlannedSet(val type: SetType, val weight: Double, val reps: Int)

/** The sets of last time, with as many working sets as the day asks for. */
fun plannedSets(last: List<SetRecord>, targetSets: Int, repMin: Int): List<PlannedSet> {
    val previous = last.map { PlannedSet(it.type, it.weight, it.reps) }
    val working = previous.filter { it.type == SetType.WORKING }
    val fill = working.lastOrNull() ?: PlannedSet(SetType.WORKING, 0.0, repMin)
    return previous.filter { it.type == SetType.WARMUP } +
        List(targetSets) { working.getOrNull(it) ?: fill } +
        previous.filter { it.type == SetType.DROPSET }
}

sealed interface Suggestion {
    data class Weight(val kg: Double) : Suggestion

    /** For bodyweight exercises. */
    data object Rep : Suggestion
}

/** Time to add, once every working set last time reached the top of the rep range. */
fun suggestion(last: List<SetRecord>, repMax: Int): Suggestion? {
    val working = last.filter { it.type == SetType.WORKING }
    if (working.isEmpty() || working.any { it.reps < repMax }) return null
    val top = working.maxOf { it.weight }
    return if (top > 0) Suggestion.Weight(top + WEIGHT_STEP) else Suggestion.Rep
}
