package com.boscoovic.offlinegallery.ui.screens.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boscoovic.offlinegallery.data.model.Album
import com.boscoovic.offlinegallery.data.model.MediaFilter
import com.boscoovic.offlinegallery.data.repository.MediaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

enum class AlbumSortOrder(val label: String) {
    MOST_ITEMS("Most items"),
    NAME_ASC("Name (A–Z)"),
    CUSTOM_FIRST("Custom albums first")
}

data class AlbumsUiState(
    val albums: List<Album> = emptyList(),
    val sortOrder: AlbumSortOrder = AlbumSortOrder.MOST_ITEMS,
    val favoritesCount: Int = 0,
    val storiesCount: Int = 0,
    val trashCount: Int = 0,
    val secureCount: Int = 0,
    val showCreateDialog: Boolean = false,
    val isLoading: Boolean = true
)

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    private val repository: MediaRepository
) : ViewModel() {

    private val _showCreateDialog = MutableStateFlow(false)
    private val _sortOrder = MutableStateFlow(AlbumSortOrder.MOST_ITEMS)

    val uiState: StateFlow<AlbumsUiState> = combine(
        repository.getAlbums(),
        repository.getAllMedia(MediaFilter.ALL),
        repository.getTrashItems(),
        repository.getSecureItems(),
        _showCreateDialog,
        _sortOrder
    ) { args: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        val albums = args[0] as List<Album>
        @Suppress("UNCHECKED_CAST")
        val allMedia = args[1] as List<com.boscoovic.offlinegallery.data.model.MediaItem>
        @Suppress("UNCHECKED_CAST")
        val trash = args[2] as List<*>
        @Suppress("UNCHECKED_CAST")
        val secure = args[3] as List<*>
        val showDialog = args[4] as Boolean
        val sortOrder = args[5] as AlbumSortOrder

        val sortedAlbums = when (sortOrder) {
            AlbumSortOrder.MOST_ITEMS -> albums.sortedByDescending { it.itemCount }
            AlbumSortOrder.NAME_ASC -> albums.sortedBy { it.name.lowercase() }
            AlbumSortOrder.CUSTOM_FIRST -> albums.sortedWith(
                compareByDescending<Album> { it.isCustom }.thenByDescending { it.itemCount }
            )
        }

        val cal = Calendar.getInstance()
        val monthlyStories = allMedia.groupBy { item ->
            val time = if (item.dateTaken > 0) item.dateTaken else item.dateAdded * 1000L
            cal.timeInMillis = time
            "${cal.get(Calendar.YEAR)}_${cal.get(Calendar.MONTH)}"
        }.count { it.value.size >= 3 }
        val favCount = allMedia.count { it.isFavorite }

        AlbumsUiState(
            albums = sortedAlbums,
            sortOrder = sortOrder,
            favoritesCount = favCount,
            storiesCount = monthlyStories + if (favCount >= 3) 1 else 0,
            trashCount = trash.size,
            secureCount = secure.size,
            showCreateDialog = showDialog,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AlbumsUiState()
    )

    fun setSortOrder(order: AlbumSortOrder) {
        _sortOrder.value = order
    }

    fun openCreateDialog() {
        _showCreateDialog.value = true
    }

    fun closeCreateDialog() {
        _showCreateDialog.value = false
    }

    fun createCustomAlbum(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createCustomAlbum(name.trim())
            closeCreateDialog()
        }
    }

    fun renameCustomAlbum(albumId: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renameCustomAlbum(albumId, newName.trim())
        }
    }

    fun deleteCustomAlbum(albumId: Long) {
        viewModelScope.launch {
            repository.deleteCustomAlbum(albumId)
        }
    }
}

