package com.majasociet.nafusitemobileapp

import com.majasociet.nafusitemobileapp.shared.auth.Session
import com.majasociet.nafusitemobileapp.shared.auth.SessionProvider
import javax.inject.Inject
import android.app.UiModeManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.settings.domain.model.ThemeMode
import com.majasociet.nafusitemobileapp.features.settings.domain.model.toNightMode
import com.majasociet.nafusitemobileapp.features.settings.presentation.viewmodel.SettingsViewModel
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.AuthViewModel
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.ProductsViewModel
import com.majasociet.nafusitemobileapp.features.profile.presentation.viewmodel.ProfileViewModel
import com.majasociet.nafusitemobileapp.navigation.AppNavHost
import com.majasociet.nafusitemobileapp.shared.components.ConnectionBannerHost
import com.majasociet.nafusitemobileapp.shared.connectivity.ConnectionBannerState
import com.majasociet.nafusitemobileapp.shared.connectivity.ConnectionViewModel
import com.majasociet.nafusitemobileapp.shared.connectivity.LocalIsOnline
import com.majasociet.nafusitemobileapp.ui.theme.NafusiteMobileAppTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single activity of the app: installs the splash screen, enables edge-to-edge and hosts the Compose navigation graph. Activity-scoped ViewModels are created here and shared with the screens.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var sessionProvider: SessionProvider

    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the system splash on screen until Firebase says whether someone is signed in
        // and the saved theme has been read, so a dark theme never flashes light first
        installSplashScreen().setKeepOnScreenCondition {
            sessionProvider.session.value == Session.Loading || settingsViewModel.state.value.themeMode == null
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            // Hilt builds each ViewModel and its dependencies; they are scoped to this activity.
            val authViewModel: AuthViewModel = hiltViewModel()
            val profileViewModel: ProfileViewModel = hiltViewModel()
            val productsViewModel: ProductsViewModel = hiltViewModel()

            val navController = rememberNavController()

            val themeMode by settingsViewModel.state.collectAsStateWithLifecycle()
            // Tell Android the chosen mode so the next cold start paints the splash in the right colours
            LaunchedEffect(themeMode.themeMode) { applyNightMode(themeMode.themeMode) }
            val darkTheme = when (themeMode.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            // Status and navigation bar icons must stay readable on the chosen theme
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme },
                )
                onDispose { }
            }

            NafusiteMobileAppTheme(darkTheme = darkTheme) {
                // Paints the whole window, including behind the status and navigation bars, in the theme's
                // background. Screens that pad for the system bars would otherwise show the plain window colour there.
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val connectionViewModel: ConnectionViewModel = hiltViewModel()
                    val banner by connectionViewModel.banner.collectAsStateWithLifecycle()
                    ConnectionBannerHost(state = banner) {
                        // Loading screens read this to say "You're offline" instead of spinning forever
                        CompositionLocalProvider(LocalIsOnline provides (banner != ConnectionBannerState.OFFLINE)) {
                            AppNavHost(
                                authViewModel = authViewModel,
                                profileViewModel = profileViewModel,
                                productsViewModel = productsViewModel,
                                navController = navController
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Saves the theme choice as this app's night mode (Android 12+). The system remembers it, so the splash screen
     * of the next launch uses the dark or light resources to match. On older versions the splash follows the phone.
     */
    private fun applyNightMode(mode: ThemeMode?) {
        if (mode == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        getSystemService(UiModeManager::class.java)?.setApplicationNightMode(mode.toNightMode())
    }
}
