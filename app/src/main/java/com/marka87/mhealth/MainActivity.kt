package com.marka87.mhealth

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marka87.mhealth.ui.*
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class HealthApp : Application()

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val model by viewModels<AppViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val rationale = intent.action in setOf(
            "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE",
            "android.intent.action.VIEW_PERMISSION_USAGE"
        )
        setContent {
            val state = model.state.collectAsStateWithLifecycle().value
            HealthTheme(state.settings.theme) {
                if (rationale) Privacy(::finish)
                else Home(state, model)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        model.checkAccess()
    }
}
