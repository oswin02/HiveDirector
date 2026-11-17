package de.oswaldpitscheider.hivedirector.feature.money

import androidx.core.content.FileProvider

/** Shares the ZIP of the bookings from the cache (MO-09); its own class so it never clashes with another provider. */
class MoneyFileProvider : FileProvider()
