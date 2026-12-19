package com.example

import android.content.Context
import com.example.data.BtuthRepository
import com.example.ui.BtuthViewModel
import android.app.Application
import androidx.test.core.app.ApplicationProvider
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
}
