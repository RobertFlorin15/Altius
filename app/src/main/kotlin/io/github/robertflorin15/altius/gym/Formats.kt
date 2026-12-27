package io.github.robertflorin15.altius.gym

import io.github.robertflorin15.altius.core.data.SetRecord
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.floor

/** "80" or "82.5". The app is in English, so the point is used whatever the phone says. */
fun formatKg(weight: Double): String =
    if (weight == floor(weight)) {
        weight.toLong().toString()
    } else {
        String.format(Locale.ENGLISH, "%.2f", weight).trimEnd('0').trimEnd('.')
    }

/** Accepts "82.5" and "82,5". Null if the text is not a weight. */
fun parseKg(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.0..999.0 }

/** Quotes a cell when needed, and keeps spreadsheets from reading it as a formula. */
private fun cell(value: String): String {
    val safe = if (value.firstOrNull() in listOf('=', '+', '-', '@')) "'$value" else value
    return if (safe.any { it == ',' || it == '"' || it == '\n' }) "\"${safe.replace("\"", "\"\"")}\"" else safe
}

/** One row per done set, oldest first. [records] are in the order they were done. */
fun workoutsCsv(records: List<SetRecord>, exerciseNames: Map<Long, String>, zone: ZoneId): String {
    val date = DateTimeFormatter.ofPattern("yyyy-MM-dd,HH:mm", Locale.ENGLISH).withZone(zone)
    val numbers = HashMap<Pair<Long, Long>, Int>()
    val rows = records.map { set ->
        val number = numbers.merge(set.sessionId to set.exerciseId, 1, Int::plus)
        listOf(
            cell(set.sessionName),
            cell(exerciseNames[set.exerciseId].orEmpty()),
            number.toString(),
            set.type.name.lowercase(Locale.ENGLISH),
            formatKg(set.weight),
            set.reps.toString(),
            set.rir?.toString().orEmpty(),
        ).joinToString(",", prefix = date.format(Instant.ofEpochMilli(set.startedAt)) + ",")
    }
    return (listOf("date,time,workout,exercise,set,type,weight_kg,reps,rir") + rows).joinToString("\n", postfix = "\n")
}
