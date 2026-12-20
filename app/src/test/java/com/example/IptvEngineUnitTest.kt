package com.example

import com.example.data.model.IptvCategory
import com.example.data.model.IptvContinent
import com.example.data.model.IptvFormat
import com.example.data.model.PlayableSourceOption
import com.example.data.model.SeriesEpisode
import com.example.data.model.UniversalContentType
import com.example.data.model.UniversalSearchItem
import com.example.data.model.VerificationStatus
import com.example.data.model.WorldCountryEntry
import com.example.data.network.PublicIptvDirectory
import com.example.data.network.StreamVerifier
import com.example.data.parser.M3uParser
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import kotlin.concurrent.thread

class IptvEngineUnitTest {

    @Test
    fun parseM3uPlaylist_extractsChannelsMetadataAndHeaders() {
        val sampleM3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="Canal3.gt" tvg-logo="https://example.com/logo.png" group-title="Noticias",Canal 3 Guatemala 1080p
            #EXTVLCOPT:http-user-agent=VexoraAgent/1.0
            https://stream.example.org/gt/canal3.m3u8
            #EXTINF:-1 group-title="Deportes",Deportes Latam HD
            https://stream.example.org/sports/live.m3u8|User-Agent=CustomPlayer
        """.trimIndent()

        val channels = M3uParser.parseM3uPlaylist(sampleM3u, defaultCountry = "Guatemala")

        assertEquals(2, channels.size)
        assertEquals("Canal 3 Guatemala 1080p", channels[0].name)
        assertEquals("Noticias", channels[0].groupTitle)
        assertEquals("VexoraAgent/1.0", channels[0].userAgent)
        assertEquals("1080p FHD", channels[0].quality)
        assertEquals(IptvFormat.M3U8, channels[0].format)

        assertEquals("Deportes Latam HD", channels[1].name)
        assertEquals("CustomPlayer", channels[1].userAgent)
        assertEquals("720p HD", channels[1].quality)
    }

    @Test
    fun inspectContent_detectsMultivariantHlsResolutions() {
        val hlsManifest = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-STREAM-INF:BANDWIDTH=1500000,RESOLUTION=1280x720
            720p.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=4800000,RESOLUTION=1920x1080
            1080p.m3u8
        """.trimIndent()

        val inspection = M3uParser.inspectContent(hlsManifest)

        assertTrue(inspection.isValidPlaylist)
        assertTrue(inspection.isMultivariant)
        assertEquals("1080p FHD", inspection.bestQuality)
        assertEquals(listOf("720p HD", "1080p FHD"), inspection.resolutions)
    }

    @Test
    fun inspectContent_rejectsHtmlErrorPages() {
        val html = "<!DOCTYPE html><html><body>404 Not Found</body></html>"
        val inspection = M3uParser.inspectContent(html)
        assertFalse(inspection.isValidPlaylist)
    }

    @Test
    fun streamVerifier_marksValidHlsActiveAndDeadLinksInactive() = runTest {
        val server = ServerSocket(0)
        val port = server.localPort

        val serverThread = thread(start = true) {
            repeat(2) {
                val socket = server.accept()
                socket.use { s ->
                    val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                    val requestLine = reader.readLine() ?: ""
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }

                    val out = s.getOutputStream()
                    if (requestLine.contains("/live.m3u8")) {
                        val body = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=3000000,RESOLUTION=1280x720\nchunk.m3u8\n"
                        val resp = "HTTP/1.1 200 OK\r\nContent-Type: application/vnd.apple.mpegurl\r\nContent-Length: ${body.toByteArray().size}\r\nConnection: close\r\n\r\n$body"
                        out.write(resp.toByteArray())
                    } else {
                        val body = "Not Found"
                        val resp = "HTTP/1.1 404 Not Found\r\nContent-Type: text/plain\r\nContent-Length: ${body.toByteArray().size}\r\nConnection: close\r\n\r\n$body"
                        out.write(resp.toByteArray())
                    }
                    out.flush()
                }
            }
            server.close()
        }

        val verifier = StreamVerifier(OkHttpClient())

        val activeReport = verifier.verifyUrl("http://127.0.0.1:$port/live.m3u8")
        assertEquals(VerificationStatus.ACTIVE, activeReport.status)
        assertEquals(200, activeReport.httpStatusCode)
        assertEquals("720p HD", activeReport.bestQuality)

        val inactiveReport = verifier.verifyUrl("http://127.0.0.1:$port/dead.m3u8")
        assertEquals(VerificationStatus.INACTIVE, inactiveReport.status)
        assertEquals(404, inactiveReport.httpStatusCode)

