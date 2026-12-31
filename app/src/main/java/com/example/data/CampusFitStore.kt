package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.ActivityEntry
import com.example.model.ActivityType
import com.example.model.DEFAULT_DAILY_GOAL_MINUTES
import com.example.model.MAX_MINUTES
import com.example.model.MIN_MINUTES
import com.example.model.WATER_STEP_ML
import com.example.model.WaterEntry
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class CampusFitSnapshot(
    val goalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
    val activities: List<ActivityEntry> = emptyList(),
    val waterDrinks: List<WaterEntry> = emptyList(),
)

interface CampusFitStore {
    fun load(): CampusFitSnapshot
    fun save(snapshot: CampusFitSnapshot)
}

/**
 * Persists dated activity entries, water entries, and the daily minute goal
 * locally in SharedPreferences using org.json. Starts completely empty with the
 * initial 30-minute goal.
 */
class SharedPreferencesCampusFitStore(
    private val preferences: SharedPreferences,
) : CampusFitStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    override fun load(): CampusFitSnapshot {
        val raw = preferences.getString(KEY_PAYLOAD, null) ?: return CampusFitSnapshot()
        return parseSnapshot(raw)
    }

    override fun save(snapshot: CampusFitSnapshot) {
        val json = serializeSnapshot(snapshot)
        preferences.edit().putString(KEY_PAYLOAD, json).apply()
    }

    private fun serializeSnapshot(snapshot: CampusFitSnapshot): String {
        val root = JSONObject()
        root.put(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
        root.put(KEY_GOAL_MINUTES, snapshot.goalMinutes.coerceIn(MIN_MINUTES, MAX_MINUTES))

        val activityArray = JSONArray()
        snapshot.activities.forEach { entry ->
            activityArray.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("dateKey", entry.dateKey)
                    put("type", entry.type.storageKey)
                    put("minutes", entry.minutes)
                    put("createdAtMillis", entry.createdAtMillis)
                },
            )
        }
        root.put(KEY_ACTIVITIES, activityArray)

        val waterArray = JSONArray()
        snapshot.waterDrinks.forEach { entry ->
            waterArray.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("dateKey", entry.dateKey)
                    put("amountMl", entry.amountMl)
                    put("createdAtMillis", entry.createdAtMillis)
                },
            )
        }
        root.put(KEY_WATER_DRINKS, waterArray)

        return root.toString()
    }

    private fun parseSnapshot(raw: String): CampusFitSnapshot {
        return try {
            val root = JSONObject(raw)
            val parsedGoal = root.optInt(KEY_GOAL_MINUTES, DEFAULT_DAILY_GOAL_MINUTES)
            val safeGoal = if (parsedGoal in MIN_MINUTES..MAX_MINUTES) {
                parsedGoal
            } else {
                DEFAULT_DAILY_GOAL_MINUTES
            }

            val activities = mutableListOf<ActivityEntry>()
            val activityArray = root.optJSONArray(KEY_ACTIVITIES) ?: JSONArray()
            for (i in 0 until activityArray.length()) {
                val obj = activityArray.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").takeIf { it.isNotBlank() } ?: continue
                val dateKey = obj.optString("dateKey", "").takeIf { it.isNotBlank() } ?: continue
                val minutes = obj.optInt("minutes", -1)
                if (minutes !in MIN_MINUTES..MAX_MINUTES) continue
                val type = ActivityType.fromStorageKey(obj.optString("type"))
                val createdAt = obj.optLong("createdAtMillis", 0L)
                activities.add(
                    ActivityEntry(
                        id = id,
                        dateKey = dateKey,
                        type = type,
                        minutes = minutes,
                        createdAtMillis = createdAt,
                    ),
                )
            }

            val waterDrinks = mutableListOf<WaterEntry>()
            val waterArray = root.optJSONArray(KEY_WATER_DRINKS) ?: JSONArray()
            for (i in 0 until waterArray.length()) {
                val obj = waterArray.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").takeIf { it.isNotBlank() } ?: continue
                val dateKey = obj.optString("dateKey", "").takeIf { it.isNotBlank() } ?: continue
                val amountMl = obj.optInt("amountMl", WATER_STEP_ML)
                if (amountMl <= 0) continue
                val createdAt = obj.optLong("createdAtMillis", 0L)
                waterDrinks.add(
                    WaterEntry(
                        id = id,
                        dateKey = dateKey,
                        amountMl = amountMl,
                        createdAtMillis = createdAt,
                    ),
                )
            }

            CampusFitSnapshot(
                goalMinutes = safeGoal,
                activities = activities,
                waterDrinks = waterDrinks,
            )
        } catch (_: JSONException) {
            CampusFitSnapshot()
        }
    }

    companion object {
        const val PREFS_NAME = "campusfit_local_store"
        const val KEY_PAYLOAD = "campusfit_json_v1"
        private const val KEY_SCHEMA_VERSION = "schemaVersion"
        private const val KEY_GOAL_MINUTES = "goalMinutes"
        private const val KEY_ACTIVITIES = "activities"
        private const val KEY_WATER_DRINKS = "waterDrinks"
        private const val CURRENT_SCHEMA_VERSION = 1
    }
}
