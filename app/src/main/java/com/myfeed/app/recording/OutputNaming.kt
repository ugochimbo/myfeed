package com.myfeed.app.recording

import java.io.File
import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Resolves the output file for a recording: `myfeed_<timestamp>.mp4` in a given directory.
 * Pure — takes a [Clock] so the timestamp is deterministic and unit-testable.
 */
object OutputNaming {
    private val FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

    fun fileName(clock: Clock): String {
        val timestamp = LocalDateTime.ofInstant(clock.instant(), clock.zone)
        return "myfeed_${timestamp.format(FORMATTER)}.mp4"
    }

    fun outputFile(directory: File, clock: Clock): File = File(directory, fileName(clock))
}
