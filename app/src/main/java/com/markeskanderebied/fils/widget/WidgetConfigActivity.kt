package com.markeskanderebied.fils.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.markeskanderebied.fils.R
import com.markeskanderebied.fils.core.labelRes
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.ui.theme.FilsTheme

/**
 * The screen Android shows while a widget is being placed: which month total to watch,
 * or one category. Cancelling leaves the widget as it was, which for a new widget means
 * the whole month.
 */
class WidgetConfigActivity : ComponentActivity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val config = WidgetConfig(this)
        setContent {
            FilsTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WidgetConfigScreen(
                        initial = config.category(),
                        onSave = { category ->
                            config.setCategory(category)
                            setResult(
                                Activity.RESULT_OK,
                                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            )
                            finish()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetConfigScreen(initial: Category?, onSave: (Category?) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(initial?.name) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.widget_config_title),
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = stringResource(R.string.widget_config_body),
            style = MaterialTheme.typography.bodyMedium
        )
        WidgetChoice(
            label = stringResource(R.string.widget_config_whole_month),
            selected = selected == null,
            onSelect = { selected = null }
        )
        Category.entries.forEach { category ->
            WidgetChoice(
                label = stringResource(category.labelRes()),
                selected = selected == category.name,
                onSelect = { selected = category.name }
            )
        }
        Button(
            onClick = {
                onSave(selected?.let { name -> Category.entries.first { it.name == name } })
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.action_save))
        }
    }
}

@Composable
private fun WidgetChoice(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
