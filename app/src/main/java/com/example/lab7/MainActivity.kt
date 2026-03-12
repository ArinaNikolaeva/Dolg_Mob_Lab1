package com.example.lab7

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: SongAdapter
    private val songList = mutableListOf<SongEntity>()

    private val db by lazy { AppDatabase.getDatabase(this) }
    private val songDao by lazy { db.songDao() }
    private lateinit var searchWithThreads: ArtistSearchWithThreads
    private lateinit var statisticsUseCase: ArtistStatisticsUseCase

    private val settingsActivityLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            loadSongsFromDatabase()
        }
    }

    private fun openSettingsActivity() {
        val intent = Intent(this, SettingsActivity::class.java)
        intent.putExtra("songList", ArrayList(songList))
        settingsActivityLauncher.launch(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerViewSongs)
        val buttonAdd = findViewById<FloatingActionButton>(R.id.buttonAdd)
        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        val artistDao = db.artistDao()
        searchWithThreads = ArtistSearchWithThreads(artistDao, songDao)
        statisticsUseCase = ArtistStatisticsUseCase(artistDao, songDao)
        adapter = SongAdapter(
            songList,
            isEditEnabled = true,
            onEdit = { songEntity -> showEditDialog(songEntity) },
            onDelete = { position ->
                val songToDelete = songList[position]
                lifecycleScope.launch {
                    songDao.delete(songToDelete)
                    songList.removeAt(position)
                    adapter.notifyItemRemoved(position)
                    Toast.makeText(this@MainActivity, "Композиция удалена", Toast.LENGTH_SHORT).show()
                }
            },
            artistDao = artistDao
        )

        recyclerView.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        recyclerView.adapter = adapter

        buttonAdd.setOnClickListener {
            showEditDialog(null)
        }

        // Демонстрация потоков
        findViewById<Button>(R.id.buttonThreadDemo).setOnClickListener {
            val input = EditText(this)
            input.hint = "Имя артиста"

            AlertDialog.Builder(this)
                .setTitle("Поиск артиста")
                .setMessage("Введите имя для поиска")
                .setView(input)
                .setPositiveButton("Поиск") { _, _ ->
                    val searchName = input.text.toString()
                    if (searchName.isNotEmpty()) {
                        // Запуск поиска в потоках
                        searchWithThreads.searchArtistSongs(searchName, object : ArtistSearchWithThreads.SearchListener {
                            override fun onArtistFound(artist: ArtistEntity) {
                                Toast.makeText(this@MainActivity, "Найден: ${artist.name}", Toast.LENGTH_SHORT).show()
                            }

                            override fun onSongsLoaded(songs: List<SongEntity>) {
                                val message = "Загружено песен: ${songs.size}"
                                Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()

                                // Показываем список песен в диалоге
                                val songTitles = songs.joinToString("\n") { "• ${it.title}" }
                                AlertDialog.Builder(this@MainActivity)
                                    .setTitle("Песни артиста")
                                    .setMessage(if (songs.isEmpty()) "Нет песен" else songTitles)
                                    .setPositiveButton("ОК", null)
                                    .show()
                            }

                            override fun onError(message: String) {
                                Toast.makeText(this@MainActivity, "Ошибка: $message", Toast.LENGTH_SHORT).show()
                            }

                            override fun onSearchCancelled() {
                                Toast.makeText(this@MainActivity, "Поиск отменен", Toast.LENGTH_SHORT).show()
                            }
                        })
                    }
                }
                .setNeutralButton("Отмена") { _, _ ->
                    // Отмена поиска
                    searchWithThreads.cancelSearch()
                    Toast.makeText(this, "Поиск отменен", Toast.LENGTH_SHORT).show()
                }
                .show()
        }

        // Демонстрация корутин с выбором артиста
        findViewById<Button>(R.id.buttonCoroutineDemo).setOnClickListener {
            lifecycleScope.launch {
                val artists = artistDao.getAllArtists()
                if (artists.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Сначала добавьте артистов", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                // Создаем массив имен для выбора
                val artistNames = artists.map { it.name }.toTypedArray()

                // Диалог выбора артиста
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Выберите артиста")
                    .setItems(artistNames) { _, which ->
                        val selectedArtist = artists[which]
                        showArtistStatistics(selectedArtist.id)
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            }
        }

        bottomNavigationView.setOnItemSelectedListener { item: MenuItem ->
            when (item.itemId) {
                R.id.nav_home -> {
                    Log.d("MainActivity", "Home clicked")
                    true
                }
                R.id.nav_settings -> {
                    Log.d("MainActivity", "Settings clicked")
                    openSettingsActivity()
                    true
                }
                R.id.nav_artists -> {
                    Log.d("MainActivity", "Artists clicked")
                    val intent = Intent(this, ArtistActivity::class.java)
                    startActivity(intent)
                    true
                }
                else -> false
            }
        }

        loadSongsFromDatabase()
    }

    override fun onResume() {
        super.onResume()
        loadSongsFromDatabase() // обновляем список при возвращении на главный экран
    }

    private fun loadSongsFromDatabase() {
        lifecycleScope.launch {
            val songsFromDb = songDao.getAllSongs()
            songList.clear()
            songList.addAll(songsFromDb)
            adapter.notifyDataSetChanged()
        }
    }

    private fun showEditDialog(song: SongEntity?) {
        val dialog = EditSongDialog(this, song) { updatedSong ->
            lifecycleScope.launch {
                if (song == null) {
                    songDao.insert(updatedSong)
                    songList.add(updatedSong)
                    adapter.notifyItemInserted(songList.lastIndex)
                } else {
                    val index = songList.indexOfFirst { it.id == song.id }
                    if (index != -1) {
                        songList[index] = updatedSong
                        songDao.update(updatedSong)
                        adapter.notifyItemChanged(index)
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showArtistStatistics(artistId: Int) {
        // Запуск подсчета статистики
        statisticsUseCase.loadArtistStatistics(artistId, object : ArtistStatisticsUseCase.StatisticsListener {
            override fun onStatisticsLoaded(artistName: String, songCount: Int, totalDuration: String) {
                // Показ результатов
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Статистика: $artistName")
                    .setMessage("Песен: $songCount\nОбщая длительность: $totalDuration")
                    .setPositiveButton("ОК", null)
                    .setNeutralButton("Отмена") { _, _ ->
                        // Отмена при просмотре
                        statisticsUseCase.cancelStatistics()
                    }
                    .show()
            }

            override fun onError(message: String) {
                Toast.makeText(this@MainActivity, "Ошибка: $message", Toast.LENGTH_SHORT).show()
            }

            override fun onCancelled() {
                Toast.makeText(this@MainActivity, "Подсчет отменен", Toast.LENGTH_SHORT).show()
            }
        })
    }
    override fun onDestroy() {
        super.onDestroy()
        // Отмена всех операций при уничтожении активности
        searchWithThreads.cancelSearch()
        statisticsUseCase.onDestroy()
    }
}