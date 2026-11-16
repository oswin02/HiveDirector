package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** AC-01: the owner of the land under one or more apiaries. Lives in the beekeeping file. */
data class Contact(
    override val meta: RecordMeta,
    val name: String,
    val phone: String,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 60
        const val PHONE_MAX_LENGTH = 30
        const val PHONE_MIN_DIGITS = 3
        private val PHONE_CHARACTERS = Regex("[0-9 +\\-()/]+")

        /** AC-01: digits, spaces and `+ - ( ) /`, at least 3 digits, at most 30 characters. */
        fun isValidPhone(phone: String): Boolean =
            phone.length <= PHONE_MAX_LENGTH && PHONE_CHARACTERS.matches(phone) && digits(phone).length >= PHONE_MIN_DIGITS

        /** Text of digits, spaces and `+ - ( ) /` with at least one digit. */
        fun isNumberLike(text: String): Boolean = PHONE_CHARACTERS.matches(text) && text.any(Char::isDigit)

        /** The digits of a number, without spaces and signs (AC-04). */
        fun digits(phone: String): String = phone.filter(Char::isDigit)

        /** AC-04: a live contact other than [except] whose number has the same digits as [phone]. */
        fun withSamePhone(contacts: List<Contact>, phone: String, except: UUID?): Contact? {
            val wanted = digits(phone).ifEmpty { return null }
            return contacts.firstOrNull { !it.meta.isDeleted && it.meta.id != except && digits(it.phone) == wanted }
        }
    }
}
