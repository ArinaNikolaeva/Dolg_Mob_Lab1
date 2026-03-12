package com.example.lab7

import android.os.Handler
import android.os.Looper
import android.widget.Toast

class ArtistSearchWithThreads(
    private val artistDao: ArtistDao,
    private val songDao: SongDao
) {
    // Интерфейс для callback-ов
    interface SearchListener {
        fun onArtistFound(artist: ArtistEntity)
        fun onSongsLoaded(songs: List<SongEntity>)
        fun onError(message: String)
        fun onSearchCancelled()
    }

    private var searchThread: Thread? = null
    private var loadThread: Thread? = null
    private var isCancelled = false
    private val mainHandler = Handler(Looper.getMainLooper())

    // Главный метод: последовательный поиск (поток 1 -> поток 2)
    fun searchArtistSongs(artistName: String, listener: SearchListener) {
        // Отмена предыдущего поиска
        cancelSearch()
        isCancelled = false

        // ПОТОК 1: поиск артиста по имени
        searchThread = Thread {
            // Проверка отмены
            if (isCancelled) {
                mainHandler.post { listener.onSearchCancelled() }
                return@Thread
            }

            try {
                // Поиск в БД
                val artists = artistDao.getAllArtistsBlocking()
                val artist = artists.find {
                    it.name.contains(artistName, ignoreCase = true)
                }

                if (isCancelled) {
                    mainHandler.post { listener.onSearchCancelled() }
                    return@Thread
                }

                if (artist == null) {
                    mainHandler.post { listener.onError("Артист не найден") }
                    return@Thread
                }

                // Передача результата в главный поток
                mainHandler.post {
                    // Уведомляем, что артист найден
                    listener.onArtistFound(artist)

                    // ПОТОК 2: загрузка песен найденного артиста
                    loadArtistSongs(artist.id, listener)
                }

            } catch (e: Exception) {
                mainHandler.post { listener.onError("Ошибка: ${e.message}") }
            }
        }.apply { start() }
    }

    // ПОТОК 2: загрузка песен
    private fun loadArtistSongs(artistId: Int, listener: SearchListener) {
        loadThread = Thread {
            // Проверка отмены
            if (isCancelled) {
                mainHandler.post { listener.onSearchCancelled() }
                return@Thread
            }

            try {
                val songs = songDao.getSongsByArtistIdBlocking(artistId)

                if (isCancelled) {
                    mainHandler.post { listener.onSearchCancelled() }
                    return@Thread
                }

                // Возврат результата
                mainHandler.post {
                    listener.onSongsLoaded(songs)
                }

            } catch (e: Exception) {
                mainHandler.post { listener.onError("Ошибка загрузки: ${e.message}") }
            }
        }.apply { start() }
    }

    // Функция отмены
    fun cancelSearch() {
        isCancelled = true
        searchThread?.interrupt()
        loadThread?.interrupt()
        searchThread = null
        loadThread = null
    }
}