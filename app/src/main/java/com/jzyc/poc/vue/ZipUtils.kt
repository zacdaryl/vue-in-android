package com.jzyc.poc.vue

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

object ZipUtils {
    fun unzipFromAssets(context: Context, zipFileName: String, targetDir: File) {
        val inputStream = context.assets.open(zipFileName)
        val zipInputStream = ZipInputStream(inputStream)
        var zipEntry: ZipEntry? = zipInputStream.nextEntry

        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }

        while (zipEntry != null) {
            val file = File(targetDir, zipEntry.name)
            if (zipEntry.isDirectory) {
                file.mkdirs()
            } else {
                // Ensure parent directories exist
                file.parentFile?.mkdirs()

                val fileOutputStream = FileOutputStream(file)
                val buffer = ByteArray(1024)
                var count: Int
                while (zipInputStream.read(buffer).also { count = it } != -1) {
                    fileOutputStream.write(buffer, 0, count)
                }
                fileOutputStream.close()
            }
            zipInputStream.closeEntry()
            zipEntry = zipInputStream.nextEntry
        }
        zipInputStream.close()
    }
}
