package com.qurantajweed.app

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** One downloadable file of a voice model, with every place it can come from (this project's backup first). */
data class TilawaFile(val name: String, val bytes: Long, val sha256: String, val urls: List<String>)

/** One released Tilawa voice model. [spec] is its raw catalog entry: the engine host reads the model's manifest from it. */
data class TilawaModel(
    val id: String, val name: String, val file: TilawaFile, val verifier: TilawaFile?,
    /** Named only when it is a version of its own, added to an older model. */
    val verifierName: String?,
    /** From v6 on the model cannot run without its verifier. Before, the verifier only added the letter checks. */
    val verifierRequired: Boolean,
    val spec: JSONObject
) {
    /** The files without which this version cannot run. */
    val needed: List<TilawaFile> get() = listOfNotNull(file, verifier.takeIf { verifierRequired })
    val sizeMb: Int get() = ((file.bytes + (verifier?.bytes ?: 0L)) / 1_048_576.0).toInt()
}

/**
 * The list of Tilawa versions (models/models.json in this repository, also packed into the app). A workflow adds each
 * new upstream release to it after backing it up and testing it with the engine, so the app follows without an update.
 * Newest first; entries that need a newer engine than this app has are left out.
 */
class TilawaCatalog(private val ctx: Context) {
    companion object {
        private const val TAG = "TilawaCatalog"
        private const val CATALOG_URL = "https://raw.githubusercontent.com/ksa402/Quran-Tajweed-Android/main/models/models.json"
        /** What this app's engine can run (the `engine` field of a catalog entry). */
        const val ENGINE_LEVEL = 2
        const val AUTO = "auto"

        fun parse(text: String): List<TilawaModel> {
            val root = JSONObject(text)
            val arr = root.getJSONArray("models")
            val out = ArrayList<TilawaModel>()
            for (i in 0 until arr.length()) {
                val e = arr.getJSONObject(i)
                if (e.optInt("engine", 1) > ENGINE_LEVEL) continue
                val v = e.optJSONObject("verifier")
                out.add(TilawaModel(
                    id = e.getString("id"), name = e.getString("name"),
                    file = file(e, e.getString("modelId")),
                    verifier = v?.let { file(it, it.getString("id")) },
                    verifierName = v?.takeIf { !it.optBoolean("required") }?.optString("name"),
                    verifierRequired = v?.optBoolean("required") ?: false,
                    spec = e
                ))
            }
            // The catalog's own choice of the latest version goes first.
            val latest = root.optString("latest")
            return out.sortedByDescending { it.id == latest }
        }

        private fun file(o: JSONObject, id: String): TilawaFile {
            val urls = o.getJSONArray("urls")
            val name = "$id-v${o.getString("version")}.onnx"
            require(name.matches(Regex("[A-Za-z0-9._-]+"))) { "bad file name" }
            return TilawaFile(name, o.getLong("bytes"), o.getString("sha256"),
                (0 until urls.length()).map { urls.getString(it) }.filter { it.startsWith("https://") })
        }
    }

    private val cached = File(File(ctx.filesDir, "tilawa").apply { mkdirs() }, "models.json")

    @Volatile
    var models: List<TilawaModel> = load()
        private set

    private fun load(): List<TilawaModel> {
        val packed = parse(ctx.assets.open("models.json").bufferedReader().use { it.readText() })
        val saved = try { if (cached.exists()) parse(cached.readText()) else emptyList() } catch (_: Exception) { emptyList() }
        // A saved list older than the one packed into a newer app version is ignored.
        return if (saved.isNotEmpty() && saved.map { it.id }.containsAll(packed.map { it.id })) saved else packed
    }

    /** Fetches the current list (blocking); keeps the known one on any failure. */
    fun refresh() {
        try {
            val c = (URL(CATALOG_URL).openConnection() as HttpURLConnection).apply { connectTimeout = 10_000; readTimeout = 10_000 }
            val text = try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
            val list = parse(text)
            if (list.isEmpty()) return
            cached.writeText(text)
            models = load()
        } catch (e: Exception) {
            Log.w(TAG, "Catalog refresh failed", e)
        }
    }
}
