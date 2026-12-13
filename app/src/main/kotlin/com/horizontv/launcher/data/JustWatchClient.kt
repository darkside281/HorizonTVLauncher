package com.horizontv.launcher.data

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.horizontv.launcher.model.StreamingOffer
import com.horizontv.launcher.model.StreamingSearchItem
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class StreamingSearchPage(
  val items: List<StreamingSearchItem>,
  val hasNextPage: Boolean = false,
  val endCursor: String? = null,
)

interface StreamingSearchDataSource {
  suspend fun searchTitles(
    query: String,
    countryCode: String = "GB",
    limit: Int = 8,
  ): Result<List<StreamingSearchItem>>

  suspend fun searchTitlesPage(
    query: String,
    countryCode: String = "GB",
    limit: Int = 8,
    afterCursor: String? = null,
    objectTypes: List<String> = emptyList(),
  ): Result<StreamingSearchPage> = searchTitles(query, countryCode, limit).map { StreamingSearchPage(it) }

  suspend fun fetchTrendingTitles(
    countryCode: String = "GB",
    packageShortNames: List<String> = emptyList(),
    limit: Int = 14,
  ): Result<List<StreamingSearchItem>> = Result.success(emptyList())

  suspend fun fetchTrendingTitlesPage(
    countryCode: String = "GB",
    packageShortNames: List<String> = emptyList(),
    objectTypes: List<String> = emptyList(),
    searchQuery: String? = null,
    limit: Int = 20,
    afterCursor: String? = null,
  ): Result<StreamingSearchPage> = fetchTrendingTitles(countryCode, packageShortNames, limit)
    .map { StreamingSearchPage(it) }

  suspend fun downloadPoster(url: String): ImageBitmap?
  suspend fun downloadBackdrop(url: String): ImageBitmap? = downloadPoster(url)
  suspend fun downloadClearLogo(url: String): ImageBitmap? = null
  suspend fun fetchTmdbLogoUrl(tmdbId: String, isShow: Boolean, apiKey: String): String? = null
}

class JustWatchClient : StreamingSearchDataSource {

  override suspend fun searchTitles(
    query: String,
    countryCode: String,
    limit: Int,
  ): Result<List<StreamingSearchItem>> =
    searchTitlesPage(query = query, countryCode = countryCode, limit = limit, afterCursor = null)
      .map { it.items }

