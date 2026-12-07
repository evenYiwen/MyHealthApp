package com.example.myhealthapp

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myhealthapp.ui.navigation.HealthAppNavHost
import com.example.myhealthapp.ui.theme.MyHealthAppTheme
import com.example.myhealthapp.ui.viewmodel.HealthViewModel

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HealthApplication

        setContent {
            val darkTheme = isSystemInDarkTheme()
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { darkTheme }
                )
                onDispose {}
            }
            MyHealthAppTheme(darkTheme = darkTheme) {
                val healthViewModel: HealthViewModel = viewModel(
                    factory = HealthViewModel.provideFactory(app.repository)
                )
                HealthAppNavHost(viewModel = healthViewModel)
            }
        }
    }
}
