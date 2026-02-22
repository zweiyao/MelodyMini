package com.melodymini.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.melodymini.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class SearchUiState(
    val source: SearchSource = SearchSource.NETEASE,
    val query: String = "",
    val results: List<Song> = emptyList(),
    val currentPage: Int = 1,
    val totalPages: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null
)

class SearchViewModel : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state

    fun setSource(source: SearchSource) {
        _state.value = SearchUiState(source = source)
    }

    fun setQuery(query: String) {
        _state.value = _state.value.copy(query = query)
    }

    fun search() {
        val q = _state.value.query.trim()
        if (q.isEmpty()) return
        _state.value = _state.value.copy(currentPage = 1, error = null)
        doSearch(q, 1)
    }

    fun prevPage() {
        val s = _state.value
        if (s.currentPage > 1) {
            doSearch(s.query, s.currentPage - 1)
        }
    }

    fun nextPage() {
        val s = _state.value
        if (s.currentPage < s.totalPages) {
            doSearch(s.query, s.currentPage + 1)
        }
    }

    private fun doSearch(query: String, page: Int) {
        _state.value = _state.value.copy(isLoading = true, error = null, currentPage = page)
        viewModelScope.launch {
            try {
                when (_state.value.source) {
                    SearchSource.NETEASE -> searchNetEase(query, page)
                    SearchSource.BILIBILI -> searchBilibili(query, page)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = e.message ?: "搜索失败")
            }
        }
    }

    private suspend fun searchNetEase(query: String, page: Int) {
        val limit = 15
        val offset = (page - 1) * limit
        val response = NetworkModule.netEaseApi.search(query, limit = limit, offset = offset)
        val songs = response.result?.songs?.map { s ->
            Song(
                id = s.id,
                name = s.name,
                artist = s.artists?.firstOrNull()?.name ?: "",
                source = SearchSource.NETEASE
            )
        } ?: emptyList()
        val total = response.result?.songCount ?: 0
        val totalPages = if (total > 0) (total + limit - 1) / limit else 0
        _state.value = _state.value.copy(
            results = songs,
            totalPages = totalPages,
            currentPage = page,
            isLoading = false
        )
    }

    private suspend fun searchBilibili(query: String, page: Int) {
        val response = NetworkModule.bilibiliApi.search(query, page)
        if (response.code != 0) {
            _state.value = _state.value.copy(
                isLoading = false,
                error = response.message.ifEmpty { "Bilibili搜索失败" }
            )
            return
        }
        val videos = response.data?.result?.video ?: emptyList()
        val songs = videos.map { v ->
            val pic = if (v.pic.startsWith("http")) v.pic else "https:${v.pic}"
            val title = v.title.replace(Regex("<[^>]*>"), "")
            val parts = v.duration.split(":")
            val dur = if (parts.size == 2) {
                (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0)
            } else 0
            Song(
                bvid = v.bvid,
                name = title,
                artist = v.author,
                picUrl = pic,
                duration = dur,
                source = SearchSource.BILIBILI
            )
        }
        val total = response.data?.numResults ?: 0
        val totalPages = if (total > 0) (total + 19) / 20 else 0
        _state.value = _state.value.copy(
            results = songs,
            totalPages = totalPages,
            currentPage = page,
            isLoading = false
        )
    }
}
