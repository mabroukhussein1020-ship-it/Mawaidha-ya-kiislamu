package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.VideoEntity
import com.example.data.VideoRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: VideoRepository

    init {
        val videoDao = AppDatabase.getDatabase(application).videoDao()
        repository = VideoRepository(videoDao)
        
        // Seed initial sample Mawaidha if empty
        viewModelScope.launch {
            val existing = repository.allVideos.first()
            if (existing.isEmpty()) {
                val samples = listOf(
                    VideoEntity(
                        title = "Umuhimu wa Swala katika Uislamu",
                        speaker = "Sheikh Othman Maalim",
                        category = "Fiqh",
                        videoUri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                        durationMs = 596000
                    ),
                    VideoEntity(
                        title = "Tabia Njema na Maadili ya Muislamu",
                        speaker = "Sheikh Nurdin Kishki",
                        category = "Akhlaq",
                        videoUri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                        durationMs = 653000
                    ),
                    VideoEntity(
                        title = "Historia ya Mitume na Manabii",
                        speaker = "Sheikh Alhhady",
                        category = "Seerah",
                        videoUri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                        durationMs = 150000
                    ),
                    VideoEntity(
                        title = "Tafsir ya Surat Al-Mulk",
                        speaker = "Sheikh Badru",
                        category = "Tafsir",
                        videoUri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                        durationMs = 900000
                    )
                )
                samples.forEach { repository.insertVideo(it) }
            }
        }
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    val videos: StateFlow<List<VideoEntity>> = combine(
        repository.allVideos,
        _searchQuery,
        _selectedCategory
    ) { list, query, category ->
        list.filter { video ->
            val matchesQuery = query.isBlank() ||
                    video.title.contains(query, ignoreCase = true) ||
                    video.speaker.contains(query, ignoreCase = true)
            val matchesCategory = category == "All" || video.category.equals(category, ignoreCase = true)
            matchesQuery && matchesCategory
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentPlayingVideo = MutableStateFlow<VideoEntity?>(null)
    val currentPlayingVideo: StateFlow<VideoEntity?> = _currentPlayingVideo.asStateFlow()

    private val _isShuffle = MutableStateFlow(false)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private val _isRepeat = MutableStateFlow(false)
    val isRepeat: StateFlow<Boolean> = _isRepeat.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun playVideo(video: VideoEntity) {
        _currentPlayingVideo.value = video
    }

    fun playNext() {
        val currentList = videos.value
        if (currentList.isEmpty()) return
        val current = _currentPlayingVideo.value
        val currentIndex = currentList.indexOfFirst { it.id == current?.id }
        val nextIndex = if (_isShuffle.value) {
            currentList.indices.random()
        } else {
            if (currentIndex in 0 until currentList.size - 1) currentIndex + 1 else 0
        }
        _currentPlayingVideo.value = currentList[nextIndex]
    }

    fun playPrevious() {
        val currentList = videos.value
        if (currentList.isEmpty()) return
        val current = _currentPlayingVideo.value
        val currentIndex = currentList.indexOfFirst { it.id == current?.id }
        val prevIndex = if (currentIndex > 0) currentIndex - 1 else currentList.size - 1
        _currentPlayingVideo.value = currentList[prevIndex]
    }

    fun toggleShuffle() {
        _isShuffle.value = !_isShuffle.value
    }

    fun toggleRepeat() {
        _isRepeat.value = !_isRepeat.value
    }

    fun addVideo(context: Context, title: String, speaker: String, category: String, uri: Uri) {
        viewModelScope.launch {
            try {
                // Take persistable URI permission if possible for local file URIs
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, takeFlags)
            } catch (e: Exception) {
                // Ignore if not applicable (e.g. file:// or content without persistable flag)
            }

            val newVideo = VideoEntity(
                title = title,
                speaker = speaker,
                category = category.ifBlank { "General" },
                videoUri = uri.toString()
            )
            repository.insertVideo(newVideo)
        }
    }

    fun deleteVideo(video: VideoEntity) {
        viewModelScope.launch {
            if (_currentPlayingVideo.value?.id == video.id) {
                _currentPlayingVideo.value = null
            }
            repository.deleteVideo(video)
        }
    }

    fun toggleFavorite(video: VideoEntity) {
        viewModelScope.launch {
            repository.updateVideo(video.copy(isFavorite = !video.isFavorite))
        }
    }
}
