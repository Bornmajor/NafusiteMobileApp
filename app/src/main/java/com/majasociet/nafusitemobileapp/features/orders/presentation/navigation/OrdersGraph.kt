package com.majasociet.nafusitemobileapp.features.orders.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.majasociet.nafusitemobileapp.features.orders.presentation.screen.CheckoutReviewScreen
import com.majasociet.nafusitemobileapp.features.orders.presentation.screen.DeliveryLocationScreen
import com.majasociet.nafusitemobileapp.features.orders.presentation.screen.OrderDetailScreen
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.CheckoutViewModel
import com.majasociet.nafusitemobileapp.features.addresses.presentation.navigation.NEW_ADDRESS_ID
import com.majasociet.nafusitemobileapp.navigation.CheckoutGraph
import com.majasociet.nafusitemobileapp.navigation.Screen

/**
 * Adds checkout (delivery location, then review) and order detail to the nav graph. The Orders tab itself is part
 * of the bottom tab graph.
 *
 * @param navController controller used for navigation
 */
fun NavGraphBuilder.ordersGraph(navController: NavHostController) {
    navigation<CheckoutGraph>(startDestination = Screen.DeliveryLocationScreen) {
        composable<Screen.DeliveryLocationScreen> { stepEntry ->
            val viewModel = rememberCheckoutViewModel(navController, stepEntry)

            // The add-address form leaves the id of the address it saved here; select it and clear the result
            val newAddressId = stepEntry.savedStateHandle.getStateFlow<String?>(NEW_ADDRESS_ID, null)
            val saved = newAddressId.collectAsStateWithLifecycle().value
            LaunchedEffect(saved) {
                if (saved != null) {
                    viewModel.onAddressSelected(saved)
                    stepEntry.savedStateHandle[NEW_ADDRESS_ID] = null
                }
            }

            DeliveryLocationScreen(
                viewModel = viewModel,
                navigateBack = { navController.popBackStack() },
                navigateToSearch = { navController.navigate(Screen.SearchScreen) },
                navigateToAddAddress = { navController.navigate(Screen.AddressFormScreen()) },
                navigateToEditAddress = { id -> navController.navigate(Screen.AddressFormScreen(id)) },
                navigateNext = { navController.navigate(Screen.CheckoutReviewScreen) },
            )
        }
        composable<Screen.CheckoutReviewScreen> { stepEntry ->
            CheckoutReviewScreen(
                viewModel = rememberCheckoutViewModel(navController, stepEntry),
                navigateBack = { navController.popBackStack() },
                navigateToSearch = { navController.navigate(Screen.SearchScreen) },
                navigateToOrder = { orderId ->
                    navController.navigate(Screen.OrderDetailScreen(orderId)) {
                        popUpTo<CheckoutGraph> { inclusive = true }
                    }
                },
            )
        }
    }
    composable<Screen.OrderDetailScreen> {
        OrderDetailScreen(
            navigateBack = { navController.popBackStack() },
            navigateToSearch = { navController.navigate(Screen.SearchScreen) },
        )
    }
}

/**
 * The one checkout ViewModel shared by both steps. It belongs to the checkout graph, not to a single step, so
 * going back to change the location keeps the cart, the chosen address and the order id of this attempt.
 *
 * @param navController controller that owns the graph
 * @param stepEntry the back stack entry of the step being shown
 */
@Composable
private fun rememberCheckoutViewModel(
    navController: NavHostController,
    stepEntry: NavBackStackEntry,
): CheckoutViewModel {
    val graphEntry = remember(stepEntry) { navController.getBackStackEntry<CheckoutGraph>() }
    return hiltViewModel(graphEntry)
}
