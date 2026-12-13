package com.fays.slixer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import com.fays.slixer.core.designsystem.SlixerTheme
import com.fays.slixer.feature.shell.SlixerApp

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SlixerTheme { SlixerApp() } }
    }
}
