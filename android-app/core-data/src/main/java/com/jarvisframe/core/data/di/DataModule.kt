package com.jarvisframe.core.data.di

import com.jarvisframe.core.data.repository.MemoryRepository
import com.jarvisframe.core.data.repository.fake.FakeMemoryRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Phase 1: bind the in-memory fake so the UI has data without a real DB.
 * Phase 2 replaces this with a RoomMemoryRepository provider. Feature code
 * does not change.
 */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideMemoryRepository(): MemoryRepository = FakeMemoryRepository()
}
