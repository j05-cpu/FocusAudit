package com.focusaudit.app.service

import com.focusaudit.app.data.model.ContextSignal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Ephemeral in-memory bus for sanitized context signals (domain + safe keywords only).
 * Signals expire quickly and are never dumped verbatim to disk.
 */
object ContextSignalBus {
    private const val SIGNAL_TTL_MS = 45_000L

    private val latestByPackage = ConcurrentHashMap<String, ContextSignal>()
    private val _latestSignal = MutableStateFlow<ContextSignal?>(null)
    val latestSignal: StateFlow<ContextSignal?> = _latestSignal.asStateFlow()

    fun publish(signal: ContextSignal) {
        latestByPackage[signal.packageName] = signal
        _latestSignal.value = signal
    }

    fun getFreshSignal(packageName: String, nowMs: Long = System.currentTimeMillis()): ContextSignal? {
        val signal = latestByPackage[packageName] ?: return null
        return if ((nowMs - signal.timestampMs) <= SIGNAL_TTL_MS) {
            signal
        } else {
            latestByPackage.remove(packageName)
            null
        }
    }

    fun clearForPackage(packageName: String) {
        latestByPackage.remove(packageName)
    }
}
