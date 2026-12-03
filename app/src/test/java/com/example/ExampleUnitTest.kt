package com.example

import com.example.audio.AudioQuality
import com.example.audio.formatArabicMinutesSeconds
import com.example.audio.formatBytesArabicFriendly
import com.example.audio.formatTimeMmSs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `audio quality size estimation and formatting`() {
        val highBytes = AudioQuality.HIGH.estimateBytes(30)
        val mediumBytes = AudioQuality.MEDIUM.estimateBytes(30)
        val standardBytes = AudioQuality.STANDARD.estimateBytes(30)

        assertTrue(highBytes > mediumBytes)
        assertTrue(mediumBytes > standardBytes)
        assertEquals("1.1 MB", formatBytesArabicFriendly(highBytes))
        assertEquals("703 KB", formatBytesArabicFriendly(mediumBytes))
        assertEquals("468 KB", formatBytesArabicFriendly(standardBytes))
        assertEquals("00:30", formatTimeMmSs(30))
        assertEquals("0 دقيقة و 30 ثانية", formatArabicMinutesSeconds(30))
    }
}
