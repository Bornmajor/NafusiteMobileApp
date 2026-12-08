package com.majasociet.nafusitemobileapp.features.products.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.majasociet.nafusitemobileapp.features.products.presentation.CategoryScreen
import com.majasociet.nafusitemobileapp.features.products.presentation.ListProductsByCategoryScreen
import com.majasociet.nafusitemobileapp.features.products.presentation.ProductDetailScreen
import com.majasociet.nafusitemobileapp.navigation.ProductsGraph
import com.majasociet.nafusitemobileapp.navigation.Screen

fun NavGraphBuilder.productsGraph(
    navController: NavHostController
) {

    navigation<ProductsGraph>(
        startDestination = Screen.CategoryScreen
    ){
        composable<Screen.CategoryScreen> {
            CategoryScreen(
                navigateBack = { navController.popBackStack() },
                navigateToCategory = { category ->
                    navController.navigate(
                        Screen.ListProductsByCategoryScreen(
                            categoryId = category.id,
                            categoryTitle = category.title
                        )
                    )
                }
            )
        }
        composable<Screen.ListProductsByCategoryScreen> {
            ListProductsByCategoryScreen(
                navigateBack = { navController.popBackStack() },
                navigateToProduct = { product ->
                    navController.navigate(Screen.ProductDetailScreen(product.id))
                }
            )
        }
        composable<Screen.ProductDetailScreen> {
            ProductDetailScreen(
                navigateBack = { navController.popBackStack() },
                navigateToCart = {
                    navController.navigate(Screen.CartProductsScreen) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}
