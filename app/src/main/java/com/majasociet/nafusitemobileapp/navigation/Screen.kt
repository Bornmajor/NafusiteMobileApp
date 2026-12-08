
// File path: com/majasociet/nafusitemobileapp/navigation/Screen.kt
package com.majasociet.nafusitemobileapp.navigation

import androidx.annotation.DrawableRes
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.auth.domain.models.BasicRegistrationInfo
import kotlinx.serialization.Serializable

// Sub-graphs are now represented as simple serializable data structures
/**
 * Route of the graph holding the four bottom tabs.
 */
@Serializable
object MainBottomTabGraph
/**
 * Route of the registration flow graph.
 */
@Serializable
object RegistrationGraph
//@Serializable
//object HomeGraph
/**
 * Route of the profile graph.
 */
@Serializable
object ProfileGraph
/**
 * Route of the graph with categories, category products and product detail.
 */
@Serializable
object ProductsGraph
/**
 * Every screen route in the app. Routes are `@Serializable` so Navigation Compose can pass them type-safely; routes with parameters are data classes.
 *
 * @param label text shown under a bottom tab icon, null for screens that are not tabs
 * @param iconRes icon shown for a bottom tab
 */
@Serializable
sealed class Screen(
    val label:String? = null,
    @DrawableRes val iconRes:Int,
) {
    /**
     * App splash route.
     */
    @Serializable
    object AppSplashScreen
    /**
     * First registration step: the welcome screen.
     */
    @Serializable
    object WelcomeRegistrationScreen
    /**
     * Registration step for name, email and date of birth.
     */
    @Serializable
    object BasicInfoRegistrationScreen
    /**
     * Registration step for choosing product interests.
     *
     * @param registrationInfo details entered in the previous step
     */
    @Serializable
    data class UserPreferenceSelectionScreen(
        val registrationInfo: BasicRegistrationInfo
    )

    /**
     * Final registration step for choosing a password.
     *
     * @param registrationInfo details entered in the first step
     * @param selectedPreferences product interests chosen in the second step
     */
    @Serializable
    data class PasswordSetupScreen(
        val registrationInfo: BasicRegistrationInfo,
        val selectedPreferences: List<String>
    )

    /**
     * Login screen.
     */
    @Serializable
    object LoginScreen
    /**
     * Home tab.
     */
    @Serializable
    object HomeScreen: Screen(
        label = "Home",
        iconRes = R.drawable.baseline_home_24
    )


    //Profile screens
    /**
     * Profile and settings screen.
     */
    @Serializable
    object ProfileMainScreen
    /**
     * Edit-profile screen.
     */
    @Serializable
    object UpdateProfileScreen
    /**
     * Wishlist tab.
     */
    @Serializable
    object WishlistScreen: Screen(
        label = "Wishlist",
        iconRes = R.drawable.baseline_favorite_24
    )
    /**
     * Cart tab.
     */
    @Serializable
    object CartProductsScreen: Screen(
        label = "Cart",
        iconRes = R.drawable.baseline_shopping_cart_24
    )
    /**
     * Orders tab, a placeholder until orders are built.
     */
    @Serializable
    object OrdersScreen: Screen(
        label = "Orders",
        iconRes = R.drawable.baseline_inventory_2_24
    )
    /**
     * Product search screen.
     */
   @Serializable
    object SearchScreen

    /**
     * Screen listing every category.
     */
    @Serializable
    object CategoryScreen

    /**
     * Detail page of one product.
     *
     * @param productId id of the product to show
     */
    @Serializable
    data class ProductDetailScreen(
        val productId: String
    )

    /**
     * Products of one category.
     *
     * @param categoryId id of the category
     * @param categoryTitle title shown in the top bar
     */
    @Serializable
    data class ListProductsByCategoryScreen(
        val categoryId: String,
        val categoryTitle: String
    )


}
