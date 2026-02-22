package com.melodymini.data

// ============ Domain Models ============

enum class SearchSource { NETEASE, BILIBILI }

enum class PlayMode { SEQUENTIAL, LOOP_ONE, RANDOM }

data class Song(
    val id: Long = -1,
    val name: String = "",
    val artist: String = "",
    val bvid: String = "",
    val picUrl: String = "",
    val cid: Long = -1,
    val duration: Int = 0,
    val source: SearchSource = SearchSource.NETEASE
)

data class LyricLine(val timeMs: Long, val text: String)

// ============ NetEase API Response Models ============

data class NetEaseSearchResponse(
    val result: NetEaseSearchResult? = null,
    val code: Int = 0
)

data class NetEaseSearchResult(
    val songs: List<NetEaseSong>? = null,
    val songCount: Int = 0
)

data class NetEaseSong(
    val id: Long = 0,
    val name: String = "",
    val artists: List<NetEaseArtist>? = null,
    val album: NetEaseAlbum? = null
)

data class NetEaseArtist(val name: String = "")

data class NetEaseAlbum(val picUrl: String = "")

data class NetEaseLyricResponse(
    val lrc: NetEaseLrc? = null
)

data class NetEaseLrc(val lyric: String = "")

data class NetEaseDetailResponse(
    val songs: List<NetEaseDetailSong>? = null
)

data class NetEaseDetailSong(
    val album: NetEaseAlbum? = null
)

// ============ Bilibili API Response Models ============

data class BilibiliSearchResponse(
    val code: Int = 0,
    val message: String = "",
    val data: BilibiliSearchData? = null
)

data class BilibiliSearchData(
    val numResults: Int = 0,
    val result: BilibiliSearchResultContainer? = null
)

// The Bilibili search API returns result as an object with typed arrays
data class BilibiliSearchResultContainer(
    val video: List<BilibiliVideoResult>? = null
)

data class BilibiliVideoResult(
    val bvid: String = "",
    val title: String = "",
    val author: String = "",
    val pic: String = "",
    val duration: String = "" // format: "mm:ss"
)

data class BilibiliVideoInfoResponse(
    val code: Int = 0,
    val message: String = "",
    val data: BilibiliVideoData? = null
)

data class BilibiliVideoData(
    val bvid: String = "",
    val cid: Long = 0,
    val pic: String = ""
)

data class BilibiliPlayUrlResponse(
    val code: Int = 0,
    val message: String = "",
    val data: BilibiliPlayUrlData? = null
)

data class BilibiliPlayUrlData(
    val dash: BilibiliDash? = null,
    val durl: List<BilibiliDurl>? = null
)

data class BilibiliDash(
    val audio: List<BilibiliAudioStream>? = null
)

data class BilibiliAudioStream(
    val id: Int = 0,
    val baseUrl: String = ""
)

data class BilibiliDurl(val url: String = "")
