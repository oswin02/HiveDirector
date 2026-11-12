package de.oswaldpitscheider.hivedirector.core.data.premium

import de.oswaldpitscheider.hivedirector.core.model.PremiumAccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/** BU-02: until the subscription is sold (#99) the business area is open as a preview. Google Play Billing replaces this. */
class OpenPremiumAccess @Inject constructor() : PremiumAccess {
    override val open: Flow<Boolean> = flowOf(true)
}
