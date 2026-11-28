package tech.darkx.remote.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Persists paired TVs and small flags locally (no network, no cloud). */
class DeviceStore(context: Context) {
    private val prefs = context.getSharedPreferences("darkx_remote", Context.MODE_PRIVATE)

    fun load(): List<TvDevice> = try {
        val arr = JSONArray(prefs.getString(KEY_SAVED, "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            TvDevice(o.getString("host"), o.getString("name"), o.optString("type", "Android TV / Google TV"))
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun save(devices: List<TvDevice>) {
        val arr = JSONArray()
        devices.forEach {
            arr.put(JSONObject().put("host", it.host).put("name", it.name).put("type", it.type))
        }
        prefs.edit().putString(KEY_SAVED, arr.toString()).apply()
    }

    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(v) = prefs.edit().putBoolean(KEY_ONBOARDING, v).apply()

    private companion object {
        const val KEY_SAVED = "saved_devices"
        const val KEY_ONBOARDING = "onboarding_done"
    }
}
