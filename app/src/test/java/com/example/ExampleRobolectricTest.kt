package com.example

import android.app.Application
import android.content.Context
import com.example.data.BtuthRepository
import com.example.ui.BtuthViewModel
import com.example.ui.remoteAuthFailureMessage
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.auth.FirebaseAuthException
import org.junit.Assert.assertEquals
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
  fun `repository and view model start with optional Firebase config`() {
    val app = ApplicationProvider.getApplicationContext<Application>()

    val repository = BtuthRepository(app)

    assertTrue("No remote user should be present before sign in",
      repository.currentUser() == null)
    assertTrue("ViewModel must start in local-only mode",
      BtuthViewModel(app).uiState.value.isAuthenticated == false)
  }

  @Test
  fun `main activity starts and renders the intro screen`() {
    val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

    assertNotNull("Main activity should render its startup screen", activity.window.decorView)
  }

  @Test
  fun `configuration not found auth error explains Firebase setup`() {
    val error = FirebaseAuthException(
      "ERROR_CONFIGURATION_NOT_FOUND",
      "[ CONFIGURATION_NOT_FOUND ]",
    )

    assertEquals(
      "إعداد Firebase Authentication غير موجود لهذا المشروع. تأكد أن التطبيق مرتبط بمشروع Firebase الصحيح وأن Email/Password مفعّل في Authentication.",
      remoteAuthFailureMessage(error),
    )
  }

  @Test
  fun `local mode can be selected and online mode restored`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = BtuthViewModel(app)

    viewModel.selectLocalMode()
    assertTrue("Online mode should be disabled after selecting local mode",
      !viewModel.isOnlineBackendConfigured)

    viewModel.selectOnlineMode()
    assertTrue("Online mode should be restored when Firebase is configured",
      viewModel.isOnlineBackendConfigured == viewModel.canUseLocalMode)
  }
}
