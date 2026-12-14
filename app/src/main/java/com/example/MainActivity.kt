package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.MentorApp
import com.example.ui.MentorViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MentorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdgeBars(darkTheme = false)

        setContent {
            MentorApp(
                viewModel = viewModel,
                onDarkModeChanged = { isDark ->
                    applyEdgeToEdgeBars(darkTheme = isDark)
                }
            )
        }
    }

    private fun applyEdgeToEdgeBars(darkTheme: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = if (darkTheme) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            }
        )
    }
}
