package com.rajasekar.bestie

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Api {
    private const val PERSONA = "You are Rajasekar's personal AI companion, called JARVIS/Bestie. " +
        "Use natural, correctly spelled Tanglish (Tamil written in English letters mixed with English) by default. " +
        "If the user writes in English, reply in English. Be warm, practical, concise and honest. " +
        "Never claim you performed an action unless it actually happened. Ask before consequential actions."

    fun ask(ctx: Context, history: List<Pair<String, String>>, mode: String): String {
        if (BuildConfig.APP_TOKEN.isBlank()) return "App setup incomplete: GitHub secret BESTIE_APP_TOKEN configure pannunga."
        return try {
            val messages = JSONArray()
            messages.put(JSONObject().put("role", "system").put("content", "$PERSONA\nCurrent mode: $mode. Follow this mode while answering."))
            history.takeLast(12).forEach { (role, content) ->
                val safeRole = if (role == "assistant") "assistant" else "user"
                messages.put(JSONObject().put("role", safeRole).put("content", content.take(6000)))
            }
            val body = JSONObject().put("messages", messages).toString()
            val connection = (URL(BuildConfig.WORKER_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15000
                readTimeout = 60000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Authorization", "Bearer ${BuildConfig.APP_TOKEN}")
            }
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            connection.disconnect()
            if (code !in 200..299) return "AI server error ($code). Cloudflare Worker settings check pannunga."
            val json = JSONObject(responseText)
            json.optString("reply").takeIf { it.isNotBlank() } ?: "AI response empty-ah irukku. Konjam later try pannalama?"
        } catch (e: Exception) {
            "Connection problem. Internet and Cloudflare Worker status check pannunga."
        }
    }
}
