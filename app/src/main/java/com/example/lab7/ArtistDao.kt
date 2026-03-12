package com.example.lab7

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ArtistDao {
    @Insert
    suspend fun insert(artist: ArtistEntity): Long

    @Query("SELECT * FROM artists")
    suspend fun getAllArtists(): List<ArtistEntity>

    @Query("SELECT * FROM artists WHERE id = :artistId LIMIT 1")
    suspend fun getArtistById(artistId: Int): ArtistEntity?

    @Query("DELETE FROM artists WHERE id = :artistId")
    suspend fun delete(artistId: Int)

    // Для потоков (блокирующие версии)
    @Query("SELECT * FROM artists")
    fun getAllArtistsBlocking(): List<ArtistEntity>
}


