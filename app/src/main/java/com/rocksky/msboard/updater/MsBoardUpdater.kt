package com.rocksky.msboard.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.rocksky.msboard.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

data class UpdateInfo(
    val versionTag: String,
    val releaseName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val sizeBytes: Long,
    val patchUrl: String? = null,
    val patchSizeBytes: Long = 0L,
    val isDeltaPatch: Boolean = false
)

data class UpdateDownloadProgress(
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val statusText: String = "Please wait while we download the latest version."
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val percent: Int
        get() = (fraction * 100f).toInt().coerceIn(0, 100)
}

sealed class UpdateUiState {
    data object Hidden : UpdateUiState()
    data class Available(val info: UpdateInfo) : UpdateUiState()
    data class Downloading(val info: UpdateInfo, val progress: UpdateDownloadProgress) : UpdateUiState()
    data class ReadyToInstall(val info: UpdateInfo, val apkFile: File) : UpdateUiState()
    data class Error(val info: UpdateInfo, val message: String) : UpdateUiState()
}

object MsBoardUpdater {
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/rocksky1-dev/MsBoard/releases/latest"

    fun getCurrentVersionName(context: Context): String = try {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
    } catch (_: Exception) {
        "1.0.0"
    }

    fun compareVersions(remoteTag: String, localVersion: String): Int {
        val rParts = remoteTag.trim().removePrefix("v").removePrefix("V")
            .split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val lParts = localVersion.trim().removePrefix("v").removePrefix("V")
            .split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    suspend fun checkForUpdate(context: Context): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MsBoard-Android-Updater")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@runCatching null
            }
            val bodyStr = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val obj = JSONObject(bodyStr)
            val tag = obj.optString("tag_name", "").trim()
            if (tag.isBlank()) return@runCatching null
            val localVer = getCurrentVersionName(context)
            if (compareVersions(tag, localVer) <= 0) return@runCatching null

            val cleanLocal = localVer.trim().removePrefix("v").removePrefix("V")
            val expectedPatch1 = "MsBoard-patch-from-v$cleanLocal.bsdiff"
            val expectedPatch2 = "MsBoard-patch-from-$cleanLocal.bsdiff"

