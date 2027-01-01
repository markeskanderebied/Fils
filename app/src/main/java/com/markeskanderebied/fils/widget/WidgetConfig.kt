package com.markeskanderebied.fils.widget

import android.content.Context
import com.markeskanderebied.fils.domain.model.Category

/**
 * What the home-screen widget is set to show: the whole month, which is what it does
 * until told otherwise, or one category. Glance hands a widget its own id only through
 * a manager, so the choice is kept once for the app rather than per placed widget; two
 * widgets on the same home screen therefore show the same thing.
 */
class WidgetConfig(context: Context) {

    private val preferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun category(): Category? =
        preferences.getString(KEY_CATEGORY, null)?.let { stored ->
            Category.entries.firstOrNull { it.name == stored }
        }

    fun setCategory(category: Category?) {
        preferences.edit().apply {
            if (category == null) remove(KEY_CATEGORY) else putString(KEY_CATEGORY, category.name)
        }.apply()
    }

    private companion object {
        const val FILE_NAME = "fils_widget"
        const val KEY_CATEGORY = "widget_category"
    }
}
