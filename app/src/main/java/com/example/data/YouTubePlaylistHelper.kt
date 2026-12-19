package com.example.data

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class FetchedYouTubeVideo(
  val title: String,
  val url: String,
  val author: String = "",
)

object YouTubePlaylistHelper {

  private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
  private val CHANNEL_ID_REGEX = Regex("^UC[A-Za-z0-9_-]{20,}$")
  private val CHANNEL_ID_PATTERNS =
    listOf(
      Regex(""""channelId"\s*:\s*"(UC[A-Za-z0-9_-]{20,})""""),
      Regex(""""externalId"\s*:\s*"(UC[A-Za-z0-9_-]{20,})""""),
      Regex(""""browseId"\s*:\s*"(UC[A-Za-z0-9_-]{20,})""""),
      Regex("""<meta[^>]+itemprop="identifier"[^>]+content="(UC[A-Za-z0-9_-]{20,})""""),
      Regex("""feeds/videos\.xml\?channel_id=(UC[A-Za-z0-9_-]{20,})"""),
      Regex("""youtube\.com/channel/(UC[A-Za-z0-9_-]{20,})"""),
    )

  private const val BROWSER_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

  internal fun extractChannelIdFromHtml(html: String): String? {
    if (html.isBlank()) return null
    for (pattern in CHANNEL_ID_PATTERNS) {
      val candidate = pattern.find(html)?.groupValues?.getOrNull(1)?.trim()
      if (!candidate.isNullOrBlank() && CHANNEL_ID_REGEX.matches(candidate)) {
        return candidate
      }
    }
    return null
  }

  fun isNetworkAvailable(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }

  fun isValidYouTubeHost(host: String): Boolean {
    val h = host.lowercase()
    return h == "youtube.com" ||
      h == "www.youtube.com" ||
      h == "m.youtube.com" ||
      h == "music.youtube.com" ||
      h == "youtu.be" ||
      h == "www.youtu.be"
  }

  fun extractYouTubeVideoId(rawUrl: String): String? {
    val safe = normalizeSafeHttpUrl(rawUrl)
    if (safe.isEmpty()) return null
    val uri = Uri.parse(safe)
    val host = uri.host.orEmpty().lowercase()
    if (!isValidYouTubeHost(host)) return null

    if (host.endsWith("youtu.be")) {
      val id = uri.pathSegments.firstOrNull().orEmpty().trim()
      return id.takeIf { YOUTUBE_ID_REGEX.matches(it) }
    }

    val vParam = uri.getQueryParameter("v")?.trim().orEmpty()
    if (YOUTUBE_ID_REGEX.matches(vParam)) return vParam

    val segs = uri.pathSegments
    if (segs.size >= 2 && segs[0] in listOf("shorts", "live", "embed")) {
      val id = segs[1].trim()
      if (YOUTUBE_ID_REGEX.matches(id)) return id
    }
    return null
  }

  fun buildSearchQueryUrl(lessonTitle: String, subjectName: String, trackLabel: String): String {
    val query = "$lessonTitle $subjectName $trackLabel شرح".trim()
    val encoded = runCatching { URLEncoder.encode(query, "UTF-8") }.getOrDefault(query)
    return "https://www.youtube.com/results?search_query=$encoded"
  }

  fun openYouTubeLessonSearch(
    context: Context,
    lessonTitle: String,
    subjectName: String,
    trackLabel: String = "تانية بكالوريا",
  ): Boolean {
    val searchUrl = buildSearchQueryUrl(lessonTitle, subjectName, trackLabel)
    return openSafeExternalUrl(context, searchUrl)
  }

  fun openSafeExternalUrl(context: Context, rawUrl: String): Boolean {
    val safe = normalizeSafeHttpUrl(rawUrl)
    if (safe.isEmpty()) return false
    return runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe)))
        true
      }
      .getOrDefault(false)
  }

  suspend fun fetchChannelVideosById(channelId: String): List<FetchedYouTubeVideo> =
    withContext(Dispatchers.IO) {
      val clean = channelId.trim()
      require(clean.isNotEmpty()) { "معرّف القناة غير صالح" }
      val rssUrl =
        "https://www.youtube.com/feeds/videos.xml?channel_id=${URLEncoder.encode(clean, "UTF-8")}"
      fetchRssFeed(rssUrl)
    }

