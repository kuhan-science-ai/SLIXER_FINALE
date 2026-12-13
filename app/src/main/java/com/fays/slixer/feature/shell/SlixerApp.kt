package com.fays.slixer.feature.shell

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.hilt.navigation.compose.hiltViewModel
import com.fays.slixer.feature.authentication.AuthViewModel
import com.fays.slixer.feature.authentication.AuthScreen
import com.fays.slixer.feature.home.HomeScreen

@Composable
fun SlixerApp() {
    val nav = rememberNavController()
    Surface(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
        NavHost(navController = nav, startDestination = "auth") {
            composable("auth") { AuthScreen(onContinue = { nav.navigate("home") { popUpTo("auth") { inclusive = true } } }, viewModel = hiltViewModel<AuthViewModel>()) }
            composable("home") { HomeScreen(onSignOut = { nav.navigate("auth") { popUpTo("home") { inclusive = true } } }) }
        }
    }
}
