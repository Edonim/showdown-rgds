package dev.adrian.showdown

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONObject
import kotlin.concurrent.thread

/** Downloads the animated 2D sprite set into the sprite pack folder. Resumable: existing files are skipped. */
class ShowdownSpritePackDownloader(context: Context) {
    private val appContext = context.applicationContext
    private val running = AtomicBoolean(false)
    private val done = AtomicInteger()
    private val total = AtomicInteger()
    private val failed = AtomicInteger()
    @Volatile private var message = ""
    @Volatile private var executor: ExecutorService? = null

    val isRunning: Boolean get() = running.get()

    fun start(includeShiny: Boolean, onChange: () -> Unit) {
        if (!running.compareAndSet(false, true)) return
        done.set(0)
        total.set(0)
        failed.set(0)
        message = "Preparing the sprite list…"
        thread(name = "sprite-pack-download", isDaemon = true) {
            try {
                run(includeShiny, onChange)
            } catch (error: Exception) {
                if (running.get()) message = "Download stopped: ${error.message ?: error.javaClass.simpleName}"
            } finally {
                running.set(false)
                onChange()
            }
        }
    }

    fun stop() {
        running.set(false)
        executor?.shutdownNow()
        message = "Download stopped."
    }

    fun statusLine(): String = when {
        running.get() && total.get() == 0 -> message
        running.get() -> "Downloading sprites: ${done.get()}/${total.get()}"
        total.get() > 0 -> "$message ${done.get()}/${total.get()} files" + if (failed.get() > 0) ", ${failed.get()} failed (start again to retry)" else ""
        message.isNotEmpty() -> message
        else -> ShowdownSpritePack.root?.let { "Sprite pack: ${it.absolutePath}" } ?: "No sprite pack folder yet."
    }

    private fun run(includeShiny: Boolean, onChange: () -> Unit) {
        val ids = showdownIds(parseIndex(fetchText(INDEX_URL)))
        val root = ShowdownSpritePack.writableRoot(appContext)
        val jobs = ArrayList<Pair<String, File>>()
        ids.forEach { (pokemonId, spriteId) ->
            VARIANTS.forEach { (urlFolder, packFolder, shiny) ->
                if (shiny && !includeShiny) return@forEach
                val target = File(root, "sprites/$packFolder/$spriteId.gif")
                if (!(target.isFile && target.length() > 0L)) jobs += "$SPRITE_ROOT$urlFolder$pokemonId.gif" to target
            }
        }
        total.set(jobs.size)
        message = "Download finished:"
        if (jobs.isEmpty()) return
        val pool = Executors.newFixedThreadPool(WORKERS)
        executor = pool
        val refreshed = AtomicBoolean(false)
        jobs.forEach { (url, target) ->
            pool.execute {
                if (!running.get()) return@execute
                when (download(url, target)) {
                    true -> if (refreshed.compareAndSet(false, true)) ShowdownSpritePack.refresh(appContext)
                    false -> failed.incrementAndGet()
                    null -> Unit
                }
                if (done.incrementAndGet() % 25 == 0) onChange()
            }
        }
        pool.shutdown()
        try {
            pool.awaitTermination(12, TimeUnit.HOURS)
        } catch (_: InterruptedException) {
        }
        ShowdownSpritePack.refresh(appContext)
    }

    /** true = saved, null = not available upstream, false = failed. */
    private fun download(url: String, target: File): Boolean? {
        repeat(3) {
            if (!running.get()) return false
            try {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "showdown-ds-sprite-pack")
                }
                try {
                    if (connection.responseCode == 404) return null
                    if (connection.responseCode !in 200..299) return@repeat
                    target.parentFile?.mkdirs()
                    val part = File(target.parentFile, target.name + ".part")
                    connection.inputStream.use { input -> part.outputStream().use { input.copyTo(it) } }
                    if (part.length() == 0L || !part.renameTo(target)) {
                        part.delete()
                        return@repeat
                    }
                    return true
                } finally {
                    connection.disconnect()
                }
            } catch (_: Exception) {
            }
        }
        return false
    }

    private fun fetchText(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            setRequestProperty("User-Agent", "showdown-ds-sprite-pack")
        }
        return try {
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val INDEX_URL = "https://raw.githubusercontent.com/PokeAPI/api-data/master/data/api/v2/pokemon/index.json"
        private const val SPRITE_ROOT = "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/showdown/"
        private const val WORKERS = 4
        private val VARIANTS = listOf(
            Triple("", "ani", false),
            Triple("back/", "ani-back", false),
            Triple("shiny/", "ani-shiny", true),
            Triple("back/shiny/", "ani-back-shiny", true)
        )

        internal fun parseIndex(json: String): List<Pair<String, Int>> {
            val results = JSONObject(json).getJSONArray("results")
            return (0 until results.length()).map { index ->
                val entry = results.getJSONObject(index)
                entry.getString("name") to entry.getString("url").trimEnd('/').substringAfterLast('/').toInt()
            }
        }

        private fun flat(text: String) = text.lowercase().replace(Regex("[^a-z0-9]"), "")

        /** PokeAPI pokemon id -> Showdown sprite id (garchomp, charizard-megax, ...). */
        internal fun showdownIds(entries: List<Pair<String, Int>>): Map<Int, String> {
            val speciesNames = entries.filter { it.second < 10000 }.map { it.first }.sortedByDescending { it.length }
            val result = LinkedHashMap<Int, String>()
            entries.sortedBy { it.second }.forEach { (name, id) ->
                if (id < 10000) {
                    result[id] = flat(name)
                } else {
                    val base = speciesNames.firstOrNull { name.startsWith("$it-") } ?: return@forEach
                    result[id] = "${flat(base)}-${flat(name.substring(base.length + 1))}"
                }
            }
            return result
        }
    }
}