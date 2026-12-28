package io.github.robertflorin15.altius.gym

import io.github.robertflorin15.altius.core.data.Exercise
import io.github.robertflorin15.altius.core.data.MuscleGroup
import io.github.robertflorin15.altius.core.data.SetRecord
import io.github.robertflorin15.altius.core.data.SetType
import kotlin.math.min

private const val HOUR = 3_600_000L
private const val MAX_HOURS = 72.0

/** A workout never finished is taken to have lasted this long. */
private const val LONGEST_WORKOUT = 3 * HOUR

/** Below this share of rest, a muscle still counts as freshly worked. */
private const val WORKED_BELOW = 0.4

/**
 * Sets taken close to failure need longer, easier ones less
 * (Morán-Navarro et al., 2017).
 */
private fun effort(rir: Int?): Double = when {
    rir == null -> 1.0
    rir == 0 -> 1.25
    rir >= 3 -> 0.75
    else -> 1.0
}

/**
 * Hours to recover from [load] hard sets: about two days after four, three at most.
 * An estimate, not a measurement.
 */
fun recoveryHours(load: Double): Double = if (load <= 0) 0.0 else min(MAX_HOURS, 12 + 9 * load)

enum class Freshness { WORKED, RECOVERING, READY }

/** [rested] goes from 0 to 1. [readyAt] is null once it is 1. */
data class MuscleState(val rested: Double = 1.0, val readyAt: Long? = null) {
    val freshness: Freshness
        get() = when {
            readyAt == null -> Freshness.READY
            rested < WORKED_BELOW -> Freshness.WORKED
            else -> Freshness.RECOVERING
        }
}

/**
 * The state of every muscle at the moment [at], from the done sets of [records].
 * A muscle counts a full set as the main mover of an exercise and half as a helper.
 */
fun recovery(records: List<SetRecord>, exercises: Map<Long, Exercise>, at: Long): Map<MuscleGroup, MuscleState> {
    val states = MuscleGroup.entries.associateWith { MuscleState() }.toMutableMap()
    records
        .filter { it.type != SetType.WARMUP && it.startedAt <= at }
        .groupBy { it.sessionId }
        .values
        .forEach { sets ->
            // A workout still going on has only just happened.
            val end = sets.first().endedAt ?: min(at, sets.first().startedAt + LONGEST_WORKOUT)
            val load = HashMap<MuscleGroup, Double>()
            sets.forEach { set ->
                val exercise = exercises[set.exerciseId] ?: return@forEach
                val effort = effort(set.rir)
                load.merge(exercise.primaryMuscle, effort, Double::plus)
                exercise.secondary().forEach { load.merge(it, effort / 2, Double::plus) }
            }
            load.forEach { (muscle, amount) ->
                val duration = (recoveryHours(amount) * HOUR).toLong()
                val readyAt = end + duration
                if (readyAt > at) {
                    val rested = ((at - end).toDouble() / duration).coerceIn(0.0, 1.0)
                    val current = states.getValue(muscle)
                    states[muscle] = MuscleState(
                        rested = min(current.rested, rested),
                        readyAt = maxOf(current.readyAt ?: readyAt, readyAt),
                    )
                }
            }
        }
    return states
}

/** The rows of the recovery list. */
enum class Region(vararg val muscles: MuscleGroup) {
    CHEST(MuscleGroup.CHEST),
    BACK(MuscleGroup.BACK, MuscleGroup.LOWER_BACK),
    SHOULDERS(MuscleGroup.SHOULDERS),
    BICEPS(MuscleGroup.BICEPS),
    TRICEPS(MuscleGroup.TRICEPS),
    FOREARMS(MuscleGroup.FOREARMS),
    CORE(MuscleGroup.ABS),
    LEGS(MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.CALVES),
}

/** A region is as rested as its most tired muscle. */
fun Map<MuscleGroup, MuscleState>.region(region: Region): MuscleState {
    val states = region.muscles.map { this[it] ?: MuscleState() }
    return MuscleState(states.minOf { it.rested }, states.mapNotNull { it.readyAt }.maxOrNull())
}
