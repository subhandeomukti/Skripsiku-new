package com.aistudio.skripsiku.admin

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.aistudio.skripsiku.admin.data.configureAppCheck
import com.aistudio.skripsiku.admin.ui.AdminApp
import com.aistudio.skripsiku.admin.ui.AdminViewModel
import com.aistudio.skripsiku.admin.ui.theme.SkripsiKuAdminTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.aistudio.skripsiku.admin.ui.theme.AdminThemeController.init(this)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            SkripsiKuAdminTheme {
                AdminApp(viewModel = viewModel)
            }
        }
    }
}
