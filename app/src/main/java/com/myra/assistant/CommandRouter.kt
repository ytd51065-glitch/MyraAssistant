package com.myra.assistant

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore

object CommandRouter {
    private val open = Regex("^(?:open|launch) (.+)$|^(.+?) (?:kholo|खोलो)$", RegexOption.IGNORE_CASE)
    private val play = Regex("^play (.+)$|^(.+?) (?:bajao|chalao|बजाओ|चलाओ)$", RegexOption.IGNORE_CASE)
    private fun MatchResult.arg() = groupValues.drop(1).first { it.isNotEmpty() }.trim()

    /** Returns a reply if the text was a command, otherwise null. */
    fun handle(context: Context, text: String): String? {
        val t = text.trim()
        open.find(t)?.let { return openApp(context, it.arg()) }
        play.find(t)?.let { return playMusic(context, it.arg()) }
        return null
    }

    private fun openApp(context: Context, name: String): String {
        val pm = context.packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        val app = apps.firstOrNull { it.loadLabel(pm).toString().equals(name, true) }
            ?: apps.firstOrNull { it.loadLabel(pm).toString().contains(name, true) }
        val intent = app?.let { pm.getLaunchIntentForPackage(it.activityInfo.packageName) }
            ?: return "App not found: $name"
        context.startActivity(intent)
        return "Opening $name"
    }

    private fun playMusic(context: Context, query: String): String {
        val music = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
            .putExtra(SearchManager.QUERY, query)
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(query)))
        return runCatching { context.startActivity(music) }
            .recoverCatching { context.startActivity(web) }
            .fold({ "Playing $query" }, { "No music app found" })
    }
}
