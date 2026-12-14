package io.github.hotline404x.openaurum

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.concurrent.thread

class UsbJournalTest {
    @Test fun startupRecordsFirstEventBeforeUsbActivity() {
        val journal = UsbJournal("Iniciado")
        assertTrue(journal.log.matches(Regex("""\d{2}:\d{2}:\d{2}\.\d{3} Iniciado""")))
        assertEquals(journal.log, journal.recent)
        journal.clear()
        assertEquals("", journal.log)
        assertEquals("", journal.recent)
    }

    @Test fun workerKeepsBoundedHistoryAndRecentWindow() {
        val journal = UsbJournal("Started")
        thread { repeat(2050) { journal.add("event $it") } }.join()
        assertEquals(2048, journal.log.lines().size)
        assertTrue(journal.log.lines().first().endsWith(" event 2"))
        assertEquals(journal.log.lines().takeLast(12), journal.recent.lines())
        assertTrue(journal.recent.endsWith(" event 2049"))
    }
}
