package com.example.weatherai.di

import com.example.weatherai.ai.ChatProvider
import com.example.weatherai.ai.gemini.GeminiChatProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class AiModule {
    @Binds
    abstract fun bindChatProvider(impl: GeminiChatProvider): ChatProvider
}
