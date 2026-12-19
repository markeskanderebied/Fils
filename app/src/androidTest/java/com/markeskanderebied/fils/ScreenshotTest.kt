package com.markeskanderebied.fils

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Walks the app on the emulator and leaves screenshots in the app's own files
 * directory, where the CI job pulls them out with `run-as` and uploads them as an
 * artifact. Shared storage is off limits to adb on modern Android (scoped storage),
 * and the app's private directory is the one place the pull can reach. The
 * assertions are about the app rendering, so a blank or missing screen fails the job
 * instead of quietly producing an empty artifact.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device: UiDevice = UiDevice.getInstance(instrumentation)

    @Test
    fun captureTheMonthAndTheAddDialog() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val outputDir = File(context.filesDir, "screenshots")
        outputDir.mkdirs()

        context.startActivity(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )

        assertTrue(
            "the list should show the month total",
            device.wait(Until.hasObject(By.text("Spent this month")), 15_000)
        )
        capture(File(outputDir, "01-month.png"))

        val addButton = device.wait(Until.findObject(By.text("Add expense")), 5_000)
            ?: device.wait(Until.findObject(By.textContains("Add")), 5_000)
        if (addButton != null) {
            addButton.click()
        } else {
            // Compose does not always expose the button text to the accessibility tree,
            // so fall back to the corner the floating button lives in.
            device.click(device.displayWidth * 4 / 5, device.displayHeight * 9 / 10)
        }

        assertTrue(
            "the add dialog should open",
            device.wait(Until.hasObject(By.text("New expense")), 10_000)
        )
        capture(File(outputDir, "02-add-expense.png"))
    }

    private fun capture(file: File) {
        assertTrue("could not capture ${file.name}", device.takeScreenshot(file))
        assertTrue("${file.name} should not be empty", file.length() > 0L)
    }
}
