package com.moreplex.moreplexplus.core.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the translation maps for the active locale (with English fallback) and
 * resolves dot-notation keys like "NavBar.home" — mirroring the web frontend's t('key').
 */
class Localizer(
    private val current: JSONObject?,
    private val fallback: JSONObject?
) {
    fun t(key: String): String =
        lookup(current, key) ?: lookup(fallback, key) ?: key

    fun t(key: String, vararg args: Pair<String, String>): String {
        var result = t(key)
        args.forEach { (k, v) -> result = result.replace("{$k}", v) }
        return result
    }

    private fun lookup(root: JSONObject?, key: String): String? {
        if (root == null) return null
        val parts = key.split(".")
        var node: Any? = root
        for (p in parts) {
            node = (node as? JSONObject)?.opt(p) ?: return null
        }
        return node as? String
    }

    companion object {
        val EMPTY = Localizer(null, null)
    }
}

@Singleton
class LocalizationManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val cache = mutableMapOf<String, JSONObject?>()

    private fun loadJson(locale: String): JSONObject? {
        cache[locale]?.let { return it }
        if (cache.containsKey(locale)) return null
        val parsed = try {
            context.assets.open("messages/$locale.json").use { input ->
                JSONObject(input.readBytes().decodeToString())
            }
        } catch (e: Exception) {
            null
        }
        cache[locale] = parsed
        return parsed
    }

    @Volatile
    var current: Localizer = Localizer.EMPTY
        private set

    fun load(locale: String): Localizer {
        val localizer = Localizer(loadJson(locale), loadJson("en"))
        current = localizer
        return localizer
    }

    /** Resolve a key outside composition (e.g. in ViewModels) using the active locale. */
    fun tr(key: String): String = current.t(key)
}

/** Provides the active Localizer down the Compose tree. */
val LocalLocalizer = staticCompositionLocalOf { Localizer.EMPTY }

/** Translate a key in a composable: tr("NavBar.home"). */
@Composable
fun tr(key: String): String = LocalLocalizer.current.t(key)
