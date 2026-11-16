package de.oswaldpitscheider.hivedirector.core.model.calculation

/** MO-04: the net and the VAT of a gross amount. The app knows no tax regime; it only splits an amount at a rate the beekeeper gave. */
data class VatAmounts(val netCents: Int, val vatCents: Int) {
    companion object {
        /** Net = gross / (1 + rate), rounded half up to the cent; VAT = gross − net, so both add up to the gross. */
        fun of(grossCents: Int, vatPermille: Int): VatAmounts {
            val divisor = 1000L + vatPermille
            val net = ((grossCents * 1000L * 2) + divisor) / (2 * divisor)
            return VatAmounts(netCents = net.toInt(), vatCents = grossCents - net.toInt())
        }
    }
}
