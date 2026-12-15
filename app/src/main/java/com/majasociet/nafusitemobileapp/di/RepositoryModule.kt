package com.majasociet.nafusitemobileapp.di

import com.majasociet.nafusitemobileapp.features.auth.data.repository.AuthRepositoryImpl
import com.majasociet.nafusitemobileapp.features.auth.domain.repository.AuthRepository
import com.majasociet.nafusitemobileapp.features.products.data.repository.ProductsRepositoryImpl
import com.majasociet.nafusitemobileapp.features.products.domain.repository.ProductsRepository
import com.majasociet.nafusitemobileapp.features.profile.data.repository.ProfileRepositoryImpl
import com.majasociet.nafusitemobileapp.features.profile.domain.repository.ProfileRepository
import com.majasociet.nafusitemobileapp.features.wishlist.data.repository.WishlistRepositoryImpl
import com.majasociet.nafusitemobileapp.features.wishlist.domain.repository.WishlistRepository
import com.majasociet.nafusitemobileapp.features.addresses.data.repository.AddressRepositoryImpl
import com.majasociet.nafusitemobileapp.features.addresses.domain.repository.AddressRepository
import com.majasociet.nafusitemobileapp.features.orders.data.repository.OrderRepositoryImpl
import com.majasociet.nafusitemobileapp.features.orders.domain.repository.OrderRepository
import com.majasociet.nafusitemobileapp.features.notifications.data.repository.NotificationRepositoryImpl
import com.majasociet.nafusitemobileapp.features.notifications.domain.repository.NotificationRepository
import com.majasociet.nafusitemobileapp.shared.connectivity.ConnectivityRepository
import com.majasociet.nafusitemobileapp.shared.connectivity.FirebaseConnectivityRepository
import com.majasociet.nafusitemobileapp.features.payments.data.repository.PaymentRepositoryImpl
import com.majasociet.nafusitemobileapp.features.payments.domain.repository.PaymentRepository
import dagger.Binds
import dagger.Module
import com.majasociet.nafusitemobileapp.features.cart.data.repository.CartRepositoryImpl
import com.majasociet.nafusitemobileapp.features.cart.domain.repository.CartRepository
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds each domain repository interface to its data-layer implementation. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    /** Binds [FirebaseConnectivityRepository] as the [ConnectivityRepository] implementation. */
    @Binds
    @Singleton
    abstract fun bindConnectivityRepository(impl: FirebaseConnectivityRepository): ConnectivityRepository

    /**
     * Binds [AuthRepositoryImpl] as the [AuthRepository] implementation.
     */
    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    /**
     * Binds [ProductsRepositoryImpl] as the [ProductsRepository] implementation.
     */
    @Binds
    @Singleton
    abstract fun bindProductsRepository(impl: ProductsRepositoryImpl): ProductsRepository

    /**
     * Binds [ProfileRepositoryImpl] as the [ProfileRepository] implementation.
     */
    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository

    /**
     * Binds [WishlistRepositoryImpl] as the [WishlistRepository] implementation.
     */
    @Binds
    @Singleton
    abstract fun bindWishlistRepository(impl: WishlistRepositoryImpl): WishlistRepository

    /**
     * Binds [CartRepositoryImpl] as the [CartRepository] implementation.
     */
    @Binds
    @Singleton
    abstract fun bindCartRepository(impl: CartRepositoryImpl): CartRepository

    /**
     * Binds [AddressRepositoryImpl] as the [AddressRepository] implementation.
     */
    @Binds
    @Singleton
    abstract fun bindAddressRepository(impl: AddressRepositoryImpl): AddressRepository

    /**
     * Binds [OrderRepositoryImpl] as the [OrderRepository] implementation.
     */
    @Binds
    @Singleton
    abstract fun bindOrderRepository(impl: OrderRepositoryImpl): OrderRepository

    /**
     * Binds [NotificationRepositoryImpl] as the [NotificationRepository] implementation.
     */
    @Binds
    @Singleton
    abstract fun bindNotificationRepository(impl: NotificationRepositoryImpl): NotificationRepository


    /**
     * Binds [PaymentRepositoryImpl] as the [PaymentRepository] implementation.
     */
    @Binds
    @Singleton
    abstract fun bindPaymentRepository(impl: PaymentRepositoryImpl): PaymentRepository
}
