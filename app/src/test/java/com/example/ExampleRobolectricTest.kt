package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioQuality
import com.example.audio.formatArabicMinutesSeconds
import com.example.audio.formatBytesArabicFriendly
import com.example.audio.formatTimeMmSs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name and developer credit from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("قص النغمات", context.getString(R.string.app_name))
    assertEquals("تصميم وتطوير: سامي القادري ٧٧٧٤٨٤١٦٠", context.getString(R.string.developer_credit))
  }

  @Test
  fun `audio quality size estimation and formatting`() {
    val highBytes = AudioQuality.HIGH.estimateBytes(30)
    val standardBytes = AudioQuality.STANDARD.estimateBytes(30)
    assertTrue(highBytes > standardBytes)
    assertEquals("1.1 MB", formatBytesArabicFriendly(highBytes))
    assertEquals("468 KB", formatBytesArabicFriendly(standardBytes))
    assertEquals("00:30", formatTimeMmSs(30))
    assertEquals("0 دقيقة و 30 ثانية", formatArabicMinutesSeconds(30))
  }
}
