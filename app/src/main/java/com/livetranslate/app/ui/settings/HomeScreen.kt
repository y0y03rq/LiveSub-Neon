package com.livetranslate.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle

@Composable
fun HomeScreen(running: Boolean, status: String, onStart: () -> Unit, onStop: () -> Unit, onExport: (Boolean) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var cfg by remember { mutableStateOf(NeonProfileStore.load(context)) }
    var showLog by remember { mutableStateOf(false) }
    // อ่านค่าใหม่เมื่อกลับเข้าแอป เผื่อเปลี่ยนจากหน้าต่างลอย
    LaunchedEffect(owner) { owner.repeatOnLifecycle(Lifecycle.State.RESUMED) { cfg = NeonProfileStore.load(context) } }
    fun save(next: NeonConfigState) { cfg = next; NeonProfileStore.save(context, next) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFFFD447), onPrimary = Color(0xFF1B1600),
        background = Color(0xFF101322), surface = Color(0xFF101322))) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.statusBarsPadding().navigationBarsPadding().imePadding()
                    .verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("LiveSub", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("สถานะ: $status")
                Button(onClick = if (running) onStop else onStart, modifier = Modifier.fillMaxWidth().height(60.dp)) {
                    Text(if (running) "หยุดแปล" else "เริ่มแปลซับ", fontSize = 20.sp)
                }

                Title("ถอดเสียง")
                Choices(listOf("sensevoice_cloud" to "SenseVoice", "groq_whisper" to "Groq Whisper"), cfg.asrMode) { save(cfg.copy(asrMode = it)) }
                Choices(listOf("auto", "ja", "zh", "en", "ko").map { it to it }, cfg.sourceLanguage) { save(cfg.copy(sourceLanguage = it)) }
                if (cfg.asrMode != "groq_whisper") {
                    Field("SenseVoice URL", cfg.senseVoiceUrl) { save(cfg.copy(senseVoiceUrl = it)) }
                    Field("SenseVoice Key", cfg.senseVoiceKey) { save(cfg.copy(senseVoiceKey = it)) }
                }

                Title("AI แปลหลัก")
                val names = cfg.profiles.map { it.id to it.type }
                Choices(names, cfg.primaryProfileId) { save(cfg.copy(primaryProfileId = it)) }
                Text("ตัวสำรองเมื่อตัวหลักล้มเหลว")
                Choices(names, cfg.fallbackProfileId) { save(cfg.copy(fallbackProfileId = it)) }
                cfg.profiles.forEach { p ->
                    fun update(n: NeonAiProfile) = save(cfg.copy(profiles = cfg.profiles.map { if (it.id == n.id) n else it }))
                    Text(p.name, fontWeight = FontWeight.Bold)
                    Field("API Key (หลายคีย์คั่นด้วย ,)", p.apiKey) { update(p.copy(apiKey = it)) }
                    Field("โมเดล", p.model) { update(p.copy(model = it)) }
                }

                Title("คำสั่งแปล")
                Field("Prompt", cfg.customPrompt, false) { save(cfg.copy(customPrompt = it)) }
                Field("ข้อมูลประจำเรื่อง เช่น ชื่อตัวละคร", cfg.systemMemory, false) { save(cfg.copy(systemMemory = it)) }

                Title("Log และส่งออก")
                OutlinedButton(onClick = { showLog = true }, Modifier.fillMaxWidth()) { Text("ดูและคัดลอก Log") }
                OutlinedButton(onClick = { onExport(false) }, Modifier.fillMaxWidth()) { Text("บันทึกไฟล์ซับ") }
                OutlinedButton(onClick = { onExport(true) }, Modifier.fillMaxWidth()) { Text("คัดลอกซับ") }
            }
        }
        if (showLog) LogViewerDialog { showLog = false }
    }
}

@Composable
private fun Title(text: String) = Text(text, Modifier.padding(top = 14.dp), color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)

@Composable
private fun Choices(items: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    @OptIn(ExperimentalLayoutApi::class)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (id, label) -> FilterChip(selected = id == selected, onClick = { onPick(id) }, label = { Text(label) }) }
    }
}

@Composable
private fun Field(label: String, value: String, single: Boolean = true, onChange: (String) -> Unit) =
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = single, maxLines = if (single) 1 else 6)
