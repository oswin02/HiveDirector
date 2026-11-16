package de.oswaldpitscheider.hivedirector.feature.hives.contact

import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ContactInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.util.UUID

/** The fields of a contact as typed (AC-01). */
data class ContactForm(val name: String = "", val phone: String = "", val notes: String = "") {
    fun toInput() = ContactInput(name, phone, notes)

    /** AC-01: the problems of the form by field, without saving anything. */
    fun errors(): Map<ContactField, ValidationError> = when (val result = toInput().toEntity(RecordMeta.FORM_CHECK)) {
        is Validated.Valid -> emptyMap()
        is Validated.Invalid -> result.errors.toFieldErrors()
    }

    /** AC-04: another live contact with the same digits, or null. */
    fun duplicateIn(contacts: List<Contact>, except: UUID?): Contact? = Contact.withSamePhone(contacts, phone, except)
}

/** AC-04: warns once about a number another live contact has; the same number again is taken anyway. */
data class DuplicateWarning(
    /** The name of the other contact while the warning shows. */
    val duplicateOf: String? = null,
    /** The number the beekeeper was already warned about. */
    val warnedFor: String? = null,
) {
    /** The warning shows only while the number is the one warned about. */
    fun afterEdit(phone: String) = if (phone == warnedFor) this else copy(duplicateOf = null)

    /** A new warning when the number of [form] belongs to another contact and was not warned about yet; null to save. */
    fun check(form: ContactForm, contacts: List<Contact>, except: UUID?): DuplicateWarning? {
        if (form.phone == warnedFor) return null
        val duplicate = form.duplicateIn(contacts, except) ?: return null
        return DuplicateWarning(duplicateOf = duplicate.name, warnedFor = form.phone)
    }
}

/** Fields of the contact form that can show an error. */
enum class ContactField { NAME, PHONE }

/** AC-09: the name and number of the entry chosen in the phone's contacts. */
data class PhoneContact(val name: String?, val phone: String?)

internal fun ContactForm.withPhoneContact(picked: PhoneContact) = copy(name = picked.name ?: name, phone = picked.phone ?: phone)

internal fun Set<ValidationError>.toFieldErrors(): Map<ContactField, ValidationError> = mapNotNull { error ->
    when (error) {
        ValidationError.NAME_MISSING, ValidationError.NAME_TOO_LONG -> ContactField.NAME to error
        ValidationError.PHONE_MISSING, ValidationError.PHONE_INVALID -> ContactField.PHONE to error
        else -> null
    }
}.toMap()

internal fun Contact.toForm() = ContactForm(name, phone, notes.orEmpty())

/** AC-02: a contact matches by name and notes ignoring case, and by number ignoring spaces and signs. */
internal fun Contact.matches(query: String): Boolean {
    val text = query.trim().lowercase()
    if (text.isEmpty()) return true
    // A query of digits, spaces and signs is a number.
    if (Contact.isNumberLike(text)) return Contact.digits(text) in Contact.digits(phone)
    return text in name.lowercase() || text in notes.orEmpty().lowercase()
}
