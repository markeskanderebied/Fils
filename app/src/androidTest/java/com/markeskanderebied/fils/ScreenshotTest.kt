package com.markeskanderebied.fils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.provider.MediaStore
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
 * Walks the app on the emulator and leaves screenshots in the gallery, under
 * Pictures/Fils, where the CI job pulls them out and uploads them as an artifact: the
 * current month, the add dialog, and the empty state of the month before it.
 * Gradle uninstalls the app once the tests finish, so anything in app storage is gone
 * by the time the job can look, and app storage is closed to adb on modern Android
 * anyway. The gallery is the one place a screenshot survives both. The assertions are
 * about the app rendering, so a blank or missing screen fails the job instead of
 * quietly producing an empty artifact.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device: UiDevice = UiDevice.getInstance(instrumentation)

    @Test
    fun captureTheMonthTheDialogAndAnEmptyMonth() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        context.startActivity(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )

        assertTrue(
            "the list should show the month total",
            device.wait(Until.hasObject(By.text("Spent this month")), 15_000)
        )
        capture("01-month.png")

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
        capture("02-add-expense.png")

        // The demo data only fills the current month, so stepping back one month shows
        // the empty state, which is worth a picture of its own.
        device.pressBack()
        val previous = device.wait(Until.findObject(By.text("Prev")), 5_000)
        if (previous != null) {
            previous.click()
        } else {
            device.click(device.displayWidth / 12, device.displayHeight * 29 / 160)
        }

        assertTrue(
            "an empty month should say so",
            device.wait(Until.hasObject(By.textContains("Nothing in")), 10_000)
        )
        capture("03-empty-month.png")
    }

    private fun capture(name: String) {
        val resolver = instrumentation.targetContext.contentResolver
        val details = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Fils")
        }
        val uri = requireNotNull(
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, details)
        ) { "could not register $name in the gallery" }

        // UiAutomator writes to a file, so shoot into the app's cache first and then
        // copy the bytes into the gallery entry.
        val scratch = File(instrumentation.targetContext.cacheDir, name)
        assertTrue("could not capture $name", device.takeScreenshot(scratch))
        assertTrue("$name should not be empty", scratch.length() > 0L)

        resolver.openOutputStream(uri).use { stream ->
            scratch.inputStream().use { it.copyTo(requireNotNull(stream)) }
        }
        scratch.delete()
    }
}
