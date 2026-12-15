package com.jsbi110.autoytdlp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF111111)
private val Muted = Color(0xFF777777)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AutoYtDlpApp() }
    }
}

@Composable
private fun AutoYtDlpApp() {
    MaterialTheme(colorScheme = lightColorScheme(
        primary = Ink, onPrimary = Color.White,
        background = Color(0xFFF7F7F7), surface = Color.White
    )) {
        var url by remember { mutableStateOf("") }
        var expanded by remember { mutableStateOf(true) }
        Scaffold(containerColor = Color(0xFFF7F7F7)) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("auto yt-dlp", fontSize = 27.sp, color = Ink)
                    Text("미디어 다운로드 자동화", color = Muted, fontSize = 14.sp)
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("1. URL 입력", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = url, onValueChange = { url = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("동영상 또는 재생목록 URL") },
                            singleLine = true
                        )
                        Button(onClick = { }, enabled = url.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                            Text("URL 분석")
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("2. 미디어 분석", style = MaterialTheme.typography.titleMedium)
                        Text("URL을 분석하면 사용 가능한 영상·음성 포맷, 자막, 코덱 정보가 여기에 표시됩니다.", color = Muted)
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("3. 다운로드 옵션", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { expanded = !expanded }) {
                                Text(if (expanded) "전체 접기" else "전체 펼치기")
                            }
                        }
                        if (expanded) {
                            listOf("동영상", "음원", "자막", "썸네일", "메타데이터", "재생목록", "후처리", "네트워크 / 기타").forEach {
                                Text(it, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), color = Ink)
                                HorizontalDivider(color = Color(0xFFEAEAEA))
                            }
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("4. 세부 설정 및 다운로드", style = MaterialTheme.typography.titleMedium)
                        Text("분석 결과에 맞는 세부 설정이 이곳에 구성됩니다.", color = Muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { }) { Text("저장 경로") }
                            Button(onClick = { }, enabled = false) { Text("다운로드") }
                        }
                    }
                }
                Text("초기 UI · 다운로드 엔진 연결 전", color = Muted, fontSize = 12.sp)
            }
        }
    }
}
