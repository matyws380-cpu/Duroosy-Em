package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar")
class ExampleRobolectricTest {

  @Test
  fun `read localized app name from context`() {
    val arContext = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("دروسي", arContext.getString(R.string.app_name))

    val enConfig = Configuration(arContext.resources.configuration).apply {
      setLocale(Locale.ENGLISH)
    }
    val enContext = arContext.createConfigurationContext(enConfig)
    assertEquals("Duroosy", enContext.getString(R.string.app_name))
  }
}
