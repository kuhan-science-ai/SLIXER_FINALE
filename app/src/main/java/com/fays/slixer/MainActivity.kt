package com.fays.slixer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.fays.slixer.data.auth.SupabaseAuthRepository
import com.fays.slixer.core.designsystem.SlixerTheme
import com.fays.slixer.feature.shell.SlixerApp

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var authRepository: SupabaseAuthRepository
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleAuthIntent(intent)
        setContent { SlixerTheme { SlixerApp() } }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthIntent(intent)
    }

    private fun handleAuthIntent(intent: android.content.Intent?) {
        val fragment = intent?.data?.encodedFragment ?: return
        val parts = fragment.split('&').mapNotNull { part -> part.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to android.net.Uri.decode(it[1]) } }.toMap()
        val access = parts["access_token"] ?: return
        val refresh = parts["refresh_token"] ?: return
        val expiry = parts["expires_in"]?.toLongOrNull() ?: 3600L
        authRepository.acceptDeepLink(access, refresh, expiry)
    }
}