            val assets = obj.optJSONArray("assets") ?: return@runCatching null
            var apkUrl = ""
            var apkSize = 0L
            var patchUrl: String? = null
            var patchSize = 0L
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (name.equals(expectedPatch1, ignoreCase = true) || name.equals(expectedPatch2, ignoreCase = true)) {
                    patchUrl = asset.optString("browser_download_url", "")
                    patchSize = asset.optLong("size", 0L)
                } else if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "")
                    apkSize = asset.optLong("size", 0L)
                }
            }
            if (apkUrl.isBlank()) return@runCatching null
            val usePatch = !patchUrl.isNullOrBlank() && patchSize > 0L

            UpdateInfo(
                versionTag = tag,
                releaseName = obj.optString("name", tag).ifBlank { tag },
                releaseNotes = obj.optString("body", "Get the latest features and improvements.").ifBlank {
                    "Get the latest features and improvements."
                },
                apkUrl = apkUrl,
                sizeBytes = if (usePatch) patchSize else apkSize,
                patchUrl = patchUrl,
                patchSizeBytes = patchSize,
                isDeltaPatch = usePatch
            )
        }.getOrNull()
    }

    private fun streamDownloadFile(
        urlStr: String,
        targetFile: File,
        expectedSize: Long,
        statusLabel: String,
        isCancelled: () -> Boolean,
        onProgress: (UpdateDownloadProgress) -> Unit
    ): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            var curUrl = urlStr
            var redirects = 0
            while (redirects < 5) {
                conn = (URL(curUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 12000
                    readTimeout = 20000
                    setRequestProperty("User-Agent", "MsBoard-Android-Updater")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrBlank()) break
                    curUrl = loc
                    redirects++
                } else {
                    break
                }
            }
            val activeConn = conn ?: return false
            if (activeConn.responseCode !in 200..299) {
                activeConn.disconnect()
                return false
            }
            val headerLen = activeConn.contentLengthLong
            val totalBytes = if (headerLen > 0L) headerLen else expectedSize
            var downloaded = 0L
            var windowBytes = 0L
            var windowStartMs = System.currentTimeMillis()
            var lastEmitMs = 0L
            var lastSpeed = 0L

            activeConn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        if (isCancelled()) {
                            targetFile.delete()
                            return false
                        }
                        val read = input.read(buf)
                        if (read == -1) break
                        output.write(buf, 0, read)
                        downloaded += read
                        windowBytes += read
                        val now = System.currentTimeMillis()
                        val elapsed = now - windowStartMs
                        if (elapsed >= 320L) {
                            lastSpeed = (windowBytes * 1000L) / elapsed.coerceAtLeast(1L)
                            windowBytes = 0L
                            windowStartMs = now
                        }
                        if (now - lastEmitMs >= 100L || downloaded == totalBytes) {
                            lastEmitMs = now
                            onProgress(UpdateDownloadProgress(downloaded, totalBytes, lastSpeed, statusLabel))
                        }
                    }
                    output.flush()
                }
            }
            activeConn.disconnect()
            onProgress(UpdateDownloadProgress(downloaded, totalBytes.coerceAtLeast(downloaded), lastSpeed, statusLabel))
            true
        } catch (_: Exception) {
            targetFile.delete()
            false
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        info: UpdateInfo,
        isCancelled: () -> Boolean,
        onProgress: (UpdateDownloadProgress) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { old -> if (old.isFile) old.delete() }
        val finalApk = File(updatesDir, "MsBoard-${info.versionTag}.apk")

        // 1. Try Smart Delta Patch (.bsdiff) first if available
        if (info.isDeltaPatch && !info.patchUrl.isNullOrBlank()) {
            val patchFile = File(updatesDir, "MsBoard-delta.bsdiff")
            val okPatch = streamDownloadFile(
                urlStr = info.patchUrl,
                targetFile = patchFile,
                expectedSize = info.patchSizeBytes,
                statusLabel = "Downloading smart delta patch...",
                isCancelled = isCancelled,
                onProgress = onProgress
            )
            if (isCancelled()) return@withContext null
            if (okPatch && patchFile.exists()) {
                onProgress(
                    UpdateDownloadProgress(
                        downloadedBytes = info.patchSizeBytes,
                        totalBytes = info.patchSizeBytes,
                        speedBytesPerSec = 0L,
                        statusText = "Applying smart patch to build APK..."
                    )
                )
                val baseApk = File(context.applicationInfo.sourceDir)
                val patched = Bspatch.applyPatch(baseApk, patchFile, finalApk)
                patchFile.delete()
                if (patched && finalApk.exists()) {
                    return@withContext finalApk
                }
            }
        }

        if (isCancelled()) return@withContext null

        // 2. Fallback to Full APK download
        val okFull = streamDownloadFile(
            urlStr = info.apkUrl,
            targetFile = finalApk,
            expectedSize = info.sizeBytes,
            statusLabel = "Please wait while we download the latest version.",
            isCancelled = isCancelled,
            onProgress = onProgress
        )
        if (okFull && finalApk.exists()) finalApk else null
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(permIntent)
                return false
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}

private fun formatMb(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 10.0) "${mb.toInt()} MB" else String.format(Locale.US, "%.1f MB", mb)
}

private fun formatSpeed(bytesPerSec: Long): String {
    if (bytesPerSec <= 0L) return "-- MB/s"
    val mb = bytesPerSec / (1024.0 * 1024.0)
    return if (mb >= 0.1) String.format(Locale.US, "%.1f MB/s", mb)
    else "${(bytesPerSec / 1024L).coerceAtLeast(1L)} KB/s"
}

