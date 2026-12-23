package com.markeskanderebied.fils

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import java.util.Locale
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

    /**
     * The screenshot test can ask for a language, so the README can show the app in
     * Arabic without changing the phone. The activity's own resources are what Compose
     * reads, so the switch happens here, before anything is drawn; a real phone picks
     * its own language and never sets this extra.
     */
    override fun attachBaseContext(newBase: Context) {
        val tag = intent?.getStringExtra(EXTRA_LANGUAGE)
        val base = if (tag == null) {
            newBase
        } else {
            val locale = Locale.forLanguageTag(tag)
            val configuration = Configuration(newBase.resources.configuration).apply {
                setLocale(locale)
                setLayoutDirection(locale)
            }
            newBase.createConfigurationContext(configuration)
        }
        super.attachBaseContext(base)
    }

    companion object {
        /** Set to true to keep the app's own colours instead of the wallpaper's. */
        const val EXTRA_FIXED_PALETTE = "com.markeskanderebied.fils.extra.FIXED_PALETTE"

        /** A language tag such as "ar", so a screenshot can be taken in another language. */
        const val EXTRA_LANGUAGE = "com.markeskanderebied.fils.extra.LANGUAGE"
    }
}
