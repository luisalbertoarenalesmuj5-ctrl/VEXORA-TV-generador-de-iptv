package com.example.data.network

import com.example.data.model.IptvFormat
import com.example.data.model.PlayableSourceOption
import com.example.data.model.SeriesEpisode
import com.example.data.model.SeriesSeason
import com.example.data.model.UniversalContentType
import com.example.data.model.UniversalSearchItem
import com.example.data.model.VerificationStatus
import com.example.data.parser.M3uParser
import com.squareup.moshi.JsonReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.BufferedSource
import java.io.IOException
import java.net.URLEncoder

/**
 * Integrates genuine, public, unauthenticated, authorized VOD & Series APIs:
 * 1. Internet Archive (archive.org) - Public-domain & Creative Commons feature films, classic TV, sports.
 * 2. TVMaze (api.tvmaze.com) - Authorized TV Series catalog, covers, seasons, and episode guides.
 * 3. NASA Video Library (images-api.nasa.gov) - Open public-domain space/science documentaries (MP4/HLS).
 */
class VodPublicApiService(
    private val client: OkHttpClient
) {
    suspend fun searchArchiveOrg(
        query: String,
        contentType: UniversalContentType,
        limit: Int = 14,
        page: Int = 1
    ): List<UniversalSearchItem> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val safePage = page.coerceAtLeast(1)
        val luceneClause = buildArchiveLuceneQuery(cleanQuery, contentType)
        val encodedQ = URLEncoder.encode(luceneClause, "UTF-8")
        val url = "https://archive.org/advancedsearch.php" +
            "?q=$encodedQ" +
            "&fl[]=identifier&fl[]=title&fl[]=description&fl[]=year&fl[]=language&fl[]=subject&fl[]=creator" +
            "&sort[]=downloads+desc" +
            "&rows=$limit&page=$safePage&output=json"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "VexoraTV/1.0 (Android)")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Archive.org HTTP ${response.code}")
            }
            val source = response.body?.source() ?: return@use emptyList()
            parseArchiveSearchJson(source, contentType)
        }
    }

    suspend fun resolveArchiveOrgSources(identifier: String): List<PlayableSourceOption> =
        withContext(Dispatchers.IO) {
            val encodedId = URLEncoder.encode(identifier, "UTF-8").replace("+", "%20")
            val url = "https://archive.org/metadata/$encodedId"
            val pageUrl = "https://archive.org/details/$encodedId"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "VexoraTV/1.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Archive.org Metadata HTTP ${response.code}")
                }
                val source = response.body?.source() ?: return@use emptyList()
                parseArchiveMetadataFiles(source, identifier, pageUrl)
            }
        }

    suspend fun searchTvMazeSeries(
        query: String,
        limit: Int = 12,
        page: Int = 1
    ): List<UniversalSearchItem> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().ifBlank { "cosmos" }
        val encodedQ = URLEncoder.encode(cleanQuery, "UTF-8")
        val url = "https://api.tvmaze.com/search/shows?q=$encodedQ"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "VexoraTV/1.0 (Android)")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("TVMaze HTTP ${response.code}")
            }
            val source = response.body?.source() ?: return@use emptyList()
            val all = parseTvMazeSearchJson(source)
            val safePage = page.coerceAtLeast(1)
            val offset = (safePage - 1) * limit
            if (offset >= all.size) emptyList() else all.drop(offset).take(limit)
        }
    }

    suspend fun fetchTvMazeSeasonsAndEpisodes(showId: String): List<SeriesSeason> =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val seasonsDeferred = async { fetchTvMazeSeasons(showId) }
                val episodesDeferred = async { fetchTvMazeEpisodes(showId) }

                val rawSeasons = seasonsDeferred.await()
                val allEpisodes = episodesDeferred.await()
                val groupedBySeason = allEpisodes.groupBy { it.seasonNumber }

                if (rawSeasons.isEmpty() && groupedBySeason.isNotEmpty()) {
                    return@coroutineScope groupedBySeason.entries
                        .sortedBy { it.key }
                        .map { (seasonNum, eps) ->
                            SeriesSeason(
                                seasonNumber = seasonNum,
                                title = "Temporada $seasonNum",
                                episodeCount = eps.size,
                                premiereDate = eps.firstOrNull()?.airDate,
                                episodes = eps.sortedBy { it.episodeNumber }
                            )
                        }
                }

                rawSeasons.map { season ->
                    val eps = groupedBySeason[season.seasonNumber].orEmpty().sortedBy { it.episodeNumber }
                    season.copy(
                        episodeCount = if (eps.isNotEmpty()) eps.size else season.episodeCount,
                        episodes = eps
                    )
                }.sortedBy { it.seasonNumber }
            }
        }

    suspend fun searchNasaVideos(
        query: String,
        limit: Int = 6,
        page: Int = 1
    ): List<UniversalSearchItem> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()

        val safePage = page.coerceAtLeast(1)
        val encodedQ = URLEncoder.encode(cleanQuery, "UTF-8")
        val url = "https://images-api.nasa.gov/search?q=$encodedQ&media_type=video&page=$safePage"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "VexoraTV/1.0 (Android)")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("NASA API HTTP ${response.code}")
            }
            val source = response.body?.source() ?: return@use emptyList()
            parseNasaSearchJson(source).take(limit)
        }
    }

    suspend fun resolveNasaAssetSources(
        collectionUrl: String,
        pageUrl: String? = null
    ): List<PlayableSourceOption> =
        withContext(Dispatchers.IO) {
            val secureUrl = collectionUrl.replace("http://", "https://")
            val request = Request.Builder()
                .url(secureUrl)
                .header("User-Agent", "VexoraTV/1.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val source = response.body?.source() ?: return@use emptyList()
                val urls = mutableListOf<String>()
                JsonReader.of(source).use { reader ->
                    if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            reader.nextStringOrNull()?.let { urls.add(it.replace("http://", "https://")) }
                        }
                        reader.endArray()
                    }
                }
                urls.filter {
                    val lower = it.lowercase()
                    lower.endsWith(".mp4") || lower.endsWith(".m3u8")
                }.sortedByDescending {
                    when {
                        it.contains("orig", ignoreCase = true) -> 3
                        it.contains("medium", ignoreCase = true) -> 2
                        it.endsWith(".m3u8", ignoreCase = true) -> 2
                        else -> 1
                    }
                }.take(4).map { assetUrl ->
                    val fmt = IptvFormat.fromUrl(assetUrl)
                    val qualityLabel = when {
                        assetUrl.contains("orig", ignoreCase = true) -> "Original HD"
                        assetUrl.contains("medium", ignoreCase = true) -> "720p"
                        assetUrl.contains("mobile", ignoreCase = true) -> "480p"
                        fmt == IptvFormat.M3U8 -> "Adaptativo HLS"
                        else -> "MP4"
                    }
                    PlayableSourceOption(
                        id = M3uParser.stableId("nasa:$assetUrl"),
                        label = "${fmt.badge} • $qualityLabel",
                        url = assetUrl,
                        format = fmt,
                        sourceProvider = "NASA Open Video",
                        pageUrl = pageUrl,
                        quality = qualityLabel,
                        isLiveStream = false,
                        verificationStatus = VerificationStatus.PENDING
                    )
                }
            }
        }

    private fun buildArchiveLuceneQuery(
        cleanQuery: String,
        contentType: UniversalContentType
    ): String {
        val baseScope = when (contentType) {
            UniversalContentType.MOVIES -> "(collection:(feature_films) OR collection:(moviesandfilms) OR mediatype:(movies))"
            UniversalContentType.SERIES -> "(mediatype:(movies) AND (collection:(television) OR subject:(series) OR subject:(television) OR title:(episode)))"
            UniversalContentType.SPORTS -> "(mediatype:(movies) AND (subject:(sports) OR collection:(sports) OR title:(football) OR title:(soccer) OR title:(boxing)))"
            else -> "mediatype:(movies)"
        }
        return if (cleanQuery.isBlank()) {
            when (contentType) {
                UniversalContentType.SERIES -> "(collection:(television) AND mediatype:(movies))"
                UniversalContentType.SPORTS -> "(mediatype:(movies) AND subject:(sports))"
                else -> "(collection:(feature_films) AND mediatype:(movies))"
            }
        } else {
            val escaped = cleanQuery.replace("\"", "").replace("(", "").replace(")", "")
            "($escaped) AND $baseScope"
        }
    }

    private fun parseArchiveSearchJson(
        source: BufferedSource,
        requestedType: UniversalContentType
    ): List<UniversalSearchItem> {
        val list = mutableListOf<UniversalSearchItem>()
        JsonReader.of(source).use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                if (reader.nextName() == "response") {
                    reader.beginObject()
                    while (reader.hasNext()) {
                        if (reader.nextName() == "docs") {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                var id = ""
                                var title = ""
                                var desc = ""
                                var year: String? = null
                                var lang: String? = null
                                var creator: String? = null
                                val subjects = mutableListOf<String>()

                                reader.beginObject()
                                while (reader.hasNext()) {
                                    when (reader.nextName()) {
                                        "identifier" -> id = reader.readFirstString().orEmpty()
                                        "title" -> title = reader.readFirstString().orEmpty()
                                        "description" -> desc = stripHtml(reader.readFirstString().orEmpty())
                                        "year" -> year = reader.readFirstString()
                                        "language" -> lang = reader.readFirstString()
                                        "creator" -> creator = reader.readFirstString()
                                        "subject" -> subjects.addAll(reader.readStringList())
                                        else -> reader.skipValue()
                                    }
                                }
                                reader.endObject()

                                if (id.isNotBlank() && title.isNotBlank()) {
                                    val inferredType = when (requestedType) {
                                        UniversalContentType.SERIES -> UniversalContentType.SERIES
                                        UniversalContentType.SPORTS -> UniversalContentType.SPORTS
                                        else -> if (subjects.any { it.contains("series", true) || it.contains("television", true) }) {
                                            UniversalContentType.SERIES
                                        } else {
                                            UniversalContentType.MOVIES
                                        }
                                    }
                                    val encodedArchiveId = URLEncoder.encode(id, "UTF-8").replace("+", "%20")
                                    val archivePageUrl = "https://archive.org/details/$encodedArchiveId"
                                    val poster = "https://archive.org/services/img/$encodedArchiveId"
                                    val cleanDesc = desc.ifBlank {
                                        listOfNotNull(creator, subjects.take(3).joinToString(", ").takeIf { it.isNotBlank() })
                                            .joinToString(" • ")
                                            .ifBlank { "Contenido audiovisual de acceso público autorizado en Internet Archive." }
                                    }
                                    val yearTag = year?.takeIf { it.isNotBlank() }
                                    val langTag = lang?.takeIf { it.isNotBlank() }
                                    val subtitleParts = listOfNotNull(
                                        inferredType.label,
                                        yearTag,
                                        langTag,
                                        "MP4 / VOD"
                                    )

                                    list.add(
                                        UniversalSearchItem(
                                            id = M3uParser.stableId("archive:$id"),
                                            title = title,
                                            subtitle = subtitleParts.joinToString(" • "),
                                            description = cleanDesc,
                                            posterUrl = poster,
                                            pageUrl = archivePageUrl,
                                            year = yearTag,
                                            language = langTag,
                                            countryName = langTag ?: "Dominio Público",
                                            contentType = inferredType,
                                            sourceName = "Internet Archive (Autorizado)",
                                            genres = subjects.take(4),
                                            externalDetailId = "archive:$id",
                                            format = IptvFormat.MP4,
                                            verificationStatus = VerificationStatus.PENDING,
                                            verificationDetail = "Resolviendo URL directa MP4/HLS de la página..."
                                        )
                                    )
                                }
                            }
                            reader.endArray()
                        } else {
                            reader.skipValue()
                        }
                    }
                    reader.endObject()
                } else {
                    reader.skipValue()
                }
            }
            reader.endObject()
        }
        return list
    }

    private fun parseArchiveMetadataFiles(
        source: BufferedSource,
        identifier: String,
        pageUrl: String
    ): List<PlayableSourceOption> {
        val options = mutableListOf<PlayableSourceOption>()
        JsonReader.of(source).use { reader ->
            if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return emptyList()
            reader.beginObject()
            while (reader.hasNext()) {
                if (reader.nextName() == "files" && reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        var fileName = ""
                        var formatName = ""
                        var sizeStr: String? = null
                        var heightStr: String? = null
                        var widthStr: String? = null

                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "name" -> fileName = reader.readFirstString().orEmpty()
                                "format" -> formatName = reader.readFirstString().orEmpty()
                                "size" -> sizeStr = reader.readFirstString()
                                "height" -> heightStr = reader.readFirstString()
                                "width" -> widthStr = reader.readFirstString()
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()

                        val lower = fileName.lowercase()
                        val isPlayable = lower.endsWith(".mp4") ||
                            lower.endsWith(".m4v") ||
                            lower.endsWith(".m3u8") ||
                            lower.endsWith(".webm")
                        if (fileName.isNotBlank() && isPlayable && !lower.contains("_files.xml")) {
                            val encodedPath = fileName.split('/').joinToString("/") { seg ->
                                URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
                            }
                            val encodedId = URLEncoder.encode(identifier, "UTF-8").replace("+", "%20")
                            val downloadUrl = "https://archive.org/download/$encodedId/$encodedPath"
                            val fmt = IptvFormat.fromUrl(downloadUrl)
                            val heightInt = heightStr?.toIntOrNull()
                            val qualityTag = when {
                                heightInt != null && heightInt > 0 -> "${heightInt}p"
                                formatName.contains("512Kb", ignoreCase = true) -> "SD 480p"
                                formatName.contains("h.264", ignoreCase = true) -> "HD MP4"
                                else -> formatName.ifBlank { fmt.badge }
                            }
                            val sizeMb = sizeStr?.toLongOrNull()?.let { bytes ->
                                val mb = bytes / (1024.0 * 1024.0)
                                if (mb >= 1024.0) String.format("%.1f GB", mb / 1024.0)
                                else String.format("%.0f MB", mb)
                            }
                            val resDesc = if (widthStr != null && heightStr != null) "${widthStr}x${heightStr}" else qualityTag
                            options.add(
                                PlayableSourceOption(
                                    id = M3uParser.stableId("arcfile:$downloadUrl"),
                                    label = "${fmt.badge} • $resDesc",
                                    url = downloadUrl,
                                    format = fmt,
                                    sourceProvider = "Internet Archive",
                                    pageUrl = pageUrl,
                                    quality = qualityTag,
                                    sizeLabel = sizeMb,
                                    isLiveStream = false,
                                    verificationStatus = VerificationStatus.PENDING
                                )
                            )
                        }
                    }
                    reader.endArray()
                } else {
                    reader.skipValue()
                }
            }
            reader.endObject()
        }

        // Prioritize H.264 MP4 highest quality first, limit to 6 options
        return options.sortedWith(
            compareByDescending<PlayableSourceOption> { it.format == IptvFormat.MP4 }
                .thenByDescending { it.format == IptvFormat.M3U8 }
                .thenByDescending { it.quality?.replace("p", "")?.toIntOrNull() ?: 0 }
        ).take(6)
    }

    private fun parseTvMazeSearchJson(source: BufferedSource): List<UniversalSearchItem> {
        val list = mutableListOf<UniversalSearchItem>()
        JsonReader.of(source).use { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                var showId = ""
                var name = ""
                var showUrl: String? = null
                var language: String? = null
                var premiered: String? = null
                var summary = ""
                var rating: String? = null
                var posterUrl: String? = null
                var networkName: String? = null
                var countryName = "Internacional"
                val genres = mutableListOf<String>()

                reader.beginObject()
                while (reader.hasNext()) {
                    if (reader.nextName() == "show" && reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "id" -> showId = reader.readFirstString().orEmpty()
                                "url" -> showUrl = reader.readFirstString()?.replace("http://", "https://")
                                "name" -> name = reader.readFirstString().orEmpty()
                                "language" -> language = reader.readFirstString()
                                "premiered" -> premiered = reader.readFirstString()
                                "summary" -> summary = stripHtml(reader.readFirstString().orEmpty())
                                "genres" -> genres.addAll(reader.readStringList())
                                "rating" -> {
                                    if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                        reader.beginObject()
                                        while (reader.hasNext()) {
                                            if (reader.nextName() == "average") {
                                                rating = reader.readFirstString()
                                            } else reader.skipValue()
                                        }
                                        reader.endObject()
                                    } else reader.skipValue()
                                }
                                "image" -> {
                                    if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                        var medium: String? = null
                                        var original: String? = null
                                        reader.beginObject()
                                        while (reader.hasNext()) {
                                            when (reader.nextName()) {
                                                "medium" -> medium = reader.readFirstString()
                                                "original" -> original = reader.readFirstString()
                                                else -> reader.skipValue()
                                            }
                                        }
                                        reader.endObject()
                                        posterUrl = (medium ?: original)?.replace("http://", "https://")
                                    } else reader.skipValue()
                                }
                                "network", "webChannel" -> {
                                    if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                        reader.beginObject()
                                        while (reader.hasNext()) {
                                            when (reader.nextName()) {
                                                "name" -> if (networkName == null) networkName = reader.readFirstString() else reader.skipValue()
                                                "country" -> {
                                                    if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                                        reader.beginObject()
                                                        while (reader.hasNext()) {
                                                            if (reader.nextName() == "name") {
                                                                countryName = reader.readFirstString() ?: countryName
                                                            } else reader.skipValue()
                                                        }
                                                        reader.endObject()
                                                    } else reader.skipValue()
                                                }
                                                else -> reader.skipValue()
                                            }
                                        }
                                        reader.endObject()
                                    } else reader.skipValue()
                                }
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endObject()

                if (showId.isNotBlank() && name.isNotBlank()) {
                    val year = premiered?.take(4)
                    val subtitleParts = listOfNotNull(
                        "Serie",
                        year,
                        networkName,
                        rating?.let { "★ $it" }
                    )
                    val resolvedPageUrl = showUrl ?: "https://www.tvmaze.com/shows/$showId"
                    list.add(
                        UniversalSearchItem(
                            id = M3uParser.stableId("tvmaze:$showId"),
                            title = name,
                            subtitle = subtitleParts.joinToString(" • "),
                            description = summary.ifBlank { "Consulta temporadas, episodios y busca fuentes públicas compatibles para VEXORA TV." },
                            posterUrl = posterUrl,
                            pageUrl = resolvedPageUrl,
                            year = year,
                            language = language,
                            countryName = countryName,
                            contentType = UniversalContentType.SERIES,
                            sourceName = "TVMaze + Fuentes Públicas",
                            genres = genres.take(4),
                            rating = rating,
                            externalDetailId = "tvmaze:$showId",
                            format = IptvFormat.STREAM,
                            verificationStatus = VerificationStatus.PENDING,
                            verificationDetail = "Temporadas, página y fuentes autorizadas disponibles"
                        )
                    )
                }
            }
            reader.endArray()
        }
        return list
    }

    private fun fetchTvMazeSeasons(showId: String): List<SeriesSeason> {
        val request = Request.Builder()
            .url("https://api.tvmaze.com/shows/$showId/seasons")
            .header("User-Agent", "VexoraTV/1.0 (Android)")
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val source = response.body?.source() ?: return emptyList()
            val seasons = mutableListOf<SeriesSeason>()
            JsonReader.of(source).use { reader ->
                reader.beginArray()
                while (reader.hasNext()) {
                    var num = 1
                    var name = ""
                    var count = 0
                    var premiere: String? = null
                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "number" -> num = reader.readFirstString()?.toIntOrNull() ?: 1
                            "name" -> name = reader.readFirstString().orEmpty()
                            "episodeOrder" -> count = reader.readFirstString()?.toIntOrNull() ?: 0
                            "premiereDate" -> premiere = reader.readFirstString()
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()
                    seasons.add(
                        SeriesSeason(
                            seasonNumber = num,
                            title = if (name.isNotBlank()) "Temp. $num: $name" else "Temporada $num",
                            episodeCount = count,
                            premiereDate = premiere,
                            episodes = emptyList()
                        )
                    )
                }
                reader.endArray()
            }
            seasons
        }
    }

    private fun fetchTvMazeEpisodes(showId: String): List<SeriesEpisode> {
        val request = Request.Builder()
            .url("https://api.tvmaze.com/shows/$showId/episodes")
            .header("User-Agent", "VexoraTV/1.0 (Android)")
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val source = response.body?.source() ?: return emptyList()
            val episodes = mutableListOf<SeriesEpisode>()
            JsonReader.of(source).use { reader ->
                reader.beginArray()
                while (reader.hasNext()) {
                    var epId = ""
                    var epUrl: String? = null
                    var name = ""
                    var season = 1
                    var number = 1
                    var airdate: String? = null
                    var runtime: Int? = null
                    var thumb: String? = null
                    var summary = ""

                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "id" -> epId = reader.readFirstString().orEmpty()
                            "url" -> epUrl = reader.readFirstString()?.replace("http://", "https://")
                            "name" -> name = reader.readFirstString().orEmpty()
                            "season" -> season = reader.readFirstString()?.toIntOrNull() ?: 1
                            "number" -> number = reader.readFirstString()?.toIntOrNull() ?: 1
                            "airdate" -> airdate = reader.readFirstString()
                            "runtime" -> runtime = reader.readFirstString()?.toIntOrNull()
                            "summary" -> summary = stripHtml(reader.readFirstString().orEmpty())
                            "image" -> {
                                if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                    var medium: String? = null
                                    var original: String? = null
                                    reader.beginObject()
                                    while (reader.hasNext()) {
                                        when (reader.nextName()) {
                                            "medium" -> medium = reader.readFirstString()
                                            "original" -> original = reader.readFirstString()
                                            else -> reader.skipValue()
                                        }
                                    }
                                    reader.endObject()
                                    thumb = (medium ?: original)?.replace("http://", "https://")
                                } else reader.skipValue()
                            }
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()

                    episodes.add(
                        SeriesEpisode(
                            id = epId.ifBlank { "${season}_$number" },
                            seasonNumber = season,
                            episodeNumber = number,
                            title = name.ifBlank { "Episodio $number" },
                            overview = summary.ifBlank { "Sinopsis no disponible." },
                            airDate = airdate,
                            runtimeMinutes = runtime,
                            thumbnailUrl = thumb,
                            pageUrl = epUrl ?: if (epId.isNotBlank()) "https://www.tvmaze.com/episodes/$epId" else null
                        )
                    )
                }
                reader.endArray()
            }
            episodes
        }
    }

    private fun parseNasaSearchJson(source: BufferedSource): List<UniversalSearchItem> {
        val list = mutableListOf<UniversalSearchItem>()
        JsonReader.of(source).use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                if (reader.nextName() == "collection") {
                    reader.beginObject()
                    while (reader.hasNext()) {
                        if (reader.nextName() == "items") {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                var href = ""
                                var nasaId = ""
                                var title = ""
                                var desc = ""
                                var year: String? = null
                                var thumb: String? = null

                                reader.beginObject()
                                while (reader.hasNext()) {
                                    when (reader.nextName()) {
                                        "href" -> href = reader.readFirstString().orEmpty()
                                        "data" -> {
                                            if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                                reader.beginArray()
                                                if (reader.hasNext()) {
                                                    reader.beginObject()
                                                    while (reader.hasNext()) {
                                                        when (reader.nextName()) {
                                                            "nasa_id" -> nasaId = reader.readFirstString().orEmpty()
                                                            "title" -> title = reader.readFirstString().orEmpty()
                                                            "description" -> desc = stripHtml(reader.readFirstString().orEmpty())
                                                            "date_created" -> year = reader.readFirstString()?.take(4)
                                                            else -> reader.skipValue()
                                                        }
                                                    }
                                                    reader.endObject()
                                                }
                                                while (reader.hasNext()) reader.skipValue()
                                                reader.endArray()
                                            } else reader.skipValue()
                                        }
                                        "links" -> {
                                            if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                                reader.beginArray()
                                                while (reader.hasNext()) {
                                                    var linkHref: String? = null
                                                    var rel: String? = null
                                                    reader.beginObject()
                                                    while (reader.hasNext()) {
                                                        when (reader.nextName()) {
                                                            "href" -> linkHref = reader.readFirstString()
                                                            "rel" -> rel = reader.readFirstString()
                                                            else -> reader.skipValue()
                                                        }
                                                    }
                                                    reader.endObject()
                                                    if (rel == "preview" && thumb == null) {
                                                        thumb = linkHref?.replace("http://", "https://")
                                                    }
                                                }
                                                reader.endArray()
                                            } else reader.skipValue()
                                        }
                                        else -> reader.skipValue()
                                    }
                                }
                                reader.endObject()

                                if (title.isNotBlank() && href.isNotBlank()) {
                                    val nasaPageUrl = if (nasaId.isNotBlank()) {
                                        "https://images.nasa.gov/details/${URLEncoder.encode(nasaId, "UTF-8").replace("+", "%20")}"
                                    } else {
                                        href.replace("http://", "https://")
                                    }
                                    list.add(
                                        UniversalSearchItem(
                                            id = M3uParser.stableId("nasa:$href"),
                                            title = title,
                                            subtitle = listOfNotNull("Documental", year, "MP4 / HLS").joinToString(" • "),
                                            description = desc.ifBlank { "Video de dominio público de la biblioteca multimedia NASA." },
                                            posterUrl = thumb,
                                            pageUrl = nasaPageUrl,
                                            year = year,
                                            language = "English",
                                            countryName = "Dominio Público",
                                            contentType = UniversalContentType.MOVIES,
                                            sourceName = "NASA Open Video",
                                            genres = listOf("Documental", "Ciencia"),
                                            externalDetailId = "nasa:$href",
                                            format = IptvFormat.MP4,
                                            verificationStatus = VerificationStatus.PENDING,
                                            verificationDetail = "Resolviendo URL directa MP4/HLS de la página..."
                                        )
                                    )
                                }
                            }
                            reader.endArray()
                        } else reader.skipValue()
                    }
                    reader.endObject()
                } else reader.skipValue()
            }
            reader.endObject()
        }
        return list
    }

    private fun stripHtml(raw: String): String {
        return raw.replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun JsonReader.nextStringOrNull(): String? {
        return when (peek()) {
            JsonReader.Token.NULL -> {
                nextNull<Unit>()
                null
            }
            JsonReader.Token.STRING -> nextString()
            JsonReader.Token.NUMBER -> nextString()
            JsonReader.Token.BOOLEAN -> nextBoolean().toString()
            else -> {
                skipValue()
                null
            }
        }
    }

    private fun JsonReader.readFirstString(): String? {
        return when (peek()) {
            JsonReader.Token.NULL -> {
                nextNull<Unit>()
                null
            }
            JsonReader.Token.STRING -> nextString()
            JsonReader.Token.NUMBER -> nextString()
            JsonReader.Token.BOOLEAN -> nextBoolean().toString()
            JsonReader.Token.BEGIN_ARRAY -> {
                var first: String? = null
                beginArray()
                while (hasNext()) {
                    val v = nextStringOrNull()
                    if (first == null && !v.isNullOrBlank()) first = v
                }
                endArray()
                first
            }
            else -> {
                skipValue()
                null
            }
        }
    }

    private fun JsonReader.readStringList(): List<String> {
        return when (peek()) {
            JsonReader.Token.BEGIN_ARRAY -> {
                val res = mutableListOf<String>()
                beginArray()
                while (hasNext()) {
                    nextStringOrNull()?.takeIf { it.isNotBlank() }?.let { res.add(it) }
                }
                endArray()
                res
            }
            JsonReader.Token.STRING -> listOf(nextString())
            else -> {
                skipValue()
                emptyList()
            }
        }
    }
}
