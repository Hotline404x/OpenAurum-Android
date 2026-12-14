package io.github.hotline404x.openaurum

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Immutable and safe to share between the UI and the USB worker (API 26+).
private val timestamp = DateTimeFormatter.ofPattern("HH:mm:ss.SSS", Locale.US)

internal class UsbJournal(started: String) {
    private val entries = ArrayDeque<String>()

    private var pending: String? = null
    @Volatile var lastCommand: String? = null
        private set

    init {
        add(started)
    }

    fun add(message: String) = synchronized(entries) {
        if (message.startsWith("TX plan ")) pending = message.substringAfter("expected=64 ").take(5)
        if ((message.startsWith("SET_REPORT ") || "requestWait=OUT " in message) &&
            message.endsWith("expected=64 actual=64")) {
            pending?.let { lastCommand = it }
            pending = null
        }
        entries.addLast("${LocalTime.now().format(timestamp)} $message")
        if (entries.size > 2048) entries.removeFirst()
    }

    fun clear() = synchronized(entries) { entries.clear(); lastCommand = null; pending = null }
    val recent: String get() = synchronized(entries) { entries.takeLast(12).joinToString("\n") }
    val log: String get() = synchronized(entries) { entries.joinToString("\n") }
}
