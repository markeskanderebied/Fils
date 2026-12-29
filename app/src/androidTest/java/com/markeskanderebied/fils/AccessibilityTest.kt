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
        // A row can sit half under the bottom edge of the screen, and a clipped node
        // reports only the part you can see, so scroll the list before measuring it.
        device.swipe(
            device.displayWidth / 2,
            device.displayHeight * 3 / 4,
            device.displayWidth / 2,
            device.displayHeight / 2,
            10
        )
        Thread.sleep(600)
        val rowButton = device.wait(Until.findObject(By.descStartsWith("Delete ")), 5_000)
        assertTrue("a row's delete button should still name its expense", rowButton != null)
        assertTrue(
            "the delete button should be at least 48dp tall, was ${rowButton!!.visibleBounds.height()} px",
            rowButton.visibleBounds.height() >= minTarget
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

        // The chip names what it does for TalkBack, and that node is the chip itself,
        // where the label inside it would only measure the height of its letters.
        val chip = device.wait(Until.findObject(By.desc("Show all categories")), 5_000)
        assertTrue("the all-categories chip should be on screen", chip != null)
        assertTrue(
            "the category chips should be at least 48dp tall, were ${chip!!.visibleBounds.height()} px",
            chip.visibleBounds.height() >= minTarget
        )


    }
}
