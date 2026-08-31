package com.moreplex.moreplexplus.core.util

import android.content.Context
import org.json.JSONArray

data class GeoCountry(val name: String, val states: List<String>)

object GeoData {
    @Volatile
    private var cache: List<GeoCountry>? = null

    fun countries(context: Context): List<GeoCountry> {
        cache?.let { return it }
        val parsed = try {
            context.assets.open("geo/country-states.json").use { input ->
                val arr = JSONArray(input.readBytes().decodeToString())
                (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    val statesArr = obj.optJSONArray("states") ?: JSONArray()
                    GeoCountry(
                        name = obj.optString("name"),
                        states = (0 until statesArr.length()).map { statesArr.getString(it) }
                    )
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
        cache = parsed
        return parsed
    }

    fun statesOf(context: Context, countryName: String): List<String> =
        countries(context).firstOrNull { it.name == countryName }?.states ?: emptyList()
}
