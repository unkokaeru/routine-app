package com.routine.daily

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.routine.daily.data.repository.SettingsRepository
import com.routine.daily.service.RoutineNotificationService
import com.routine.daily.ui.navigation.AppNavigation
import com.routine.daily.ui.theme.RoutineAppTheme
import com.routine.daily.ui.theme.ThemeMode
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) maybeStartNotificationService()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermission()

        val themeFlow = settingsRepository.themeMode.stateIn(
            scope = lifecycleScope,
            started = SharingStarted.Eagerly,
            initialValue = ThemeMode.SYSTEM,
        )

        setContent {
            val themeMode by themeFlow.collectAsStateWithLifecycle()
            RoutineAppTheme(themeMode = themeMode) {
                AppNavigation()
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(this, permission) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                maybeStartNotificationService()
            } else {
                notificationPermissionLauncher.launch(permission)
            }
        } else {
            maybeStartNotificationService()
        }
    }

    private fun maybeStartNotificationService() {
        lifecycleScope.launch {
            if (settingsRepository.notificationsEnabled.first()) {
                RoutineNotificationService.start(this@MainActivity)
            }
        }
    }
}
