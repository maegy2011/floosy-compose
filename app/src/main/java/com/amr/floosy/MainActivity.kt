package com.amr.floosy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.amr.floosy.presentation.navigation.FloosyNavHost
import com.amr.floosy.presentation.theme.FloosyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FloosyTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    FloosyNavHost()
                }
            }
        }
    }
}
