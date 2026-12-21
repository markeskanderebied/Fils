package com.markeskanderebied.fils

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.markeskanderebied.fils.ui.expenses.ExpenseListScreen
import com.markeskanderebied.fils.ui.theme.FilsTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The screenshot test asks for the app's own palette, so the README shows the
        // design rather than whatever wallpaper the emulator happens to ship with.
        val fixedPalette = intent.getBooleanExtra(EXTRA_FIXED_PALETTE, false)
        setContent {
            FilsTheme(dynamicColor = !fixedPalette) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ExpenseListScreen()
                }
            }
        }
    }

    companion object {
        /** Set to true to keep the app's own colours instead of the wallpaper's. */
        const val EXTRA_FIXED_PALETTE = "com.markeskanderebied.fils.extra.FIXED_PALETTE"
    }
}
