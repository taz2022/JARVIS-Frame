package com.jarvisframe.core.data.di

import com.jarvisframe.core.brain.JarvisBrainConfig
import com.jarvisframe.core.data.config.DataStoreBrainConfig
import com.jarvisframe.core.data.repository.MemoryRepository
import com.jarvisframe.core.data.repository.fake.FakeMemoryRepository
import com.jarvisframe.core.security.KeystoreManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataProviderModule {

    @Provides
    @Singleton
    fun provideMemoryRepository(): MemoryRepository = FakeMemoryRepository()

    @Provides
    @Singleton
    fun provideKeystoreManager(): KeystoreManager = KeystoreManager()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindingsModule {

    @Binds
    @Singleton
    abstract fun bindBrainConfig(impl: DataStoreBrainConfig): JarvisBrainConfig
}
