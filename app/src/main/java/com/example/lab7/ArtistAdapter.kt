package com.example.lab7

import android.view.*
import android.widget.*
import androidx.recyclerview.widget.RecyclerView

class ArtistAdapter(
    private val artistList: List<ArtistEntity>,
    private val onDelete: (ArtistEntity) -> Unit
) : RecyclerView.Adapter<ArtistAdapter.ArtistViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArtistViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_artist, parent, false)
        return ArtistViewHolder(view)
    }

    override fun onBindViewHolder(holder: ArtistViewHolder, position: Int) {
        val artist = artistList[position]
        holder.bind(artist)
    }

    override fun getItemCount(): Int {
        return artistList.size
    }

    inner class ArtistViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val artistNameTextView: TextView = itemView.findViewById(R.id.artistName)

        fun bind(artist: ArtistEntity) {
            artistNameTextView.text = artist.name
            itemView.findViewById<Button>(R.id.btnDeleteArtist).setOnClickListener {
                onDelete(artist)
            }
        }
    }
}
