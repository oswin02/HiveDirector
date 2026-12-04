package de.oswaldpitscheider.hivedirector.core.ui.component

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog

/** AC-07, RS-25: the dialer with a number, which the beekeeper calls himself. */
object Dialer {
    fun intent(phone: String): Intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))

    /** Opens the dialer; without an app for it, the log gets a problem without the number. */
    fun dial(context: Context, phone: String, log: ErrorLog?): Boolean = try {
        context.startActivity(intent(phone).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        log?.problem(ErrorArea.CONTACTS, "No app to dial a number")
        false
    }
}
