package com.example.xenon

import android.app.Application
import android.media.MediaPlayer
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// 1. Unified Data Model - Ensure this matches the properties expected by your UI
data class AudioTrack(
    val id: Long,        // Critical for Album Art fetching
    val title: String,
    val artist: String,
    val album: String,   // Added to prevent 'Unresolved reference: album'
    val path: String
)

class AudioViewModel(application: Application) : AndroidViewModel(application) {

    private val _allTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    val allTracks: StateFlow<List<AudioTrack>> = _allTracks

    private val _currentTrack = MutableStateFlow<AudioTrack?>(null)
    val currentTrack: StateFlow<AudioTrack?> = _currentTrack

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private var mediaPlayer: MediaPlayer? = null

    // 2. Storage Scanner
    fun loadTracks() {
        viewModelScope.launch {
            val tracks = mutableListOf<AudioTrack>()
            val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DATA
            )

            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

            val cursor = getApplication<Application>().contentResolver.query(
                uri, projection, selection, null, MediaStore.Audio.Media.TITLE + " ASC"
            )

            cursor?.use {
                val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val pathColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

                while (it.moveToNext()) {
                    tracks.add(
                        AudioTrack(
                            id = it.getLong(idColumn),
                            title = it.getString(titleColumn) ?: "Unknown Title",
                            artist = it.getString(artistColumn) ?: "Unknown Artist",
                            album = it.getString(albumColumn) ?: "Unknown Album",
                            path = it.getString(pathColumn)
                        )
                    )
                }
            }
            _allTracks.value = tracks
        }
    }

    // 3. Audio Engine
    fun playTrack(track: AudioTrack) {
        mediaPlayer?.release()

        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(track.path)
                prepare()
                start()
            }
            _currentTrack.value = track
            _isPlaying.value = true

            mediaPlayer?.setOnCompletionListener {
                nextTrack()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun togglePlayPause() {
        mediaPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
                _isPlaying.value = false
            } else {
                player.start()
                _isPlaying.value = true
            }
        }
    }

    fun nextTrack() {
        val tracks = _allTracks.value
        val current = _currentTrack.value
        if (tracks.isNotEmpty()) {
            val currentIndex = tracks.indexOf(current)
            val nextIndex = if (currentIndex + 1 < tracks.size) currentIndex + 1 else 0
            playTrack(tracks[nextIndex])
        }
    }

    fun toggleShuffle() {
        _allTracks.value = _allTracks.value.shuffled()
    }

    override fun onCleared() {
        super.onCleared()
        mediaPlayer?.release()
        mediaPlayer = null
    }
}