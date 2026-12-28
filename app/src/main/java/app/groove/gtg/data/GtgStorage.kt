package app.groove.gtg.data

import android.content.Context
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.Freshness
import app.groove.gtg.model.GtgData
import app.groove.gtg.model.RetestRecord
import app.groove.gtg.model.SetEntry
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object GtgJsonCodec {

    fun encode(data: GtgData): String {
        val root = JSONObject()
        root.put("selectedExerciseId", data.selectedExerciseId ?: JSONObject.NULL)
        root.put("remindersEnabled", data.remindersEnabled)

        val exercisesArray = JSONArray()
        data.exercises.forEach { ex ->
            val obj = JSONObject()
            obj.put("id", ex.id)
            obj.put("name", ex.name)
            obj.put("emoji", ex.emoji)
            obj.put("maxReps", ex.maxReps)
            obj.put("goalMaxReps", ex.goalMaxReps ?: JSONObject.NULL)
            obj.put("workingPercent", ex.workingPercent)
            obj.put("restMinutes", ex.restMinutes)
            obj.put("dailyTargetSets", ex.dailyTargetSets)
            obj.put("createdEpochDay", ex.createdEpochDay)
            obj.put("lastRetestEpochDay", ex.lastRetestEpochDay)

            val historyArray = JSONArray()
            ex.retestHistory.forEach { record ->
                historyArray.put(
                    JSONObject()
                        .put("epochDay", record.epochDay)
                        .put("maxReps", record.maxReps)
                )
            }
            obj.put("retestHistory", historyArray)
            exercisesArray.put(obj)
        }
        root.put("exercises", exercisesArray)

        val logsArray = JSONArray()
        data.logs.forEach { entry ->
            val obj = JSONObject()
            obj.put("id", entry.id)
            obj.put("exerciseId", entry.exerciseId)
            obj.put("reps", entry.reps)
            obj.put("freshness", entry.freshness.name)
            obj.put("timestampMillis", entry.timestampMillis)
            obj.put("epochDay", entry.epochDay)
            logsArray.put(obj)
        }
        root.put("logs", logsArray)

        return root.toString()
    }

    fun decode(raw: String): GtgData? {
        return runCatching {
            val root = JSONObject(raw)
            val exercisesArray = root.optJSONArray("exercises") ?: JSONArray()
            val exercises = buildList {
                for (i in 0 until exercisesArray.length()) {
                    val obj = exercisesArray.getJSONObject(i)
                    val historyArray = obj.optJSONArray("retestHistory") ?: JSONArray()
                    val lastRetest = obj.optLong("lastRetestEpochDay")
                    val maxReps = obj.optInt("maxReps", 10).coerceAtLeast(1)
                    val goalMax = if (obj.has("goalMaxReps") && !obj.isNull("goalMaxReps")) {
                        obj.optInt("goalMaxReps").takeIf { it > 0 }
                    } else {
                        null
                    }
                    val history = buildList {
                        for (j in 0 until historyArray.length()) {
                            val h = historyArray.getJSONObject(j)
                            add(
                                RetestRecord(
                                    epochDay = h.optLong("epochDay", lastRetest),
                                    maxReps = h.optInt("maxReps", maxReps)
                                )
                            )
                        }
                    }.ifEmpty { listOf(RetestRecord(lastRetest, maxReps)) }

                    add(
                        Exercise(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            emoji = obj.optString("emoji", "💪").ifBlank { "💪" },
                            maxReps = maxReps,
                            goalMaxReps = goalMax,
                            workingPercent = obj.optInt("workingPercent", 50),
                            restMinutes = obj.optInt("restMinutes", 30),
                            dailyTargetSets = obj.optInt("dailyTargetSets", 6),
                            createdEpochDay = obj.optLong("createdEpochDay", lastRetest),
                            lastRetestEpochDay = lastRetest,
                            retestHistory = history
                        )
                    )
                }
            }

            val logsArray = root.optJSONArray("logs") ?: JSONArray()
            val logs = buildList {
                for (i in 0 until logsArray.length()) {
                    val obj = logsArray.getJSONObject(i)
                    val freshnessName = obj.optString("freshness", Freshness.SOLID.name)
                    val freshness = runCatching { Freshness.valueOf(freshnessName) }
                        .getOrDefault(Freshness.SOLID)
                    add(
                        SetEntry(
                            id = obj.getString("id"),
                            exerciseId = obj.getString("exerciseId"),
                            reps = obj.optInt("reps", 1).coerceAtLeast(1),
                            freshness = freshness,
                            timestampMillis = obj.optLong("timestampMillis"),
                            epochDay = obj.optLong("epochDay")
                        )
                    )
                }
            }

            val selectedId = if (root.isNull("selectedExerciseId")) {
                null
            } else {
                root.optString("selectedExerciseId").takeIf { it.isNotBlank() }
            }

            GtgData(
                exercises = exercises,
                logs = logs,
                selectedExerciseId = selectedId ?: exercises.firstOrNull()?.id,
                remindersEnabled = root.optBoolean("remindersEnabled", true)
            )
        }.getOrNull()
    }

    fun defaultData(todayEpochDay: Long = LocalDate.now().toEpochDay()): GtgData {
        val pullUps = Exercise(
            id = "ex_pullups",
            name = "Pull-ups",
            emoji = "🧗",
            maxReps = 8,
            goalMaxReps = 15,
            workingPercent = 50,
            restMinutes = 45,
            dailyTargetSets = 6,
            createdEpochDay = todayEpochDay,
            lastRetestEpochDay = todayEpochDay
        )
        val pushUps = Exercise(
            id = "ex_pushups",
            name = "Push-ups",
            emoji = "💪",
            maxReps = 24,
            goalMaxReps = 40,
            workingPercent = 50,
            restMinutes = 30,
            dailyTargetSets = 8,
            createdEpochDay = todayEpochDay,
            lastRetestEpochDay = todayEpochDay
        )
        return GtgData(
            exercises = listOf(pullUps, pushUps),
            logs = emptyList(),
            selectedExerciseId = pullUps.id,
            remindersEnabled = true
        )
    }
}

class GtgStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): GtgData {
        val raw = prefs.getString(KEY_STATE, null)
        return if (raw != null) {
            GtgJsonCodec.decode(raw) ?: GtgJsonCodec.defaultData()
        } else {
            GtgJsonCodec.defaultData()
        }
    }

    fun save(data: GtgData) {
        prefs.edit().putString(KEY_STATE, GtgJsonCodec.encode(data)).apply()
    }

    companion object {
        private const val PREFS_NAME = "groove_gtg_prefs"
        private const val KEY_STATE = "gtg_state_v1"
    }
}
