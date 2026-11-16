package de.oswaldpitscheider.hivedirector.feature.hives.contact

import android.app.Application
import android.content.ComponentName
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.content.IntentFilter
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.ContactsContract
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

// AC-07: the dialer with the number, without calling; AC-09: one entry of the phone's contacts, without a permission.
@RunWith(AndroidJUnit4::class)
class PhoneContactsTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()

    /** The phone's contacts as far as the picker grants: the one chosen entry. */
    class FakeContacts : ContentProvider() {
        override fun onCreate() = true
        override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor? {
            if (uri.lastPathSegment != "7") return null
            return MatrixCursor(projection).apply {
                addRow(projection!!.map { if (it == ContactsContract.CommonDataKinds.Phone.NUMBER) "+39 0471 123456" else "Anna Huber" })
            }
        }
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0
    }

    @Test
    fun `AC-09 the chosen entry gives its name and phone number`() {
        Robolectric.setupContentProvider(FakeContacts::class.java, ContactsContract.AUTHORITY)

        val picked = PhoneContacts.read(context.contentResolver, Uri.withAppendedPath(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, "7"))

        assertEquals(PhoneContact("Anna Huber", "+39 0471 123456"), picked)
    }

    @Test
    fun `AC-09 an entry that cannot be read gives nothing`() {
        Robolectric.setupContentProvider(FakeContacts::class.java, ContactsContract.AUTHORITY)

        assertNull(PhoneContacts.read(context.contentResolver, Uri.withAppendedPath(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, "8")))
    }

    @Test
    fun `AC-09 the picker shows the phone numbers of the contacts, and is offered only with a contact app`() {
        val pick = PhoneContacts.pickIntent()
        assertEquals(Intent.ACTION_PICK, pick.action)
        assertEquals(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, pick.data)
        assertFalse(PhoneContacts.canPick(context))

        val app = ComponentName("com.example.contacts", "Picker")
        shadowOf(context.packageManager).addActivityIfNotPresent(app)
        shadowOf(context.packageManager).addIntentFilterForActivity(
            app,
            IntentFilter(Intent.ACTION_PICK).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataType(ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE)
            },
        )
        assertTrue(PhoneContacts.canPick(context))
    }

    private val log = FakeErrorLog()

    /** Contacts that refuse to be read, as when the grant of the picker is gone. */
    class RefusingContacts : ContentProvider() {
        override fun onCreate() = true
        override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor? =
            throw SecurityException("Permission denial: content://com.android.contacts/data/phones/7 Anna Huber")
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0
    }

    @Test
    fun `AC-09 AC-14 an entry that is refused gives nothing and reaches the error log without its content`() {
        Robolectric.setupContentProvider(RefusingContacts::class.java, ContactsContract.AUTHORITY)

        assertNull(PhoneContacts.readPicked(context.contentResolver, Uri.withAppendedPath(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, "7"), log))

        assertEquals(listOf(ErrorArea.CONTACTS), log.problems.map { it.first })
        assertFalse(log.problems.single().second.contains("Anna"))
        assertTrue(log.errors.isEmpty())
    }

    @Test
    fun `AC-07 AC-14 without a dialer nothing starts and the log gets a problem without the number`() {
        shadowOf(context).checkActivities(true)

        assertFalse(PhoneContacts.dial(context, "+39 0471 123456", log))

        assertEquals(listOf(ErrorArea.CONTACTS), log.problems.map { it.first })
        assertFalse(log.problems.single().second.contains("0471"))
    }

    @Test
    fun `AC-07 the number opens the dialer filled in, the app does not call`() {
        val dial = PhoneContacts.dialIntent("+39 0471 123456")

        assertEquals(Intent.ACTION_DIAL, dial.action)
        assertEquals("tel", dial.data?.scheme)
        assertEquals("+39 0471 123456", dial.data?.schemeSpecificPart)
    }
}
