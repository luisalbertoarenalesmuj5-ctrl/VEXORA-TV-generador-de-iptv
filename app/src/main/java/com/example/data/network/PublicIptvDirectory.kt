package com.example.data.network

import com.example.data.model.IptvCategory
import com.example.data.model.IptvContinent
import com.example.data.model.IptvFormat
import com.example.data.model.IptvSearchResult
import com.example.data.model.WorldCountryEntry
import com.example.data.parser.M3uParser

object PublicIptvDirectory {

    data class PublicSourceEntry(
        val name: String,
        val url: String,
        val countryCode: String,
        val countryName: String,
        val categories: List<String>,
        val appCategories: Set<IptvCategory>,
        val continent: IptvContinent,
        val sourceName: String
    )

    // Real, strictly public and authorized open-source IPTV repositories (IPTV-org & Free-TV)
    val authorizedPlaylists: List<PublicSourceEntry> = listOf(
        PublicSourceEntry(
            name = "IPTV-org Índice Global Completo (Todo el Mundo)",
            url = "https://iptv-org.github.io/iptv/index.m3u",
            countryCode = "GLOBAL",
            countryName = "Global (Todo el Mundo)",
            categories = listOf("global", "mundo", "internacional", "todas", "continentes"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            continent = IptvContinent.ALL,
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Free-TV Global Public Playlist (M3U8)",
            url = "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8",
            countryCode = "GLOBAL",
            countryName = "Global (Todo el Mundo)",
            categories = listOf("global", "mundo", "internacional", "free-tv"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            continent = IptvContinent.ALL,
            sourceName = "Free-TV GitHub Public"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Español / Latinoamérica",
            url = "https://iptv-org.github.io/iptv/languages/spa.m3u",
            countryCode = "LATAM",
            countryName = "Latinoamérica",
            categories = listOf("latinoamerica", "espanol", "america", "general"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.LATINOAMERICA),
            continent = IptvContinent.AMERICAS,
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Europa (Región EUR)",
            url = "https://iptv-org.github.io/iptv/regions/eur.m3u",
            countryCode = "EUR",
            countryName = "Europa",
            categories = listOf("europa", "europe", "internacional"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            continent = IptvContinent.EUROPE,
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Asia (Región ASIA)",
            url = "https://iptv-org.github.io/iptv/regions/asia.m3u",
            countryCode = "ASIA",
            countryName = "Asia",
            categories = listOf("asia", "internacional"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            continent = IptvContinent.ASIA,
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV África (Región AFR)",
            url = "https://iptv-org.github.io/iptv/regions/afr.m3u",
            countryCode = "AFR",
            countryName = "África",
            categories = listOf("africa", "internacional"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            continent = IptvContinent.AFRICA,
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV América (Región AMER)",
            url = "https://iptv-org.github.io/iptv/regions/amer.m3u",
            countryCode = "AMER",
            countryName = "América",
            categories = listOf("america", "americas", "latam", "norteamerica"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.LATINOAMERICA, IptvCategory.INTERNACIONAL),
            continent = IptvContinent.AMERICAS,
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Oceanía (Región OCE)",
            url = "https://iptv-org.github.io/iptv/regions/oce.m3u",
            countryCode = "OCE",
            countryName = "Oceanía",
            categories = listOf("oceania", "australia", "internacional"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            continent = IptvContinent.OCEANIA,
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Guatemala (Oficial Pública)",
            url = "https://iptv-org.github.io/iptv/countries/gt.m3u",
            countryCode = "GT",
            countryName = "Guatemala",
            categories = listOf("general", "latam", "guatemala", "america"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.GUATEMALA, IptvCategory.LATINOAMERICA),
            continent = IptvContinent.AMERICAS,
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV México (Oficial Pública)",
            url = "https://iptv-org.github.io/iptv/countries/mx.m3u",
            countryCode = "MX",
            countryName = "México",
            categories = listOf("general", "latam", "mexico", "america"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.MEXICO, IptvCategory.LATINOAMERICA),
            continent = IptvContinent.AMERICAS,
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Deportes Global (Todo el Mundo)",
            url = "https://iptv-org.github.io/iptv/categories/sports.m3u",
            countryCode = "GLOBAL",
            countryName = "Global (Todos los Continentes)",
            categories = listOf(
                "sports", "deportes", "solo deporte", "global", "mundo", "futbol", "football", "soccer",
                "espn", "dazn", "danrs", "fox", "bein", "eurosport", "sky sports", "tnt sports",
                "claro sports", "tigo sports", "dsports", "red bull", "fifa", "teledeporte",
                "rai sport", "trt spor", "nba", "nfl", "f1", "boxeo", "ufc"
            ),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.DEPORTES, IptvCategory.INTERNACIONAL),
            continent = IptvContinent.ALL,
            sourceName = "IPTV-org Sports Global"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Películas y Cine",
            url = "https://iptv-org.github.io/iptv/categories/movies.m3u",
            countryCode = "GLOBAL",
            countryName = "Internacional",
            categories = listOf("movies", "peliculas", "cine", "global"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.PELICULAS, IptvCategory.INTERNACIONAL),
            continent = IptvContinent.ALL,
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Series y Entretenimiento",
            url = "https://iptv-org.github.io/iptv/categories/series.m3u",
            countryCode = "GLOBAL",
            countryName = "Internacional",
            categories = listOf("series", "entretenimiento", "global"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.SERIES, IptvCategory.INTERNACIONAL),
            continent = IptvContinent.ALL,
            sourceName = "IPTV-org Public M3U"
        ),
        PublicSourceEntry(
            name = "Lista IPTV Noticias Internacionales",
            url = "https://iptv-org.github.io/iptv/categories/news.m3u",
            countryCode = "GLOBAL",
            countryName = "Internacional",
            categories = listOf("news", "noticias", "internacional", "global"),
            appCategories = setOf(IptvCategory.TODAS, IptvCategory.INTERNACIONAL),
            continent = IptvContinent.ALL,
            sourceName = "IPTV-org Public M3U"
        )
    )

    val latamCountryCodes = setOf(
        "GT", "MX", "AR", "BO", "CL", "CO", "CR", "CU", "DO",
        "EC", "SV", "HN", "NI", "PA", "PY", "PE", "PR", "UY", "VE"
    )

    val americasCountryCodes = latamCountryCodes + setOf(
        "US", "CA", "BR", "BZ", "GY", "SR", "HT", "JM", "TT", "BS", "BB", "AW", "CW", "GF"
    )

    val europeCountryCodes = setOf(
        "ES", "FR", "DE", "IT", "GB", "UK", "PT", "NL", "BE", "CH", "AT", "SE", "NO", "DK",
        "FI", "PL", "CZ", "SK", "HU", "RO", "BG", "GR", "IE", "IS", "UA", "RU", "BY", "RS",
        "HR", "SI", "BA", "ME", "MK", "AL", "LT", "LV", "EE", "MD", "LU", "MT", "CY", "AD", "MC", "SM", "VA"
    )

    val asiaCountryCodes = setOf(
        "JP", "KR", "KP", "CN", "TW", "HK", "MO", "IN", "PK", "BD", "LK", "NP", "ID", "MY",
        "SG", "TH", "VN", "PH", "MM", "KH", "LA", "BN", "MN", "KZ", "UZ", "TM", "KG", "TJ",
        "AF", "IR", "IQ", "SA", "AE", "QA", "KW", "BH", "OM", "YE", "JO", "LB", "SY", "IL",
        "PS", "TR", "GE", "AM", "AZ"
    )

    val africaCountryCodes = setOf(
        "EG", "MA", "DZ", "TN", "LY", "ZA", "NG", "KE", "GH", "ET", "TZ", "UG", "SN", "CI",
        "CM", "AO", "MZ", "ZW", "ZM", "BW", "NA", "SD", "SS", "SO", "RW", "BI", "CD", "CG",
        "GA", "GN", "ML", "NE", "BF", "TD", "MR", "MG", "MU", "SC", "CV", "BJ", "TG", "SL", "LR", "GM"
    )

    val oceaniaCountryCodes = setOf(
        "AU", "NZ", "FJ", "PG", "SB", "VU", "WS", "TO", "KI", "FM", "PW", "MH", "NR", "TV", "NC", "PF", "GU"
    )

    val countrySpanishNames = mapOf(
        // Americas
        "GT" to "Guatemala", "MX" to "México", "AR" to "Argentina", "BO" to "Bolivia",
        "CL" to "Chile", "CO" to "Colombia", "CR" to "Costa Rica", "CU" to "Cuba",
        "DO" to "República Dominicana", "EC" to "Ecuador", "SV" to "El Salvador",
        "HN" to "Honduras", "NI" to "Nicaragua", "PA" to "Panamá", "PY" to "Paraguay",
        "PE" to "Perú", "PR" to "Puerto Rico", "UY" to "Uruguay", "VE" to "Venezuela",
        "US" to "Estados Unidos", "CA" to "Canadá", "BR" to "Brasil", "BZ" to "Belice",
        "HT" to "Haití", "JM" to "Jamaica", "TT" to "Trinidad y Tobago",
        // Europe
        "ES" to "España", "GB" to "Reino Unido", "FR" to "Francia", "DE" to "Alemania",
        "IT" to "Italia", "PT" to "Portugal", "NL" to "Países Bajos", "BE" to "Bélgica",
        "CH" to "Suiza", "AT" to "Austria", "SE" to "Suecia", "NO" to "Noruega",
        "DK" to "Dinamarca", "FI" to "Finlandia", "PL" to "Polonia", "CZ" to "Chequia",
        "SK" to "Eslovaquia", "HU" to "Hungría", "RO" to "Rumanía", "BG" to "Bulgaria",
        "GR" to "Grecia", "IE" to "Irlanda", "IS" to "Islandia", "UA" to "Ucrania",
        "RU" to "Rusia", "RS" to "Serbia", "HR" to "Croacia", "SI" to "Eslovenia",
        "LU" to "Luxemburgo", "AL" to "Albania", "RO" to "Rumanía",
        // Asia
        "JP" to "Japón", "KR" to "Corea del Sur", "CN" to "China", "TW" to "Taiwán",
        "HK" to "Hong Kong", "IN" to "India", "PK" to "Pakistán", "ID" to "Indonesia",
        "TH" to "Tailandia", "VN" to "Vietnam", "PH" to "Filipinas", "MY" to "Malasia",
        "SG" to "Singapur", "TR" to "Turquía", "SA" to "Arabia Saudita",
        "AE" to "Emiratos Árabes Unidos", "QA" to "Catar", "IL" to "Israel", "IR" to "Irán",
        "IQ" to "Irak", "KZ" to "Kazajistán", "BD" to "Bangladés", "NP" to "Nepal",
        // Africa
        "EG" to "Egipto", "MA" to "Marruecos", "DZ" to "Argelia", "TN" to "Túnez",
        "ZA" to "Sudáfrica", "NG" to "Nigeria", "KE" to "Kenia", "GH" to "Ghana",
        "ET" to "Etiopía", "SN" to "Senegal", "CM" to "Camerún", "AO" to "Angola",
        "TZ" to "Tanzania", "CI" to "Costa de Marfil", "LY" to "Libia",
        // Oceania
        "AU" to "Australia", "NZ" to "Nueva Zelanda", "FJ" to "Fiyi", "PG" to "Papúa Nueva Guinea",
        // Regions
        "INT" to "Internacional", "GLOBAL" to "Global", "LATAM" to "Latinoamérica"
    )

    val fallbackWorldCountries: List<WorldCountryEntry> by lazy {
        countrySpanishNames
            .filterKeys { it.length == 2 }
            .map { (code, spanish) ->
                WorldCountryEntry(
                    code = code,
                    name = spanish,
                    spanishName = spanish,
                    flag = countryCodeToFlag(code),
                    continent = continentForCountryCode(code),
                    m3uUrl = "https://iptv-org.github.io/iptv/countries/${code.lowercase()}.m3u"
                )
            }
            .sortedBy { it.spanishName }
    }

    fun continentForCountryCode(code: String): IptvContinent {
        val upper = code.uppercase()
        return when (upper) {
            in americasCountryCodes -> IptvContinent.AMERICAS
            in europeCountryCodes -> IptvContinent.EUROPE
            in asiaCountryCodes -> IptvContinent.ASIA
            in africaCountryCodes -> IptvContinent.AFRICA
            in oceaniaCountryCodes -> IptvContinent.OCEANIA
            else -> IptvContinent.ALL
        }
    }

    fun countryCodeToFlag(code: String): String {
        val upper = code.uppercase()
        if (upper.length != 2 || !upper.all { it in 'A'..'Z' }) return "🌐"
        val first = Character.codePointAt(upper, 0) - 'A'.code + 0x1F1E6
        val second = Character.codePointAt(upper, 1) - 'A'.code + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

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

    fun countryToPlaylistResult(country: WorldCountryEntry, favoriteUrls: Set<String>): IptvSearchResult {
        val label = if (country.spanishName.equals(country.name, ignoreCase = true)) {
            country.spanishName
        } else {
            "${country.spanishName} (${country.name})"
        }
        return IptvSearchResult(
            id = M3uParser.stableId("country:${country.code}"),
            name = "${country.flag} Lista IPTV $label",
            url = country.m3uUrl,
            format = IptvFormat.M3U,
            countryCode = country.code,
            countryName = country.spanishName,
            categories = listOf(country.continent.label, country.code, "M3U País"),
            sourceName = "IPTV-org Global Countries",
            isPlaylist = true,
            verificationDetail = "Lista oficial pública de ${country.spanishName} (${country.continent.label})",
            isFavorite = favoriteUrls.contains(country.m3uUrl)
        )
    }

    val sportsSearchKeywords = setOf(
        "deporte", "deportes", "sport", "sports", "espn", "dazn", "danrs", "dazns",
        "fox sports", "tudn", "tyc", "bein", "eurosport", "sky sports", "tnt sports",
        "claro sports", "tigo sports", "directv sports", "dsports", "directv", "win sports",
        "vix deportes", "sportv", "band sports", "teledeporte", "rai sport", "bbc sport",
        "trt spor", "red bull", "redbull", "fifa", "nba", "nfl", "mlb", "nhl",
        "ufc", "mma", "wwe", "aew", "f1", "formula", "motor", "motorsport", "racing",
        "rally", "moto", "futbol", "football", "soccer", "tenis", "tennis", "golf",
        "box", "boxeo", "boxing", "wrestling", "lucha", "cricket", "rugby", "ciclismo",
        "cycling", "olympic", "olimpic", "gol", "goltv", "marca", "supersport",
        "star sports", "sony sports", "cbs sports", "nbc sports", "esport", "esports"
    )

    private val strictSportsNameTokens = listOf(
        "sport", "deport", "espn", "dazn", "danrs", "fox sport", "tudn", "tyc",
        "bein", "eurosport", "sky sport", "tnt sport", "claro sport", "tigo sport",
        "dsports", "directv sport", "win sport", "teledeporte", "rai sport", "bbc sport",
        "trt spor", "red bull tv", "redbull", "fifa", "nba", "nfl", "mlb", "nhl",
        "ufc", "mma", "wwe", "aew", "f1 ", "formula 1", "motorsport", "motorvision",
        "golf channel", "tennis", "boxing", "boxeo", "fight", "combat", "rugby",
        "cricket", "soccer", "futbol", "football", "gol tv", "goltv", "mutv",
        "lfctv", "real madrid tv", "barca", "racing", "rally", "olympic", "olimpic",
        "esport", "atlet", "athlet", "cycling", "ciclismo", "velo", "billiard",
        "snooker", "poker", "outdoor", "hunting", "fishing", "surf", "ski",
        "arena sport", "super sport", "supersport", "star sport", "sony sport",
        "cbs sport", "nbc sport", "abc sport", "band sport", "kbs n sports", "sbs sports"
    )

    private val strictSportsCategoryTokens = listOf(
        "sport", "deport", "athlet", "soccer", "futbol", "football", "racing",
        "motor", "fight", "box", "mma", "ufc", "tennis", "golf", "cricket",
        "rugby", "olymp", "esport", "outdoor"
    )

    fun resolveSportsQueryAlias(normalizedQuery: String): String {
        val q = normalizedQuery.trim()
        return when {
            q == "danrs" || q == "dazns" || q == "dazn sports" || q == "danr" -> "dazn"
            else -> q
        }
    }

    fun isSportsQuery(normalizedQuery: String): Boolean {
        val q = normalizedQuery.trim()
        if (q.isBlank()) return false
        val resolved = resolveSportsQueryAlias(q)
        return sportsSearchKeywords.any { kw ->
            resolved == kw || resolved.contains(kw) || q == kw || q.contains(kw)
        }
    }

    fun isStrictSportsChannel(name: String, groupsOrCategories: Collection<String>): Boolean {
        val lowerCats = groupsOrCategories.map { it.lowercase() }
        if (lowerCats.any { cat -> strictSportsCategoryTokens.any { token -> cat.contains(token) } }) {
            return true
        }
        val lowerName = name.lowercase()
        return strictSportsNameTokens.any { token -> lowerName.contains(token) }
    }

    fun m3uEndpointForCategory(category: IptvCategory, continent: IptvContinent = IptvContinent.ALL): String {
        if (category == IptvCategory.DEPORTES) {
            return "https://iptv-org.github.io/iptv/categories/sports.m3u"
        }
        if (continent != IptvContinent.ALL && category == IptvCategory.TODAS) {
            return when (continent) {
                IptvContinent.AMERICAS -> "https://iptv-org.github.io/iptv/regions/amer.m3u"
                IptvContinent.EUROPE -> "https://iptv-org.github.io/iptv/regions/eur.m3u"
                IptvContinent.ASIA -> "https://iptv-org.github.io/iptv/regions/asia.m3u"
                IptvContinent.AFRICA -> "https://iptv-org.github.io/iptv/regions/afr.m3u"
                IptvContinent.OCEANIA -> "https://iptv-org.github.io/iptv/regions/oce.m3u"
                IptvContinent.ALL -> "https://iptv-org.github.io/iptv/index.m3u"
            }
        }
        return when (category) {
            IptvCategory.TODAS -> "https://iptv-org.github.io/iptv/index.m3u"
            IptvCategory.LATINOAMERICA -> "https://iptv-org.github.io/iptv/languages/spa.m3u"
            IptvCategory.GUATEMALA -> "https://iptv-org.github.io/iptv/countries/gt.m3u"
            IptvCategory.MEXICO -> "https://iptv-org.github.io/iptv/countries/mx.m3u"
            IptvCategory.DEPORTES -> "https://iptv-org.github.io/iptv/categories/sports.m3u"
            IptvCategory.PELICULAS -> "https://iptv-org.github.io/iptv/categories/movies.m3u"
            IptvCategory.SERIES -> "https://iptv-org.github.io/iptv/categories/series.m3u"
            IptvCategory.INTERNACIONAL -> "https://iptv-org.github.io/iptv/categories/news.m3u"
        }
    }
}
