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
