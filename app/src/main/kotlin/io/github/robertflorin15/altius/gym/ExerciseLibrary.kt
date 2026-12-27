package io.github.robertflorin15.altius.gym

import io.github.robertflorin15.altius.core.data.Equipment
import io.github.robertflorin15.altius.core.data.Equipment.BARBELL
import io.github.robertflorin15.altius.core.data.Equipment.BODYWEIGHT
import io.github.robertflorin15.altius.core.data.Equipment.CABLE
import io.github.robertflorin15.altius.core.data.Equipment.DUMBBELL
import io.github.robertflorin15.altius.core.data.Equipment.MACHINE
import io.github.robertflorin15.altius.core.data.Equipment.OTHER
import io.github.robertflorin15.altius.core.data.Exercise
import io.github.robertflorin15.altius.core.data.MuscleGroup
import io.github.robertflorin15.altius.core.data.MuscleGroup.ABS
import io.github.robertflorin15.altius.core.data.MuscleGroup.BACK
import io.github.robertflorin15.altius.core.data.MuscleGroup.BICEPS
import io.github.robertflorin15.altius.core.data.MuscleGroup.CALVES
import io.github.robertflorin15.altius.core.data.MuscleGroup.CHEST
import io.github.robertflorin15.altius.core.data.MuscleGroup.FOREARMS
import io.github.robertflorin15.altius.core.data.MuscleGroup.GLUTES
import io.github.robertflorin15.altius.core.data.MuscleGroup.HAMSTRINGS
import io.github.robertflorin15.altius.core.data.MuscleGroup.LOWER_BACK
import io.github.robertflorin15.altius.core.data.MuscleGroup.QUADS
import io.github.robertflorin15.altius.core.data.MuscleGroup.SHOULDERS
import io.github.robertflorin15.altius.core.data.MuscleGroup.TRICEPS

private fun exercise(
    name: String,
    primary: MuscleGroup,
    secondary: List<MuscleGroup>,
    equipment: Equipment,
    repMin: Int,
    repMax: Int,
) = Exercise(
    name = name,
    primaryMuscle = primary,
    secondaryMuscles = secondary.joinToString(",") { it.name },
    equipment = equipment,
    repMin = repMin,
    repMax = repMax,
)

