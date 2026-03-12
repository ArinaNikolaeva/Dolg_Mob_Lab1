package com.example.lab7

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index
import java.io.Serializable

@Entity(
    tableName = "songs",
    foreignKeys = [
        ForeignKey(
            entity = ArtistEntity::class,
            parentColumns = ["id"],
            childColumns = ["artistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("artistId")]
)
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val duration: String,
    val genre: String,
    val artistId: Int
) : Serializable

































//fun Song.toSongEntity(artistId: Int): SongEntity {
//    return SongEntity(
//        title = this.title,
//        duration = this.duration,
//        genre = this.genre,
//        artistId = artistId
//    )
//}
//
//fun SongEntity.toSong(): Song {
//    return Song(
//        title = this.title,
//        artist = "",
//        duration = this.duration,
//        genre = this.genre,
//        artistId = this.artistId
//    )
//}



