package com.rork.soundbar.data

import android.content.Context
import android.util.Log
import kotlinx.serialization.json.Json

/** Persists the user's shelf to SharedPreferences as JSON. */
class ShelfRepository(context: Context) {

    private val prefs = context.getSharedPreferences("soundbar_shelf", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): ShelfState {
        val raw = prefs.getString(KEY_STATE, null) ?: return ShelfState()
        return try {
            json.decodeFromString<ShelfState>(raw)
        } catch (error: Exception) {
            Log.w(TAG, "Shelf state could not be read, starting a fresh shelf")
            ShelfState()
        }
    }

    fun save(state: ShelfState) {
        try {
            prefs.edit().putString(KEY_STATE, json.encodeToString(state)).apply()
        } catch (error: Exception) {
            Log.w(TAG, "Shelf state could not be saved")
        }
    }

    /** The account this phone's shelf last belonged to. */
    var ownerId: String?
        get() = prefs.getString(KEY_OWNER, null)
        set(value) {
            prefs.edit().putString(KEY_OWNER, value).apply()
        }

    /** A held guest visit, dropped once it is a day old. */
    fun loadVisit(): GuestVisit? {
        val raw = prefs.getString(KEY_VISIT, null) ?: return null
        val visit = try {
            json.decodeFromString<GuestVisit>(raw)
        } catch (error: Exception) {
            null
        }
        if (visit == null || System.currentTimeMillis() - visit.heldAt > VISIT_HOLD_MILLIS) {
            saveVisit(null)
            return null
        }
        return visit
    }

    fun saveVisit(visit: GuestVisit?) {
        prefs.edit().apply {
            if (visit == null) remove(KEY_VISIT) else putString(KEY_VISIT, json.encodeToString(visit))
        }.apply()
    }

    private companion object {
        const val TAG = "ShelfRepository"
        const val KEY_STATE = "state_v1"
        const val KEY_OWNER = "owner_id"
        const val KEY_VISIT = "guest_visit"
        const val VISIT_HOLD_MILLIS = 24L * 60 * 60 * 1000
    }
}
