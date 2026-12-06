package com.rajasekar.bestie

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status -> if (status == TextToSpeech.SUCCESS) tts?.language = Locale("en", "IN") }
        setContent { MaterialTheme { AssistantScreen(onSpeak = { speak(it) }) } }
    }
    private fun speak(text: String) { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "rajasekar-ai-reply") }
    override fun onDestroy() { tts?.stop(); tts?.shutdown(); super.onDestroy() }
}

private fun loadHistory(ctx: android.content.Context): MutableList<Pair<String, String>> {
    val raw = ctx.getSharedPreferences("local_history", 0).getString("messages", "[]") ?: "[]"
    return runCatching {
        val a = JSONArray(raw); MutableList(a.length()) { i ->
            val o = a.getJSONObject(i); o.optString("role") to o.optString("content")
        }
    }.getOrDefault(mutableListOf())
}
private fun saveHistory(ctx: android.content.Context, items: List<Pair<String, String>>) {
    val a = JSONArray(); items.takeLast(100).forEach { (role, content) -> a.put(JSONObject().put("role", role).put("content", content)) }
    ctx.getSharedPreferences("local_history", 0).edit().putString("messages", a.toString()).apply()
}

@Composable
private fun AssistantScreen(onSpeak: (String) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val history = remember { mutableStateListOf<Pair<String, String>>().apply { addAll(loadHistory(ctx)) } }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var speakReplies by remember { mutableStateOf(true) }
    var mode by remember { mutableStateOf("Bestie") }
    val scope = rememberCoroutineScope()
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) input = spoken
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startSpeech(speechLauncher::launch)
    }
    fun send() {
        val message = input.trim(); if (message.isEmpty() || busy) return
        input = ""; history.add("user" to message); saveHistory(ctx, history); busy = true
        scope.launch {
            val reply = withContext(Dispatchers.IO) { Api.ask(ctx, history.toList(), mode) }
            history.add("assistant" to reply); saveHistory(ctx, history); busy = false
            if (speakReplies) onSpeak(reply)
        }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFFF8F4FA)).systemBarsPadding().padding(14.dp)) {
        Text("RAJASEKAR AI", style = MaterialTheme.typography.titleLarge, color = Color(0xFF6A287D))
        Text("Your personal JARVIS companion", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Bestie", "Research", "Planner", "Writer").forEach { item ->
                FilterChip(selected = mode == item, onClick = { mode = item }, label = { Text(item) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Speak replies", modifier = Modifier.weight(1f))
            Switch(checked = speakReplies, onCheckedChange = { speakReplies = it })
            TextButton(onClick = { history.clear(); saveHistory(ctx, history) }) { Text("Clear chat") }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = false) {
            items(history) { item ->
                val user = item.first == "user"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (user) Arrangement.End else Arrangement.Start) {
                    Surface(color = if (user) Color(0xFFEADCF1) else Color.White, shape = RoundedCornerShape(16.dp), shadowElevation = 1.dp, modifier = Modifier.padding(vertical = 4.dp).widthIn(max = 320.dp)) {
                        Text(item.second, Modifier.padding(12.dp), color = Color(0xFF242024))
                    }
                }
            }
            if (busy) item { Text("JARVIS is thinking…", Modifier.padding(8.dp)) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), placeholder = { Text("Message JARVIS...") }, maxLines = 4)
            IconButton(onClick = {
                if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startSpeech(speechLauncher::launch)
                else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }) { Text("🎙") }
            Button(enabled = input.isNotBlank() && !busy, onClick = { send() }) { Text("Send") }
        }
    }
}

private fun startSpeech(launch: (Intent) -> Unit) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Rajasekar AI")
    }
    runCatching { launch(intent) }
}
