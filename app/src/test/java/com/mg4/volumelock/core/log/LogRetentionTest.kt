package com.mg4.volumelock.core.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogRetentionTest {

    private val now = 1_700_000_000_000L
    private val day = 24L * 60 * 60 * 1000

    private fun file(name: String, size: Long, ageDays: Long) =
        LogFileInfo(name, size, now - ageDays * day)

    @Test
    fun rotatesWhenFileTooLarge() {
        assertFalse(LogRetention.shouldRotate(1024))
        assertFalse(LogRetention.shouldRotate(LogRetention.MAX_FILE_BYTES))
        assertTrue(LogRetention.shouldRotate(LogRetention.MAX_FILE_BYTES + 1))
    }

    @Test
    fun deletesFilesOlderThanRetention() {
        val files = listOf(
            file("events-old.jsonl", 10, 8),
            file("events-fresh.jsonl", 10, 1),
        )
        assertEquals(listOf("events-old.jsonl"), LogRetention.filesToDelete(files, now))
    }

    @Test
    fun deletesOldestWhenTotalTooLarge() {
        val files = listOf(
            file("a.jsonl", 2L * 1024 * 1024, 1),
            file("b.jsonl", 2L * 1024 * 1024, 2),
            file("c.jsonl", 2L * 1024 * 1024, 3),
        )
        // 6MB 超 5MB，删最旧的 c 后剩 4MB，无需再删
        assertEquals(listOf("c.jsonl"), LogRetention.filesToDelete(files, now))
    }

    @Test
    fun keepsEverythingWhenWithinLimits() {
        val files = listOf(
            file("a.jsonl", 100, 1),
            file("b.jsonl", 100, 2),
        )
        assertEquals(emptyList<String>(), LogRetention.filesToDelete(files, now))
    }

    @Test
    fun emptyListHandled() {
        assertEquals(emptyList<String>(), LogRetention.filesToDelete(emptyList(), now))
    }
}