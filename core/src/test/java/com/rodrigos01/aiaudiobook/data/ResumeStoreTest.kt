package com.rodrigos01.aiaudiobook.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeStoreTest {
    @Test
    fun barelyStartedPositionIsNotResumable() {
        assertFalse(ResumeStore.shouldResume(positionMs = 2_000, durationMs = 600_000))
    }

    @Test
    fun midChapterPositionIsResumable() {
        assertTrue(ResumeStore.shouldResume(positionMs = 120_000, durationMs = 600_000))
    }

    @Test
    fun nearEndPositionIsNotResumable() {
        assertFalse(ResumeStore.shouldResume(positionMs = 595_000, durationMs = 600_000))
    }

    @Test
    fun unknownDurationStillResumesPastMinimum() {
        assertTrue(ResumeStore.shouldResume(positionMs = 30_000, durationMs = 0))
    }
}
