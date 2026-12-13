package com.fays.slixer

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import com.fays.slixer.domain.auth.AuthRepository
import com.fays.slixer.data.auth.SupabaseAuthRepository
import javax.inject.Singleton
import com.fays.slixer.domain.calls.CallTransport
import com.fays.slixer.data.calls.LiveKitTokenTransport
import com.fays.slixer.data.messaging.MessagingTransport
import com.fays.slixer.data.messaging.SupabaseMessagingTransport
import com.fays.slixer.data.messaging.MessageRemoteDataSource
import com.fays.slixer.data.messaging.SupabaseMessageRemoteDataSource

@HiltAndroidApp
class SlixerApplication : Application()

@Module
@InstallIn(SingletonComponent::class)
object AuthModule {
    @Provides @Singleton fun authRepository(@ApplicationContext context: Context): AuthRepository = SupabaseAuthRepository(context)
    @Provides @Singleton fun messagingTransport(impl: SupabaseMessagingTransport): MessagingTransport = impl
    @Provides @Singleton fun messageRemote(impl: SupabaseMessageRemoteDataSource): MessageRemoteDataSource = impl
    @Provides @Singleton fun callTransport(impl: LiveKitTokenTransport): CallTransport = impl
}
