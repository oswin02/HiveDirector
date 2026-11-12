package de.oswaldpitscheider.hivedirector.core.model

import kotlinx.coroutines.flow.Flow

/**
 * The gate in front of the business area (BU-02, [ADR 0071](docs/07-decisions/0071-premium-gate-as-a-port-open-as-a-preview.md)).
 * The business area asks only this; how the answer comes about (a subscription) is nobody else's business. The bees
 * stay usable whatever it says (BU-03).
 */
interface PremiumAccess {
    /** Whether the business area may be used and changed. Records already there stay when it is false. */
    val open: Flow<Boolean>
}
