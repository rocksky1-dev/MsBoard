package com.rocksky.msboard.ui.tools

import android.content.Context
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.View
import android.webkit.CookieManager
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rocksky.msboard.audio.SoundEffects
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class MsGameItem(
    val slug: String,
    val title: String,
    val category: String,
    val pageUrl: String,
    val imageUrl: String = ""
)

private object MsGameRepository {
    private val CURATED_3D_GAMES = listOf(
        MsGameItem("subway-surfers", "Subway Surfers", "Runner", "https://poki.com/en/g/subway-surfers"),
        MsGameItem("temple-run-2", "Temple Run 2", "Runner", "https://poki.com/en/g/temple-run-2"),
        MsGameItem("drive-mad", "Drive Mad", "Racing", "https://poki.com/en/g/drive-mad"),
        MsGameItem("drift-hunters", "Drift Hunters", "Racing", "https://poki.com/en/g/drift-hunters"),
        MsGameItem("madalin-stunt-cars-2", "Madalin Stunt Cars 2", "Racing", "https://poki.com/en/g/madalin-stunt-cars-2"),
        MsGameItem("smash-karts", "Smash Karts", "Action", "https://poki.com/en/g/smash-karts"),
        MsGameItem("venge-io", "Venge.io", "Action", "https://poki.com/en/g/venge-io"),
        MsGameItem("combat-reloaded", "Combat Reloaded", "Action", "https://poki.com/en/g/combat-reloaded"),
        MsGameItem("crazy-cars", "Crazy Cars", "Racing", "https://poki.com/en/g/crazy-cars"),
        MsGameItem("parkour-race", "Parkour Race", "Runner", "https://poki.com/en/g/parkour-race"),
        MsGameItem("tunnel-rush", "Tunnel Rush", "Runner", "https://poki.com/en/g/tunnel-rush"),
        MsGameItem("football-legends", "Football Legends", "Sports", "https://poki.com/en/g/football-legends"),
        MsGameItem("cricket-world-cup", "Cricket World Cup", "Sports", "https://poki.com/en/g/cricket-world-cup"),
        MsGameItem("moto-x3m", "Moto X3M", "Racing", "https://poki.com/en/g/moto-x3m"),
        MsGameItem("stunt-car-challenge-3", "Stunt Car Challenge 3", "Racing", "https://poki.com/en/g/stunt-car-challenge-3"),
        MsGameItem("stickman-hook", "Stickman Hook", "Action", "https://poki.com/en/g/stickman-hook")
    )

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun fetchHtml(urlStr: String, timeoutMs: Int = 6000): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13; Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
            )
            setRequestProperty("Accept", "text/html,application/xhtml+xml,application/json;q=0.9,*/*;q=0.8")
        }
        return try {
            val code = conn.responseCode
            if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else ""
        } finally {
            conn.disconnect()
        }
    }

    private fun prettifySlug(slug: String): String {
        return slug.split("-")
            .filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
    }

    private fun parseGamesFromHtml(html: String, defaultCat: String): List<MsGameItem> {
        if (html.isBlank()) return emptyList()
        val found = linkedMapOf<String, MsGameItem>()

        val anchorRegex = Regex(
            """href=["'](?:https://poki\.com)?/en/g/([a-z0-9-]+)["']([^>]*>(?:(?!</a).){0,800})""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val imgRegex = Regex("""(?:src|data-src)=["'](https://img\.poki-cdn\.com[^"']+)["']""", RegexOption.IGNORE_CASE)
        val altRegex = Regex("""alt=["']([^"']{2,60})["']""", RegexOption.IGNORE_CASE)

        for (m in anchorRegex.findAll(html)) {
            val slug = m.groupValues[1].trim()
            if (slug.isBlank() || found.containsKey(slug)) continue
            val chunk = m.groupValues[2]
            val imgUrl = imgRegex.find(chunk)?.groupValues?.get(1)?.replace("&amp;", "&") ?: ""
            val titleRaw = altRegex.find(chunk)?.groupValues?.get(1)?.trim()
                ?.takeIf { !it.contains("poki", ignoreCase = true) }
                ?: prettifySlug(slug)
            found[slug] = MsGameItem(
                slug = slug,
                title = titleRaw,
                category = defaultCat,
                pageUrl = "https://poki.com/en/g/$slug",
                imageUrl = imgUrl
            )
            if (found.size >= 24) break
        }

        if (found.size < 8) {
            val slugRegex = Regex("\"slug\"\\s*:\\s*\"([a-z0-9-]+)\"[^}]{0,220}?\"title\"\\s*:\\s*\"([^\"]{2,60})\"")
            for (m in slugRegex.findAll(html)) {
                val slug = m.groupValues[1].trim()
                val title = m.groupValues[2].trim()
                if (slug.isNotBlank() && !found.containsKey(slug)) {
                    found[slug] = MsGameItem(
                        slug = slug,
                        title = title,
                        category = defaultCat,
                        pageUrl = "https://poki.com/en/g/$slug"
                    )
                }
                if (found.size >= 24) break
            }
        }
        return found.values.toList()
    }

    /**
     * Returns Pair(gamesList, hadNetworkFailure).
     */
    suspend fun search3DGames(query: String, category: String): Pair<List<MsGameItem>, Boolean> = withContext(Dispatchers.IO) {
        val q = query.trim()
        var networkFailed = false
        val liveList = try {
            val url = if (q.isNotBlank()) {
                "https://poki.com/en/search?q=${URLEncoder.encode(q, "UTF-8")}"
            } else {
                "https://poki.com/en/3d"
            }
            val html = fetchHtml(url)
            parseGamesFromHtml(html, if (category == "All 3D") "3D" else category)
        } catch (_: IOException) {
            networkFailed = true
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        if (networkFailed) {
            return@withContext emptyList<MsGameItem>() to true
        }

        val curatedFiltered = CURATED_3D_GAMES.filter { g ->
            val catOk = category == "All 3D" || g.category.equals(category, ignoreCase = true)
            val qOk = q.isBlank() || g.title.contains(q, ignoreCase = true) || g.slug.contains(q.replace(" ", "-"), ignoreCase = true)
            catOk && qOk
        }

        val merged = linkedMapOf<String, MsGameItem>()
        for (g in liveList) merged[g.slug] = g
        for (g in curatedFiltered) {
            val prev = merged[g.slug]
            if (prev == null) {
                merged[g.slug] = g
            } else if (prev.imageUrl.isBlank() && g.imageUrl.isNotBlank()) {
                merged[g.slug] = prev.copy(imageUrl = g.imageUrl)
            }
        }
        merged.values.take(24) to false
    }

    suspend fun loadGameThumbnail(game: MsGameItem): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching {
            var imgUrl = game.imageUrl
            if (imgUrl.isBlank()) {
                val html = fetchHtml(game.pageUrl, timeoutMs = 4500)
                val ogMatch = Regex("""<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .find(html)
                    ?: Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:image["']""", RegexOption.IGNORE_CASE)
                        .find(html)
                imgUrl = ogMatch?.groupValues?.get(1)?.replace("&amp;", "&").orEmpty()
            }
            if (imgUrl.isBlank()) return@withContext null
            val conn = (URL(imgUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4500
                readTimeout = 4500
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val bytes = conn.inputStream.use { it.readBytes() }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}

private const val MSGAME_IMMERSIVE_JS = """
(function() {
  function fitGame() {
    try {
      document.title = 'MsGame';
      var ifr = document.querySelector('iframe#game-element, iframe[src*="poki-gdn"], iframe[src*="poki"], iframe[src*="game"], iframe[allow*="fullscreen"]');
      if (ifr) {
        document.documentElement.style.cssText = 'width:100%!important;height:100%!important;margin:0!important;padding:0!important;overflow:hidden!important;';
        document.body.style.cssText = 'width:100%!important;height:100%!important;margin:0!important;padding:0!important;overflow:hidden!important;background:#000!important;';
        ifr.style.cssText = 'position:fixed!important;inset:0!important;top:0!important;left:0!important;right:0!important;bottom:0!important;width:100%!important;height:100%!important;max-width:100%!important;max-height:100%!important;border:none!important;z-index:2147483647!important;';
        return true;
      }
    } catch (e) {}
    return false;
  }
  fitGame();
  var tries = 0;
  var iv = setInterval(function() {
    tries++;
    if (fitGame() && tries > 8) clearInterval(iv);
    if (tries > 14) clearInterval(iv);
  }, 450);
})();
"""

@Composable
fun GamesHubToolWindow(onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf("All 3D") }
    var isOnline by remember { mutableStateOf(MsGameRepository.isNetworkAvailable(context)) }
    var isLoading by remember { mutableStateOf(false) }
    var games by remember { mutableStateOf<List<MsGameItem>>(emptyList()) }
    var playingGame by remember { mutableStateOf<MsGameItem?>(null) }
    var webLoading by remember { mutableStateOf(false) }
    var webReloadTick by remember { mutableIntStateOf(0) }
    var retryTick by remember { mutableIntStateOf(0) }
    val thumbCache = remember { mutableStateMapOf<String, ImageBitmap>() }

    fun triggerSearch(q: String = searchQuery, cat: String = activeCategory) {
        val onlineNow = MsGameRepository.isNetworkAvailable(context)
        isOnline = onlineNow
        if (!onlineNow) {
            playingGame = null
            games = emptyList()
            return
        }
        scope.launch {
            isLoading = true
            val (list, netFailed) = MsGameRepository.search3DGames(q, cat)
            if (netFailed) {
                isOnline = false
                playingGame = null
                games = emptyList()
            } else {
                games = list
            }
            isLoading = false
        }
    }

    LaunchedEffect(activeCategory, retryTick) {
        triggerSearch(searchQuery, activeCategory)
    }

    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val screenWDp = config.screenWidthDp.toFloat().coerceAtLeast(600f)
    val screenHDp = config.screenHeightDp.toFloat().coerceAtLeast(420f)
    val screenWPx = with(density) { screenWDp.dp.toPx() }
    val screenHPx = with(density) { screenHDp.dp.toPx() }

    var viewMode by remember { mutableStateOf("Full") }
    val maxAvailHDp = (screenHDp - 78f).coerceAtLeast(240f)
    val activeWDp = when (viewMode) {
        "Vertical" -> (maxAvailHDp * 0.58f).coerceIn(250f, 360f)
        "Horizontal" -> (screenWDp * 0.80f).coerceIn(520f, (screenWDp - 20f).coerceAtLeast(520f))
        else -> (screenWDp * 0.96f).coerceIn(580f, (screenWDp - 12f).coerceAtLeast(580f))
    }
    val activeHDp = maxAvailHDp.coerceAtMost(720f)
    val winWPx = with(density) { activeWDp.dp.toPx() }
    val winHPx = with(density) { activeHDp.dp.toPx() }
    val maxX = (screenWPx - winWPx - 8f).coerceAtLeast(8f)
    val maxY = (screenHPx - winHPx - 74f).coerceAtLeast(6f)

    var posX by remember { mutableFloatStateOf(((screenWPx - winWPx) / 2f).coerceIn(8f, maxX)) }
    var posY by remember { mutableFloatStateOf(8f) }
    var localDrag by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(viewMode) {
        posX = ((screenWPx - winWPx) / 2f).coerceIn(8f, maxX)
        posY = 8f
        localDrag = Offset.Zero
    }
    LaunchedEffect(playingGame, webReloadTick) {
        if (playingGame != null && webLoading) {
            delay(4500L)
            webLoading = false
        }
    }

    val winShape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .zIndex(32f)
            .offset {
                IntOffset(posX.coerceIn(8f, maxX).roundToInt(), posY.coerceIn(6f, maxY).roundToInt())
            }
            .graphicsLayer {
                translationX = localDrag.x
                translationY = localDrag.y
            }
            .width(activeWDp.dp)
            .height(activeHDp.dp)
            .shadow(26.dp, winShape, ambientColor = Color(0x440284C7), spotColor = Color(0x330F172A))
            .clip(winShape)
            .background(Brush.verticalGradient(listOf(Color(0xF7FFFFFF), Color(0xF2F8FAFC), Color(0xF5E0F2FE))))
            .border(
                1.5.dp,
                Brush.linearGradient(listOf(Color.White, Color(0xAA7DD3FC), Color(0x6693C5FD))),
                winShape
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Ultra-Slim Single-Row iOS 27 3D Glass Header (Zero Wrapping / Zero Overflow)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(Color(0xE6FFFFFF), Color(0xCCF0F9FF))))
                    .pointerInput(screenWPx, screenHPx, winWPx, winHPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var lastPos = down.position + localDrag
                            var accum = Offset.Zero
                            do {
                                val event = awaitPointerEvent()
                                val ch = event.changes.firstOrNull { it.pressed } ?: break
                                val curPos = ch.position + localDrag
                                val delta = curPos - lastPos
                                lastPos = curPos
                                if (delta != Offset.Zero) {
                                    accum += delta
                                    localDrag += delta
                                }
                                ch.consume()
                            } while (true)
                            if (accum != Offset.Zero) {
                                posX = (posX + accum.x).coerceIn(8f, maxX)
                                posY = (posY + accum.y).coerceIn(6f, maxY)
                                localDrag = Offset.Zero
                            }
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MsGame3DIcon(18.dp)
                Text(
                    text = if (playingGame != null) playingGame!!.title else "MsGame 3D",
                    color = Color(0xFF0F172A),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (playingGame != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFE0F2FE))
                            .border(1.dp, Color(0xFF7DD3FC), RoundedCornerShape(8.dp))
                            .clickable {
                                SoundEffects.playClick()
                                playingGame = null
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text("←", color = Color(0xFF0369A1), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.dp, Color(0xFFCBD5E1), CircleShape)
                            .clickable {
                                SoundEffects.playClick()
                                webLoading = true
                                webReloadTick++
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("↻", color = Color(0xFF0F172A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                // Compact Horizontal | Vertical Switcher (never wraps in mobile width)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFFE2E8F0))
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(9.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Full" to "Full", "Horizontal" to "Horiz", "Vertical" to "Vert").forEach { (mode, shortLbl) ->
                        val active = viewMode == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) Color(0xFF0284C7) else Color.Transparent)
                                .clickable {
                                    SoundEffects.playClick()
                                    viewMode = mode
                                }
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = shortLbl,
                                color = if (active) Color.White else Color(0xFF334155),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(23.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFEE2E2))
                        .border(1.dp, Color(0xFFFCA5A5), CircleShape)
                        .clickable {
                            SoundEffects.playClick()
                            onClose()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CloseCrossIcon(Color(0xFFDC2626), 11.dp)
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFCBD5E1)))
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (playingGame != null) 3.dp else 8.dp)
            ) {
        if (!isOnline) {
            // No Internet Screen
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFEE2E2))
                            .border(1.5.dp, Color(0xFFFCA5A5), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(30.dp)) {
                            val w = size.width
                            val h = size.height
                            drawArc(
                                color = Color(0xFFDC2626),
                                startAngle = 215f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset(w * 0.08f, h * 0.2f),
                                size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.84f),
                                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = Color(0xFFDC2626),
                                startAngle = 220f,
                                sweepAngle = 100f,
                                useCenter = false,
                                topLeft = Offset(w * 0.25f, h * 0.42f),
                                size = androidx.compose.ui.geometry.Size(w * 0.5f, h * 0.5f),
                                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                            )
                            drawCircle(Color(0xFFDC2626), radius = 3.5f, center = Offset(w * 0.5f, h * 0.78f))
                            drawLine(
                                color = Color(0xFFDC2626),
                                start = Offset(w * 0.16f, h * 0.16f),
                                end = Offset(w * 0.84f, h * 0.84f),
                                strokeWidth = 3.8f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    Text(
                        text = "No Internet!",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFDC2626)
                    )
                    Text(
                        text = "Connect to Wi-Fi or mobile data to browse and play 3D games on MsGame.",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.5.sp,
                        color = Color(0xFF475569),
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .shadow(6.dp, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                            .clickable {
                                SoundEffects.playClick()
                                retryTick++
                            }
                            .padding(horizontal = 24.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "↻ Retry",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else if (playingGame != null) {
            // Immersive MsGame 3D Player
            val game = playingGame!!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF060D1A))
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            setBackgroundColor(android.graphics.Color.WHITE)
                            isFocusable = true
                            isFocusableInTouchMode = true
                            requestFocus()
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            settings.userAgentString = "Mozilla/5.0 (Linux; Android 13; Pixel Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.allowContentAccess = true
                            settings.setSupportMultipleWindows(false)
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.allowFileAccess = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            webChromeClient = object : WebChromeClient() {
                                override fun onPermissionRequest(request: android.webkit.PermissionRequest?) {
                                    request?.grant(request.resources)
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val u = request?.url?.toString().orEmpty()
                                    if (u.startsWith("intent:") || u.startsWith("market:") || u.contains("play.google.com") || u.contains("apps.apple.com")) {
                                        return true
                                    }
                                    return false
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                    webLoading = true
                                }

                                override fun onPageCommitVisible(view: WebView?, url: String?) {
                                    view?.evaluateJavascript(MSGAME_IMMERSIVE_JS, null)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    view?.evaluateJavascript(MSGAME_IMMERSIVE_JS, null)
                                    view?.postDelayed({ view.evaluateJavascript(MSGAME_IMMERSIVE_JS, null) }, 800L)
                                    webLoading = false
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        webLoading = false
                                        if (!MsGameRepository.isNetworkAvailable(ctx)) {
                                            isOnline = false
                                            playingGame = null
                                        }
                                    }
                                }
                            }
                            tag = game.slug
                            loadUrl(game.pageUrl)
                        }
                    },
                    update = { wv ->
                        val wantUa = if (viewMode == "Vertical") {
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                        } else {
                            "Mozilla/5.0 (Linux; Android 13; Pixel Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                        }
                        val expectedTag = "${game.slug}#$webReloadTick#$viewMode"
                        if (wv.tag != expectedTag) {
                            wv.settings.userAgentString = wantUa
                            wv.tag = expectedTag
                            wv.loadUrl(game.pageUrl)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                if (webLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xD90B1120)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MsGame3DIcon(42.dp)
                            CircularProgressIndicator(color = Color(0xFF38BDF8), strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                            Text(
                                text = "Launching ${game.title}...",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else {
            // MsGame Search Bar + Categories + 3D Game Cards
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .shadow(2.dp, RoundedCornerShape(12.dp), ambientColor = Color(0x140F172A))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.2.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Canvas(modifier = Modifier.size(15.dp)) {
                            val r = size.minDimension * 0.34f
                            val c = Offset(r + 1f, r + 1f)
                            drawCircle(Color(0xFF64748B), radius = r, center = c, style = Stroke(width = 2.2f))
                            drawLine(
                                Color(0xFF64748B),
                                start = Offset(c.x + r * 0.72f, c.y + r * 0.72f),
                                end = Offset(size.width - 1f, size.height - 1f),
                                strokeWidth = 2.4f,
                                cap = StrokeCap.Round
                            )
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search 3D games on MsGame...",
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF0F172A),
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(Color(0xFF0EA5E9)),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { triggerSearch(searchQuery, activeCategory) }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Text(
                                text = "✕",
                                color = Color(0xFF64748B),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        searchQuery = ""
                                        triggerSearch("", activeCategory)
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .shadow(4.dp, RoundedCornerShape(12.dp), ambientColor = Color(0x330284C7))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                            .clickable {
                                SoundEffects.playClick()
                                triggerSearch(searchQuery, activeCategory)
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Search", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Category Chips
                val cats = listOf("All 3D", "Racing", "Action", "Runner", "Sports")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(cats) { cat ->
                        val sel = activeCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (sel) Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB)))
                                    else SolidColor(Color.White)
                                )
                                .border(1.dp, if (sel) Color(0xFF0284C7) else Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                                .clickable {
                                    SoundEffects.playClick()
                                    activeCategory = cat
                                }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            val catIcon = when (cat) {
                                "Racing" -> "🏎️ "
                                "Action" -> "⚡ "
                                "Runner" -> "🏃 "
                                "Sports" -> "⚽ "
                                else -> "🎮 "
                            }
                            Text(
                                text = "$catIcon$cat",
                                color = if (sel) Color.White else Color(0xFF1E293B),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = Color(0xFF0EA5E9), strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                            Text("Loading MsGame 3D...", fontSize = 12.sp, color = Color(0xFF475569), fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else if (games.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No 3D games found. Try another search!", fontSize = 12.5.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        items(games, key = { it.slug }) { game ->
                            LaunchedEffect(game.slug) {
                                if (!thumbCache.containsKey(game.slug)) {
                                    val bmp = MsGameRepository.loadGameThumbnail(game)
                                    if (bmp != null) thumbCache[game.slug] = bmp
                                }
                            }
                            val thumb = thumbCache[game.slug]

                            Column(
                                modifier = Modifier
                                    .shadow(8.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x280284C7), spotColor = Color(0x1F0F172A))
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9))))
                                    .border(1.3.dp, Brush.linearGradient(listOf(Color.White, Color(0xFFBAE6FD))), RoundedCornerShape(18.dp))
                                    .padding(7.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(82.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF1D4ED8)))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (thumb != null) {
                                        Image(
                                            bitmap = thumb,
                                            contentDescription = game.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        MsGame3DIcon(30.dp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(26.dp)
                                            .align(Alignment.BottomCenter)
                                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x990F172A))))
                                    )
                                    Text(
                                        text = "3D",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xBB0F172A))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                    Text(
                                        text = game.category,
                                        color = Color(0xFFE0F2FE),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(horizontal = 5.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = game.title,
                                    color = Color(0xFF0F172A),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Brush.horizontalGradient(listOf(Color(0xFF22C55E), Color(0xFF16A34A))))
                                        .clickable {
                                            SoundEffects.playClick()
                                            if (!MsGameRepository.isNetworkAvailable(context)) {
                                                isOnline = false
                                                playingGame = null
                                            } else {
                                                webLoading = true
                                                playingGame = game
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("▶ Play", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
            }
        }
        }
    }
}


@Composable
private fun MsGame3DIcon(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = w * 0.42f
        val top = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.86f, cy - r * 0.45f)
            lineTo(cx, cy + r * 0.08f)
            lineTo(cx - r * 0.86f, cy - r * 0.45f)
            close()
        }
        val left = Path().apply {
            moveTo(cx - r * 0.86f, cy - r * 0.45f)
            lineTo(cx, cy + r * 0.08f)
            lineTo(cx, cy + r)
            lineTo(cx - r * 0.86f, cy + r * 0.45f)
            close()
        }
        val right = Path().apply {
            moveTo(cx + r * 0.86f, cy - r * 0.45f)
            lineTo(cx, cy + r * 0.08f)
            lineTo(cx, cy + r)
            lineTo(cx + r * 0.86f, cy + r * 0.45f)
            close()
        }
        drawPath(top, Color(0xFF38BDF8))
        drawPath(left, Color(0xFF0284C7))
        drawPath(right, Color(0xFF2563EB))
    }
}
