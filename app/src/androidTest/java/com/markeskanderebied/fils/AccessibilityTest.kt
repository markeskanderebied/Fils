package com.markeskanderebied.fils

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What TalkBack and a thumb both need from the list: controls that say what they do,
 * delete buttons that name the row they delete instead of saying "Delete" eleven times,
 * and touch targets at least 48dp tall. Run on the emulator because these are
 * accessibility nodes, which only exist on a real Android view hierarchy.
 */
@RunWith(AndroidJUnit4::class)
class AccessibilityTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device: UiDevice = UiDevice.getInstance(instrumentation)

    @Test
    fun theListSaysWhatItsControlsDoAndIsBigEnoughToHit() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.startActivity(
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        assertTrue(
            "the list should show the month total",
            device.wait(Until.hasObject(By.text("Spent this month")), 15_000)
        )

        val minTarget = 48 * context.resources.displayMetrics.density

        // Every delete button names its expense, so TalkBack never reads a bare "Delete".
        val delete = device.wait(Until.findObject(By.descStartsWith("Delete ")), 5_000)
        assertTrue("a row's delete button should name its expense", delete != null)
        assertTrue(
            "the delete button should be at least 48dp tall",
            delete!!.visibleBounds.height() >= minTarget
        )

        // The month arrows say which way they go.
        assertTrue(
            "the back arrow should say what it does",
            device.wait(Until.hasObject(By.desc("Previous month")), 5_000)
        )
        assertTrue(
            "the forward arrow should say what it does",
            device.hasObject(By.desc("Next month"))
        )

        for (label in listOf("All", "Add expense")) {
            assertTrue(
                "$label should be on screen",
                device.wait(Until.hasObject(By.text(label)), 5_000)
            )
            // A label can show up twice, once as the control and once as the text inside
            // it, so the tallest node carrying that label is the one to measure.
            val tallest = device.findObjects(By.text(label))
                .maxOfOrNull { it.visibleBounds.height() } ?: 0
            assertTrue(
                "$label should be at least 48dp tall, was $tallest px against $minTarget px",
                tallest >= minTarget
            )
        }
    }
}
