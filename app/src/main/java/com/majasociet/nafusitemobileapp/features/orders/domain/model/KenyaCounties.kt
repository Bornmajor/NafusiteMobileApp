package com.majasociet.nafusitemobileapp.features.orders.domain.model

/** The 47 counties of Kenya, in alphabetical order, for the county dropdown. */
object KenyaCounties {
    val all: List<String> = listOf(
        "Baringo", "Bomet", "Bungoma", "Busia", "Elgeyo-Marakwet", "Embu", "Garissa", "Homa Bay", "Isiolo",
        "Kajiado", "Kakamega", "Kericho", "Kiambu", "Kilifi", "Kirinyaga", "Kisii", "Kisumu", "Kitui", "Kwale",
        "Laikipia", "Lamu", "Machakos", "Makueni", "Mandera", "Marsabit", "Meru", "Migori", "Mombasa", "Murang'a",
        "Nairobi", "Nakuru", "Nandi", "Narok", "Nyamira", "Nyandarua", "Nyeri", "Samburu", "Siaya", "Taita-Taveta",
        "Tana River", "Tharaka-Nithi", "Trans Nzoia", "Turkana", "Uasin Gishu", "Vihiga", "Wajir", "West Pokot",
    )

    /**
     * The database key of a county for the delivery fee table: lower case, letters and digits only, words joined
     * by a dash. "Trans Nzoia" is "trans-nzoia" and "Murang'a" is "murang-a".
     */
    fun key(name: String): String =
        name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

    /** True if [name] is exactly one of the counties. */
    fun contains(name: String): Boolean = name in all

    /** Counties whose name contains [query], ignoring case; all of them when [query] is blank. */
    fun matching(query: String): List<String> =
        if (query.isBlank()) all else all.filter { it.contains(query.trim(), ignoreCase = true) }
}