/** Common exercises, added once. The user can create more. */
val EXERCISE_LIBRARY: List<Exercise> = listOf(
    exercise("Bench press", CHEST, listOf(TRICEPS, SHOULDERS), BARBELL, 6, 8),
    exercise("Incline bench press", CHEST, listOf(SHOULDERS, TRICEPS), BARBELL, 6, 10),
    exercise("Incline dumbbell press", CHEST, listOf(SHOULDERS, TRICEPS), DUMBBELL, 8, 10),
    exercise("Dumbbell bench press", CHEST, listOf(TRICEPS, SHOULDERS), DUMBBELL, 8, 10),
    exercise("Chest press machine", CHEST, listOf(TRICEPS), MACHINE, 8, 12),
    exercise("Cable fly", CHEST, listOf(SHOULDERS), CABLE, 10, 15),
    exercise("Pec deck", CHEST, emptyList(), MACHINE, 10, 15),
    exercise("Push-up", CHEST, listOf(TRICEPS, SHOULDERS), BODYWEIGHT, 10, 20),
    exercise("Dip", CHEST, listOf(TRICEPS, SHOULDERS), BODYWEIGHT, 6, 12),

    exercise("Deadlift", LOWER_BACK, listOf(GLUTES, HAMSTRINGS, BACK), BARBELL, 3, 6),
    exercise("Barbell row", BACK, listOf(BICEPS, LOWER_BACK), BARBELL, 8, 10),
    exercise("Dumbbell row", BACK, listOf(BICEPS), DUMBBELL, 8, 12),
    exercise("T-bar row", BACK, listOf(BICEPS), MACHINE, 8, 12),
    exercise("Seated cable row", BACK, listOf(BICEPS), CABLE, 10, 12),
    exercise("Pull-up", BACK, listOf(BICEPS), BODYWEIGHT, 6, 10),
    exercise("Lat pulldown", BACK, listOf(BICEPS), CABLE, 10, 12),
    exercise("Shrug", BACK, listOf(FOREARMS), DUMBBELL, 10, 15),
    exercise("Back extension", LOWER_BACK, listOf(GLUTES, HAMSTRINGS), BODYWEIGHT, 10, 15),

    exercise("Shoulder press", SHOULDERS, listOf(TRICEPS), BARBELL, 6, 10),
    exercise("Dumbbell shoulder press", SHOULDERS, listOf(TRICEPS), DUMBBELL, 8, 10),
    exercise("Lateral raise", SHOULDERS, emptyList(), DUMBBELL, 12, 15),
    exercise("Cable lateral raise", SHOULDERS, emptyList(), CABLE, 12, 15),
    exercise("Rear delt fly", SHOULDERS, listOf(BACK), MACHINE, 12, 15),
    exercise("Face pull", SHOULDERS, listOf(BACK), CABLE, 12, 15),

    exercise("Barbell curl", BICEPS, listOf(FOREARMS), BARBELL, 8, 12),
    exercise("Dumbbell curl", BICEPS, listOf(FOREARMS), DUMBBELL, 10, 12),
    exercise("Hammer curl", BICEPS, listOf(FOREARMS), DUMBBELL, 10, 12),
    exercise("Preacher curl", BICEPS, emptyList(), MACHINE, 10, 12),
    exercise("Cable curl", BICEPS, emptyList(), CABLE, 10, 15),
    exercise("Triceps pushdown", TRICEPS, emptyList(), CABLE, 10, 12),
    exercise("Overhead triceps extension", TRICEPS, emptyList(), CABLE, 10, 12),
    exercise("Skull crusher", TRICEPS, emptyList(), BARBELL, 8, 12),
    exercise("Close-grip bench press", TRICEPS, listOf(CHEST), BARBELL, 6, 10),
    exercise("Wrist curl", FOREARMS, emptyList(), DUMBBELL, 12, 20),

    exercise("Squat", QUADS, listOf(GLUTES, LOWER_BACK), BARBELL, 5, 8),
    exercise("Front squat", QUADS, listOf(GLUTES), BARBELL, 5, 8),
    exercise("Leg press", QUADS, listOf(GLUTES), MACHINE, 8, 12),
    exercise("Hack squat", QUADS, listOf(GLUTES), MACHINE, 8, 12),
    exercise("Bulgarian split squat", QUADS, listOf(GLUTES), DUMBBELL, 8, 12),
    exercise("Walking lunge", QUADS, listOf(GLUTES, HAMSTRINGS), DUMBBELL, 10, 12),
    exercise("Leg extension", QUADS, emptyList(), MACHINE, 10, 15),
    exercise("Romanian deadlift", HAMSTRINGS, listOf(GLUTES, LOWER_BACK), BARBELL, 8, 10),
    exercise("Leg curl", HAMSTRINGS, emptyList(), MACHINE, 10, 12),
    exercise("Hip thrust", GLUTES, listOf(HAMSTRINGS), BARBELL, 8, 12),
    exercise("Standing calf raise", CALVES, emptyList(), MACHINE, 10, 15),
    exercise("Seated calf raise", CALVES, emptyList(), MACHINE, 12, 20),

    exercise("Cable crunch", ABS, emptyList(), CABLE, 10, 15),
    exercise("Hanging leg raise", ABS, emptyList(), BODYWEIGHT, 8, 15),
    exercise("Ab wheel", ABS, listOf(LOWER_BACK), OTHER, 8, 12),
)

/** An exercise of the sample split: name, sets, rep range. */
data class SampleExercise(val name: String, val sets: Int, val repMin: Int, val repMax: Int)

/** Push, pull and legs, as a start the user can change. Keys are days, 1 = Monday. */
val SAMPLE_SPLIT: Map<Int, Pair<String, List<SampleExercise>>> = mapOf(
    1 to (
        "Push" to listOf(
            SampleExercise("Bench press", 4, 6, 8),
            SampleExercise("Incline dumbbell press", 3, 8, 10),
            SampleExercise("Shoulder press", 3, 8, 10),
            SampleExercise("Lateral raise", 3, 12, 15),
            SampleExercise("Triceps pushdown", 3, 10, 12),
            SampleExercise("Overhead triceps extension", 3, 10, 12),
        )
        ),
    3 to (
        "Pull" to listOf(
            SampleExercise("Pull-up", 4, 6, 10),
            SampleExercise("Barbell row", 4, 8, 10),
            SampleExercise("Lat pulldown", 3, 10, 12),
            SampleExercise("Face pull", 3, 12, 15),
            SampleExercise("Barbell curl", 3, 8, 12),
            SampleExercise("Hammer curl", 3, 10, 12),
        )
        ),
    5 to (
        "Legs" to listOf(
            SampleExercise("Squat", 4, 5, 8),
            SampleExercise("Romanian deadlift", 3, 8, 10),
            SampleExercise("Leg press", 3, 8, 12),
            SampleExercise("Leg curl", 3, 10, 12),
            SampleExercise("Standing calf raise", 4, 10, 15),
            SampleExercise("Cable crunch", 3, 10, 15),
        )
        ),
)
