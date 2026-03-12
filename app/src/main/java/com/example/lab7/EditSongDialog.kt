package com.example.lab7

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.widget.*
import kotlinx.coroutines.*

class EditSongDialog(
    context: Context,
    private val songEntity: SongEntity?,
    private val onSongUpdated: (SongEntity) -> Unit
) : Dialog(context) {

    private val db by lazy { AppDatabase.getDatabase(context) }
    private val artistDao by lazy { db.artistDao() }

    // Значения по умолчанию: 2 минуты 0 секунд
    private var selectedMinutes = 2
    private var selectedSeconds = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_edit_song)

        val editTextTitle = findViewById<EditText>(R.id.editTextTitle)
        val buttonSelectTime = findViewById<Button>(R.id.buttonSelectTime)
        val textViewTime = findViewById<TextView>(R.id.textViewTime)
        val radioGroupGenre = findViewById<RadioGroup>(R.id.radioGroupGenre)
        val spinnerArtists = findViewById<Spinner>(R.id.spinnerArtists)
        val buttonSave = findViewById<Button>(R.id.buttonSave)

        // Устанавливаем время по умолчанию
        textViewTime.text = String.format("%02d:%02d", selectedMinutes, selectedSeconds)

        // Если редактируем песню — парсим длительность с защитой от ошибок
        songEntity?.let { song ->
            editTextTitle.setText(song.title)

            // Парсинг длительности с защитой
            try {
                val parts = song.duration.split(":")
                if (parts.size == 2) {
                    // Защита от отрицательных чисел и слишком больших значений
                    val minutes = parts[0].toIntOrNull()?.coerceIn(0, 59) ?: 2
                    val seconds = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: 0

                    selectedMinutes = minutes
                    selectedSeconds = seconds
                    textViewTime.text = String.format("%02d:%02d", minutes, seconds)
                } else {
                    // Если формат неправильный, используем значения по умолчанию
                    textViewTime.text = String.format("%02d:%02d", selectedMinutes, selectedSeconds)
                }
            } catch (e: Exception) {
                // При любой ошибке парсинга - значения по умолчанию
                textViewTime.text = String.format("%02d:%02d", selectedMinutes, selectedSeconds)
            }

            // Установка жанра
            when (song.genre) {
                "Рок" -> radioGroupGenre.check(R.id.radioRock)
                "Поп" -> radioGroupGenre.check(R.id.radioPop)
                "Джаз" -> radioGroupGenre.check(R.id.radioJazz)
            }
        }

        // Кнопка выбора времени
        buttonSelectTime.setOnClickListener {
            TimePickerDialog(context) { minutes, seconds ->
                selectedMinutes = minutes
                selectedSeconds = seconds
                textViewTime.text = String.format("%02d:%02d", minutes, seconds)
            }.show()
        }

        // Загрузка артистов из базы
        GlobalScope.launch(Dispatchers.IO) {
            val artists = artistDao.getAllArtists()
            val artistNames = artists.map { it.name }

            withContext(Dispatchers.Main) {
                val adapter = ArrayAdapter(
                    context,
                    android.R.layout.simple_spinner_item,
                    artistNames
                )
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerArtists.adapter = adapter

                // Установка артиста по ID
                songEntity?.let { song ->
                    val index = artists.indexOfFirst { it.id == song.artistId }
                    if (index >= 0) {
                        spinnerArtists.setSelection(index)
                    }
                }

                // Кнопка сохранения
                buttonSave.setOnClickListener {
                    val title = editTextTitle.text.toString()

                    // Определение жанра
                    val genre = when (radioGroupGenre.checkedRadioButtonId) {
                        R.id.radioRock -> "Рок"
                        R.id.radioPop -> "Поп"
                        R.id.radioJazz -> "Джаз"
                        else -> "Не указан"
                    }

                    // Проверка названия
                    if (title.isNotEmpty()) {
                        if (artists.isNotEmpty()) {
                            val selectedArtistId = artists[spinnerArtists.selectedItemPosition].id

                            // Форматирование времени (всегда MM:SS)
                            val duration = String.format("%02d:%02d", selectedMinutes, selectedSeconds)

                            val updatedSong = SongEntity(
                                id = songEntity?.id ?: 0,
                                title = title,
                                duration = duration,
                                genre = genre,
                                artistId = selectedArtistId
                            )

                            onSongUpdated(updatedSong)
                            dismiss()
                        } else {
                            Toast.makeText(context, "Сначала добавьте артиста", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(context, "Введите название", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}