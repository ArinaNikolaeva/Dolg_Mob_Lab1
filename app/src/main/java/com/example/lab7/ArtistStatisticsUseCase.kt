package com.example.lab7

import kotlinx.coroutines.*

class ArtistStatisticsUseCase(
    private val artistDao: ArtistDao,
    private val songDao: SongDao
) {
    // Интерфейс для результатов
    interface StatisticsListener {
        fun onStatisticsLoaded(artistName: String, songCount: Int, totalDuration: String)
        fun onError(message: String)
        fun onCancelled()
    }

    // Первая область видимости (для фоновых задач)
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Вторая область видимости (для вычислений)
    private val computationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var statisticsJob: Job? = null

    // Функция подсчета статистики
    fun loadArtistStatistics(artistId: Int, listener: StatisticsListener) {
        // Отмена предыдущей задачи
        cancelStatistics()

        // Запуск в первой области видимости
        statisticsJob = backgroundScope.launch {
            try {
                // ШАГ 1: получение данных об артисте
                val artist = withContext(Dispatchers.IO) {
                    artistDao.getArtistById(artistId)
                } ?: throw Exception("Артист не найден")

                // Проверка отмены
                ensureActive()

                // ШАГ 2: получение песен артиста
                val songs = withContext(Dispatchers.IO) {
                    songDao.getSongsByArtistId(artistId)
                }

                // Проверка отмены
                ensureActive()

                // ШАГ 3: вычисления во второй области видимости
                val result = computationScope.async {
                    // Подсчет статистики
                    val count = songs.size
                    val totalSecs = songs.sumOf { parseDurationToSeconds(it.duration) }
                    val minutes = totalSecs / 60
                    val seconds = totalSecs % 60
                    "$minutes мин $seconds сек"
                }.await()

                // Проверка отмены
                ensureActive()

                // Возврат результата
                withContext(Dispatchers.Main) {
                    listener.onStatisticsLoaded(artist.name, songs.size, result)
                }

            } catch (e: CancellationException) {
                // Отмена задачи
                withContext(Dispatchers.Main) {
                    listener.onCancelled()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    listener.onError(e.message ?: "Ошибка")
                }
            }
        }
    }

    // Вспомогательная функция
    private fun parseDurationToSeconds(duration: String): Long {
        return try {
            val parts = duration.split(":")
            if (parts.size == 2) {
                parts[0].toLong() * 60 + parts[1].toLong()
            } else {
                0
            }
        } catch (e: Exception) {
            0
        }
    }

    // Функция отмены
    fun cancelStatistics() {
        statisticsJob?.cancel()
        statisticsJob = null
    }

    // Очистка при уничтожении
    fun onDestroy() {
        cancelStatistics()
        backgroundScope.cancel()
        computationScope.cancel()
    }
}