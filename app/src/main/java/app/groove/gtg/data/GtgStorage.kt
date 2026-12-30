package app.groove.gtg.data

import android.content.Context
import android.net.Uri
import app.groove.gtg.model.BodyProfile
import app.groove.gtg.model.DailyQuestEntry
import app.groove.gtg.model.DailySessionLog
import app.groove.gtg.model.Exercise
import app.groove.gtg.model.ExerciseCategory
import app.groove.gtg.model.ExerciseUnit
import app.groove.gtg.model.HunterEngine
import app.groove.gtg.model.HunterState
import app.groove.gtg.model.ProgressionSpeed
import app.groove.gtg.model.SessionFeeling
import app.groove.gtg.model.TargetRecord
import app.groove.gtg.model.WeightEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object HunterJsonCodec {

    fun encode(state: HunterState): String {
        val root = JSONObject()
        root.put("totalXp", state.totalXp)
        root.put("reminderHour", state.reminderHour)
        root.put("reminderMinute", state.reminderMinute)
        root.put("remindersEnabled", state.remindersEnabled)
        root.put("darkTheme", state.darkTheme)
        root.put("progressionSpeed", state.progressionSpeed.name)
        root.put("autoSaveCsv", state.autoSaveCsv)
        root.put("lastCsvExportMillis", state.lastCsvExportMillis ?: JSONObject.NULL)

        root.put(
            "bodyProfile",
            JSONObject()
                .put("weightKg", state.bodyProfile.weightKg.toDouble())
                .put("heightCm", state.bodyProfile.heightCm.toDouble())
                .put("visualBuildOffset", state.bodyProfile.visualBuildOffset)
        )

        val weightArr = JSONArray()
        state.weightHistory.forEach { w ->
            weightArr.put(
                JSONObject()
                    .put("epochDay", w.epochDay)
                    .put("weightKg", w.weightKg.toDouble())
            )
        }
        root.put("weightHistory", weightArr)

        val claimedArr = JSONArray()
        state.claimedAchievementIds.sorted().forEach { id ->
            claimedArr.put(id)
        }
        root.put("claimedAchievementIds", claimedArr)

        val exArr = JSONArray()
        state.exercises.forEach { ex ->
            val obj = JSONObject()
                .put("id", ex.id)
                .put("name", ex.name)
                .put("iconKey", ex.iconKey)
                .put("category", ex.category.name)
                .put("unit", ex.unit.name)
                .put("dailyTarget", ex.dailyTarget)
                .put("startingTarget", ex.startingTarget)
                .put("goalTarget", ex.goalTarget ?: JSONObject.NULL)
                .put("perfectStreak", ex.perfectStreak)
                .put("lastDelta", ex.lastDelta)

            val histArr = JSONArray()
            ex.targetHistory.forEach { rec ->
                histArr.put(
                    JSONObject()
                        .put("epochDay", rec.epochDay)
                        .put("targetValue", rec.targetValue)
                )
            }
            obj.put("targetHistory", histArr)
            exArr.put(obj)
        }
        root.put("exercises", exArr)

        val entryArr = JSONArray()
        state.questEntries.forEach { e ->
            entryArr.put(
                JSONObject()
                    .put("epochDay", e.epochDay)
                    .put("exerciseId", e.exerciseId)
                    .put("completedValue", e.completedValue)
                    .put("targetAtTime", e.targetAtTime)
                    .put("isDone", e.isDone)
                    .put("timestampMillis", e.timestampMillis)
                    .put("feeling", e.feeling?.name ?: JSONObject.NULL)
                    .put("calibrated", e.calibrated)
            )
        }
        root.put("questEntries", entryArr)

        val sessArr = JSONArray()
        state.dailySessions.forEach { s ->
            sessArr.put(
                JSONObject()
                    .put("epochDay", s.epochDay)
                    .put("completedCount", s.completedCount)
                    .put("totalCount", s.totalCount)
                    .put("clearedAll", s.clearedAll)
                    .put("feeling", s.feeling?.name ?: JSONObject.NULL)
                    .put("adjustmentSummary", s.adjustmentSummary ?: JSONObject.NULL)
                    .put("xpEarned", s.xpEarned)
            )
        }
        root.put("dailySessions", sessArr)

        return root.toString()
    }

    fun decode(raw: String): HunterState? {
        return runCatching {
            val root = JSONObject(raw)
            val bodyObj = root.optJSONObject("bodyProfile")
            val bodyProfile = if (bodyObj != null) {
                BodyProfile(
                    weightKg = bodyObj.optDouble("weightKg", 70.0).toFloat().coerceIn(30f, 200f),
                    heightCm = bodyObj.optDouble("heightCm", 173.0).toFloat().coerceIn(120f, 230f),
                    visualBuildOffset = bodyObj.optInt("visualBuildOffset", 0).coerceIn(-3, 5)
                )
            } else BodyProfile()

            val weightArr = root.optJSONArray("weightHistory") ?: JSONArray()
            val weightHistory = buildList {
                for (i in 0 until weightArr.length()) {
                    val w = weightArr.getJSONObject(i)
                    add(
                        WeightEntry(
                            epochDay = w.optLong("epochDay"),
                            weightKg = w.optDouble("weightKg", bodyProfile.weightKg.toDouble()).toFloat().coerceIn(30f, 200f)
                        )
                    )
                }
            }.sortedBy { it.epochDay }

            val claimedArr = root.optJSONArray("claimedAchievementIds") ?: JSONArray()
            val claimedIds = buildSet {
                for (i in 0 until claimedArr.length()) {
                    val id = claimedArr.optString(i)
                    if (id.isNotBlank()) add(id)
                }
            }

            val exArr = root.optJSONArray("exercises") ?: JSONArray()
            val exercises = buildList {
                for (i in 0 until exArr.length()) {
                    val obj = exArr.getJSONObject(i)
                    val target = obj.optInt("dailyTarget", 10).coerceAtLeast(1)
                    val histArr = obj.optJSONArray("targetHistory") ?: JSONArray()
                    val history = buildList {
                        for (j in 0 until histArr.length()) {
                            val h = histArr.getJSONObject(j)
                            add(
                                TargetRecord(
                                    epochDay = h.optLong("epochDay"),
                                    targetValue = h.optInt("targetValue", target)
                                )
                            )
                        }
                    }
                    val goal = if (obj.has("goalTarget") && !obj.isNull("goalTarget")) {
                        obj.optInt("goalTarget").takeIf { it > 0 }
                    } else null

                    add(
                        Exercise(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            iconKey = obj.optString("iconKey", "custom"),
                            category = runCatching {
                                ExerciseCategory.valueOf(obj.optString("category", "PUSH"))
                            }.getOrDefault(ExerciseCategory.PUSH),
                            unit = runCatching {
                                ExerciseUnit.valueOf(obj.optString("unit", "REPS"))
                            }.getOrDefault(ExerciseUnit.REPS),
                            dailyTarget = target,
                            startingTarget = obj.optInt("startingTarget", target).coerceAtLeast(1),
                            goalTarget = goal,
                            perfectStreak = obj.optInt("perfectStreak", 0),
                            lastDelta = obj.optInt("lastDelta", 0),
                            targetHistory = history
                        )
                    )
                }
            }

            val entryArr = root.optJSONArray("questEntries") ?: JSONArray()
            val entries = buildList {
                for (i in 0 until entryArr.length()) {
                    val e = entryArr.getJSONObject(i)
                    val feeling = if (e.has("feeling") && !e.isNull("feeling")) {
                        runCatching { SessionFeeling.valueOf(e.getString("feeling")) }.getOrNull()
                    } else null
                    add(
                        DailyQuestEntry(
                            epochDay = e.optLong("epochDay"),
                            exerciseId = e.getString("exerciseId"),
                            completedValue = e.optInt("completedValue", 0),
                            targetAtTime = e.optInt("targetAtTime", 1),
                            isDone = e.optBoolean("isDone", false),
                            timestampMillis = e.optLong("timestampMillis", 0L),
                            feeling = feeling,
                            calibrated = e.optBoolean("calibrated", false)
                        )
                    )
                }
            }

            val sessArr = root.optJSONArray("dailySessions") ?: JSONArray()
            val sessions = buildList {
                for (i in 0 until sessArr.length()) {
                    val s = sessArr.getJSONObject(i)
                    val feeling = if (s.has("feeling") && !s.isNull("feeling")) {
                        runCatching { SessionFeeling.valueOf(s.getString("feeling")) }.getOrNull()
                    } else null
                    val summary = if (s.has("adjustmentSummary") && !s.isNull("adjustmentSummary")) {
                        s.optString("adjustmentSummary").takeIf { it.isNotBlank() }
                    } else null
                    add(
                        DailySessionLog(
                            epochDay = s.optLong("epochDay"),
                            completedCount = s.optInt("completedCount", 0),
                            totalCount = s.optInt("totalCount", 0),
                            clearedAll = s.optBoolean("clearedAll", false),
                            feeling = feeling,
                            adjustmentSummary = summary,
                            xpEarned = s.optInt("xpEarned", 0)
                        )
                    )
                }
            }

            val lastExport = if (root.has("lastCsvExportMillis") && !root.isNull("lastCsvExportMillis")) {
                root.optLong("lastCsvExportMillis").takeIf { it > 0L }
            } else null

            HunterState(
                exercises = exercises.ifEmpty { HunterEngine.defaultExercises() },
                questEntries = entries,
                dailySessions = sessions,
                totalXp = root.optInt("totalXp", 0),
                reminderHour = root.optInt("reminderHour", 15).coerceIn(0, 23),
                reminderMinute = root.optInt("reminderMinute", 0).coerceIn(0, 59),
                remindersEnabled = root.optBoolean("remindersEnabled", true),
                darkTheme = root.optBoolean("darkTheme", true),
                bodyProfile = bodyProfile,
                weightHistory = weightHistory,
                claimedAchievementIds = claimedIds,
                progressionSpeed = runCatching {
                    ProgressionSpeed.valueOf(root.optString("progressionSpeed", ProgressionSpeed.BALANCED.name))
                }.getOrDefault(ProgressionSpeed.BALANCED),
                autoSaveCsv = root.optBoolean("autoSaveCsv", true),
                lastCsvExportMillis = lastExport
            )
        }.getOrNull()
    }
}

