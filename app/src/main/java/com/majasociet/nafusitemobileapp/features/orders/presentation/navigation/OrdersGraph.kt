package com.majasociet.nafusitemobileapp.features.orders.presentation.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.majasociet.nafusitemobileapp.features.orders.presentation.screen.CheckoutScreen
import com.majasociet.nafusitemobileapp.features.orders.presentation.screen.OrderDetailScreen
import com.majasociet.nafusitemobileapp.navigation.Screen

/**
 * Adds checkout and order detail to the nav graph. The Orders tab itself is part of the bottom tab graph.
 *
 * @param navController controller used for navigation
 */
fun NavGraphBuilder.ordersGraph(navController: NavHostController) {
    composable<Screen.CheckoutScreen> {
        CheckoutScreen(
            navigateBack = { navController.popBackStack() },
            navigateToSearch = { navController.navigate(Screen.SearchScreen) },
            navigateToAddAddress = { navController.navigate(Screen.AddressFormScreen()) },
            navigateToOrder = { orderId ->
                navController.navigate(Screen.OrderDetailScreen(orderId)) {
                    popUpTo<Screen.CheckoutScreen> { inclusive = true }
                }
            },
        )
    }
    composable<Screen.OrderDetailScreen> {
        OrderDetailScreen(
            navigateBack = { navController.popBackStack() },
            navigateToSearch = { navController.navigate(Screen.SearchScreen) },
        )
    }
}
