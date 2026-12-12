package com.majasociet.nafusitemobileapp

import com.majasociet.nafusitemobileapp.shared.auth.Session
import com.majasociet.nafusitemobileapp.shared.auth.SessionProvider
import javax.inject.Inject
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.AuthViewModel
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.ProductsViewModel
import com.majasociet.nafusitemobileapp.features.profile.presentation.viewmodel.ProfileViewModel
import com.majasociet.nafusitemobileapp.navigation.AppNavHost
import com.majasociet.nafusitemobileapp.ui.theme.NafusiteMobileAppTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single activity of the app: installs the splash screen, enables edge-to-edge and hosts the Compose navigation graph. Activity-scoped ViewModels are created here and shared with the screens.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var sessionProvider: SessionProvider

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the system splash on screen until Firebase says whether someone is signed in
        installSplashScreen().setKeepOnScreenCondition { sessionProvider.session.value == Session.Loading }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            // Hilt builds each ViewModel and its dependencies; they are scoped to this activity.
            val authViewModel: AuthViewModel = hiltViewModel()
            val profileViewModel: ProfileViewModel = hiltViewModel()
            val productsViewModel: ProductsViewModel = hiltViewModel()

            val navController = rememberNavController()

            NafusiteMobileAppTheme {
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
