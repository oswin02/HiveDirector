package de.oswaldpitscheider.hivedirector.feature.hives.contact

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone

/**
 * AC-09: one entry of the phone's contacts through the system's picker, which grants access to the chosen entry only;
 * the app asks for no permission to read contacts. AC-07: the dialer with a number, which the beekeeper calls himself.
 */
internal object PhoneContacts {
    fun pickIntent(): Intent = Intent(Intent.ACTION_PICK).setDataAndType(Phone.CONTENT_URI, Phone.CONTENT_TYPE)

    /** Without an app that offers the picker, "From phone contacts" is hidden. */
    fun canPick(context: Context): Boolean = pickIntent().resolveActivity(context.packageManager) != null

    /** The name and number of the chosen entry, or null when it cannot be read. */
    fun read(resolver: ContentResolver, uri: Uri): PhoneContact? =
        resolver.query(uri, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return null
            PhoneContact(name = cursor.getString(0), phone = cursor.getString(1))
        }

    /** Like [read]; a refused entry gives null and reaches the error log without its content (ER-02, AC-14). */
    fun readPicked(resolver: ContentResolver, uri: Uri, log: ErrorLog?): PhoneContact? = try {
        read(resolver, uri)
    } catch (e: RuntimeException) {
        log?.problem(ErrorArea.CONTACTS, "A phone contact could not be read (${e.javaClass.simpleName})")
        null
    }

    fun dialIntent(phone: String): Intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))

    /** AC-07: opens the dialer; without one, the log gets a problem without the number. */
    fun dial(context: Context, phone: String, log: ErrorLog?): Boolean = try {
        context.startActivity(dialIntent(phone).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        log?.problem(ErrorArea.CONTACTS, "No app to dial a number")
        false
    }
}
