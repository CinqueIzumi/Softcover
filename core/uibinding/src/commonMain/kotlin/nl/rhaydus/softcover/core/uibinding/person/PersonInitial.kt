package nl.rhaydus.softcover.core.uibinding.person

/**
 * The avatar initial for [name]: its first letter or digit, upper-cased, or empty when it has none.
 * Characters outside the Basic Multilingual Plane (emoji, for one) are never classified, so a name made
 * of them yields an empty string.
 */
fun personInitial(name: String): String = name.trim()
    .firstOrNull { it.isLetterOrDigit() }
    ?.toString()
    ?.uppercase()
    .orEmpty()
