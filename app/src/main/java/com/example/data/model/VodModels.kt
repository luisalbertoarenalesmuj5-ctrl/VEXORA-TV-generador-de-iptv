package com.example.data.model

enum class UniversalContentType(val label: String) {
    ALL("Todo"),
    MOVIES("Películas"),
    SERIES("Series"),
    SPORTS("Deportes"),
    LIVE_TV("TV en Vivo"),
    PLAYLISTS("Listas M3U")
}

data class PlayableSourceOption(
    val id: String,
    val label: String,
    val url: String,
    val format: IptvFormat,
    val sourceProvider: String,
    val pageUrl: String? = null,
    val quality: String? = null,
    val sizeLabel: String? = null,
    val userAgent: String? = null,
    val referrer: String? = null,
    val isLiveStream: Boolean = false,
    val isPlaylist: Boolean = false,
    val verificationStatus: VerificationStatus = VerificationStatus.PENDING,
    val latencyMs: Long? = null,
    val httpStatusCode: Int? = null,
    val verificationDetail: String = "Sin verificar"
)

data class SeriesEpisode(
    val id: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val overview: String,
    val airDate: String?,
    val runtimeMinutes: Int?,
    val thumbnailUrl: String?,
    val pageUrl: String? = null
)

data class SeriesSeason(
    val seasonNumber: Int,
    val title: String,
    val episodeCount: Int,
    val premiereDate: String?,
    val episodes: List<SeriesEpisode>
)

data class UniversalSearchItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val posterUrl: String? = null,
    val pageUrl: String? = null,
    val year: String? = null,
    val language: String? = null,
    val countryName: String = "Internacional",
    val contentType: UniversalContentType,
    val sourceName: String,
    val genres: List<String> = emptyList(),
    val rating: String? = null,
    val externalDetailId: String? = null,
    val primaryStreamUrl: String? = null,
    val format: IptvFormat = IptvFormat.STREAM,
    val verificationStatus: VerificationStatus = VerificationStatus.PENDING,
    val latencyMs: Long? = null,
    val quality: String? = null,
    val verificationDetail: String = "Sin verificar",
    val playableSources: List<PlayableSourceOption> = emptyList(),
    val seasons: List<SeriesSeason> = emptyList(),
    val isLoadingDetails: Boolean = false,
    val isFavorite: Boolean = false
)