        serverThread.join(3000)
    }

    @Test
    fun buildM3uPlaylist_generatesValidExtM3uAndExcludesPlaylists() {
        val items = listOf(
            com.example.data.model.IptvSearchResult(
                id = "1",
                name = "Canal Público GT",
                url = "https://example.org/gt.m3u8",
                format = IptvFormat.M3U8,
                countryCode = "GT",
                countryName = "Guatemala",
                categories = listOf("Noticias"),
                sourceName = "IPTV-org",
                logoUrl = "https://example.org/logo.png",
                userAgent = "Vexora/1.0",
                isPlaylist = false
            ),
            com.example.data.model.IptvSearchResult(
                id = "2",
                name = "Lista Completa",
                url = "https://example.org/all.m3u",
                format = IptvFormat.M3U,
                countryCode = "INT",
                countryName = "Internacional",
                categories = listOf("general"),
                sourceName = "IPTV-org",
                isPlaylist = true
            )
        )

        val generated = M3uParser.buildM3uPlaylist(items)
        val reparsed = M3uParser.parseM3uPlaylist(generated)

        assertTrue(generated.startsWith("#EXTM3U"))
        assertEquals(1, reparsed.size)
        assertEquals("Canal Público GT", reparsed[0].name)
        assertEquals("https://example.org/gt.m3u8", reparsed[0].streamUrl)
        assertEquals("Vexora/1.0", reparsed[0].userAgent)
    }

    @Test
    fun streamVerifier_verifiesMp4RangeStreamViaFtypHeader() = runTest {
        val server = ServerSocket(0)
        val port = server.localPort
        var receivedRangeHeader = false

        val serverThread = thread(start = true) {
            val socket = server.accept()
            socket.use { s ->
                val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.startsWith("Range:", ignoreCase = true)) {
                        receivedRangeHeader = true
                    }
                    if (line.isEmpty()) break
                }

                // Minimal valid MP4 ftyp header bytes
                val mp4Bytes = byteArrayOf(
                    0x00, 0x00, 0x00, 0x18,
                    'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
                    'm'.code.toByte(), 'p'.code.toByte(), '4'.code.toByte(), '2'.code.toByte(),
                    0x00, 0x00, 0x00, 0x00,
                    'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte()
                )
                val headers = "HTTP/1.1 206 Partial Content\r\n" +
                    "Content-Type: video/mp4\r\n" +
                    "Content-Length: ${mp4Bytes.size}\r\n" +
                    "Connection: close\r\n\r\n"
                val out = s.getOutputStream()
                out.write(headers.toByteArray())
                out.write(mp4Bytes)
                out.flush()
            }
            server.close()
        }

        val verifier = StreamVerifier(OkHttpClient())
        val report = verifier.verifyUrl("http://127.0.0.1:$port/movie.mp4")

        assertEquals(VerificationStatus.ACTIVE, report.status)
        assertEquals(206, report.httpStatusCode)
        assertTrue(report.detail.contains("MP4 verificado"))
        assertTrue(receivedRangeHeader)
        assertEquals(IptvFormat.MP4, IptvFormat.fromUrl("https://archive.org/download/demo/film.mp4"))

        serverThread.join(3000)
    }

    @Test
    fun globalDirectory_mapsAllContinentsFlagsAndCountryPlaylists() {
        assertEquals(IptvContinent.AMERICAS, PublicIptvDirectory.continentForCountryCode("GT"))
        assertEquals(IptvContinent.EUROPE, PublicIptvDirectory.continentForCountryCode("ES"))
        assertEquals(IptvContinent.ASIA, PublicIptvDirectory.continentForCountryCode("JP"))
        assertEquals(IptvContinent.AFRICA, PublicIptvDirectory.continentForCountryCode("EG"))
        assertEquals(IptvContinent.OCEANIA, PublicIptvDirectory.continentForCountryCode("AU"))

        assertEquals("🇬🇹", PublicIptvDirectory.countryCodeToFlag("gt"))
        assertEquals("🇯🇵", PublicIptvDirectory.countryCodeToFlag("JP"))

        val japanEntry = WorldCountryEntry(
            code = "JP",
            name = "Japan",
            spanishName = "Japón",
            flag = "🇯🇵",
            continent = IptvContinent.ASIA,
            m3uUrl = "https://iptv-org.github.io/iptv/countries/jp.m3u"
        )
        val playlistResult = PublicIptvDirectory.countryToPlaylistResult(japanEntry, emptySet())
        assertTrue(playlistResult.isPlaylist)
        assertEquals("JP", playlistResult.countryCode)
        assertEquals("https://iptv-org.github.io/iptv/countries/jp.m3u", playlistResult.url)
        assertEquals(IptvFormat.M3U, playlistResult.format)

        assertEquals(
            "https://iptv-org.github.io/iptv/regions/eur.m3u",
            PublicIptvDirectory.m3uEndpointForCategory(IptvCategory.TODAS, IptvContinent.EUROPE)
        )
        assertEquals(
            "https://iptv-org.github.io/iptv/regions/asia.m3u",
            PublicIptvDirectory.m3uEndpointForCategory(IptvCategory.TODAS, IptvContinent.ASIA)
        )
        assertEquals(
            "https://iptv-org.github.io/iptv/regions/afr.m3u",
            PublicIptvDirectory.m3uEndpointForCategory(IptvCategory.TODAS, IptvContinent.AFRICA)
        )
        assertEquals(
            "https://iptv-org.github.io/iptv/regions/oce.m3u",
            PublicIptvDirectory.m3uEndpointForCategory(IptvCategory.TODAS, IptvContinent.OCEANIA)
        )
        assertEquals(
            "https://iptv-org.github.io/iptv/regions/amer.m3u",
            PublicIptvDirectory.m3uEndpointForCategory(IptvCategory.TODAS, IptvContinent.AMERICAS)
        )
    }

    @Test
    fun vodModels_preservePageUrlAndStreamUrlPerSource() {
        val source = PlayableSourceOption(
            id = "src1",
            label = "MP4 • 720p",
            url = "https://archive.org/download/demo_film/demo_720p.mp4",
            format = IptvFormat.MP4,
            sourceProvider = "Internet Archive",
            pageUrl = "https://archive.org/details/demo_film"
        )
        val episode = SeriesEpisode(
            id = "ep1",
            seasonNumber = 1,
            episodeNumber = 1,
            title = "Piloto",
            overview = "Inicio",
            airDate = "2020-01-01",
            runtimeMinutes = 45,
            thumbnailUrl = null,
            pageUrl = "https://www.tvmaze.com/episodes/12345"
        )
        val item = UniversalSearchItem(
            id = "vod1",
            title = "Demo Film",
            subtitle = "Películas • 1968",
            description = "Dominio público",
            pageUrl = "https://archive.org/details/demo_film",
            contentType = UniversalContentType.MOVIES,
            sourceName = "Internet Archive",
            primaryStreamUrl = source.url,
            format = IptvFormat.MP4,
            playableSources = listOf(source)
        )

        assertEquals("https://archive.org/details/demo_film", item.pageUrl)
        assertEquals("https://archive.org/details/demo_film", item.playableSources.first().pageUrl)
        assertEquals("https://archive.org/download/demo_film/demo_720p.mp4", item.primaryStreamUrl)
        assertEquals("https://www.tvmaze.com/episodes/12345", episode.pageUrl)
    }

    @Test
    fun globalSportsDirectory_detectsNetworksAndMapsContinentEndpoints() {
        assertEquals("dazn", PublicIptvDirectory.resolveSportsQueryAlias("danrs"))
        assertEquals("dazn", PublicIptvDirectory.resolveSportsQueryAlias("dazns"))

        assertTrue(PublicIptvDirectory.isSportsQuery("espn"))
        assertTrue(PublicIptvDirectory.isSportsQuery("dazn"))
        assertTrue(PublicIptvDirectory.isSportsQuery("danrs"))
        assertTrue(PublicIptvDirectory.isSportsQuery("deportes"))
        assertTrue(PublicIptvDirectory.isSportsQuery("futbol"))
        assertTrue(PublicIptvDirectory.isSportsQuery("bein sports"))
        assertTrue(PublicIptvDirectory.isSportsQuery("nba"))
        assertTrue(PublicIptvDirectory.isSportsQuery("f1"))
        assertFalse(PublicIptvDirectory.isSportsQuery("noticias"))
        assertFalse(PublicIptvDirectory.isSportsQuery("canal 27"))
        assertFalse(PublicIptvDirectory.isSportsQuery(""))

        // Strict sports-only filter must reject generic channels like Canal 27
        assertFalse(PublicIptvDirectory.isStrictSportsChannel("Canal 27", listOf("General")))
        assertFalse(PublicIptvDirectory.isStrictSportsChannel("Canal 27", listOf("Religious", "News")))
        assertTrue(PublicIptvDirectory.isStrictSportsChannel("ESPN Deportes", listOf("Sports")))
        assertTrue(PublicIptvDirectory.isStrictSportsChannel("DAZN 1", emptyList()))
        assertTrue(PublicIptvDirectory.isStrictSportsChannel("Red Bull TV", listOf("General")))
        assertTrue(PublicIptvDirectory.isStrictSportsChannel("Teledeporte", listOf("Public")))

        // DEPORTES must always route to the dedicated sports-only playlist for every continent
        for (continent in IptvContinent.entries) {
            assertEquals(
                "https://iptv-org.github.io/iptv/categories/sports.m3u",
                PublicIptvDirectory.m3uEndpointForCategory(IptvCategory.DEPORTES, continent)
            )
        }
    }
}
