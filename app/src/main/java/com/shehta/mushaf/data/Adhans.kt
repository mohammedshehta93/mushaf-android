package com.shehta.mushaf.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Ready adhan recordings the user can pick (besides his own MP3). Nothing is bundled in the app: the chosen one is
 * downloaded once from the open-source al-Azan project's audio repository (pinned to one commit) and kept on the phone.
 */
class Adhan(val id: String, val name: String, val sizeMb: String) {
    val url get() = "${Adhans.BASE}$id.mp3"
}

object Adhans {
    const val BASE = "https://raw.githubusercontent.com/meypod/audio_files/99f81f1d397d45d3efb111a739ed99814b63f256/adhan/"
    const val SRC = "التسجيلات من مستودع الصوتيات المفتوح لتطبيق «الأذان» (Al-Azan) على GitHub"

    val all = listOf(
        Adhan("masjid_an_nabawi", "أذان المسجد النبوي", "١٫٧"),
        Adhan("abdul_basit_abdus_samad", "الشيخ عبد الباسط عبد الصمد", "١٫٤"),
        Adhan("ragheb_mustafa_ghalwash", "الشيخ راغب مصطفى غلوش", "٢٫٥"),
    )

    private fun file(context: Context, a: Adhan) = File(File(context.filesDir, "adhan").apply { mkdirs() }, "${a.id}.mp3")

    fun isDownloaded(context: Context, a: Adhan) = file(context, a).let { it.exists() && it.length() > 50_000 }

    /** The value stored as the adhan sound for this recording (a file:// uri the adhan service can play). */
    fun uri(context: Context, a: Adhan): String = Uri.fromFile(file(context, a)).toString()

    /** Which ready adhan the stored sound is, if any. */
    fun selected(context: Context, sound: String) = all.firstOrNull { sound == uri(context, it) }

    /** Downloads the recording (once). Returns true when the file is on the phone. */
    suspend fun download(context: Context, a: Adhan): Boolean = withContext(Dispatchers.IO) {
        if (isDownloaded(context, a)) return@withContext true
        val out = file(context, a); val tmp = File(out.path + ".part")
        try {
            val c = URL(a.url).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000; c.readTimeout = 30_000
            if (c.responseCode != 200) return@withContext false
            c.inputStream.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
            c.disconnect()
            if (tmp.length() < 50_000) { tmp.delete(); return@withContext false }
            tmp.renameTo(out)
        } catch (e: Exception) { tmp.delete(); false }
    }
}