@Composable
fun MsBoardUpdateDialog(
    state: UpdateUiState,
    onStartDownload: (UpdateInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallNow: (File) -> Unit,
    onDismiss: () -> Unit
) {
    if (state is UpdateUiState.Hidden) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88020B2A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { },
        contentAlignment = Alignment.Center
    ) {
        val isDownloading = state is UpdateUiState.Downloading
        val emblemRes = if (isDownloading) R.drawable.ms_update_rocket_emblem else R.drawable.ms_update_emblem
        val cardWidth = if (isDownloading) 560.dp else 520.dp

        Box(
            modifier = Modifier
                .width(cardWidth)
                .padding(top = 64.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(28.dp, RoundedCornerShape(30.dp), ambientColor = Color(0xFF38BDF8))
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFF8FBFF), Color(0xFFE0F2FE), Color(0xFFBAE6FD))
                        )
                    )
                    .border(
                        width = 2.6.dp,
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF7DD3FC))
                        ),
                        shape = RoundedCornerShape(30.dp)
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val path = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width * 0.36f, 0f)
                        lineTo(size.width * 0.10f, size.height * 0.45f)
                        lineTo(0f, size.height * 0.45f)
                        close()
                    }
                    drawPath(path, color = Color(0x3338BDF8))
                    val botPath = Path().apply {
                        moveTo(size.width, size.height)
                        lineTo(size.width * 0.72f, size.height)
                        lineTo(size.width, size.height * 0.56f)
                        close()
                    }
                    drawPath(botPath, color = Color(0x440284C7))
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(34.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFDBEAFE))))
                        .border(1.5.dp, Color(0xFF93C5FD), CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", color = Color(0xFF0F172A), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 26.dp, end = 26.dp, top = 54.dp, bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (state) {
                        is UpdateUiState.Available -> UpdateAvailableContent(
                            info = state.info,
                            onUpdate = { onStartDownload(state.info) },
                            onLater = onDismiss
                        )
                        is UpdateUiState.Downloading -> UpdateDownloadingContent(
                            info = state.info,
                            progress = state.progress,
                            onCancel = onCancelDownload
                        )
                        is UpdateUiState.ReadyToInstall -> UpdateReadyContent(
                            info = state.info,
                            onInstall = { onInstallNow(state.apkFile) },
                            onLater = onDismiss
                        )
                        is UpdateUiState.Error -> UpdateErrorContent(
                            message = state.message,
                            onRetry = { onStartDownload(state.info) },
                            onClose = onDismiss
                        )
                        UpdateUiState.Hidden -> Unit
                    }
                }
            }

            Image(
                painter = painterResource(emblemRes),
                contentDescription = "MsBoard",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .offset(y = (-72).dp)
                    .height(if (isDownloading) 128.dp else 132.dp)
            )
        }
    }
}

