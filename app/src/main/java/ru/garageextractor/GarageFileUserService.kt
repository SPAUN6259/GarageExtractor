package ru.garageextractor

import android.content.Intent
import android.os.IBinder
import android.os.Environment
import rikka.shizuku.Shizuku
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Shizuku UserService. Copies only the selected game save file to Downloads.
 * It does not modify the source file.
 */
class GarageFileUserService : Shizuku.UserService() {
    private val binder = object : IFileAccessService.Stub() {
        override fun copyGarageFile(): String {
            return try {
                val source = File("/storage/emulated/0/Android/data/com.hutchgames.cccg/files/Garage.dat")
                if (!source.exists() || !source.isFile) {
                    return "Файл не найден или недоступен для текущего Shizuku-сеанса."
                }

                val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloads.exists() && !downloads.mkdirs()) {
                    return "Не удалось открыть папку Загрузки."
                }

                val destination = File(downloads, "Garage.dat")
                FileInputStream(source).use { input ->
                    FileOutputStream(destination).use { output -> input.copyTo(output) }
                }
                "OK:${destination.absolutePath}:${destination.length()}"
            } catch (e: Exception) {
                "Ошибка копирования: ${e.localizedMessage ?: e.javaClass.simpleName}"
            }
        }
    }

    override fun onBind(intent: Intent): IBinder = binder
}
