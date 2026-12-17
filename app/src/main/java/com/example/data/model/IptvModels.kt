package com.example.data.model

enum class IptvCategory(val label: String) {
    TODAS("Todas"),
    LATINOAMERICA("Latinoamérica"),
    GUATEMALA("Guatemala"),
    MEXICO("México"),
    DEPORTES("Deportes"),
    PELICULAS("Películas"),
    SERIES("Series"),
    INTERNACIONAL("Internacional")
}

enum class IptvContinent(val label: String, val regionCode: String?) {
    ALL("Todo el Mundo", null),
    AMERICAS("América", "AMER"),
    EUROPE("Europa", "EUR"),
    ASIA("Asia", "ASIA"),
    AFRICA("África", "AFR"),
    OCEANIA("Oceanía", "OCE")
}

data class WorldCountryEntry(
    val code: String,
    val name: String,
    val spanishName: String,
    val flag: String,
    val continent: IptvContinent,
    val m3uUrl: String
)

data class WorldContinentEntry(
    val code: String,
    val name: String,
    val spanishName: String,
    val countryCodes: Set<String>,
    val m3uUrl: String
)

enum class IptvFormat(val badge: String) {
    M3U("M3U"),
    M3U8("M3U8"),
    MPD("DASH"),
    MP4("MP4"),
    WEBM("WEBM"),
    STREAM("STREAM");

    companion object {
        fun fromUrl(url: String): IptvFormat {
            val clean = url.substringBefore('?').lowercase()
            return when {
                clean.endsWith(".m3u8") -> M3U8
                clean.endsWith(".m3u") -> M3U
                clean.endsWith(".mpd") -> MPD
                clean.endsWith(".mp4") || clean.endsWith(".m4v") -> MP4
                clean.endsWith(".webm") -> WEBM
                clean.contains("m3u8") -> M3U8
                clean.contains("m3u") -> M3U
                clean.contains(".mp4") -> MP4
                else -> STREAM
            }
        }
    }
}

enum class VerificationStatus(val label: String) {
    PENDING("Pendiente"),
    VERIFYING("Verificando..."),
    ACTIVE("Activa"),
    INACTIVE("Caída")
}

data class IptvSearchResult(
    val id: String,
    val name: String,
    val url: String,
    val format: IptvFormat,
    val countryCode: String,
    val countryName: String,
    val categories: List<String>,
    val sourceName: String,
    val logoUrl: String? = null,
    val userAgent: String? = null,
    val referrer: String? = null,
    val isPlaylist: Boolean = false,
    val verificationStatus: VerificationStatus = VerificationStatus.PENDING,
    val quality: String? = null,
    val latencyMs: Long? = null,
    val httpStatusCode: Int? = null,
    val contentType: String? = null,
    val channelCount: Int? = null,
    val detectedResolutions: List<String> = emptyList(),
    val verificationDetail: String = "Sin verificar",
    val lastCheckedAt: Long? = null,
    val isFavorite: Boolean = false
)

data class ParsedM3uChannel(
    val id: String,
    val name: String,
    val streamUrl: String,
    val groupTitle: String,
    val logoUrl: String? = null,
    val country: String = "",
    val tvgId: String? = null,
    val userAgent: String? = null,
    val referrer: String? = null,
    val format: IptvFormat = IptvFormat.fromUrl(streamUrl),
    val verificationStatus: VerificationStatus = VerificationStatus.PENDING,
    val quality: String? = null,
    val latencyMs: Long? = null
)

data class VerificationReport(
    val status: VerificationStatus,
    val httpStatusCode: Int?,
    val latencyMs: Long,
    val contentType: String?,
    val detectedResolutions: List<String>,
    val bestQuality: String?,
    val channelCount: Int?,
    val detail: String,
    val checkedAt: Long
)
