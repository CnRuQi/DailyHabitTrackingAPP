package com.example.dailyhabittrackingapp.ui.habit

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

fun createCameraImageUri(context: Context): Uri {
    val directory = File(context.filesDir, "Pictures").apply { mkdirs() }
    val file = File.createTempFile("habit_", ".jpg", directory)
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
}
