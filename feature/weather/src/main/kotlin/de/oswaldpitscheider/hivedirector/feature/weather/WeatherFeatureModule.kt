package de.oswaldpitscheider.hivedirector.feature.weather

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object WeatherFeatureModule {
    @Provides
    fun language(): WeatherLanguage = WeatherLanguage.DEVICE
}
