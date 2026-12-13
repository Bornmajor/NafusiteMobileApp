package com.majasociet.nafusitemobileapp.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.majasociet.nafusitemobileapp.shared.auth.Session
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.majasociet.nafusitemobileapp.features.addresses.presentation.navigation.addressesGraph
import com.majasociet.nafusitemobileapp.features.auth.presentation.navigation.registrationGraph
import com.majasociet.nafusitemobileapp.features.orders.presentation.navigation.ordersGraph
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.AuthViewModel
import com.majasociet.nafusitemobileapp.features.products.presentation.navigation.productsGraph
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.ProductsViewModel
import com.majasociet.nafusitemobileapp.features.profile.presentation.navigation.profileGraph
import com.majasociet.nafusitemobileapp.features.profile.presentation.viewmodel.ProfileViewModel
import com.majasociet.nafusitemobileapp.features.search.presentation.screen.SearchScreen


/**
 * This is the main navigation host for the app.
 * @param navController The navigation controller to use passed from the main activity.
 */
@Composable
fun AppNavHost(
    authViewModel: AuthViewModel,
    profileViewModel: ProfileViewModel,
    navController: NavHostController,
    productsViewModel: ProductsViewModel
) {
    val session = authViewModel.state.collectAsStateWithLifecycle().value.session

    // Wait for Firebase to say who is signed in, so the right graph is the first one built. The system splash
    // screen stays on until then (see MainActivity).
    if (session == Session.Loading) return

    NavHost(
        navController = navController,
        startDestination = if (session is Session.SignedIn) MainBottomTabGraph else RegistrationGraph
    ) {

        //Registration navigation graph
        registrationGraph(
            navController = navController,
            authViewModel = authViewModel
        )

        //Profile
        profileGraph(
            profileViewModel = profileViewModel,
            authViewModel = authViewModel,
            navController = navController,
        )

        // Delivery addresses
        addressesGraph(navController = navController)

        // Checkout and order detail
        ordersGraph(navController = navController)

        // Search screen
        composable<Screen.SearchScreen> {
            SearchScreen(
                navigateBack = {
                    navController.popBackStack()
                },
                navigateToProduct = { product ->
                    navController.navigate(Screen.ProductDetailScreen(product.id))
                }
            )
        }

        //Products
        productsGraph(
            navController = navController
        )


        //Bottom tab
        mainBottomTabGraph(
            navController = navController,
            authViewModel = authViewModel,
            productsViewModel = productsViewModel
        )


        //Other navigation graphs

    }
}
