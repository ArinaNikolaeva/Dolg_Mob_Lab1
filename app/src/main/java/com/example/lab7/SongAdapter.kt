package com.example.lab7

import android.view.*
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.*

class SongAdapter(
    private val songList: MutableList<SongEntity>,
    private val isEditEnabled: Boolean,
    private val onEdit: (SongEntity) -> Unit,
    private val onDelete: (Int) -> Unit,
    private val artistDao: ArtistDao
) : RecyclerView.Adapter<SongAdapter.SongViewHolder>() {
    fun getSongs(): MutableList<SongEntity> {
        return songList
    }
    fun updateSong(position: Int, updatedSong: SongEntity) {
        songList[position] = updatedSong
        notifyItemChanged(position)
    }

    fun adapterPositionById(id: Int): Int {
        return songList.indexOfFirst { it.id == id }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_song, parent, false)
        return SongViewHolder(view)
    }

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        val song = songList[position]
        holder.bind(song)

    }

    override fun getItemCount(): Int = songList.size

    inner class SongViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val titleTextView: TextView = view.findViewById(R.id.textTitle)
        private val artistTextView: TextView = view.findViewById(R.id.textArtist)
        private val durationTextView: TextView = view.findViewById(R.id.textDuration)
        private val genreTextView: TextView = view.findViewById(R.id.textGenre)

        fun bind(song: SongEntity) {
            titleTextView.text = song.title
            durationTextView.text = song.duration
            genreTextView.text = song.genre

            CoroutineScope(Dispatchers.Main).launch {
                val artist = artistDao.getArtistById(song.artistId)
                artistTextView.text = artist?.name ?: "Неизвестен"
            }

            if (isEditEnabled) {
                val editButton = itemView.findViewById<Button>(R.id.buttonEdit)
                val deleteButton = itemView.findViewById<Button>(R.id.buttonDelete)

                editButton.visibility = View.VISIBLE
                deleteButton.visibility = View.VISIBLE

                editButton.setOnClickListener {
                    onEdit(song)
                }

                deleteButton.setOnClickListener {
                    onDelete(adapterPosition)
                }
            }
        }

    }
}

