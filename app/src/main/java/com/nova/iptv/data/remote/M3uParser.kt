package com.nova.iptv.data.remote

import com.nova.iptv.data.model.domain.LiveChannel
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Minimal but tolerant M3U / M3U8 parser. Handles #EXTINF attributes
 * (tvg-id, tvg-name, tvg-logo, group-title) and the URL on the following line.
 */
object M3uParser {

    private val attrRegex = Regex("""(\w[\w-]*)="([^"]*)"""")
    private val extinfRegex = Regex("""^#EXTINF:-?\d+(?:\s+.*)?$""")

    data class RawEntry(
        val name: String,
        val url: String,
        val tvgId: String?,
        val tvgLogo: String?,
        val group: String?,
    )

    fun parse(text: String): List<RawEntry> {
        val lines = text.lineSequence().map { it.trimEnd() }.iterator()
        val out = mutableListOf<RawEntry>()
        var pending: RawEntry? = null
        for (raw in lines) {
            if (raw.startsWith("#EXTINF")) {
                pending = parseExtinf(raw)
            } else if (raw.startsWith("#") || raw.isBlank()) {
                continue
            } else {
                // This is a URL line.
                val entry = pending
                if (entry != null) {
                    out.add(entry.copy(url = raw))
                    pending = null
                } else {
                    // Some playlists omit EXTINF; treat the URL as a bare channel.
                    out.add(RawEntry(name = raw, url = raw, tvgId = null, tvgLogo = null, group = null))
                }
            }
        }
        return out.filter { it.url.isNotBlank() && !it.url.startsWith("#") }
    }

    private fun parseExtinf(line: String): RawEntry {
        val attrs = attrRegex.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
        val name = line.substringAfterLast(',').trim().ifBlank { attrs["tvg-name"] ?: "Canal" }
        return RawEntry(
            name = name,
            url = "",
            tvgId = attrs["tvg-id"]?.takeIf { it.isNotBlank() },
            tvgLogo = attrs["tvg-logo"]?.takeIf { it.isNotBlank() },
            group = attrs["group-title"]?.takeIf { it.isNotBlank() },
        )
    }

    /** Fetch a remote playlist and parse it. */
    suspend fun fetch(url: String, client: OkHttpClient = buildOkHttp()): List<RawEntry> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw PortalException("No se pudo descargar la lista M3U (${resp.code}).")
                val body = resp.body?.string().orEmpty()
                if (!body.contains("#EXTM3U") && !body.contains("#EXTINF")) {
                    throw PortalException("El archivo no parece ser una lista M3U válida.")
                }
                parse(body)
            }
        }
}

fun RawEntry.toLiveChannel(categoryId: String): LiveChannel = LiveChannel(
    id = tvgId ?: url,
    name = name,
    logo = tvgLogo,
    epgId = tvgId,
    categoryId = categoryId,
    streamUrl = url,
)
