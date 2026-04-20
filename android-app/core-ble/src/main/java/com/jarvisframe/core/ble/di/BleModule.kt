package com.jarvisframe.core.ble.di

import com.jarvisframe.core.ble.BleClient
import com.jarvisframe.core.ble.mock.MockBleClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Phase 1: bind the mock. Phase 3 will add a real GATT-backed implementation
 * and either replace this module or guard it behind a build variant /
 * DataStore flag so developers can A/B real vs mock.
 */
@Module
@InstallIn(SingletonComponent::class)
object BleModule {

    @Provides
    @Singleton
    fun provideBleClient(): BleClient = MockBleClient()
}
