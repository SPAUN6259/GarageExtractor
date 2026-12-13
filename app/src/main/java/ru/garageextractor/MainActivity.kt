package ru.garageextractor

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile
import rikka.shizuku.Shizuku
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val requestRead = 100
    private val pickFile = 200
    private val pickFolder = 201
    private val shizukuRequestCode = 300
    private val sourcePath = "/storage/emulated/0/Android/data/com.hutchgames.cccg/files/Garage.dat"

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == shizukuRequestCode) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                copyWithShizuku()
            } else {
                status.text = "Доступ Shizuku не выдан. Можно попробовать выбрать папку вручную."
            }
        }
    }

    private val userServiceConnection = object : android.content.ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: android.os.IBinder?) {
            try {
                val remote = IFileAccessService.Stub.asInterface(service)
                val result = remote.copyGarageFile()
                if (result.startsWith("OK:")) {
                    val parts = result.split(":", limit = 3)
                    status.text = "Готово!\nСохранено: ${parts.getOrNull(1) ?: "Загрузки/Garage.dat"}\nРазмер: ${parts.getOrNull(2) ?: "неизвестен"} байт"
                    Toast.makeText(this@MainActivity, "Garage.dat сохранён", Toast.LENGTH_LONG).show()
                } else {
                    status.text = result
                }
            } catch (e: Exception) {
                status.text = "Ошибка Shizuku: ${e.localizedMessage ?: e.javaClass.simpleName}"
            } finally {
                try { Shizuku.unbindUserService(userServiceArgs, this, true) } catch (_: Exception) {}
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            status.text = "Соединение с Shizuku прервано."
        }
    }

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(packageName, GarageFileUserService::class.java.name)
        ).daemon(false).processNameSuffix("garage").debuggable(false).version(1)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        buildUi()
        attemptAutomaticCopy()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        super.onDestroy()
    }

    private fun buildUi() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 36, 28, 28)
        }
        val title = TextView(this).apply {
            text = "Garage Extractor"
            textSize = 26f
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Извлечение файла Garage.dat"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 24)
        }
        status = TextView(this).apply {
            text = "Проверка файла…"
            textSize = 15f
            setPadding(0, 12, 0, 24)
        }
        val autoButton = Button(this).apply {
            text = "Автоматически найти файл"
            setOnClickListener { attemptAutomaticCopy() }
        }
        val folderButton = Button(this).apply {
            text = "Выбрать папку с Garage.dat"
            setOnClickListener { openFolderPicker() }
        }
        val fileButton = Button(this).apply {
            text = "Выбрать Garage.dat как файл"
            setOnClickListener { openDocumentPicker() }
        }
        val shizukuButton = Button(this).apply {
            text = "Скопировать через Shizuku"
            setOnClickListener { requestShizukuAndCopy() }
        }
        val help = TextView(this).apply {
            text = "1) Выбор папки: укажите Android/data/com.hutchgames.cccg/files, если Android разрешит её выбрать.\n\n2) Shizuku: сначала установите и запустите Shizuku, затем выдайте Garage Extractor разрешение. На Android 11+ Shizuku обычно запускается через беспроводную отладку. ADB-доступ зависит от версии Android и прошивки; функция не гарантирует доступ на каждом устройстве. Исходный файл не изменяется."
            textSize = 13f
            setPadding(0, 22, 0, 0)
        }

        layout.addView(title, matchWrap())
        layout.addView(subtitle, matchWrap())
        layout.addView(status, matchWrap())
        layout.addView(autoButton, matchWrap())
        layout.addView(folderButton, matchWrap())
        layout.addView(fileButton, matchWrap())
        layout.addView(shizukuButton, matchWrap())
        layout.addView(help, matchWrap())
        setContentView(layout)
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun attemptAutomaticCopy() {
        if (Build.VERSION.SDK_INT <= 29) {
            val needed = mutableListOf<String>()
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            if (Build.VERSION.SDK_INT <= 28 &&
                checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
            ) {
                needed.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
            if (needed.isNotEmpty()) {
                requestPermissions(needed.toTypedArray(), requestRead)
                return
            }
        }

        val source = File(sourcePath)
        if (!source.exists() || !source.isFile) {
            status.text = "Обычный доступ не сработал. Попробуйте выбрать папку вручную или использовать Shizuku."
            return
        }

        try {
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloads.exists() && !downloads.mkdirs()) {
                status.text = "Не удалось создать папку Загрузки."
                return
            }
            val destination = File(downloads, "Garage.dat")
            source.copyTo(destination, overwrite = true)
            showSuccess(destination)
        } catch (e: Exception) {
            status.text = "Не удалось скопировать файл: ${e.localizedMessage ?: e.javaClass.simpleName}"
        }
    }

    private fun openFolderPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        startActivityForResult(intent, pickFolder)
    }

    private fun openDocumentPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, pickFile)
    }

    @Deprecated("Deprecated API retained for Android 8–16 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        val uri = data.data!!

        when (requestCode) {
            pickFolder -> copyFromChosenFolder(uri, data.flags)
            pickFile -> copyFromChosenFile(uri)
        }
    }

    private fun copyFromChosenFolder(uri: Uri, flags: Int) {
        try {
            val takeFlags = flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            contentResolver.takePersistableUriPermission(uri, takeFlags)
            val folder = DocumentFile.fromTreeUri(this, uri)
                ?: throw IllegalStateException("Не удалось открыть выбранную папку.")
            val source = folder.findFile("Garage.dat")
                ?: throw IllegalStateException("В выбранной папке нет Garage.dat. Выберите папку files игры.")
            if (!source.isFile) throw IllegalStateException("Garage.dat не является файлом.")
            contentResolver.openInputStream(source.uri)?.use { input ->
                val out = File(getDownloadsDir(), "Garage.dat")
                FileOutputStream(out).use { output -> input.copyTo(output) }
                showSuccess(out)
            } ?: throw IllegalStateException("Не удалось прочитать Garage.dat.")
        } catch (e: Exception) {
            status.text = "Не удалось прочитать выбранную папку: ${e.localizedMessage ?: e.javaClass.simpleName}\nЕсли Android не даёт выбрать Android/data, используйте Shizuku."
        }
    }

    private fun copyFromChosenFile(uri: Uri) {
        try {
            val name = queryDisplayName(uri) ?: "Garage.dat"
            contentResolver.openInputStream(uri)?.use { input ->
                val out = File(getDownloadsDir(), "Garage.dat")
                FileOutputStream(out).use { output -> input.copyTo(output) }
                showSuccess(out, if (name.equals("Garage.dat", true)) null else "Выбран файл: $name")
            } ?: run { status.text = "Не удалось открыть выбранный файл." }
        } catch (e: Exception) {
            status.text = "Ошибка копирования: ${e.localizedMessage ?: e.javaClass.simpleName}"
        }
    }

    private fun requestShizukuAndCopy() {
        if (Shizuku.isPreV11()) {
            status.text = "Эта версия Shizuku не поддерживается. Обновите Shizuku."
            return
        }
        if (!Shizuku.pingBinder()) {
            status.text = "Shizuku не запущен. Запустите Shizuku и повторите попытку."
            return
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            copyWithShizuku()
        } else {
            status.text = "Ожидание разрешения Shizuku…"
            Shizuku.requestPermission(shizukuRequestCode)
        }
    }

    private fun copyWithShizuku() {
        try {
            status.text = "Копирование через Shizuku…"
            Shizuku.bindUserService(userServiceArgs, userServiceConnection)
        } catch (e: Exception) {
            status.text = "Не удалось подключиться к Shizuku: ${e.localizedMessage ?: e.javaClass.simpleName}"
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0)
        }
        return null
    }

    private fun getDownloadsDir(): File {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun showSuccess(file: File, extra: String? = null) {
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(file.lastModified()))
        status.text = "Готово!\n${extra?.let { "$it\n" } ?: ""}Сохранено: ${file.absolutePath}\nРазмер: ${file.length()} байт\nИзменён: $date"
        Toast.makeText(this, "Garage.dat сохранён в Загрузки", Toast.LENGTH_LONG).show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestRead) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                attemptAutomaticCopy()
            } else {
                status.text = "Не выдано разрешение на чтение файлов."
            }
        }
    }
}
