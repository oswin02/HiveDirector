package de.oswaldpitscheider.hivedirector.core.model

/** Human-readable hive number, e.g. `V-2026-014`. Part of the QR code, so it must not contain `|`. */
@JvmInline
value class HiveNumber(val value: String) {
    init {
        require(isValid(value)) { "Invalid hive number: '$value'" }
    }

    companion object {
        const val MAX_LENGTH = 32

        /** QR-41: a number is entered with at most this many characters, so it fits on the label. */
        const val ENTERED_MAX_LENGTH = 20
        const val FORBIDDEN_CHAR = '|'

        /** True for an already trimmed value with 1 to [MAX_LENGTH] characters and without [FORBIDDEN_CHAR]. */
        fun isValid(value: String): Boolean =
            value.length in 1..MAX_LENGTH && value == value.trim() && FORBIDDEN_CHAR !in value
    }
}
