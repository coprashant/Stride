package com.stride.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.domain.model.ThemeMode
import com.stride.app.ui.AppViewModel
import com.stride.app.ui.StrideApp
import com.stride.app.ui.theme.StrideTheme
import dagger.hilt.android.AndroidEntryPoint

// AppCompatActivity is used so the in app language switch works on all Android versions
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val appViewModel: AppViewModel by viewModels()
    private var openRecordFromWidget by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A recreated activity must not repeat the widget action
        openRecordFromWidget = savedInstanceState == null &&
            intent.getBooleanExtra(EXTRA_OPEN_RECORD_FROM_WIDGET, false)
        setContent {
            val loaded by appViewModel.settings.collectAsStateWithLifecycle()
            val settings = loaded
            if (settings == null) {
                Box(modifier = Modifier.fillMaxSize())
            } else {
                val systemDark = isSystemInDarkTheme()
                val dark = when (settings.themeMode) {
                    ThemeMode.SYSTEM -> systemDark
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }

                // Status bar and navigation bar icons follow the chosen theme and not only the system one
                DisposableEffect(dark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        ) { dark },
                        navigationBarStyle = SystemBarStyle.auto(
                            AndroidColor.argb(0xE6, 0xFF, 0xFF, 0xFF),
                            AndroidColor.argb(0x80, 0x1B, 0x1B, 0x1B)
                        ) { dark }
                    )
                    onDispose { }
                }

                StrideTheme(settings = settings, darkTheme = dark) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        StrideApp(
                            settings = settings,
                            darkTheme = dark,
                            bsAvailable = appViewModel.bsAvailable,
                            openRecordFromWidget = openRecordFromWidget,
                            onWidgetActionHandled = {
                                openRecordFromWidget = false
                                intent.removeExtra(EXTRA_OPEN_RECORD_FROM_WIDGET)
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openRecordFromWidget = intent.getBooleanExtra(EXTRA_OPEN_RECORD_FROM_WIDGET, false)
    }

    companion object {
        const val EXTRA_OPEN_RECORD_FROM_WIDGET = "com.stride.app.OPEN_RECORD_FROM_WIDGET"
    }
}
