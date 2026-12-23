package com.myfeed.app.recording

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class OutputNamingTest {

    private val fixedClock = Clock.fixed(Instant.parse("2026-05-31T14:30:22Z"), ZoneOffset.UTC)

    @Test
    fun `fileName formats the timestamp as myfeed prefix and mp4 suffix`() {
        assertEquals("myfeed_20260531_143022.mp4", OutputNaming.fileName(fixedClock))
    }

    @Test
    fun `outputFile places the named file inside the given directory`() {
        val dir = File("/data/user/0/com.myfeed.app/files")
        val file = OutputNaming.outputFile(dir, fixedClock)
        assertEquals(File(dir, "myfeed_20260531_143022.mp4"), file)
        assertEquals(dir, file.parentFile)
    }
}