  override suspend fun searchTitlesPage(
    query: String,
    countryCode: String,
    limit: Int,
    afterCursor: String?,
    objectTypes: List<String>,
  ): Result<StreamingSearchPage> = withContext(Dispatchers.IO) {
    runCatching {
      val trimmed = query.trim()
      if (trimmed.length < 2) return@runCatching StreamingSearchPage(emptyList())

      val filterObj = JSONObject().apply {
        put("searchQuery", trimmed)
        if (objectTypes.isNotEmpty()) {
          val arr = JSONArray()
          objectTypes.distinct().forEach { arr.put(it) }
          put("objectTypes", arr)
        }
      }
      val payload = JSONObject().apply {
        put("operationName", "GetSuggestedTitles")
        put(
          "variables",
          JSONObject().apply {
            put("country", countryCode.uppercase())
            put("language", "en")
            put("first", limit.coerceIn(1, 20))
            if (!afterCursor.isNullOrBlank()) {
              put("after", afterCursor)
            } else {
              put("after", JSONObject.NULL)
            }
            put("filter", filterObj)
          },
        )
        put("query", SEARCH_GRAPHQL_QUERY)
      }

      val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 9000
        readTimeout = 10000
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "Mozilla/5.0 (Android TV) HorizonTVLauncher/2.3")
      }
      try {
        conn.outputStream.use { out ->
          out.write(payload.toString().toByteArray(Charsets.UTF_8))
        }
        val code = conn.responseCode
        val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
          ?.bufferedReader()
          ?.use { it.readText() }
          .orEmpty()
        if (code !in 200..299) {
          throw IllegalStateException("JustWatch returned HTTP $code")
        }
        parseSearchPage(raw)
      } finally {
        conn.disconnect()
      }
    }
  }

  override suspend fun fetchTrendingTitles(
    countryCode: String,
    packageShortNames: List<String>,
    limit: Int,
  ): Result<List<StreamingSearchItem>> = fetchTrendingTitlesPage(
    countryCode = countryCode,
    packageShortNames = packageShortNames,
    objectTypes = emptyList(),
    limit = limit,
    afterCursor = null,
  ).map { it.items }

  override suspend fun fetchTrendingTitlesPage(
    countryCode: String,
    packageShortNames: List<String>,
    objectTypes: List<String>,
    searchQuery: String?,
    limit: Int,
    afterCursor: String?,
  ): Result<StreamingSearchPage> = withContext(Dispatchers.IO) {
    runCatching {
      val filterObj = JSONObject().apply {
        if (!searchQuery.isNullOrBlank()) {
          put("searchQuery", searchQuery.trim())
        }
        if (packageShortNames.isNotEmpty()) {
          val arr = JSONArray()
          packageShortNames.distinct().forEach { arr.put(it) }
          put("packages", arr)
        }
        if (objectTypes.isNotEmpty()) {
          val arr = JSONArray()
          objectTypes.distinct().forEach { arr.put(it) }
          put("objectTypes", arr)
        }
        put(
          "monetizationTypes",
          JSONArray().apply {
            put("FLATRATE")
            put("FREE")
            put("ADS")
          },
        )
      }
      val payload = JSONObject().apply {
        put("operationName", "GetSuggestedTitles")
        put(
          "variables",
          JSONObject().apply {
            put("country", countryCode.uppercase())
            put("language", "en")
            put("first", limit.coerceIn(1, 30))
            if (!afterCursor.isNullOrBlank()) {
              put("after", afterCursor)
            } else {
              put("after", JSONObject.NULL)
            }
            put("filter", filterObj)
          },
        )
        put("query", SEARCH_GRAPHQL_QUERY)
      }

      val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 9000
        readTimeout = 10000
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "Mozilla/5.0 (Android TV) HorizonTVLauncher/2.5")
      }
      try {
        conn.outputStream.use { out ->
          out.write(payload.toString().toByteArray(Charsets.UTF_8))
        }
        val code = conn.responseCode
        val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
          ?.bufferedReader()
          ?.use { it.readText() }
          .orEmpty()
        if (code !in 200..299) {
          throw IllegalStateException("JustWatch returned HTTP $code")
        }
        parseSearchPage(raw)
      } finally {
        conn.disconnect()
      }
    }
  }

  override suspend fun downloadPoster(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
      val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 6000
        readTimeout = 8000
        setRequestProperty("User-Agent", "Mozilla/5.0 (Android TV) HorizonTVLauncher/2.3")
      }
      try {
        if (conn.responseCode !in 200..299) return@runCatching null
        val bytes = conn.inputStream.use { it.readBytes() }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        var sample = 1
        while (opts.outWidth / sample > 260 || opts.outHeight / sample > 380) {
          sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()
      } finally {
        conn.disconnect()
      }
    }.getOrNull()
  }

  override suspend fun downloadBackdrop(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
      val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 7000
        readTimeout = 10000
        setRequestProperty("User-Agent", "Mozilla/5.0 (Android TV) HorizonTVLauncher/2.5")
      }
      try {
        if (conn.responseCode !in 200..299) return@runCatching null
        val bytes = conn.inputStream.use { it.readBytes() }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        // Reject portrait images so Movie Night Picker only ever renders true landscape fanart
        if (opts.outWidth <= 0 || opts.outHeight <= 0 || opts.outWidth < opts.outHeight) {
          return@runCatching null
        }
        var sample = 1
        while (opts.outWidth / sample > 1440 || opts.outHeight / sample > 810) {
          sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()
      } finally {
        conn.disconnect()
      }
    }.getOrNull()
  }

  override suspend fun downloadClearLogo(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
      val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 6000
        readTimeout = 8000
        setRequestProperty("User-Agent", "Mozilla/5.0 (Android TV) HorizonTVLauncher/2.5")
      }
      try {
        if (conn.responseCode !in 200..299) return@runCatching null
        val bytes = conn.inputStream.use { it.readBytes() }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return@runCatching null
        var sample = 1
        while (opts.outWidth / sample > 720 || opts.outHeight / sample > 260) {
          sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()
      } finally {
        conn.disconnect()
      }
    }.getOrNull()
  }

  override suspend fun fetchTmdbLogoUrl(
    tmdbId: String,
    isShow: Boolean,
    apiKey: String,
  ): String? = withContext(Dispatchers.IO) {
    runCatching {
      val cleanKey = apiKey.trim()
      val cleanId = tmdbId.trim()
      if (cleanKey.isEmpty() || cleanId.isEmpty()) return@runCatching null
      val typePath = if (isShow) "tv" else "movie"
      val isBearer = cleanKey.startsWith("eyJ") && cleanKey.length > 60
      val url = if (isBearer) {
        "https://api.themoviedb.org/3/$typePath/$cleanId/images?include_image_language=en,null"
      } else {
        "https://api.themoviedb.org/3/$typePath/$cleanId/images?api_key=$cleanKey&include_image_language=en,null"
      }
      val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 6000
        readTimeout = 8000
        setRequestProperty("Accept", "application/json")
        if (isBearer) setRequestProperty("Authorization", "Bearer $cleanKey")
      }
      try {
        if (conn.responseCode !in 200..299) return@runCatching null
        val raw = conn.inputStream.bufferedReader().use { it.readText() }
        val logos = JSONObject(raw).optJSONArray("logos") ?: return@runCatching null
        if (logos.length() == 0) return@runCatching null
        // Prefer English PNG logos
        var bestPath: String? = null
        for (i in 0 until logos.length()) {
          val obj = logos.optJSONObject(i) ?: continue
          val path = obj.optString("file_path", "").trim()
          if (path.isEmpty() || path.endsWith(".svg", ignoreCase = true)) continue
          val lang = obj.optString("iso_639_1", "")
          if (bestPath == null) bestPath = path
          if (lang.equals("en", ignoreCase = true)) {
            bestPath = path
            break
          }
        }
        bestPath?.let { "https://image.tmdb.org/t/p/w500$it" }
      } finally {
        conn.disconnect()
      }
    }.getOrNull()
  }

  private fun parseSearchPage(rawJson: String): StreamingSearchPage {
    val root = JSONObject(rawJson)
    val popular = root.optJSONObject("data")
      ?.optJSONObject("popularTitles")
      ?: return StreamingSearchPage(emptyList())
    val pageInfo = popular.optJSONObject("pageInfo")
    val hasNextPage = pageInfo?.optBoolean("hasNextPage", false) ?: false
    val endCursor = pageInfo?.optString("endCursor", "")?.trim()?.ifEmpty { null }
    val edges = popular.optJSONArray("edges")
      ?: return StreamingSearchPage(emptyList(), hasNextPage = false, endCursor = null)

    val results = mutableListOf<StreamingSearchItem>()
    for (i in 0 until edges.length()) {
      val node = edges.optJSONObject(i)?.optJSONObject("node") ?: continue
      val id = node.optString("id", "").trim()
      val objectType = node.optString("objectType", "MOVIE").trim()
      val content = node.optJSONObject("content") ?: continue
      val title = content.optString("title", "").trim()
      if (id.isEmpty() || title.isEmpty()) continue

      val year = content.optInt("originalReleaseYear", 0).takeIf { it > 1800 }
      val runtimeMinutes = if (!content.isNull("runtime")) {
        content.optInt("runtime", 0).takeIf { it > 0 }
      } else {
        null
      }
      val shortDescription = if (!content.isNull("shortDescription")) {
        content.optString("shortDescription", "").trim().replace(Regex("\\s+"), " ").ifEmpty { null }
      } else {
        null
      }
      val genres = buildList {
        val arr = content.optJSONArray("genres")
        if (arr != null) {
          for (g in 0 until arr.length()) {
            val label = arr.optJSONObject(g)?.optString("translation", "")?.trim().orEmpty()
            if (label.isNotEmpty() && label !in this) add(label)
            if (size >= 4) break
          }
        }
      }
      val cast = mutableListOf<String>()
      val directors = mutableListOf<String>()
      val creditsArr = content.optJSONArray("credits")
      if (creditsArr != null) {
        for (c in 0 until creditsArr.length()) {
          val credit = creditsArr.optJSONObject(c) ?: continue
          val role = credit.optString("role", "").trim().uppercase()
          val name = credit.optString("name", "").trim()
          if (name.isEmpty()) continue
          when (role) {
            "ACTOR" -> if (cast.size < 6 && name !in cast) cast.add(name)
            "DIRECTOR" -> if (directors.size < 2 && name !in directors) directors.add(name)
          }
        }
      }
      val ageCertification = if (!content.isNull("ageCertification")) {
        content.optString("ageCertification", "").trim().ifEmpty { null }
      } else {
        null
      }
      val scoring = content.optJSONObject("scoring")
      val imdbScore = scoring
        ?.optDouble("imdbScore", Double.NaN)
        ?.takeIf { !it.isNaN() && it > 0.0 }
        ?.toFloat()
      val tomatoMeter = if (scoring != null && !scoring.isNull("tomatoMeter")) {
        scoring.optInt("tomatoMeter", -1).takeIf { it in 0..100 }
      } else {
        null
      }
      val certifiedFresh = scoring?.optBoolean("certifiedFresh", false) ?: false
      val rawPoster = content.optString("posterUrl", "").trim()
      val posterUrl = if (rawPoster.isNotEmpty()) {
        val resolved = rawPoster
          .replace("{profile}", "s332")
          .replace("{format}", "jpg")
        if (resolved.startsWith("http")) resolved else "https://images.justwatch.com$resolved"
      } else {
        null
      }
      val backdropsArr = content.optJSONArray("backdrops")
      val rawBackdrop = if (backdropsArr != null && backdropsArr.length() > 0) {
        backdropsArr.optJSONObject(0)?.optString("backdropUrl", "")?.trim().orEmpty()
      } else {
        ""
      }
      val backdropUrl = if (rawBackdrop.isNotEmpty()) {
        val resolved = rawBackdrop
          .replace("{profile}", "s1440")
          .replace("{format}", "jpg")
        if (resolved.startsWith("http")) resolved else "https://images.justwatch.com$resolved"
      } else {
        null
      }
      val externalIds = content.optJSONObject("externalIds")
      val imdbId = externalIds?.optString("imdbId", "")?.trim()?.ifEmpty { null }
      val tmdbId = externalIds?.optString("tmdbId", "")?.trim()?.ifEmpty { null }

      val offersArr = node.optJSONArray("offers")
      val offersWebArr = node.optJSONArray("offersWeb")
      val byProvider = LinkedHashMap<String, StreamingOffer>()

      fun processOffers(arr: org.json.JSONArray?) {
        if (arr == null) return
        for (j in 0 until arr.length()) {
          val o = arr.optJSONObject(j) ?: continue
          val pkg = o.optJSONObject("package") ?: continue
          val rawName = pkg.optString("clearName", "").trim()
          val shortName = pkg.optString("shortName", "").trim()
          val monetization = o.optString("monetizationType", "").uppercase()
          if (rawName.isEmpty()) continue

          val normalizedName = normalizeProviderName(rawName, shortName)
          val rawDeeplink = o.optString("deeplinkURL", "").trim().ifEmpty { null }
          val rawWebUrl = o.optString("standardWebURL", "").trim().ifEmpty { null }
          if (rawDeeplink == null && rawWebUrl == null) continue

          val (deeplink, webUrl) = preferOverviewUrl(
            rawDeeplink = rawDeeplink,
            rawWebUrl = rawWebUrl,
          )

          val candidate = StreamingOffer(
            providerName = normalizedName,
            shortName = shortName,
            monetizationType = monetization,
            deeplinkUrl = deeplink,
            webUrl = webUrl,
          )
          val key = normalizedName.lowercase()
          val existing = byProvider[key]
          if (existing == null ||
            offerPriority(candidate) < offerPriority(existing) ||
            (offerPriority(candidate) == offerPriority(existing) && existing.deeplinkUrl == null && candidate.deeplinkUrl != null)
          ) {
            byProvider[key] = candidate
          }
        }
      }

      processOffers(offersArr)
      processOffers(offersWebArr)

      val sortedOffers = byProvider.values
        .sortedBy { offerPriority(it) }

      results.add(
        StreamingSearchItem(
          id = id,
          title = title,
          objectType = objectType,
          year = year,
          runtimeMinutes = runtimeMinutes,
          shortDescription = shortDescription,
          genres = genres,
          cast = cast,
          directors = directors,
          ageCertification = ageCertification,
          imdbScore = imdbScore,
          tomatoMeter = tomatoMeter,
          certifiedFresh = certifiedFresh,
          posterUrl = posterUrl,
          backdropUrl = backdropUrl,
          imdbId = imdbId,
          tmdbId = tmdbId,
          offers = sortedOffers,
        ),
      )
    }
    return StreamingSearchPage(
      items = results,
      hasNextPage = hasNextPage && endCursor != null && results.isNotEmpty(),
      endCursor = endCursor,
    )
  }

  private fun normalizeProviderName(rawName: String, shortName: String): String {
    val trimmed = rawName.trim()
    val lower = trimmed.lowercase()
    val short = shortName.trim().lowercase()
    return when {
      lower == "netflix standard with ads" || lower == "netflix kids" || short == "nfa" || short == "nfk" -> "Netflix"
      lower == "amazon prime video with ads" || short == "pva" -> "Amazon Prime Video"
      lower == "paramount+ amazon channel" || lower == "paramount plus amazon channel" || short == "app" -> "Paramount+ (Prime)"
      lower == "mgm plus amazon channel" || lower == "mgm+ amazon channel" || lower == "mgm amazon channel" || short == "mgp" -> "MGM+ (Prime)"
      lower == "crunchyroll amazon channel" || short == "cra" -> "Crunchyroll (Prime)"
      lower == "discovery+ amazon channel" || short == "adp" -> "Discovery+ (Prime)"
      lower == "shudder amazon channel" || short == "asd" -> "Shudder (Prime)"
      lower == "mubi amazon channel" || short == "amb" -> "MUBI (Prime)"
      lower == "hayu amazon channel" || short == "ahy" -> "Hayu (Prime)"
      lower == "acorntv amazon channel" || lower == "acorn tv amazon channel" || short == "aac" -> "Acorn TV (Prime)"
      lower == "bfi player amazon channel" || short == "abf" -> "BFI Player (Prime)"
      lower == "curzon amazon channel" || short == "cac" -> "Curzon (Prime)"
      lower == "studiocanal presents amazon channel" || short == "soa" -> "Studiocanal (Prime)"
      lower == "hbo max amazon channel" || lower == "max amazon channel" || short == "aho" -> "HBO Max (Prime)"
      lower.endsWith(" amazon channel") -> {
        val prefix = trimmed.substring(0, trimmed.length - " amazon channel".length).trim()
        "$prefix (Prime)"
      }
      lower == "paramount plus" || lower == "paramount plus premium" || lower == "paramount plus basic with ads" ||
        short == "pmp" || short == "ppp" || short == "pba" -> "Paramount+"
      lower == "itvx premium" || short == "itp" -> "ITVX"
      lower == "channel 4 plus" || short == "a4p" -> "Channel 4"
      trimmed == "5" || short == "myf" -> "My5"
      else -> trimmed
    }
  }

  private fun preferOverviewUrl(
    rawDeeplink: String?,
    rawWebUrl: String?,
  ): Pair<String?, String?> {
    var deep = rawDeeplink
    var web = rawWebUrl

    // 1. Amazon Prime Video & Prime Video Channels: use /detail?gti=<gti> (without stream/episode asin) so it opens the Title Overview page
    if (deep != null && deep.contains("watch.amazon.", ignoreCase = true)) {
      val gtiMatch = web?.let { Regex("""[?&]gti=([^&#]+)""").find(it)?.groupValues?.getOrNull(1) }
      deep = if (!gtiMatch.isNullOrBlank()) {
        "intent://watch.amazon.co.uk/detail?gti=$gtiMatch#Intent;package=com.amazon.amazonvideo.livingroom;scheme=https;end"
      } else {
        deep
          .replace("/watch?", "/detail?")
          .replace(Regex("""([?&])time=0&"""), "$1")
          .replace(Regex("""&time=0\b"""), "")
      }
    }
    if (web != null && web.contains("watch.amazon.", ignoreCase = true)) {
      web = web
        .replace("/watch?", "/detail?")
        .replace(Regex("""([?&])time=0&"""), "$1")
        .replace(Regex("""&time=0\b"""), "")
    }

    // 2. Netflix: /title/<id> opens the Movie or Show overview instead of /watch/<id> auto-playback
    if (deep != null && deep.contains("netflix.com/watch/", ignoreCase = true)) {
      deep = deep.replace("/watch/", "/title/", ignoreCase = true)
    }
    if (web != null && web.contains("netflix.com/watch/", ignoreCase = true)) {
      web = web.replace("/watch/", "/title/", ignoreCase = true)
    }

    // 3. Paramount+: strip /video/<episodeId>/<slug> so it opens /shows/<showSlug> (movies already use /movies/<slug>/<id>)
    if (deep != null && deep.contains("paramountplus.com/shows/", ignoreCase = true)) {
      deep = deep
        .replace(Regex("""(/shows/[^/#?]+)/video/[^#?]+"""), "$1")
        .replace(Regex("""(%2Fshows%2F[^;%]+)/video[^;]*""", RegexOption.IGNORE_CASE), "$1")
        .replace(Regex("""(%2Fshows%2F[^;%]+)%2Fvideo[^;]*""", RegexOption.IGNORE_CASE), "$1")
    }
    if (web != null && web.contains("paramountplus.com/shows/", ignoreCase = true)) {
      web = web.replace(Regex("""(/shows/[^/#?]+)/video/[^#?]+"""), "$1")
    }

    // 4. Disney+: use /browse/entity-<id> from standardWebURL instead of /play/<id>
    if (deep != null && deep.contains("disneyplus.com/play/", ignoreCase = true) &&
      web != null && web.contains("disneyplus.com/browse/", ignoreCase = true)
    ) {
      val browsePath = web.substringAfter("://", "").ifEmpty { null }
      if (browsePath != null) {
        deep = deep.replace(Regex("""www\.disneyplus\.com/play/[^#?]+"""), browsePath)
      }
    }

    // 5. Apple TV: convert /episode/<slug>/<epId>?showId=<showId> to /show/<showId> and strip playableId on both movies & shows
    val appleShowId = Regex("""[?&]showId=([a-zA-Z0-9._-]+)""")
      .find(deep.orEmpty())?.groupValues?.getOrNull(1)
      ?: Regex("""[?&]showId=([a-zA-Z0-9._-]+)""").find(web.orEmpty())?.groupValues?.getOrNull(1)
    if (!appleShowId.isNullOrBlank()) {
      if (deep != null && deep.contains("tv.apple.com", ignoreCase = true)) {
        deep = deep.replace(
          Regex("""tv\.apple\.com/([a-z]{2})/episode/[^#]+"""),
          "tv.apple.com/$1/show/$appleShowId",
        )
      }
      if (web != null && web.contains("tv.apple.com", ignoreCase = true)) {
        web = web.replace(
          Regex("""tv\.apple\.com/([a-z]{2})/episode/[^?#]+"""),
          "tv.apple.com/$1/show/$appleShowId",
        )
      }
    }
    if (deep != null && deep.contains("tv.apple.com", ignoreCase = true)) {
      deep = deep.replace(Regex("""([?&])playableId=[^&#]+&?"""), "$1")
        .replace("?#", "#")
        .replace("&#", "#")
        .trimEnd('?', '&')
    }
    if (web != null && web.contains("tv.apple.com", ignoreCase = true)) {
      web = web.replace(Regex("""([?&])playableId=[^&#]+&?"""), "$1").trimEnd('?', '&')
    }

    // 6. ITVX: open the movie/show hub /watch/<slug>/<id> rather than /playvideo?productionId=<id>
    if (web != null && web.contains("itv.com/watch/", ignoreCase = true)) {
      val overviewHub = Regex("""https?://www\.itv\.com/watch/[^/?#]+/[^/?#]+""")
        .find(web)?.value
      if (!overviewHub.isNullOrBlank()) {
        web = overviewHub
        val hostAndPath = overviewHub.substringAfter("://")
        deep = "intent://$hostAndPath#Intent;launchFlags=0x00800000;scheme=https;package=air.ITVMobilePlayer;end"
      }
    }

    // 7. Crunchyroll: JustWatch specifies outdated component com.crunchyroll.crunchyroid/.MainActivity
    //    (actual activity is .main.ui.MainActivity). Strip the component attribute so Android resolves the package's scheme handler.
    if (deep != null && deep.contains("com.crunchyroll.crunchyroid", ignoreCase = true)) {
      deep = deep.replace(Regex("""component=com\.crunchyroll\.crunchyroid/[^;]+;"""), "")
    }

    return deep to web
  }

  private fun offerPriority(offer: StreamingOffer): Int = when (offer.monetizationType) {
    "FLATRATE" -> 0
    "FREE" -> 1
    "ADS" -> 2
    "RENT" -> 3
    "BUY" -> 4
    else -> 5
  }

  companion object {
    private const val ENDPOINT = "https://apis.justwatch.com/graphql"

    private const val SEARCH_GRAPHQL_QUERY = """
      query GetSuggestedTitles(${'$'}country: Country!, ${'$'}language: Language!, ${'$'}first: Int!, ${'$'}after: String, ${'$'}filter: TitleFilter) {
        popularTitles(country: ${'$'}country, first: ${'$'}first, after: ${'$'}after, filter: ${'$'}filter) {
          pageInfo {
            hasNextPage
            endCursor
          }
          edges {
            node {
              id
              objectType
              content(country: ${'$'}country, language: ${'$'}language) {
                title
                originalReleaseYear
                runtime
                shortDescription
                ageCertification
                posterUrl
                backdrops {
                  backdropUrl
                }
                externalIds {
                  imdbId
                  tmdbId
                }
                genres {
                  translation(language: ${'$'}language)
                }
                credits {
                  role
                  name
                }
                scoring {
                  imdbScore
                  tomatoMeter
                  certifiedFresh
                }
              }
              offers(country: ${'$'}country, platform: ANDROID_TV) {
                monetizationType
                presentationType
                standardWebURL
                deeplinkURL(platform: ANDROID_TV)
                package { clearName shortName packageId }
              }
              offersWeb: offers(country: ${'$'}country, platform: WEB) {
                monetizationType
                presentationType
                standardWebURL
                deeplinkURL(platform: WEB)
                package { clearName shortName packageId }
              }
            }
          }
        }
      }
    """
  }
}
