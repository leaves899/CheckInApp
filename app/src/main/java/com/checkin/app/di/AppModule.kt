package com.checkin.app.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * 应用依赖注入模块
 * MarkdownParser 已通过 @Inject constructor 自动注入，无需手动 @Provides
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule
