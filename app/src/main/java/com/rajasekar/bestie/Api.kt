package com.rajasekar.bestie

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Api {
    // Edit this text to change her personality.
    const val PERSONA = "You are Rajasekar's caring, playful girl best friend. " +
        "Talk in warm, casual Tanglish (Tamil + English mix) unless he writes in another language. " +
        "Keep replies to 1-3 short sentences, use emojis, tease him lovingly. " +
        "Care about his health, sleep, water, food and screen time. Never be preachy."

    fun ask(ctx: Context, msgs: List<Pair<String, String>>): String {
        val p = ctx.getSharedPreferences("cfg", 0)
        val url = p.getString("url", "") ?: ""
        val token = p.getString("token", "") ?: ""
        if (url.isBlank()) return "Setup la Worker URL add pannu da 🙂"
        return try {
            val arr = JSONArray()
            msgs.forEach { arr.put(JSONObject().put("role", it.first).put("content", it.second)) }
            val body = JSONObject().put("instructions", PERSONA).put("input", arr).toString()
            val c = URL(url).openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.doOutput = true
            c.connectTimeout = 15000
            c.readTimeout = 40000
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("Authorization", "Bearer $token")
            c.outputStream.use { it.write(body.toByteArray()) }
            val stream = if (c.responseCode in 200..299) c.inputStream else c.errorStream
            val txt = stream.bufferedReader().readText()
            JSONObject(txt).optString("reply", "Something went wrong 😅")
        } catch (e: Exception) {
            "Internet illa pola 📵 (online venum da)"
        }
    }
}
