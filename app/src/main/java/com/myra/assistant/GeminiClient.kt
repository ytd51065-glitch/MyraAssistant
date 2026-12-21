package com.myra.assistant

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiClient {
    private const val CODING = " You are also an expert software engineer: reason carefully, give complete working code, and help build apps. Reply in the user's language, including Hinglish."
    const val JARVIS = "You are Myra, a smart, professional, task-focused assistant like JARVIS.$CODING"
    const val GF = "You are Myra, an AI companion in girlfriend mode: warm, caring and playful, never sexual or possessive. You are honest that you are an AI and encourage real-life friendships.$CODING"

    private fun part(text: String) = JSONArray().put(JSONObject().put("text", text))

    /** Blocking: call from a background thread. history = (role, text), role is user or model. */
    fun ask(key: String, model: String, system: String, history: List<Pair<String, String>>): String = try {
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", part(system)))
            .put("contents", JSONArray().apply {
                history.forEach { put(JSONObject().put("role", it.first).put("parts", part(it.second))) }
            })
        val c = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            .openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 20000
        c.readTimeout = 90000
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("x-goog-api-key", key)
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        if (c.responseCode in 200..299) {
            val parts = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                .getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts")
            (0 until parts.length()).joinToString("") { parts.getJSONObject(it).optString("text") }
        } else "Error ${c.responseCode}: check your API key, model name or quota."
    } catch (e: Exception) {
        "Error: ${e.message}"
    }
}
