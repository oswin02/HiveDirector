package de.oswaldpitscheider.hivedirector.core.data.premium

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OpenPremiumAccessTest {
    @Test
    fun `BU-02 until the subscription is sold the gate is open`() = runTest {
        assertTrue(OpenPremiumAccess().open.first())
    }
}
