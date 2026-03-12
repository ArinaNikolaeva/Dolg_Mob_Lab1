package com.example.lab7

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import com.google.android.material.floatingactionbutton.FloatingActionButton
import android.view.MenuItem
import com.google.android.material.bottomnavigation.BottomNavigationView

class ArtistActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ArtistAdapter
    private lateinit var artistDao: ArtistDao
    private val artistList = mutableListOf<ArtistEntity>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_artist)
        // Настройка нижней навигации для артистов

        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNavigationView.setOnItemSelectedListener { item: MenuItem ->
            when (item.itemId) {
                R.id.nav_home -> {
                    finish()
                    true
                }
                R.id.nav_settings -> {
                    val intent = Intent(this, SettingsActivity::class.java)
                    startActivity(intent)
                    true
                }
                else -> false
            }
        }
        artistDao = AppDatabase.getDatabase(this).artistDao()

        recyclerView = findViewById(R.id.recyclerViewArtists)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = ArtistAdapter(artistList, ::deleteArtist)
        recyclerView.adapter = adapter

        loadArtists()  // Загрузка артистов

        findViewById<FloatingActionButton>(R.id.buttonAddArtist).setOnClickListener {

        showAddArtistDialog()
        }
    }

    private fun loadArtists() {
        lifecycleScope.launch {
            val artists = artistDao.getAllArtists()
            artistList.clear()
            artistList.addAll(artists)
            adapter.notifyDataSetChanged()
        }
    }

    private fun deleteArtist(artist: ArtistEntity) {
        lifecycleScope.launch {
            try {
                artistDao.delete(artist.id)  // Удаляем артиста
                loadArtists()  // Перезагружаем список
                Toast.makeText(this@ArtistActivity, "Удалено", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@ArtistActivity, "Ошибка: нельзя удалить артиста с песнями", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddArtistDialog() {
        val builder = AlertDialog.Builder(this)
        val input = EditText(this)
        input.hint = "Имя артиста"
        builder.setView(input)

        builder.setPositiveButton("Добавить") { _, _ ->
            val artistName = input.text.toString()
            if (artistName.isNotEmpty()) {
                val artist = ArtistEntity(name = artistName)
                lifecycleScope.launch {
                    artistDao.insert(artist)
                    loadArtists()  // Обновляем список после добавления
                    Toast.makeText(this@ArtistActivity, "Артист добавлен", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Имя артиста не может быть пустым", Toast.LENGTH_SHORT).show()
            }
        }

        builder.setNegativeButton("Отмена", null)
        builder.show()
    }
}