  suspend fun fetchFromYouTubeUrl(rawUrl: String): List<FetchedYouTubeVideo> =
    withContext(Dispatchers.IO) {
      val trimmed = normalizeSafeHttpUrl(rawUrl)
      require(trimmed.isNotEmpty()) { "أدخل رابط يوتيوب صحيح يبدأ بـ https://" }

      val uri = Uri.parse(trimmed)
      val host = uri.host.orEmpty().lowercase()
      require(isValidYouTubeHost(host)) {
        "الرابط يجب أن يكون من موقع يوتيوب الرسمي (youtube.com أو youtu.be)"
      }

      val playlistId = uri.getQueryParameter("list")?.trim().orEmpty()
      if (playlistId.isNotEmpty()) {
        val rssUrl =
          "https://www.youtube.com/feeds/videos.xml?playlist_id=${URLEncoder.encode(playlistId, "UTF-8")}"
        val videos = fetchRssFeed(rssUrl)
        if (videos.isNotEmpty()) return@withContext videos
      }

      val pathSegments = uri.pathSegments
      if (pathSegments.size >= 2 && pathSegments[0] == "channel") {
        val channelId = pathSegments[1].trim()
        val rssUrl =
          "https://www.youtube.com/feeds/videos.xml?channel_id=${URLEncoder.encode(channelId, "UTF-8")}"
        val videos = fetchRssFeed(rssUrl)
        if (videos.isNotEmpty()) return@withContext videos
      }

      val firstSeg = pathSegments.firstOrNull().orEmpty().trim()
      if (firstSeg.startsWith("@")) {
        val decodedHandle = runCatching { java.net.URLDecoder.decode(firstSeg.removePrefix("@"), "UTF-8") }.getOrDefault(firstSeg.removePrefix("@"))
        val encodedHandle = "@" + Uri.encode(decodedHandle)
        val htmlResult =
          runCatching {
            httpGetString(
              urlString = "https://www.youtube.com/$encodedHandle",
              asBrowser = true,
            )
          }
        val html = htmlResult.getOrNull().orEmpty()
        if (htmlResult.isFailure && html.isBlank()) {
          val reason = htmlResult.exceptionOrNull()?.localizedMessage?.take(80).orEmpty()
          error("تعذر الاتصال بصفحة القناة على يوتيوب${if (reason.isNotBlank()) " ($reason)" else ""} — جرّب فتحها في يوتيوب أو أدخل رابط قائمة تشغيل.")
        }
        val channelId = extractChannelIdFromHtml(html)
        if (!channelId.isNullOrBlank()) {
          val videos =
            fetchRssFeed("https://www.youtube.com/feeds/videos.xml?channel_id=${URLEncoder.encode(channelId, "UTF-8")}")
          if (videos.isNotEmpty()) return@withContext videos
          error("لم يتم العثور على فيديوهات عامة حديثة في هذه القناة.")
        }
        error("تعذر استخراج معرّف القناة حالياً من يوتيوب — جرّب فتح القناة في يوتيوب أو أدخل رابط قائمة تشغيل.")
      }

      if (firstSeg == "c" || firstSeg == "user") {
        val htmlResult = runCatching { httpGetString(trimmed, asBrowser = true) }
        val html = htmlResult.getOrNull().orEmpty()
        if (htmlResult.isFailure && html.isBlank()) {
          val reason = htmlResult.exceptionOrNull()?.localizedMessage?.take(80).orEmpty()
          error("تعذر الاتصال بصفحة القناة على يوتيوب${if (reason.isNotBlank()) " ($reason)" else ""} — جرّب فتحها في يوتيوب أو أدخل رابط قائمة تشغيل.")
        }
        val channelId = extractChannelIdFromHtml(html)
        if (!channelId.isNullOrBlank()) {
          val videos =
            fetchRssFeed("https://www.youtube.com/feeds/videos.xml?channel_id=${URLEncoder.encode(channelId, "UTF-8")}")
          if (videos.isNotEmpty()) return@withContext videos
          error("لم يتم العثور على فيديوهات عامة حديثة في هذه القناة.")
        }
        error("تعذر قراءة بيانات القناة حالياً — جرّب فتحها في يوتيوب أو أدخل رابط قائمة تشغيل.")
      }

      val videoId = extractYouTubeVideoId(trimmed)
      require(!videoId.isNullOrBlank()) {
        "هذا الرابط لا يشير إلى فيديو يوتيوب أو قائمة تشغيل أو قناة صالحة"
      }

      val canonicalVideoUrl = "https://www.youtube.com/watch?v=$videoId"
      val oembedUrl =
        "https://www.youtube.com/oembed?url=${URLEncoder.encode(canonicalVideoUrl, "UTF-8")}&format=json"
      val jsonText = httpGetString(oembedUrl)
      val obj = JSONObject(jsonText)
      val title = obj.optString("title").trim()
      val author = obj.optString("author_name").trim()
      require(title.isNotEmpty()) { "تعذر قراءة بيانات هذا الفيديو من يوتيوب" }
      listOf(FetchedYouTubeVideo(title = title, url = canonicalVideoUrl, author = author))
    }

