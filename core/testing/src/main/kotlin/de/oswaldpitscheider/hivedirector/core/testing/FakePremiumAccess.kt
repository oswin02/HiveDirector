package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.PremiumAccess
import kotlinx.coroutines.flow.MutableStateFlow

/** A gate the test opens and closes. */
class FakePremiumAccess(open: Boolean = true) : PremiumAccess {
    override val open = MutableStateFlow(open)
}
