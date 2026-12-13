package com.majasociet.nafusitemobileapp.features.legal.presentation.content

/** One headed part of a legal document. */
data class LegalSection(val heading: String, val body: String)

/**
 * A legal document shown in the app.
 *
 * @param title name of the document
 * @param lastUpdated date shown under the title
 * @param sections the parts of the document, in order
 */
data class LegalDocument(val title: String, val lastUpdated: String, val sections: List<LegalSection>)

/**
 * Placeholder legal text. It is sample wording written for development so the screens can be built and
 * tested. It is NOT legal advice and must be replaced with text reviewed by a lawyer before the app is
 * released, in line with Kenya's Data Protection Act.
 */
object LegalContent {

    /** Notice shown above every document so nobody mistakes the sample text for the real thing. */
    const val DRAFT_NOTICE = "Sample text for development. It will be replaced with the official document before launch."

    val terms = LegalDocument(
        title = "Terms of service",
        lastUpdated = "Draft, December 2026",
        sections = listOf(
            LegalSection(
                "1. About these terms",
                "These terms explain how you may use the Nafusite app to browse and buy jewellery. By creating an " +
                    "account or placing an order you agree to them."
            ),
            LegalSection(
                "2. Your account",
                "You must give correct details when you sign up and keep your password private. You are responsible " +
                    "for what happens under your account. Tell us if you think someone else has used it."
            ),
            LegalSection(
                "3. Products and prices",
                "We try to show products, pictures and prices accurately. Prices are in Kenya shillings (KES). If a " +
                    "product is removed or its price changes before you place an order, the order uses what the " +
                    "store shows at that moment."
            ),
            LegalSection(
                "4. Orders and payment",
                "An order is placed when you confirm it in the app. It is confirmed once payment is received and we " +
                    "accept it. You can cancel an order that has not been paid for."
            ),
            LegalSection(
                "5. Delivery",
                "We deliver to the address you choose. Delivery fees depend on the county and are shown before you " +
                    "place the order. Delivery times are estimates and can change."
            ),
            LegalSection(
                "6. Returns and refunds",
                "Our returns and refunds policy will be published here before launch."
            ),
            LegalSection(
                "7. Changes to these terms",
                "We may update these terms. We will tell you in the app when something important changes."
            ),
            LegalSection("8. Contact", "Questions about these terms? Reach us from Help and support.")
        )
    )

    val privacy = LegalDocument(
        title = "Privacy policy",
        lastUpdated = "Draft, December 2026",
        sections = listOf(
            LegalSection(
                "1. What we collect",
                "Your name, email address, date of birth, product preferences, delivery addresses, phone number and " +
                    "profile picture, plus your cart, wishlist and orders."
            ),
            LegalSection(
                "2. Why we collect it",
                "To create your account, show products you may like, deliver your orders, take payment and contact " +
                    "you about an order."
            ),
            LegalSection(
                "3. Where it is kept",
                "Your data is stored with Google Firebase. Profile pictures are stored with Cloudinary. Payments " +
                    "are handled by our payment provider; we do not see or store your card details."
            ),
            LegalSection(
                "4. Who sees it",
                "Only you can read your account, cart, wishlist, addresses and orders. We share your name, phone " +
                    "number and address with delivery only so your order can reach you."
            ),
            LegalSection(
                "5. Your choices",
                "You can edit your profile and delete your saved addresses in the app. To close your account or " +
                    "ask for a copy of your data, contact us from Help and support."
            ),
            LegalSection(
                "6. Keeping it safe",
                "We use secure connections and access rules so that people cannot read each other's data. No " +
                    "system is perfectly secure, so please use a strong password."
            ),
            LegalSection(
                "7. Changes to this policy",
                "We will update this page when our practices change and tell you about important changes in the app."
            )
        )
    )
}
