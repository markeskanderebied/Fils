package com.markeskanderebied.fils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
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
 * current month in light mode, the add dialog, the empty state of the month before, and
 * the same month in dark mode. Gradle uninstalls the app once the tests finish, so
 * anything in app storage is gone by the time the job can look, and app storage is
 * closed to adb on modern Android anyway. The gallery is the one place a screenshot
 * survives both. The assertions are about the app rendering, so a blank screen, a
 * missing dialog or a dark theme that is not actually dark fails the job instead of
 * quietly producing a misleading artifact.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device: UiDevice = UiDevice.getInstance(instrumentation)

    @Test
    fun captureTheAppInLightAndDark() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        context.startActivity(
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(MainActivity.EXTRA_FIXED_PALETTE, true)
        )

        assertTrue(
            "the list should show the month total",
            device.wait(Until.hasObject(By.text("Spent this month")), 15_000)
        )
        val light = capture("01-month.png")
        assertTrue("the light screen should be light", brightness(light) > 0.6f)

        // The per-category chart sits in the summary card, just below the fold on the
        // first picture, so scroll it into view and take one of its own.
        device.swipe(
            device.displayWidth / 2,
            device.displayHeight * 3 / 4,
            device.displayWidth / 2,
            device.displayHeight / 2,
            12
        )
        Thread.sleep(600)
        capture("07-chart.png")
        device.swipe(
            device.displayWidth / 2,
            device.displayHeight / 2,
            device.displayWidth / 2,
            device.displayHeight * 3 / 4,
            12
        )
        Thread.sleep(400)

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
        click("Prev", "Previous month", 1, 12)
        assertTrue(
            "an empty month should say so",
            device.wait(Until.hasObject(By.textContains("Nothing in")), 10_000)
        )
        capture("03-empty-month.png")

        // Back to the current month, so the dark picture is the same screen as the first.
        click("Next", "Next month", 11, 12)

        // The settings screen, opened by the gear in the top bar.
        val gear = device.wait(Until.findObject(By.desc("Settings")), 5_000)
        assertTrue("the settings button should be in the top bar", gear != null)
        gear!!.click()
        assertTrue(
            "the settings screen should show the currency",
            device.wait(Until.hasObject(By.text("Currency")), 10_000)
        )
        capture("06-settings.png")
        val backToTheList = device.wait(Until.findObject(By.text("Back")), 5_000)
        assertTrue("the settings screen should offer a way back", backToTheList != null)
        backToTheList!!.click()
        assertTrue(
            "the list should come back",
            device.wait(Until.hasObject(By.text("Spent this month")), 10_000)
        )

        device.executeShellCommand("cmd uimode night yes")
        try {
            val dark = captureUntilDark("04-dark.png")
            assertTrue("the dark screen should be dark", brightness(dark) < 0.35f)
            assertTrue(
                "the dark month should still show the total",
                device.hasObject(By.text("Spent this month"))
            )
        } finally {
            device.executeShellCommand("cmd uimode night no")
        }

    }

    /** Taps a button by its description or its text, or by the given twelfth if both hide. */
    private fun click(text: String, description: String, twelfthFromLeft: Int, twelfths: Int) {
        val button = device.wait(Until.findObject(By.desc(description)), 3_000)
            ?: device.wait(Until.findObject(By.text(text)), 3_000)
        if (button != null) {
            button.click()
        } else {
            device.click(device.displayWidth * twelfthFromLeft / twelfths, device.displayHeight * 29 / 160)
        }
    }

    private fun capture(name: String): ByteArray {
        val bytes = screenshotBytes()
        saveToGallery(name, bytes)
        return bytes
    }

    /**
     * The system redraws the app when the night setting changes, but the first frame
     * after the switch can still be the old one, so this keeps looking until the screen
     * really is dark instead of trusting a single shot.
     */
    private fun captureUntilDark(name: String): ByteArray {
        val deadline = System.currentTimeMillis() + 20_000
        var bytes = screenshotBytes()
        while (brightness(bytes) >= 0.35f && System.currentTimeMillis() < deadline) {
            Thread.sleep(500)
            bytes = screenshotBytes()
        }
        saveToGallery(name, bytes)
        return bytes
    }

    private fun screenshotBytes(): ByteArray {
        val scratch = File(instrumentation.targetContext.cacheDir, "screen.png")
        assertTrue("could not capture the screen", device.takeScreenshot(scratch))
        val bytes = scratch.readBytes()
        scratch.delete()
        assertTrue("the screenshot should not be empty", bytes.isNotEmpty())
        return bytes
    }

    private fun saveToGallery(name: String, bytes: ByteArray) {
        val resolver = instrumentation.targetContext.contentResolver
        val details = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Fils")
        }
        val uri = requireNotNull(
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, details)
        ) { "could not register $name in the gallery" }
        resolver.openOutputStream(uri).use { stream ->
            requireNotNull(stream) { "could not open $name for writing" }.write(bytes)
        }
    }

    /** How bright the empty strip down the left edge of the list is, from 0 to 1. */
    private fun brightness(png: ByteArray): Float {
        val bitmap = requireNotNull(BitmapFactory.decodeByteArray(png, 0, png.size)) {
            "could not read the screenshot back"
        }
        val x0 = 10
        val y0 = bitmap.height / 2
        var total = 0f
        var count = 0
        for (x in x0 until minOf(x0 + 10, bitmap.width)) {
            for (y in y0 until minOf(y0 + 10, bitmap.height)) {
                val pixel = bitmap.getPixel(x, y)
                val red = (pixel shr 16) and 0xFF
                val green = (pixel shr 8) and 0xFF
                val blue = pixel and 0xFF
                total += (0.299f * red + 0.587f * green + 0.114f * blue) / 255f
                count++
            }
        }
        return if (count == 0) 0f else total / count
    }
}
