package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta

/** Raw form values of a [Contact] (AC-01). */
data class ContactInput(val name: String = "", val phone: String = "", val notes: String? = null) {
    fun toEntity(meta: RecordMeta): Validated<Contact> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@ContactInput.name)?.length ?: 0) <= Contact.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        val phone = required(normalizeText(phone), ValidationError.PHONE_MISSING)
        check(normalizeText(this@ContactInput.phone)?.let(Contact::isValidPhone) ?: true, ValidationError.PHONE_INVALID)
        thenBuild { Contact(meta = meta, name = name.value, phone = phone.value, notes = normalizeText(notes)) }
    }
}
