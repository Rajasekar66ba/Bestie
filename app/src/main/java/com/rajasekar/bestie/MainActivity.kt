package com.rajasekar.bestie

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { App(this) } }
    }
}

@Composable
fun App(ctx: Context) {
    val prefs = remember { ctx.getSharedPreferences("cfg", 0) }
    var url by remember { mutableStateOf(prefs.getString("url", "") ?: "") }
    var token by remember { mutableStateOf(prefs.getString("token", "") ?: "") }
    val msgs = remember { mutableStateListOf<Pair<String, String>>() }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(12.dp)) {
        Text("Bestie 💗", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(url, { url = it; prefs.edit().putString("url", it.trim()).apply() },
            label = { Text("Worker URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(token, { token = it; prefs.edit().putString("token", it.trim()).apply() },
            label = { Text("App token") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
            }) { Text("Pop-up") }
            Button(onClick = { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) { Text("Usage") }
            Button(onClick = {
                val req = PeriodicWorkRequestBuilder<UsageWorker>(15, TimeUnit.MINUTES).build()
                WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("bestie", ExistingPeriodicWorkPolicy.KEEP, req)
                Bestie.show(ctx, "Hii Raja! Naan ready 💗 Ini nee thaniya illa!")
            }) { Text("Start") }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(msgs) { m ->
                Text((if (m.first == "user") "You: " else "Bestie: ") + m.second, Modifier.padding(4.dp))
            }
        }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), placeholder = { Text("Message...") })
            Spacer(Modifier.width(6.dp))
            Button(enabled = !busy && input.isNotBlank(), onClick = {
                val t = input; input = ""
                msgs.add("user" to t); busy = true
                scope.launch {
                    val r = withContext(Dispatchers.IO) { Api.ask(ctx, msgs.toList().takeLast(12)) }
                    msgs.add("assistant" to r); busy = false
                }
            }) { Text("Send") }
        }
    }
}
