package com.jsbi110.autoytdlp

import android.os.Bundle
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.ffmpegkit_maintained.ytdlp.YtDlp
import dev.ffmpegkit_maintained.ytdlp.YtDlpException
import dev.ffmpegkit_maintained.ytdlp.YtDlpRequest
import dev.ffmpegkit_maintained.ytdlp.YtDlpResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Future

private val Ink = Color(0xFF111111)
private val Muted = Color(0xFF777777)

private data class MediaFormat(
    val id: String, val ext: String, val resolution: String,
    val videoCodec: String, val audioCodec: String, val bitrate: String
) {
    val hasVideo get() = videoCodec != "none" && videoCodec.isNotBlank()
    val hasAudio get() = audioCodec != "none" && audioCodec.isNotBlank()
    val label get() = id + " · " + ext + " · " + resolution
}
private data class MediaInfo(
    val title: String, val uploader: String, val duration: String, val formats: List<MediaFormat>
)

class MainActivity : ComponentActivity() {
    private var engineReady = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try { YtDlp.init(this); engineReady = true }
        catch (_: YtDlpException) { engineReady = false }
        setContent { AutoYtDlpApp(engineReady) }
    }
}

@Composable
private fun AutoYtDlpApp(engineReady: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as? ComponentActivity
    var url by remember { mutableStateOf("") }
    var media by remember { mutableStateOf<MediaInfo?>(null) }
    var selectedFormat by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(if (engineReady) "URL을 입력하고 분석을 시작하세요." else "yt-dlp 엔진 초기화에 실패했습니다.") }
    var progress by remember { mutableFloatStateOf(0f) }
    var showAllFormats by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var cookiesPath by remember { mutableStateOf<String?>(null) }
    val cookiePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val destination = File(context.filesDir, "yt-dlp-cookies.txt")
                context.contentResolver.openInputStream(uri)?.use { input -> destination.outputStream().use { output -> input.copyTo(output) } }
                cookiesPath = destination.absolutePath
                status = "쿠키 파일을 가져왔습니다."
            } catch (e: Exception) {
                status = "쿠키 파일을 읽지 못했습니다: " + (e.message ?: "오류")
            }
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(
        primary = Ink, onPrimary = Color.White,
        background = Color(0xFFF7F7F7), surface = Color.White
    )) {
        Scaffold(containerColor = Color(0xFFF7F7F7)) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("auto yt-dlp", fontSize = 27.sp, color = Ink)
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("1. URL 입력", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = url, onValueChange = { url = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("동영상 또는 재생목록 URL") }, singleLine = true
                        )
                        Button(
                            onClick = {
                                val target = url.trim()
                                if (target.isNotBlank() && engineReady && activity != null) {
                                    busy = true
                                    media = null
                                    selectedFormat = ""
                                    status = "yt-dlp로 미디어 정보를 분석하고 있습니다…"
                                    activity.lifecycleScope.launch {
                                        try {
                                            val response = withContext(Dispatchers.IO) {
                                                val request = YtDlpRequest(target)
                                                    .addOption("--dump-single-json")
                                                    .addOption("--skip-download")
                                                cookiesPath?.let { request.addOption("--cookies", it) }
                                                request.addOption("--extractor-args", "youtube:player_client=default,-tv_downgraded")
                                                YtDlp.executeAsync(request, null).get()
                                            }
                                            if (!response.isSuccess) {
                                                throw IllegalStateException(response.getErrorOutput().ifBlank {
                                                    "yt-dlp 분석 실패 (코드 " + response.getExitCode() + ")"
                                                })
                                            }
                                            val parsed = parseMediaInfo(response.getOutput())
                                            media = parsed
                                            selectedFormat = parsed.formats.firstOrNull { it.hasVideo && it.hasAudio }?.id
                                                ?: parsed.formats.firstOrNull { it.hasVideo }?.id
                                                ?: parsed.formats.firstOrNull()?.id.orEmpty()
                                            status = "분석 완료 · 사용 가능한 포맷 " + parsed.formats.size + "개"
                                        } catch (e: Exception) {
                                            status = "분석 실패: " + (e.cause?.message ?: e.message ?: "알 수 없는 오류")
                                        } finally { busy = false }
                                    }
                                } else status = "유효한 URL과 초기화된 yt-dlp 엔진이 필요합니다."
                            },
                            enabled = !busy && url.isNotBlank() && engineReady,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            else Text("URL 분석")
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("2. 미디어 분석", style = MaterialTheme.typography.titleMedium)
                        val info = media
                        if (info == null) Text("분석하면 제목, 업로더, 재생 시간과 실제 사용 가능한 포맷이 표시됩니다.", color = Muted)
                        else {
                            Text(info.title, style = MaterialTheme.typography.titleSmall)
                            Text("업로더: " + info.uploader.ifBlank { "정보 없음" }, color = Muted)
                            Text("재생 시간: " + info.duration, color = Muted)
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("3. 사용 가능한 포맷", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { showAllFormats = !showAllFormats }, enabled = media != null) {
                                Text(if (showAllFormats) "간단히" else "전체 보기")
                            }
                        }
                        val formats = media?.formats.orEmpty()
                        if (formats.isEmpty()) Text("URL 분석 후 포맷 목록이 여기에 표시됩니다.", color = Muted)
                        else {
                            val videoOnly = formats.count { it.hasVideo && !it.hasAudio }
                            val audioOnly = formats.count { !it.hasVideo && it.hasAudio }
                            val combined = formats.count { it.hasVideo && it.hasAudio }
                            Text("영상 전용 " + videoOnly + "개 · 음성 전용 " + audioOnly + "개 · 통합 " + combined + "개", color = Muted, fontSize = 12.sp)
                            formats.take(if (showAllFormats) formats.size else 8).forEach { item ->
                                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Text(item.label, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        (if (item.hasVideo) item.videoCodec else "영상 없음") + " / " +
                                            (if (item.hasAudio) item.audioCodec else "음성 없음") + " · " + item.bitrate,
                                        color = Muted, fontSize = 11.sp
                                    )
                                }
                                HorizontalDivider(color = Color(0xFFEAEAEA))
                            }
                            if (!showAllFormats && formats.size > 8) {
                                Text("외 " + (formats.size - 8) + "개 포맷 숨김", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("4. 다운로드", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("브라우저 쿠키", style = MaterialTheme.typography.bodyMedium)
                                Text(if (cookiesPath == null) "쿠키를 가져오면 인증이 필요한 영상의 403을 줄일 수 있습니다." else "쿠키 파일이 앱 내부에 저장되어 있습니다.", color = Muted, fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { cookiePicker.launch(arrayOf("text/*", "application/octet-stream")) }) { Text("가져오기") }
                        }
                        Text(
                            "현재는 단일 포맷을 앱 전용 다운로드 폴더에 저장합니다. 영상·음성 스트림 별도 선택과 병합, 저장 위치 선택은 다음 단계에서 연결합니다.",
                            color = Muted, fontSize = 12.sp
                        )
                        val chosen = media?.formats?.firstOrNull { it.id == selectedFormat }
                        Box {
                            OutlinedButton(onClick = { menuOpen = true }, enabled = media != null) {
                                Text(chosen?.label ?: "포맷 선택")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                media?.formats?.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text(item.label) },
                                        onClick = { selectedFormat = item.id; menuOpen = false }
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val target = url.trim()
                                if (activity != null && target.isNotBlank()) {
                                    busy = true
                                    progress = 0f
                                    status = "분석을 생략하고 기본 화질로 바로 다운로드합니다…"
                                    activity.lifecycleScope.launch {
                                        try {
                                            val outputDir = File(context.getExternalFilesDir(null), "downloads").apply { mkdirs() }
                                            val template = File(outputDir, "%(title)s.%(ext)s").absolutePath
                                            val request = YtDlpRequest(target)
                                                .setOutputTemplate(template)
                                                .addOption("-f", "bestvideo*+bestaudio/best")
                                                .addOption("--ignore-errors")
                                                .addOption("--no-abort-on-error")
                                            cookiesPath?.let { request.addOption("--cookies", it) }
                                            request.addOption("--extractor-args", "youtube:player_client=default,-tv_downgraded")
                                            val future: Future<YtDlpResponse> = withContext(Dispatchers.IO) {
                                                YtDlp.executeAsync(request) { pct, _, line ->
                                                    progress = pct.coerceIn(0f, 100f)
                                                    if (line.isNotBlank()) status = line
                                                }
                                            }
                                            val response = withContext(Dispatchers.IO) { future.get() }
                                            status = if (response.isSuccess)
                                                "다운로드 작업 완료 · 저장 위치: " + outputDir.absolutePath
                                            else "다운로드 실패 (코드 " + response.getExitCode() + "): " + response.getErrorOutput()
                                        } catch (e: Exception) {
                                            status = "다운로드 오류: " + (e.cause?.message ?: e.message)
                                        } finally { busy = false }
                                    }
                                }
                            },
                            enabled = !busy && url.isNotBlank() && engineReady,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("분석 건너뛰고 바로 다운로드") }
                        Button(
                            onClick = {
                                val target = url.trim()
                                val formatId = selectedFormat
                                if (activity != null && formatId.isNotBlank()) {
                                    busy = true
                                    progress = 0f
                                    status = "다운로드 준비 중…"
                                    activity.lifecycleScope.launch {
                                        try {
                                            val outputDir = File(context.getExternalFilesDir(null), "downloads").apply { mkdirs() }
                                            val template = File(outputDir, "%(title)s.%(ext)s").absolutePath
                                            val request = YtDlpRequest(target)
                                                .setOutputTemplate(template)
                                                .addOption("-f", formatId)
                                            cookiesPath?.let { request.addOption("--cookies", it) }
                                            request.addOption("--extractor-args", "youtube:player_client=default,-tv_downgraded")
                                            val future: Future<YtDlpResponse> = withContext(Dispatchers.IO) {
                                                YtDlp.executeAsync(request) { pct, _, line ->
                                                    progress = pct.coerceIn(0f, 100f)
                                                    if (line.isNotBlank()) status = line
                                                }
                                            }
                                            val response = withContext(Dispatchers.IO) { future.get() }
                                            status = if (response.isSuccess)
                                                "다운로드 완료 · 저장 위치: " + outputDir.absolutePath
                                            else "다운로드 실패 (코드 " + response.getExitCode() + "): " + response.getErrorOutput()
                                        } catch (e: Exception) {
                                            status = "다운로드 오류: " + (e.cause?.message ?: e.message)
                                        } finally { busy = false }
                                    }
                                }
                            },
                            enabled = !busy && media != null && selectedFormat.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("선택한 포맷 다운로드") }
                        if (busy) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                        Text(status, color = Muted, fontSize = 12.sp)
                    }
                }
                Text("yt-dlp 엔진: " + if (engineReady) "초기화 완료" else "초기화 실패", color = Muted, fontSize = 11.sp)
            }
        }
    }
}

