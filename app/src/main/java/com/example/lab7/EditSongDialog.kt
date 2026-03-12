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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_edit_song)

        val editTextTitle = findViewById<EditText>(R.id.editTextTitle)
        val editTextDuration = findViewById<EditText>(R.id.editTextDuration)
        val radioGroupGenre = findViewById<RadioGroup>(R.id.radioGroupGenre)
        val spinnerArtists = findViewById<Spinner>(R.id.spinnerArtists)
        val buttonSave = findViewById<Button>(R.id.buttonSave)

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

                // Если редактируем песню — заполнение полей
                songEntity?.let { song ->
                    editTextTitle.setText(song.title)
                    editTextDuration.setText(song.duration)

                    when (song.genre) {
                        "Рок" -> radioGroupGenre.check(R.id.radioRock)
                        "Поп" -> radioGroupGenre.check(R.id.radioPop)
                        "Джаз" -> radioGroupGenre.check(R.id.radioJazz)
                    }

                    // Установка артиста по ID
                    val index = artists.indexOfFirst { it.id == song.artistId }
                    if (index >= 0) {
                        spinnerArtists.setSelection(index)
                    }
                }

                // Кнопка сохранения
                buttonSave.setOnClickListener {
                    val title = editTextTitle.text.toString()
                    val duration = editTextDuration.text.toString()
                    val selectedGenreId = radioGroupGenre.checkedRadioButtonId
                    val genre = when (selectedGenreId) {
                        R.id.radioRock -> "Рок"
                        R.id.radioPop -> "Поп"
                        R.id.radioJazz -> "Джаз"
                        else -> "Не указан"
                    }

                    if (title.isNotEmpty() && duration.isNotEmpty()) {
                        if (artists.isNotEmpty()) {
                            val selectedArtistId = artists[spinnerArtists.selectedItemPosition].id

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
                            Toast.makeText(context, "Сначала добавьте артиста", Toast.LENGTH_SHORT)
                                .show()
                        }
                    }
                }
            }
        }
    }
}