@Composable
private fun UpdateAvailableContent(
    info: UpdateInfo,
    onUpdate: () -> Unit,
    onLater: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Canvas(modifier = Modifier.size(46.dp)) {
            val w = size.width
            val h = size.height
            val blueBrush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7)))
            val arrow = Path().apply {
                moveTo(w * 0.50f, h * 0.08f)
                lineTo(w * 0.80f, h * 0.38f)
                lineTo(w * 0.62f, h * 0.38f)
                lineTo(w * 0.62f, h * 0.66f)
                lineTo(w * 0.38f, h * 0.66f)
                lineTo(w * 0.38f, h * 0.38f)
                lineTo(w * 0.20f, h * 0.38f)
                close()
            }
            drawPath(arrow, brush = blueBrush)
            val tray = Path().apply {
                moveTo(w * 0.14f, h * 0.56f)
                lineTo(w * 0.14f, h * 0.86f)
                lineTo(w * 0.86f, h * 0.86f)
                lineTo(w * 0.86f, h * 0.56f)
            }
            drawPath(tray, brush = blueBrush, style = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Column {
            Text(
                text = "Update",
                color = Color(0xFF0A2463),
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color.Transparent)))
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = "A new version (${info.versionTag}) is available!",
        color = Color(0xFF0F172A),
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(3.dp))
    val sizeTag = if (info.sizeBytes > 0L) {
        if (info.isDeltaPatch) "Smart Delta Update • Only ${formatMb(info.sizeBytes)}"
        else "Update Size: ${formatMb(info.sizeBytes)}"
    } else "Get the latest features and improvements."
    Text(
        text = sizeTag,
        color = if (info.isDeltaPatch) Color(0xFF0369A1) else Color(0xFF334155),
        fontSize = 13.5.sp,
        fontWeight = if (info.isDeltaPatch) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(18.dp))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .shadow(12.dp, RoundedCornerShape(28.dp), ambientColor = Color(0xFF0284C7))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF1D4ED8), Color(0xFF0EA5E9))))
                .border(2.dp, Brush.linearGradient(listOf(Color(0xFFBAE6FD), Color(0xFF38BDF8))), RoundedCornerShape(28.dp))
                .clickable { onUpdate() }
                .padding(horizontal = 30.dp, vertical = 11.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("⬇", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.width(1.5.dp).height(20.dp).background(Color(0x88FFFFFF)))
                Text("Update", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        Box(modifier = Modifier.width(1.5.dp).height(26.dp).background(Color(0x5564748B)))

        Box(
            modifier = Modifier
                .shadow(8.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFE0F2FE))))
                .border(1.8.dp, Color(0xFFEF4444), RoundedCornerShape(28.dp))
                .clickable { onLater() }
                .padding(horizontal = 30.dp, vertical = 11.dp)
        ) {
            Text("Later", color = Color(0xFFDC2626), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun UpdateDownloadingContent(
    info: UpdateInfo,
    progress: UpdateDownloadProgress,
    onCancel: () -> Unit
) {
    val animFrac by animateFloatAsState(
        targetValue = progress.fraction,
        animationSpec = tween(200),
        label = "dlFrac"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .shadow(8.dp, CircleShape, ambientColor = Color(0xFF0284C7))
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8))))
                .border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("⬇", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
        Column {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color(0xFF0A1E5C), fontWeight = FontWeight.ExtraBold)) {
                        append("Downloading ")
                    }
                    withStyle(SpanStyle(color = Color(0xFF0284C7), fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic)) {
                        append("Update...")
                    }
                },
                fontSize = 24.sp
            )
            Text(
                text = if (info.isDeltaPatch) "⚡ Smart Delta Patch • ${progress.statusText}" else progress.statusText,
                color = Color(0xFF334155),
                fontSize = 13.sp
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Realistic 3D Glass Blue Fluid Wave Progress Bar
        FluidGlassProgressBar(
            fraction = animFrac,
            percent = progress.percent,
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
        )

        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xCCFFFFFF))
                .border(1.4.dp, Color(0xFF7DD3FC), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "📄 ${formatMb(progress.downloadedBytes)} / ${formatMb(progress.totalBytes)}",
                color = Color(0xFF0F172A),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "⚡ ${formatSpeed(progress.speedBytesPerSec)}",
                color = Color(0xFF0369A1),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Box(
        modifier = Modifier
            .shadow(10.dp, RoundedCornerShape(26.dp), ambientColor = Color(0xFF0284C7))
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF2563EB))))
            .border(1.8.dp, Color(0xFFBAE6FD), RoundedCornerShape(26.dp))
            .clickable { onCancel() }
            .padding(horizontal = 32.dp, vertical = 10.dp)
    ) {
        Text("⊗  Cancel", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun FluidGlassProgressBar(
    fraction: Float,
    percent: Int,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "fluidWave")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    val bubbleShift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "bubbleShift"
    )

    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = Color(0xFF38BDF8))
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFDCECFB), Color(0xFFC5DFF8), Color(0xFFEFF6FF))
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(Color.White, Color(0xFF38BDF8), Color(0xFFBAE6FD))),
                shape = RoundedCornerShape(22.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val fillX = (w * fraction.coerceIn(0.03f, 1f))
            val amp = 4.5f

            // Back deeper blue fluid wave
            val backWave = Path().apply {
                moveTo(0f, h)
                lineTo(0f, 0f)
                lineTo(fillX, 0f)
                val steps = 18
                for (i in 0..steps) {
                    val t = i.toFloat() / steps.toFloat()
                    val y = t * h
                    val x = (fillX + sin((t * 2.2f * PI + wavePhase + 1.4f).toDouble()).toFloat() * amp).coerceIn(0f, w)
                    lineTo(x, y)
                }
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = backWave,
                brush = Brush.verticalGradient(listOf(Color(0xFF0369A1), Color(0xFF1D4ED8)))
            )

            // Front bright cyan 3D liquid wave + top surface sheen
            val frontWave = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.14f)
                val xSteps = 28
                for (i in 0..xSteps) {
                    val tx = i.toFloat() / xSteps.toFloat()
                    val x = tx * fillX
                    val surfaceY = h * 0.18f + sin((tx * 3.0f * PI - wavePhase).toDouble()).toFloat() * 3.8f
                    lineTo(x, surfaceY)
                }
                val ySteps = 14
                for (j in 0..ySteps) {
                    val ty = j.toFloat() / ySteps.toFloat()
                    val y = h * 0.18f + ty * (h * 0.82f)
                    val x = (fillX + sin((ty * 2.4f * PI - wavePhase).toDouble()).toFloat() * amp).coerceIn(0f, w)
                    lineTo(x, y)
                }
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = frontWave,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF1E40AF))
                )
            )

            // Rising translucent micro-bubbles inside the blue fluid
            if (fillX > 24f) {
                for (b in 0 until 6) {
                    val bx = ((b * 0.17f + 0.08f) * fillX).coerceIn(10f, fillX - 8f)
                    val by = h - (((bubbleShift + b * 0.19f) % 1f) * (h * 0.82f) + h * 0.08f)
                    drawCircle(
                        color = Color(0x66E0F2FE),
                        radius = if (b % 2 == 0) 3.4f else 2.2f,
                        center = Offset(bx, by)
                    )
                }
            }

            // 3D Glass capsule top specular reflection streak
            drawLine(
                color = Color(0x88FFFFFF),
                start = Offset(18f, 6f),
                end = Offset(w - 18f, 6f),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
        }

        Text(
            text = "$percent%",
            color = if (percent >= 48) Color.White else Color(0xFF0F172A),
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun UpdateReadyContent(
    info: UpdateInfo,
    onInstall: () -> Unit,
    onLater: () -> Unit
) {
    Text(
        text = "Update Ready (${info.versionTag})",
        color = Color(0xFF0A2463),
        fontSize = 24.sp,
        fontWeight = FontWeight.ExtraBold
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Patch applied & verified! Tap Install Now to update MsBoard.",
        color = Color(0xFF334155),
        fontSize = 14.sp,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF16A34A), Color(0xFF22C55E))))
                .border(1.8.dp, Color.White, RoundedCornerShape(26.dp))
                .clickable { onInstall() }
                .padding(horizontal = 28.dp, vertical = 10.dp)
        ) {
            Text("Install Now", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(26.dp))
                .background(Color.White)
                .border(1.5.dp, Color(0xFF94A3B8), RoundedCornerShape(26.dp))
                .clickable { onLater() }
                .padding(horizontal = 24.dp, vertical = 10.dp)
        ) {
            Text("Later", color = Color(0xFF334155), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun UpdateErrorContent(
    message: String,
    onRetry: () -> Unit,
    onClose: () -> Unit
) {
    Text(
        text = "Download Failed",
        color = Color(0xFFDC2626),
        fontSize = 22.sp,
        fontWeight = FontWeight.ExtraBold
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(text = message, color = Color(0xFF334155), fontSize = 13.sp, textAlign = TextAlign.Center)
    Spacer(modifier = Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0284C7))
                .clickable { onRetry() }
                .padding(horizontal = 24.dp, vertical = 9.dp)
        ) {
            Text("Retry", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .border(1.5.dp, Color(0xFF94A3B8), RoundedCornerShape(24.dp))
                .clickable { onClose() }
                .padding(horizontal = 24.dp, vertical = 9.dp)
        ) {
            Text("Close", color = Color(0xFF334155), fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}