private fun parseMediaInfo(raw: String): MediaInfo {
    val start = raw.indexOf('{')
    val end = raw.lastIndexOf('}')
    require(start >= 0 && end > start) { "yt-dlp가 JSON 미디어 정보를 반환하지 않았습니다." }
    val root = JSONObject(raw.substring(start, end + 1))
    val array = root.optJSONArray("formats")
    val formats = buildList {
        if (array != null) for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val id = item.optString("format_id").takeIf { it.isNotBlank() } ?: continue
            val height = item.optInt("height", 0)
            val resolution = if (height > 0) height.toString() + "p"
                else item.optString("resolution").ifBlank { "audio/unknown" }
            val vcodec = item.optString("vcodec", "none")
            val acodec = item.optString("acodec", "none")
            val tbr = item.optDouble("tbr", 0.0)
            add(MediaFormat(
                id, item.optString("ext", "?"), resolution, vcodec, acodec,
                if (tbr > 0) tbr.toInt().toString() + " kbps" else "비트레이트 정보 없음"
            ))
        }
    }.distinctBy { it.id }
    require(formats.isNotEmpty()) { "사용 가능한 포맷 목록이 비어 있습니다." }
    val seconds = root.optLong("duration", 0L)
    val duration = if (seconds > 0) {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    } else "정보 없음"
    return MediaInfo(
        root.optString("title", "제목 없음"),
        root.optString("uploader", root.optString("channel", "")),
        duration,
        formats
    )
}
