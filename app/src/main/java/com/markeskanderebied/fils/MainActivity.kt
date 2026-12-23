package com.markeskanderebied.fils

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.LayoutDirection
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
        // The screenshot test can ask for a language, so the README can show the app in
        // Arabic without changing the phone. A real phone picks its own language.
        val languageTag = intent.getStringExtra(EXTRA_LANGUAGE)
        setContent {
            val context = LocalContext.current
            val localized = remember(languageTag) {
                languageTag?.let { tag ->
                    val locale = Locale.forLanguageTag(tag)
                    val configuration = Configuration(context.resources.configuration).apply {
                        setLocale(locale)
                        setLayoutDirection(locale)
                    }
                    context.createConfigurationContext(configuration)
                } ?: context
            }
            val layoutDirection = if (localized.resources.configuration.layoutDirection ==
                android.view.View.LAYOUT_DIRECTION_RTL
            ) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalConfiguration provides localized.resources.configuration,
                LocalResources provides localized.resources,
                LocalLayoutDirection provides layoutDirection
            ) {
                FilsTheme(dynamicColor = !fixedPalette) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        ExpenseListScreen()
                    }
                }
            }
        }
    }

    companion object {
        /** Set to true to keep the app's own colours instead of the wallpaper's. */
        const val EXTRA_FIXED_PALETTE = "com.markeskanderebied.fils.extra.FIXED_PALETTE"

        /** A language tag such as "ar", so a screenshot can be taken in another language. */
        const val EXTRA_LANGUAGE = "com.markeskanderebied.fils.extra.LANGUAGE"
    }
}
