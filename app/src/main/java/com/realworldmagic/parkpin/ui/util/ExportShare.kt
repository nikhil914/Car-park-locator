package com.realworldmagic.parkpin.ui.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.realworldmagic.parkpin.domain.ParkingSpot
import com.realworldmagic.parkpin.domain.SpotExport
import java.io.File

enum class ExportFormat(val extension: String, val mime: String) {
    CSV("csv", "text/csv"),
    GPX("gpx", "application/gpx+xml"),
}

/**
 * Writes the history to app cache (`cache/exports/`, shared through the FileProvider) and opens
 * the share sheet. Nothing is uploaded by ParkPin; the user picks where the file goes.
 */
fun shareHistoryExport(context: Context, spots: List<ParkingSpot>, format: ExportFormat) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    // Only keep the latest export of each format around.
    val file = File(dir, "parkpin-history.${format.extension}")
    val body = when (format) {
        ExportFormat.CSV -> SpotExport.toCsv(spots)
        ExportFormat.GPX -> SpotExport.toGpx(spots)
    }
    file.writeText(body, Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = format.mime
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "ParkPin parking history")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Export parking history"))
}

fun appVersionName(context: Context): String = try {
    @Suppress("DEPRECATION")
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
} catch (e: Exception) {
    "?"
}
