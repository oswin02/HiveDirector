package de.oswaldpitscheider.hivedirector.core.model.validation

/** Trims [text]; an empty result becomes null (IN-07). */
fun normalizeText(text: String?): String? = text?.trim()?.takeIf { it.isNotEmpty() }
