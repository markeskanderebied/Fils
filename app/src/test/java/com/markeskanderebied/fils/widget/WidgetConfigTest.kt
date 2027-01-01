package com.markeskanderebied.fils.widget

import android.app.Application
import com.markeskanderebied.fils.domain.model.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Each placed widget keeps its own choice, and a new one starts on the whole month. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class WidgetConfigTest {

    private val config = WidgetConfig(RuntimeEnvironment.getApplication())

    @Test
    fun `a widget that was never set up watches the whole month`() {
        assertNull(config.category())
    }

    @Test
    fun `a chosen category comes back`() {
        config.setCategory(Category.FOOD)

        assertEquals(Category.FOOD, config.category())
    }

    @Test
    fun `choosing the whole month again clears the category`() {
        config.setCategory(Category.BILLS)
        config.setCategory(null)

        assertNull(config.category())
    }
}
