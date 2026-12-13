package com.majasociet.nafusitemobileapp.features.support.presentation.content

/** A frequently asked question and its answer. */
data class Faq(val question: String, val answer: String)

/**
 * Placeholder help content. The contact details use example addresses on purpose; replace them with the
 * store's real ones before the app is released.
 */
object SupportContent {
    const val EMAIL = "support@nafusite.example"
    const val PHONE = "+254700000000"
    const val PHONE_DISPLAY = "+254 700 000 000"
    const val HOURS = "Monday to Saturday, 9:00 to 18:00"

    val faqs = listOf(
        Faq(
            "How do I place an order?",
            "Add products to your cart, tap Checkout, confirm your delivery location, then review and place the order."
        ),
        Faq(
            "How is the delivery fee worked out?",
            "It depends on the county you deliver to and is shown on the review step before you place the order. " +
                "Some orders may qualify for free delivery."
        ),
        Faq(
            "How do I pay?",
            "After you place an order you can pay for it from the order screen. Online payment with Google Pay is coming soon."
        ),
        Faq(
            "Can I cancel an order?",
            "Yes, while it is still waiting for payment. Open the order from the Orders tab and tap Cancel order."
        ),
        Faq(
            "Where can I see my order's progress?",
            "Open the Orders tab and tap an order. A timeline shows which step it is on."
        ),
        Faq(
            "Why does my cart say an item is no longer available?",
            "The store has removed that product. Remove it from your cart to continue to checkout."
        ),
        Faq(
            "How do I change my delivery address?",
            "Go to Profile, then Delivery addresses, or tap Edit or Add new location during checkout."
        )
    )
}
