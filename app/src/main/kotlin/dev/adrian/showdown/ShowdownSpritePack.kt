package dev.adrian.showdown

import android.content.Context
import android.os.Environment
import java.io.File

/**
 * Optional offline sprite pack: a folder named [FOLDER_NAME] on the internal storage or on an SD card,
 * laid out like the Showdown sprite server (`sprites/ani/<id>.gif`, `sprites/ani-back/<id>.gif`, ...).
 * When no pack is found every request keeps using the online sprite sources.
 */
object ShowdownSpritePack {
    const val FOLDER_NAME = "ShowdownSprites"

    @Volatile
    var root: File? = null
        private set

    @Volatile
    var saveWhilePlaying: Boolean = true

    /** The pack folder to write into: the current one, else the app folder on the volume with most free space. */
    fun writableRoot(context: Context): File {
        root?.takeIf { it.canWrite() }?.let { return it }
        val directories = runCatching { context.getExternalFilesDirs(null).filterNotNull() }.getOrDefault(emptyList())
        val best = directories.maxByOrNull { it.usableSpace } ?: context.filesDir
        return File(best, FOLDER_NAME).also { it.mkdirs() }
    }

    /** Keeps a permanent copy of a sprite that was just downloaded, so later battles do not need the network. */
    fun saveCopy(context: Context, path: String, source: File) {
        if (!saveWhilePlaying || !path.startsWith("sprites/ani") || path.contains("..")) return
        runCatching {
            val target = File(writableRoot(context), path)
            if (target.isFile && target.length() > 0L) return
            target.parentFile?.mkdirs()
            val part = File(target.parentFile, target.name + ".part")
            source.copyTo(part, overwrite = true)
            if (!part.renameTo(target)) part.delete() else if (root == null) refresh(context)
        }
    }

    fun isPackRoot(directory: File): Boolean =
        File(directory, "sprites/ani").isDirectory ||
            File(directory, "ani").isDirectory ||
            File(directory, "sprites/gen5ani").isDirectory

    fun candidateRoots(volumeRoots: List<File>, appDirectories: List<File>): List<File> =
        (appDirectories + volumeRoots).map { File(it, FOLDER_NAME) }.distinct()

    fun volumeRootOf(appDirectory: File): File? {
        val path = appDirectory.absolutePath
        val marker = "/Android/"
        val index = path.indexOf(marker)
        return if (index > 0) File(path.substring(0, index)) else null
    }

    fun refresh(context: Context): File? {
        val appDirectories = runCatching { context.getExternalFilesDirs(null).filterNotNull() }.getOrDefault(emptyList())
        val volumeRoots = buildList {
            appDirectories.mapNotNullTo(this, ::volumeRootOf)
            runCatching { Environment.getExternalStorageDirectory() }.getOrNull()?.let(::add)
        }.distinct()
        return selectRoot(candidateRoots(volumeRoots, appDirectories))
    }

    internal fun selectRoot(candidates: List<File>): File? {
        val found = candidates.firstOrNull { runCatching { it.isDirectory && isPackRoot(it) }.getOrDefault(false) }
        root = found
        return found
    }

    fun resolve(path: String): File? {
        val packRoot = root ?: return null
        if (path.contains("..") || path.startsWith("http", ignoreCase = true)) return null
        val relative = path.removePrefix("sprites/")
        return listOf(File(packRoot, path), File(packRoot, relative))
            .firstOrNull { runCatching { it.isFile && it.length() > 0L }.getOrDefault(false) }
    }

    fun styleLabelSuffix(style: BattleSession.SpriteStyle): String = when (style) {
        BattleSession.SpriteStyle.CLASSIC_2D -> if (root != null) " (pack)" else " (online)"
        else -> ""
    }
}
