package com.markeskanderebied.fils

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.markeskanderebied.fils.domain.model.ThemeMode
import com.markeskanderebied.fils.ui.expenses.ExpenseListScreen
import com.markeskanderebied.fils.ui.settings.SettingsScreen
import com.markeskanderebied.fils.ui.settings.SettingsViewModel
import com.markeskanderebied.fils.work.RecurringWork
import com.markeskanderebied.fils.ui.theme.FilsTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A monthly repeat lands whether or not the app is open; this only asks for it.
        RecurringWork.schedule(this)
        enableEdgeToEdge()
        // The screenshot test asks for the app's own palette, so the README shows the
        // design rather than whatever wallpaper the emulator happens to ship with.
        val fixedPalette = intent.getBooleanExtra(EXTRA_FIXED_PALETTE, false)
        setContent {
            val settings by settingsViewModel.state.collectAsStateWithLifecycle()
            var showSettings by rememberSaveable { mutableStateOf(false) }
            // The user's choice wins over the phone's setting; SYSTEM hands it back.
            val darkTheme = when (settings.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            FilsTheme(darkTheme = darkTheme, dynamicColor = !fixedPalette) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    if (showSettings) {
                        SettingsScreen(onBack = { showSettings = false })
                    } else {
                        ExpenseListScreen(onOpenSettings = { showSettings = true })
                    }
                }
            }
        }
    }

    companion object {
        /** Set to true to keep the app's own colours instead of the wallpaper's. */
        const val EXTRA_FIXED_PALETTE = "com.markeskanderebied.fils.extra.FIXED_PALETTE"
    }
}
