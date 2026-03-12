package com.example.lab7

import androidx.room.*

@Dao
interface SongDao {
    @Query("SELECT * FROM songs")
    suspend fun getAllSongs(): List<SongEntity>

    @Insert
    suspend fun insert(song: SongEntity)

    @Update
    suspend fun update(song: SongEntity)

    @Delete
    suspend fun delete(song: SongEntity)

    // Для потоков (блокирующие версии)
    @Query("SELECT * FROM songs WHERE artistId = :artistId")
    fun getSongsByArtistIdBlocking(artistId: Int): List<SongEntity>

    // Для корутин
    @Query("SELECT * FROM songs WHERE artistId = :artistId")
    suspend fun getSongsByArtistId(artistId: Int): List<SongEntity>
}
