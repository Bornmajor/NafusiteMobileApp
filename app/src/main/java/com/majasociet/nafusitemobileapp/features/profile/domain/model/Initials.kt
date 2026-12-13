package com.majasociet.nafusitemobileapp.features.profile.domain.model

/**
 * The letters shown on an avatar that has no photo: the first letter of the first name, plus the first letter of
 * the second name when there is one. "Amina" gives "A", "Amina Otieno" gives "AO", and "Mary Anne Wanjiru" gives
 * "MA" (the first two names).
 *
 * @param firstName the customer's first name; may itself hold more than one word
 * @param lastName the customer's last name; may be blank
 * @return one or two upper case letters, or an empty string when there is no name at all
 */
fun initialsOf(firstName: String, lastName: String): String =
    "$firstName $lastName"
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { word -> word.firstOrNull { it.isLetterOrDigit() } }
        .joinToString("") { it.uppercase() }
