package nl.rhaydus.softcover.orchestration.presentation

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import nl.rhaydus.softcover.core.auth.launcher.OAuthRedirectReceiver
import nl.rhaydus.softcover.core.designsystem.presentation.systembar.transparentSystemBarStyle
import nl.rhaydus.softcover.feature.app_update.domain.usecase.CheckForAppUpdateUseCase
import nl.rhaydus.softcover.orchestration.navigation.parseExternalNavigationRequest
import nl.rhaydus.softcover.orchestration.presentation.viewmodel.MainActivityViewModel
import org.koin.android.ext.android.inject

/**
 * Android entry point. Provides only the Android-specific chrome — splash screen, edge-to-edge
 * system bars, launcher-intent external-navigation handling, and the in-app-update check — then
 * hosts the shared [App] composable. All cross-platform root UI lives in [App].
 */
internal class MainActivity : ComponentActivity() {
    private val viewModel: MainActivityViewModel by inject()
    private val checkForAppUpdateUseCase: CheckForAppUpdateUseCase by inject()
    private val oAuthRedirectReceiver: OAuthRedirectReceiver by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) handleIncomingIntent(intent = intent)

        // The stored theme preference hasn't loaded yet, so the bars follow the system for now;
        // `ApplyPlatformThemeAppearance` re-applies them from inside [App] once it resolves.
        enableEdgeToEdge(
            statusBarStyle = transparentSystemBarStyle(darkTheme = null),
            navigationBarStyle = transparentSystemBarStyle(darkTheme = null),
        )

        installSplashScreen().setKeepOnScreenCondition {
            viewModel.state.value.isLoading
        }

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        setIntent(intent)

        handleIncomingIntent(intent = intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val uri = intent?.data?.toString() ?: return

        if (oAuthRedirectReceiver.onRedirect(url = uri)) {
            intent.data = null

            return
        }

        val request = parseExternalNavigationRequest(uri = uri) ?: return

        viewModel.onExternalNavigationRequest(request = request)

        intent.data = null
    }

    override fun onResume() {
        super.onResume()

        oAuthRedirectReceiver.onAppResumed()

        lifecycleScope.launch {
            checkForAppUpdateUseCase()
        }
    }
}
