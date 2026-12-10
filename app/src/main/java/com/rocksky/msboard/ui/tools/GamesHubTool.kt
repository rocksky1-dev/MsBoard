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
  try {
    document.title = 'MsGame';
    var ifr = document.querySelector('iframe#game-element, iframe[src*="poki-gdn"]');
    if (ifr && ifr.scrollIntoView) {
      ifr.scrollIntoView({ behavior: 'instant', block: 'center' });
    }
  } catch (e) {}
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

    var isFitScreen by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf("Horizontal") }
    var customWDp by remember { mutableFloatStateOf(if (playingGame != null) 720f else 580f) }
    var customHDp by remember { mutableFloatStateOf(if (playingGame != null) 470f else 450f) }

    val activeWDp = if (isFitScreen) (screenWDp - 20f).coerceAtLeast(420f) else customWDp.coerceIn(360f, (screenWDp - 20f).coerceAtLeast(360f))
    val activeHDp = if (isFitScreen) (screenHDp - 86f).coerceAtLeast(300f) else customHDp.coerceIn(280f, (screenHDp - 86f).coerceAtLeast(280f))
    val winWPx = with(density) { activeWDp.dp.toPx() }
    val winHPx = with(density) { activeHDp.dp.toPx() }
    val maxX = (screenWPx - winWPx - 8f).coerceAtLeast(8f)
    val maxY = (screenHPx - winHPx - 76f).coerceAtLeast(8f)

    var posX by remember { mutableFloatStateOf(((screenWPx - winWPx) / 2f).coerceIn(10f, maxX)) }
    var posY by remember { mutableFloatStateOf(12f) }

    LaunchedEffect(playingGame, webReloadTick) {
        if (playingGame != null && webLoading) {
            delay(4500L)
            webLoading = false
        }
    }

    Box(
        modifier = Modifier
            .zIndex(32f)
            .offset {
                if (isFitScreen) IntOffset(with(density) { 10.dp.roundToPx() }, with(density) { 8.dp.roundToPx() })
                else IntOffset(posX.coerceIn(8f, maxX).roundToInt(), posY.coerceIn(8f, maxY).roundToInt())
            }
            .width(activeWDp.dp)
            .height(activeHDp.dp)
            .shadow(22.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x402563EB))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xF8FFFFFF), Color(0xECF0F6FF), Color(0xE8E6F0FF))))
            .border(1.4.dp, Brush.verticalGradient(listOf(Color.White, Color(0x9993C5FD))), RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Draggable Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(Color(0xCCEEF5FF), Color(0xCCE0ECFF))))
                    .pointerInput(screenWPx, screenHPx, winWPx, winHPx, isFitScreen) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            if (!isFitScreen) {
                                posX = (posX + dragAmount.x).coerceIn(8f, maxX)
                                posY = (posY + dragAmount.y).coerceIn(8f, maxY)
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                MsGame3DIcon(21.dp)
                Text(
                    text = if (playingGame != null) "MsGame • ${playingGame!!.title}" else "MsGame — 3D Arcade",
                    color = Color(0xFF0F172A),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (playingGame != null) {
                    Text(
                        text = "← MsGame",
                        color = Color(0xFF1D4ED8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFDBEAFE))
                            .clickable {
                                SoundEffects.playClick()
                                playingGame = null
                            }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                    Text(
                        text = "↻",
                        color = Color(0xFF0F172A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                            .clickable {
                                SoundEffects.playClick()
                                webLoading = true
                                webReloadTick++
                            }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                // 2-Mode Orientation Selector: Horizontal | Vertical
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color.White.copy(alpha = 0.88f))
                        .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(9.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Horizontal", "Vertical").forEach { mode ->
                        val active = viewMode == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) Color(0xFF2563EB) else Color.Transparent)
                                .clickable {
                                    SoundEffects.playClick()
                                    viewMode = mode
                                    isFitScreen = false
                                    if (mode == "Horizontal") {
                                        customWDp = (screenWDp * 0.78f).coerceIn(580f, (screenWDp - 24f).coerceAtLeast(580f))
                                        customHDp = (screenHDp - 100f).coerceIn(380f, 520f)
                                    } else {
                                        customWDp = 390f.coerceAtMost((screenWDp - 24f).coerceAtLeast(360f))
                                        customHDp = (screenHDp - 86f).coerceIn(420f, 640f)
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = mode,
                                color = if (active) Color.White else Color(0xFF1E3A8A),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Size − / + / Screen Fit controls
                Text(
                    text = "−",
                    color = Color(0xFF1E293B),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(7.dp))
                        .clickable {
                            isFitScreen = false
                            customWDp = (customWDp - 65f).coerceIn(360f, screenWDp - 20f)
                            customHDp = (customHDp - 45f).coerceIn(280f, screenHDp - 86f)
                        }
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
                Text(
                    text = "+",
                    color = Color(0xFF1E293B),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(7.dp))
                        .clickable {
                            isFitScreen = false
                            customWDp = (customWDp + 65f).coerceIn(360f, screenWDp - 20f)
                            customHDp = (customHDp + 45f).coerceIn(280f, screenHDp - 86f)
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    text = if (isFitScreen) "Restore" else "Fit",
                    color = if (isFitScreen) Color.White else Color(0xFF1D4ED8),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (isFitScreen) Color(0xFF2563EB) else Color(0xFFE0EAFF))
                        .clickable {
                            SoundEffects.playClick()
                            isFitScreen = !isFitScreen
                        }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isOnline) Color(0xFFDCFCE7) else Color(0xFFFEE2E2))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) Color(0xFF16A34A) else Color(0xFFDC2626))
                    )
                    Text(
                        text = if (isOnline) "3D Online" else "Offline",
                        color = if (isOnline) Color(0xFF15803D) else Color(0xFFDC2626),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .shadow(3.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Color(0xFFDBEAFE), CircleShape)
                        .clickable {
                            SoundEffects.playClick()
                            onClose()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CloseCrossIcon(Color(0xFF1E293B), 12.dp)
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x6693C5FD)))
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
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
                    .background(Color.White)
                    .border(1.dp, Color(0xFF7DD3FC))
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
                        val expectedTag = "${game.slug}#$webReloadTick"
                        if (wv.tag != expectedTag) {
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
                            Text(
                                text = cat,
                                color = if (sel) Color.White else Color(0xFF334155),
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
                                    .shadow(5.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x222563EB))
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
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
        if (!isFitScreen) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(26.dp)
                    .clip(RoundedCornerShape(topStart = 10.dp))
                    .background(Color(0x332563EB))
                    .pointerInput(screenWDp, screenHDp) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val dxDp = dragAmount.x / density.density
                            val dyDp = dragAmount.y / density.density
                            customWDp = (customWDp + dxDp).coerceIn(360f, (screenWDp - 20f).coerceAtLeast(360f))
                            customHDp = (customHDp + dyDp).coerceIn(280f, (screenHDp - 86f).coerceAtLeast(280f))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(13.dp)) {
                    drawLine(Color(0xFF2563EB), Offset(3f, size.height - 2f), Offset(size.width - 2f, 3f), strokeWidth = 2f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF0EA5E9), Offset(8f, size.height - 2f), Offset(size.width - 2f, 8f), strokeWidth = 2f, cap = StrokeCap.Round)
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
