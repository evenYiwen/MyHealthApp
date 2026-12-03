package com.example.myhealthapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myhealthapp.ui.navigation.HealthAppNavHost
import com.example.myhealthapp.ui.theme.MyHealthAppTheme
import com.example.myhealthapp.ui.viewmodel.HealthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        val app = application as HealthApplication

        setContent {
            MyHealthAppTheme {
                val healthViewModel: HealthViewModel = viewModel(
                    factory = HealthViewModel.provideFactory(app.repository)
                )
                HealthAppNavHost(viewModel = healthViewModel)
            }
        }
    }
}
