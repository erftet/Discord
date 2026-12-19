package com.example

import android.app.Application
import android.content.Context
import com.example.data.BtuthRepository
import com.example.ui.BtuthViewModel
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `repository and view model start without Firebase config`() {
    val app = ApplicationProvider.getApplicationContext<Application>()

    val repository = BtuthRepository(app)

    assertTrue("Repository must fail open locally when Firebase is not configured",
      !repository.isConfigured)
    assertTrue("No remote user should be present without Firebase",
      repository.currentUser() == null)
    assertTrue("ViewModel must start in local-only mode",
      BtuthViewModel(app).uiState.value.isAuthenticated == false)
  }

  @Test
  fun `main activity starts and renders the intro screen`() {
    try {
      val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
      assertNotNull("Main activity should render its startup screen", activity.window.decorView)
    } catch (error: Throwable) {
      error.printStackTrace()
      throw error
    }
  }
}
