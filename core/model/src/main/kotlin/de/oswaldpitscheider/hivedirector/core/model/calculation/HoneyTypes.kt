package de.oswaldpitscheider.hivedirector.core.model.calculation

/** The honey types the beekeeper has written so far (HV-23): free text, offered again in the forms. */
object HoneyTypes {
    /** The types of removals and batches, each once whatever its case (the first spelling stays), in natural order. */
    fun used(removalTypes: List<String?>, batchTypes: List<String?>): List<String> =
        (removalTypes + batchTypes)
            .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
            .distinctBy { it.lowercase() }
            .sortedWith(NaturalOrder)
}
