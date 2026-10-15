package com.daboa.kamba.estoques

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.daboa.kamba.estoques.presentation.auth.AuthPreparationScreen
import com.daboa.kamba.estoques.ui.theme.DaboaKambaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DaboaKambaTheme {
                AuthPreparationScreen()
            }
        }
    }
}
