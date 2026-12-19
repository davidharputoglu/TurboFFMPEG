package fr.turboffmpeg.android.service

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/** Conversion des fichiers entre le sélecteur Android (URI) et des fichiers locaux, et export. */
object Storage {

    fun copyUriToDir(context: Context, uri: Uri, dir: File, fallbackName: String): File {
        dir.mkdirs()
        val name = sanitize(displayName(context, uri) ?: fallbackName)
        val target = uniqueFile(dir, name)
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Impossible de lire le fichier choisi.")
        return target
    }

    fun displayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) return c.getString(0) }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    fun sanitize(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "fichier" }

    fun uniqueFile(dir: File, name: String): File {
        var f = File(dir, name)
        if (!f.exists()) return f
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (f.exists()) {
            f = File(dir, "$base ($i)$ext")
            i++
        }
        return f
    }

    fun extension(name: String): String =
        name.substringAfterLast('.', "").lowercase().ifBlank { "mp4" }

    private fun mimeFor(name: String, audio: Boolean): String {
        val ext = extension(name)
        return when (ext) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "mov" -> "video/quicktime"
            "avi" -> "video/x-msvideo"
            "ts" -> "video/mp2t"
            "flv" -> "video/x-flv"
            "3gp" -> "video/3gpp"
            "wmv" -> "video/x-ms-wmv"
            "mpg" -> "video/mpeg"
            "gif" -> "image/gif"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "m4a", "aac" -> "audio/mp4"
            "opus", "ogg" -> "audio/ogg"
            "wma" -> "audio/x-ms-wma"
            "aiff" -> "audio/aiff"
            else -> if (audio) "audio/mpeg" else "video/mp4"
        }
    }

    /** Enregistre le fichier produit dans Movies/TurboFFMPEG ou Music/TurboFFMPEG. Renvoie son URI ou null. */
    fun export(context: Context, file: File, isAudio: Boolean): Uri? {
        if (!file.isFile) return null
        val name = file.name
        val mime = mimeFor(name, isAudio)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val collection = if (isAudio) MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                else MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val folder = if (isAudio) Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_MOVIES
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "$folder/TurboFFMPEG")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(collection, values) ?: return null
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { it.copyTo(out) }
                } ?: return null
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri
            } else {
                val folder = if (isAudio) Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_MOVIES
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(folder), "TurboFFMPEG")
                dir.mkdirs()
                val target = uniqueFile(dir, name)
                file.copyTo(target, overwrite = true)
                Uri.fromFile(target)
            }
        } catch (e: Exception) {
            null
        }
    }
}
