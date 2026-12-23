package com.aistudio.skripsiku.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.aistudio.skripsiku.admin.ui.AdminApp
import com.aistudio.skripsiku.admin.ui.AdminViewModel
import com.aistudio.skripsiku.admin.ui.theme.SkripsiKuAdminTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkripsiKuAdminTheme {
                AdminApp(viewModel = viewModel)
            }
        }
    }
}
