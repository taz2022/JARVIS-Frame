package com.jarvisframe.core.brain.di

import com.jarvisframe.core.brain.JarvisBrain
import com.jarvisframe.core.brain.RailwayJarvisBrain
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BrainProviderModule {

    @Provides
    @Singleton
    fun provideKtorClient(): HttpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            })
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BrainBindingsModule {

    @Binds
    @Singleton
    abstract fun bindJarvisBrain(impl: RailwayJarvisBrain): JarvisBrain
}
