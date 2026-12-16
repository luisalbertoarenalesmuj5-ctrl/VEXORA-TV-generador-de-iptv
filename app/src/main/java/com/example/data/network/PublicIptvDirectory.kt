package com.example.data.network

import com.example.data.model.IptvCategory
import com.example.data.model.IptvFormat
import com.example.data.model.IptvSearchResult
import com.example.data.parser.M3uParser

object PublicIptvDirectory {

    data class PublicSourceEntry(
        val name: String,
        val url: String,
        val countryCode: String,
        val countryName: String,
        val categories: List<String>,
        val appCategories: Set<IptvCategory>,
        val sourceName: String
    )

    // Real, strictly public and authorized open-source IPTV repositories (IPTV-org & Free-TV)
    val authorizedPlaylists: List<PublicSourceEntry> = listOf(
        PublicSourceEntry(
            name = "Lista IPTV Guatemala (Oficial Pública)",
            url = "https://iptv-org.github.io/iptv/countries/gt.m3u",
            countryCode = "GT",
            countryName = "Guatemala",
            categories = listOf("general", "latam", "guatemala"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.GUATEMALA, IptvCategory.LATINOAMERICA),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV México (Oficial Pública)",
            url = "https://iptv-org.github.io/iptv/countries/mx.m3u",
            countryCode = "MX",
            countryName = "México",
            categories = listOf("general", "latam", "mexico"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.MEXICO, IptvCategory.LATINOAMERICA),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Español / Latinoamérica",
            url = "https://iptv-org.github.io/iptv/languages/spa.m3u",
            countryCode = "LATAM",
            countryName = "Latinoamérica",
            categories = listOf("latinoamerica", "espanol", "general"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.LATINOAMERICA),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Deportes en Vivo",
            url = "https://iptv-org.github.io/iptv/categories/sports.m3u",
            countryCode = "INT",
            countryName = "Internacional",
            categories = listOf("sports", "deportes"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.DEPORTES, IptvCategory.INTERNACIONAL),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Películas y Cine",
            url = "https://iptv-org.github.io/iptv/categories/movies.m3u",
            countryCode = "INT",
            countryName = "Internacional",
            categories = listOf("movies", "peliculas", "cine"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.PELICULAS, IptvCategory.INTERNACIONAL),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Series y Entretenimiento",
            url = "https://iptv-org.github.io/iptv/categories/series.m3u",
            countryCode = "INT",
            countryName = "Internacional",
            categories = listOf("series", "entretenimiento"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.SERIES, IptvCategory.INTERNACIONAL),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Entretenimiento General",
            url = "https://iptv-org.github.io/iptv/categories/entertainment.m3u",
            countryCode = "INT",
            countryName = "Internacional",
            categories = listOf("entertainment", "series", "entretenimiento"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.SERIES, IptvCategory.INTERNACIONAL),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Colombia (Pública)",
            url = "https://iptv-org.github.io/iptv/countries/co.m3u",
            countryCode = "CO",
            countryName = "Colombia",
            categories = listOf("latam", "colombia"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.LATINOAMERICA),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Argentina (Pública)",
            url = "https://iptv-org.github.io/iptv/countries/ar.m3u",
            countryCode = "AR",
            countryName = "Argentina",
            categories = listOf("latam", "argentina"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.LATINOAMERICA),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Chile (Pública)",
            url = "https://iptv-org.github.io/iptv/countries/cl.m3u",
            countryCode = "CL",
            countryName = "Chile",
            categories = listOf("latam", "chile"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.LATINOAMERICA),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Perú (Pública)",
            url = "https://iptv-org.github.io/iptv/countries/pe.m3u",
            countryCode = "PE",
            countryName = "Perú",
            categories = listOf("latam", "peru"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.LATINOAMERICA),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV El Salvador (Pública)",
            url = "https://iptv-org.github.io/iptv/countries/sv.m3u",
            countryCode = "SV",
            countryName = "El Salvador",
            categories = listOf("latam", "el salvador"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.LATINOAMERICA),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Honduras (Pública)",
            url = "https://iptv-org.github.io/iptv/countries/hn.m3u",
            countryCode = "HN",
            countryName = "Honduras",
            categories = listOf("latam", "honduras"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.LATINOAMERICA),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Costa Rica (Pública)",
            url = "https://iptv-org.github.io/iptv/countries/cr.m3u",
            countryCode = "CR",
            countryName = "Costa Rica",
            categories = listOf("latam", "costa rica"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.LATINOAMERICA),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV España (Pública)",
            url = "https://iptv-org.github.io/iptv/countries/es.m3u",
            countryCode = "ES",
            countryName = "España",
            categories = listOf("internacional", "espana"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Estados Unidos (Pública)",
            url = "https://iptv-org.github.io/iptv/countries/us.m3u",
            countryCode = "US",
            countryName = "Estados Unidos",
            categories = listOf("internacional", "usa"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Noticias Internacionales",
            url = "https://iptv-org.github.io/iptv/categories/news.m3u",
            countryCode = "INT",
            countryName = "Internacional",
            categories = listOf("news", "noticias", "internacional"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Free-TV Global Public Playlist (M3U8)",
            url = "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8",
            countryCode = "INT",
            countryName = "Internacional",
            categories = listOf("global", "internacional", "free-tv"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            sourceName = "Free-TV GitHub Public"
        ),
        PublicSourceEntry(
            name = "IPTV-org Índice Global Completo",
            url = "https://iptv-org.github.io/iptv/index.m3u",
            countryCode = "INT",
            countryName = "Internacional",
            categories = listOf("global", "internacional", "todas"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            sourceName = "IPTV-org Public M3U"
        )
    )

    val latamCountryCodes = setOf(
        "GT", "MX", "AR", "BO", "CL", "CO", "CR", "CU", "DO",
        "EC", "SV", "HN", "NI", "PA", "PY", "PE", "PR", "UY", "VE"
    )

    val countrySpanishNames = mapOf(
        "GT" to "Guatemala",
        "MX" to "México",
        "AR" to "Argentina",
        "BO" to "Bolivia",
        "CL" to "Chile",
        "CO" to "Colombia",
        "CR" to "Costa Rica",
        "CU" to "Cuba",
        "DO" to "República Dominicana",
        "EC" to "Ecuador",
        "SV" to "El Salvador",
        "HN" to "Honduras",
        "NI" to "Nicaragua",
        "PA" to "Panamá",
        "PY" to "Paraguay",
        "PE" to "Perú",
        "PR" to "Puerto Rico",
        "UY" to "Uruguay",
        "VE" to "Venezuela",
        "ES" to "España",
        "US" to "Estados Unidos",
        "GB" to "Reino Unido",
        "FR" to "Francia",
        "DE" to "Alemania",
        "IT" to "Italia",
        "BR" to "Brasil",
        "CA" to "Canadá",
        "JP" to "Japón",
        "INT" to "Internacional",
        "LATAM" to "Latinoamérica"
    )

    fun toSearchResult(entry: PublicSourceEntry, favoriteUrls: Set<String>): IptvSearchResult {
        return IptvSearchResult(
            id = M3uParser.stableId("playlist:${entry.url}"),
            name = entry.name,
            url = entry.url,
            format = IptvFormat.fromUrl(entry.url),
            countryCode = entry.countryCode,
            countryName = entry.countryName,
            categories = entry.categories,
            sourceName = entry.sourceName,
            isPlaylist = true,
            verificationDetail = "Lista pública autorizada lista para verificar",
            isFavorite = favoriteUrls.contains(entry.url)
        )
    }

    fun m3uEndpointForCategory(category: IptvCategory): String = when (category) {
        IptvCategory.TODAS -> "https://iptv-org.github.io/iptv/languages/spa.m3u"
        IptvCategory.LATINOAMERICA -> "https://iptv-org.github.io/iptv/languages/spa.m3u"
        IptvCategory.GUATEMALA -> "https://iptv-org.github.io/iptv/countries/gt.m3u"
        IptvCategory.MEXICO -> "https://iptv-org.github.io/iptv/countries/mx.m3u"
        IptvCategory.DEPORTES -> "https://iptv-org.github.io/iptv/categories/sports.m3u"
        IptvCategory.PELICULAS -> "https://iptv-org.github.io/iptv/categories/movies.m3u"
        IptvCategory.SERIES -> "https://iptv-org.github.io/iptv/categories/series.m3u"
        IptvCategory.INTERNACIONAL -> "https://iptv-org.github.io/iptv/categories/news.m3u"
    }
}
