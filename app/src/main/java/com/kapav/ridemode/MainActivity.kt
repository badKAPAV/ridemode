package com.kapav.ridemode

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import com.kapav.ridemode.core.navigation.RideApp
import com.kapav.ridemode.core.ui.theme.RideTheme
import com.kapav.ridemode.feature.ride.RideViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val rideViewModel: RideViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val boot = runCatching { android.provider.Settings.Global.getInt(contentResolver,
            android.provider.Settings.Global.BOOT_COUNT, -1) }.getOrDefault(-1)
        val permissionTask = com.kapav.ridemode.feature.permissions.permissionTaskKey(taskId, boot)
        setContent {
            val dark = isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            RideTheme { RideApp(rideViewModel, permissionTask) }
        }
    }

    override fun onResume() {
        super.onResume()
        rideViewModel.refreshMusic()
    }
}
