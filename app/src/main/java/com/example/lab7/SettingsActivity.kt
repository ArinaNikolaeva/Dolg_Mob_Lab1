package com.example.lab7

import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.io.FileWriter
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomnavigation.BottomNavigationView

class SettingsActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: SongAdapter
    private var songList = mutableListOf<Song>()
    private lateinit var songEntityList: MutableList<SongEntity>

    val db = AppDatabase.getDatabase(this)
    val songDao = db.songDao()

    private fun saveChangesAndReturn() {
        val intent = Intent()
        intent.putExtra("updated_songs", ArrayList(songList))  //обновленный список песен
        setResult(RESULT_OK, intent)
        finish()  // Закрываем активность
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("SettingsActivity", "SettingsActivity opened")
        setContentView(R.layout.activity_settings)
        // Настройка нижней навигации
        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    // Закрыть настройки, вернуться на главную
                    finish()
                    true
                }
                R.id.nav_artists -> {
                    // Открыть артистов
                    val intent = Intent(this, ArtistActivity::class.java)
                    startActivity(intent)
                    true
                }
                else -> false
            }
        }
        recyclerView = findViewById(R.id.recyclerViewSongs)
        recyclerView.layoutManager = LinearLayoutManager(this)


        // Получаем songList из Intent
        val receivedList = intent?.getSerializableExtra("songList") as? ArrayList<Song>
        if (receivedList != null) {
            songList = receivedList.toMutableList()
        }


        // в случае если список песен пуст отобразить что-то
        if (songList.isEmpty()) {
            Toast.makeText(this, "Список песен пуст", Toast.LENGTH_SHORT).show()
        }

        lifecycleScope.launch(Dispatchers.Main) {
            val songsFromDb = withContext(Dispatchers.IO) {
                songDao.getAllSongs()
            }.toMutableList()

            adapter = SongAdapter(
                songsFromDb,
                isEditEnabled = true,
                onEdit = { song -> editSong(song) },
                onDelete = { position -> deleteSong(position) },
                artistDao = db.artistDao()
            )
            recyclerView.adapter = adapter
        }



        findViewById<Button>(R.id.btnSave).setOnClickListener { showFileTypeDialog(::saveFile) }
        findViewById<Button>(R.id.btnEdit).setOnClickListener {
            showFileTypeDialog(
                ::updateFile,
                false
            )
        }
        findViewById<Button>(R.id.btnLoad).setOnClickListener {
            showFileTypeDialog(
                ::loadFile,
                false
            )
        }
        findViewById<Button>(R.id.btnDelete).setOnClickListener { showFileTypeDialog(::deleteCustomFile) }
    }

    private fun editSong(songEntity: SongEntity) {
        val dialog = EditSongDialog(this, songEntity) { updatedEntity ->
            lifecycleScope.launch {
                // Сохраняем в базу данных
                songDao.update(updatedEntity)

                // Обновляем в адаптере
                val index = adapter.adapterPositionById(updatedEntity.id)
                if (index != -1) {
                    adapter.updateSong(index, updatedEntity)
                }

                Toast.makeText(this@SettingsActivity, "Сохранено", Toast.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }




    private fun showFileTypeDialog(action: (String) -> Unit, includePDF: Boolean = true) {
        val fileTypes = if (includePDF) arrayOf("TXT", "CSV", "PDF") else arrayOf("TXT", "CSV")
        AlertDialog.Builder(this)
            .setTitle("Выберите формат файла")
            .setItems(fileTypes) { _, which -> action(fileTypes[which]) }
            .show()
    }

    private fun saveFile(type: String) {
        val file = File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "songs.$type")
        when (type) {
            "TXT" -> file.writeText(songList.joinToString("\n") {
                "${it.title} - ${it.artist} - ${it.duration} - ${it.genre}"
            })
            "CSV" -> FileWriter(file).use { writer ->
                writer.append("Title,Artist,Duration,Genre\n") // Заголовки столбцов
                songList.forEach { song ->
                    writer.append("${song.title},${song.artist},${song.duration},${song.genre}\n")
                }
            }
            "PDF" -> {
                val pdfWriter = PdfWriter(file)
                val pdfDocument = PdfDocument(pdfWriter)
                val document = Document(pdfDocument)

                songList.forEach { song ->
                    document.add(Paragraph("${song.title} - ${song.artist} - ${song.duration} - ${song.genre}"))
                }

                document.close()
            }
        }
        Toast.makeText(this, "Файл songs.$type сохранён", Toast.LENGTH_SHORT).show()
        showOpenFileDialog(file, if (type == "PDF") "application/pdf" else "text/plain")
    }

    private fun updateFile(type: String) = saveFile(type)

    private fun loadFile(type: String) {
        val file = File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "songs.$type")
        if (!file.exists()) {
            Toast.makeText(this, "Файл не найден", Toast.LENGTH_SHORT).show()
            return
        }
        songList.clear()
        file.forEachLine { line ->
            val parts = if (type == "CSV") line.split(",") else line.split(" - ")
            if (parts.size >= 4) {
                val song = Song(
                    title = parts[0],
                    artist = parts[1],
                    duration = parts[2],
                    genre = parts[3],
                    artistId = 0 // или нужный ID, если знаешь
                )
                songList.add(song)
            }// Создаем обычные объекты Song
        }
        adapter.notifyDataSetChanged()
    }

    private fun deleteCustomFile(type: String) {
        val file = File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "songs.$type")
        if (file.exists() && file.delete()) Toast.makeText(this, "Файл удалён", Toast.LENGTH_SHORT).show()
        else Toast.makeText(this, "Не удалось удалить файл", Toast.LENGTH_SHORT).show()
    }

    private fun deleteSong(position: Int) {
        // Проверяем, что позиция в допустимом диапазоне
        if (position >= 0 && position < adapter.itemCount) {
            // Получаем песню по позиции
            val songToDelete = adapter.getSongs()[position]

            //подтверждение удаления
            AlertDialog.Builder(this)
                .setTitle("Удалить песню?")
                .setMessage("Вы уверены, что хотите удалить композицию \"${songToDelete.title}\"?")
                .setPositiveButton("Да") { _, _ ->
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) {
                            // Удаляем песню из базы данных
                            songDao.delete(songToDelete)
                        }
                        // Удаляем песню из адаптера
                        adapter.getSongs().removeAt(position) // Убираем песню из списка
                        adapter.notifyItemRemoved(position)   // Обновляем отображение
                        Toast.makeText(this@SettingsActivity, "Композиция удалена", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Отмена", null)
                .show()
            saveChangesAndReturn()
        }
    }




    private fun showOpenFileDialog(file: File, mimeType: String) {
        AlertDialog.Builder(this)
            .setTitle("Открыть файл?")
            .setMessage("Вы хотите открыть этот файл: ${file.name}?")
            .setPositiveButton("Да") { _, _ -> openFile(file, mimeType) }
            .setNegativeButton("Нет", null)
            .show()
    }

    private fun openFile(file: File, mimeType: String) {
        if (file.exists()) {
            val uri = FileProvider.getUriForFile(this, "$packageName.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            startActivity(Intent.createChooser(intent, "Открыть с помощью"))
        } else {
            Toast.makeText(this, "Файл не найден", Toast.LENGTH_SHORT).show()
        }
    }
}
