package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.update.AppUpdateChecker
import com.example.update.UpdateCheckResult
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
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Damas Chinas", appName)
  }

  @Test
  fun `parseUpdateManifest detects newer version, up-to-date, and untrusted hosts`() {
    val newerJson = """
      {
        "version": "1.2.0",
        "apkUrl": "https://raw.githubusercontent.com/myuser/myrepo/main/DamasChinas.apk",
        "notas": "Corrección de errores y mejoras online."
      }
    """.trimIndent()
    val available = AppUpdateChecker.parseUpdateManifest(newerJson, currentVersion = "1.1.0")
    assertTrue(available is UpdateCheckResult.UpdateAvailable)
    val info = (available as UpdateCheckResult.UpdateAvailable).info
    assertEquals("1.2.0", info.latestVersion)
    assertEquals("Corrección de errores y mejoras online.", info.releaseNotes)

    val sameJson = newerJson.replace("1.2.0", "1.1.0")
    assertTrue(
      AppUpdateChecker.parseUpdateManifest(sameJson, currentVersion = "1.1.0") is UpdateCheckResult.UpToDate
    )

    val untrustedJson = newerJson.replace("raw.githubusercontent.com", "malicious.example.org")
    assertTrue(
      AppUpdateChecker.parseUpdateManifest(untrustedJson, currentVersion = "1.1.0") is UpdateCheckResult.Error
    )
  }
}
