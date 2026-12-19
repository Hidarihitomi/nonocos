package com.xixi.nocos.data

import android.content.SharedPreferences

/** Process-local immutable snapshot. Remote reads only happen at startup or on change. */
class LivePreferences<T : Any>(
    initial: T,
    private val open: () -> SharedPreferences,
    private val read: (SharedPreferences) -> T,
    private val onError: (Throwable) -> Unit,
    private val onChanged: (T) -> Unit = {},
) {
    @Volatile
    var snapshot: T = initial
        private set

    // Both must stay strongly reachable: SharedPreferences may keep listeners weakly.
    private var preferences: SharedPreferences? = null
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> refresh() }

    @Synchronized
    fun start() {
        if (preferences != null) return
        val source = try {
            open()
        } catch (error: Throwable) {
            onError(error)
            return
        }
        preferences = source
        try {
            source.registerOnSharedPreferenceChangeListener(listener)
        } catch (error: Throwable) {
            onError(error)
        }
        // Register first so a write during initialization cannot be missed.
        refresh()
    }

    @Synchronized
    private fun refresh() {
        val source = preferences ?: return
        val updated = try {
            read(source)
        } catch (error: Throwable) {
            onError(error)
            return // Keep the complete last good snapshot, including on partial read failure.
        }
        if (updated == snapshot) return
        snapshot = updated
        try {
            onChanged(updated)
        } catch (error: Throwable) {
            onError(error)
        }
    }
}
