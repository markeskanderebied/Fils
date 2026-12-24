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
 * The list on a phone that is set to Arabic. The CI job switches the emulator's own
 * locale before running only this class, so what is on screen is what an Arabic phone
 * shows: the words from values-ar, and the layout mirrored to right to left. The test
 * checks both, because a translation that does not flip the arrows is half a job.
 */
@RunWith(AndroidJUnit4::class)
class ArabicScreenshotTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device: UiDevice = UiDevice.getInstance(instrumentation)

    @Test
    fun theListReadsArabicAndMirrors() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.startActivity(
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(MainActivity.EXTRA_FIXED_PALETTE, true)
        )

        assertTrue(
            "the Arabic list should show the month total",
            device.wait(Until.hasObject(By.text("المصروف هذا الشهر")), 20_000)
        )

        val back = device.wait(Until.findObject(By.desc("الشهر السابق")), 10_000)
        assertTrue("the month arrows should be in Arabic", back != null)
        assertTrue(
            "the back arrow should sit on the right, was at ${back!!.visibleBounds.centerX()} of ${device.displayWidth}",
            back.visibleBounds.centerX() > device.displayWidth / 2
        )

        val bytes = screenshotBytes()
        saveToGallery("05-arabic.png", bytes)
    }

    private fun screenshotBytes(): ByteArray {
        val scratch = File(instrumentation.targetContext.cacheDir, "arabic.png")
        assertTrue("could not capture the screen", device.takeScreenshot(scratch))
        val bytes = scratch.readBytes()
        scratch.delete()
        assertTrue("the Arabic screenshot should not be empty", bytes.isNotEmpty())
        return bytes
    }

    private fun saveToGallery(name: String, bytes: ByteArray) {
        requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)) {
            "the screenshot was not a picture"
        }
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
}
