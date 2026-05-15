package com.astrobubu.mosquesilence

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class MosqueRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("manual_mosques", Context.MODE_PRIVATE)

    private val bundledMosques: List<Mosque> by lazy {
        appContext.assets.open(ASSET_NAME).bufferedReader().use { reader ->
            parseBundled(JSONArray(reader.readText()))
        }
    }

    fun allMosques(): List<Mosque> = bundledMosques + manualMosques()

    fun manualMosques(): List<Mosque> {
        val raw = prefs.getString(KEY_MANUAL_JSON, "[]") ?: "[]"
        return parseManual(JSONArray(raw))
    }

    fun addManualMosque(name: String, latitude: Double, longitude: Double): Mosque {
        val mosque = Mosque(
            id = "manual_${System.currentTimeMillis()}",
            name = name.ifBlank { "Custom mosque" },
            latitude = latitude,
            longitude = longitude,
            source = MosqueSource.Manual,
        )
        saveManualMosques(manualMosques() + mosque)
        return mosque
    }

    fun deleteManualMosque(id: String) {
        saveManualMosques(manualMosques().filterNot { it.id == id })
    }

    fun nearestMosque(latitude: Double, longitude: Double): NearestMosque? {
        var nearest: Mosque? = null
        var nearestDistance = Float.MAX_VALUE

        for (mosque in allMosques()) {
            val distance = LocationMath.distanceMeters(
                latitude,
                longitude,
                mosque.latitude,
                mosque.longitude,
            )
            if (distance < nearestDistance) {
                nearest = mosque
                nearestDistance = distance
            }
        }

        return nearest?.let { NearestMosque(it, nearestDistance) }
    }

    private fun parseBundled(array: JSONArray): List<Mosque> {
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val lat = item.optDouble("lat", Double.NaN)
                val lon = item.optDouble("lon", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) continue

                val name = item.optString("name_arabic")
                    .ifBlank { item.optString("name") }
                    .ifBlank { "Mosque" }

                add(
                    Mosque(
                        id = String.format(Locale.US, "bundled_%05d", index),
                        name = name,
                        latitude = lat,
                        longitude = lon,
                        source = MosqueSource.Bundled,
                    ),
                )
            }
        }
    }

    private fun parseManual(array: JSONArray): List<Mosque> {
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id").ifBlank { "manual_$index" }
                val lat = item.optDouble("lat", Double.NaN)
                val lon = item.optDouble("lon", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) continue

                add(
                    Mosque(
                        id = id,
                        name = item.optString("name").ifBlank { "Custom mosque" },
                        latitude = lat,
                        longitude = lon,
                        source = MosqueSource.Manual,
                    ),
                )
            }
        }
    }

    private fun saveManualMosques(mosques: List<Mosque>) {
        val array = JSONArray()
        mosques.forEach { mosque ->
            array.put(
                JSONObject()
                    .put("id", mosque.id)
                    .put("name", mosque.name)
                    .put("lat", mosque.latitude)
                    .put("lon", mosque.longitude),
            )
        }
        prefs.edit().putString(KEY_MANUAL_JSON, array.toString()).apply()
    }

    companion object {
        private const val ASSET_NAME = "mosques_uae.json"
        private const val KEY_MANUAL_JSON = "manual_json"
    }
}