class GtgStorage(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): HunterState {
        val raw = prefs.getString(KEY_STATE_V2, null)
        return if (raw != null) {
            HunterJsonCodec.decode(raw) ?: HunterEngine.defaultState()
        } else {
            HunterEngine.defaultState()
        }
    }

    fun save(state: HunterState) {
        prefs.edit().putString(KEY_STATE_V2, HunterJsonCodec.encode(state)).apply()
    }

    fun autoCsvFile(): File {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        return File(dir, "groove_daily_logs.csv")
    }

    fun writeAutoCsv(state: HunterState): File? {
        return runCatching {
            val file = autoCsvFile()
            file.writeText(HunterEngine.generateCsv(state))
            file
        }.getOrNull()
    }

    fun writeCsvToUri(uri: Uri, state: HunterState): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(HunterEngine.generateCsv(state).toByteArray(Charsets.UTF_8))
            } != null
        }.getOrDefault(false)
    }

    fun writeJsonBackupToUri(uri: Uri, state: HunterState): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(HunterJsonCodec.encode(state).toByteArray(Charsets.UTF_8))
            } != null
        }.getOrDefault(false)
    }

    fun readJsonBackupFromUri(uri: Uri): HunterState? {
        return runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: return null
            HunterJsonCodec.decode(raw)
        }.getOrNull()
    }

    companion object {
        private const val PREFS_NAME = "groove_gtg_prefs"
        private const val KEY_STATE_V2 = "hunter_state_v2"
    }
}
