package com.focusai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.focusai.ui.FocusApp
import com.focusai.ui.FocusViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: FocusViewModel by viewModels {
        val app = application as FocusApplication
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FocusViewModel(
                    app.tasks,
                    app.usage,
                    app.preferences,
                    applicationContext
                ) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FocusApp(viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAccessAndUsage()
    }
}
