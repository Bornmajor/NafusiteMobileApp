package com.majasociet.nafusitemobileapp.features.orders.domain.model

/**
 * Suggested towns and neighbourhoods per county for the area field. These are only suggestions: the customer
 * can type anything, and counties without an entry have no suggestions. Add more here as deliveries grow.
 */
object AreaSuggestions {
    private val byCounty: Map<String, List<String>> = mapOf(
        "Nairobi" to listOf(
            "CBD", "Westlands", "Kilimani", "Kileleshwa", "Lavington", "Karen", "Langata", "South B", "South C",
            "Embakasi", "Donholm", "Kasarani", "Roysambu", "Ruaka", "Parklands", "Eastleigh", "Ngong Road",
            "Upper Hill", "Runda", "Muthaiga",
        ),
        "Mombasa" to listOf("Nyali", "Bamburi", "Tudor", "Likoni", "Mtwapa", "Old Town", "Changamwe", "Kisauni", "Shanzu"),
        "Kisumu" to listOf("Milimani", "Kondele", "Mamboleo", "Nyalenda", "Dunga", "Kibuye"),
        "Nakuru" to listOf("Nakuru Town", "Naivasha", "Gilgil", "Njoro", "Molo", "Milimani", "Section 58"),
        "Kiambu" to listOf("Thika", "Ruiru", "Juja", "Kikuyu", "Limuru", "Kiambu Town", "Githunguri", "Kahawa Sukari"),
        "Machakos" to listOf("Machakos Town", "Athi River", "Syokimau", "Mlolongo", "Kangundo"),
        "Kajiado" to listOf("Kitengela", "Ongata Rongai", "Ngong", "Kajiado Town", "Kiserian", "Isinya"),
        "Uasin Gishu" to listOf("Eldoret Town", "Langas", "Kapsoya", "Huruma", "Moi's Bridge"),
        "Kilifi" to listOf("Kilifi Town", "Malindi", "Watamu", "Mtwapa", "Mariakani"),
        "Nyeri" to listOf("Nyeri Town", "Karatina", "Othaya", "Mukurweini"),
        "Meru" to listOf("Meru Town", "Maua", "Nkubu", "Timau"),
        "Kakamega" to listOf("Kakamega Town", "Mumias", "Malava", "Butere"),
    )

    /**
     * Suggestions for the area field.
     *
     * @param county the chosen county; blank or unknown gives no suggestions
     * @param query what the customer has typed so far
     * @return up to [limit] areas of that county containing [query], ignoring case, without the exact match
     */
    fun suggest(county: String, query: String, limit: Int = 8): List<String> =
        (byCounty[county] ?: emptyList())
            .filter { it.contains(query.trim(), ignoreCase = true) && !it.equals(query.trim(), ignoreCase = true) }
            .take(limit)
}
