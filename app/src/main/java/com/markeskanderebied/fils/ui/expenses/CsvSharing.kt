package com.markeskanderebied.fils.ui.expenses

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.markeskanderebied.fils.R
import java.io.File

/**
 * Writes the CSV into the cache and hands the share sheet a real file, so the target
 * app (mail, Drive, a spreadsheet) gets an attachment instead of a wall of text.
 */
object CsvSharing {

    fun share(context: Context, fileName: String, content: String) {
        val directory = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(directory, fileName).apply { writeText(content) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val title = context.getString(R.string.share_month)
        context.startActivity(Intent.createChooser(intent, title))
    }
}
