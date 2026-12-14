package io.github.hotline404x.openaurum

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Immutable and safe to share between the UI and the USB worker (API 26+).
private val timestamp = DateTimeFormatter.ofPattern("HH:mm:ss.SSS", Locale.US)

internal class UsbJournal(started: String) {
    private val entries = ArrayDeque<String>()

    init {
        add(started)
    }

    fun add(message: String) = synchronized(entries) {
        entries.addLast("${LocalTime.now().format(timestamp)} $message")
        if (entries.size > 2048) entries.removeFirst()
    }

    fun clear() = synchronized(entries) { entries.clear() }
    val recent: String get() = synchronized(entries) { entries.takeLast(12).joinToString("\n") }
    val log: String get() = synchronized(entries) { entries.joinToString("\n") }
}