  private fun fetchRssFeed(feedUrl: String): List<FetchedYouTubeVideo> {
    val conn =
      (URL(feedUrl).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 12_000
        instanceFollowRedirects = true
        requestMethod = "GET"
        setRequestProperty("User-Agent", BROWSER_USER_AGENT)
        setRequestProperty("Accept-Language", "ar,en;q=0.8")
      }
    try {
      val code = conn.responseCode
      if (code !in 200..299) {
        val isChannel = "channel_id=" in feedUrl
        val target = if (isChannel) "القناة" else "قائمة التشغيل"
        error("تعذر الوصول إلى $target ($code) — تأكد أنها عامة ومتاحة أو جرّب البحث في يوتيوب.")
      }
      return conn.inputStream.use { parseYouTubeAtomXml(it) }
    } finally {
      conn.disconnect()
    }
  }

  private fun httpGetString(urlString: String, asBrowser: Boolean = false): String {
    val conn =
      (URL(urlString).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 12_000
        instanceFollowRedirects = true
        requestMethod = "GET"
        setRequestProperty("User-Agent", if (asBrowser) BROWSER_USER_AGENT else "DuroosyStudyApp/5.0")
        if (asBrowser) {
          setRequestProperty("Accept-Language", "ar,en;q=0.8")
          setRequestProperty("Cookie", "CONSENT=YES+cb.20210328-17-p0.en+FX+634")
        }
      }
    try {
      if (conn.responseCode !in 200..299) {
        error("تعذر جلب بيانات الفيديو (${conn.responseCode})")
      }
      return conn.inputStream.bufferedReader().use { it.readText() }
    } finally {
      conn.disconnect()
    }
  }

  internal fun parseYouTubeAtomXml(input: InputStream): List<FetchedYouTubeVideo> {
    val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
    val parser = factory.newPullParser().apply { setInput(input, "UTF-8") }

    val items = mutableListOf<FetchedYouTubeVideo>()
    var insideEntry = false
    var feedAuthor = ""
    var currentTitle = ""
    var currentLink = ""
    var currentAuthor = ""
    var currentTag = ""

    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
      when (event) {
        XmlPullParser.START_TAG -> {
          currentTag = parser.name
          if (currentTag == "entry") {
            insideEntry = true
            currentTitle = ""
            currentLink = ""
            currentAuthor = ""
          } else if (insideEntry && currentTag == "link") {
            val href = parser.getAttributeValue(null, "href").orEmpty()
            val rel = parser.getAttributeValue(null, "rel").orEmpty()
            if (href.isNotEmpty() && (rel.isEmpty() || rel == "alternate")) {
              currentLink = href
            }
          }
        }
        XmlPullParser.TEXT -> {
          val text = parser.text.orEmpty()
          if (insideEntry) {
            when (currentTag) {
              "title" -> currentTitle += text
              "name" -> currentAuthor += text
            }
          } else if (currentTag == "name") {
            feedAuthor += text
          }
        }
        XmlPullParser.END_TAG -> {
          if (parser.name == "entry" && insideEntry) {
            val cleanTitle = currentTitle.trim()
            val cleanLink = normalizeSafeHttpUrl(currentLink)
            if (cleanTitle.isNotEmpty() && cleanLink.isNotEmpty()) {
              items.add(
                FetchedYouTubeVideo(
                  title = cleanTitle,
                  url = cleanLink,
                  author = currentAuthor.trim().ifEmpty { feedAuthor.trim() },
                )
              )
            }
            insideEntry = false
          }
          currentTag = ""
        }
      }
      event = parser.next()
    }
    return items
  }
}
