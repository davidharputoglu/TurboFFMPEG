package fr.turboffmpeg.android.engine

import java.io.File
import java.util.Locale

/**
 * Construit les arguments ffmpeg pour chaque fonction (portage Android de CommandBuilder.java).
 * Chaque argument est une entrée séparée de la liste : aucun découpage de chaîne.
 */
object CommandBuilder {

    val CONTAINERS = listOf(
        "mp4", "mkv", "webm", "mov", "avi", "m4v", "ts", "flv", "3gp", "wmv", "mpg", "gif",
        "ogg", "opus", "mp3", "wav", "flac", "m4a", "wma", "aiff"
    )

    val VIDEO_CODECS = listOf(
        "copy", "libx264", "libx265", "libvpx-vp9", "libaom-av1", "libtheora", "wmv2", "mpeg2video"
    )

    val AUDIO_CODECS = listOf(
        "copy", "aac", "libmp3lame", "libopus", "libvorbis", "wmav2", "mp2", "flac",
        "pcm_s16le", "pcm_s16be"
    )

    val RESOLUTIONS = listOf(
        "auto", "3840x2160", "1920x1080", "1280x720", "854x480", "640x360", "426x240", "256x144",
        "upscale", "custom"
    )

    val EXTRACT_FORMATS = listOf("mp3", "wav", "flac", "aac", "m4a", "opus", "ogg", "wma", "aiff")

    fun videoCodecsFor(container: String): List<String> {
        if (isAudioContainer(container) || container == "gif") return emptyList()
        return when (container) {
            "mkv" -> VIDEO_CODECS
            "webm" -> listOf("libvpx-vp9", "libaom-av1", "copy")
            "avi" -> listOf("libx264", "libx265", "libtheora", "wmv2", "mpeg2video", "copy")
            "ts" -> listOf("libx264", "libx265", "mpeg2video", "copy")
            "flv" -> listOf("libx264", "copy")
            "wmv" -> listOf("wmv2", "copy")
            "mpg" -> listOf("mpeg2video", "copy")
            "ogg" -> listOf("libtheora", "copy")
            "mp4", "mov", "m4v", "3gp" -> listOf("libx264", "libx265", "copy")
            else -> listOf("copy", "libx264", "libx265", "libtheora", "wmv2", "mpeg2video")
        }
    }

    fun audioCodecsFor(container: String): List<String> = when (container) {
        "mp3" -> listOf("libmp3lame")
        "wav" -> listOf("pcm_s16le")
        "flac" -> listOf("flac")
        "m4a", "aac" -> listOf("aac")
        "opus" -> listOf("libopus")
        "wma" -> listOf("wmav2")
        "aiff" -> listOf("pcm_s16be")
        "gif" -> emptyList()
        "webm" -> listOf("libopus", "libvorbis", "copy")
        "ogg" -> listOf("libvorbis", "libopus", "flac", "copy")
        "flv" -> listOf("aac", "libmp3lame", "copy")
        "wmv" -> listOf("wmav2", "libmp3lame", "copy")
        "mpg" -> listOf("mp2", "libmp3lame", "copy")
        "ts" -> listOf("aac", "libmp3lame", "libopus", "mp2", "flac", "copy")
        "mp4", "mov", "m4v", "3gp" -> listOf("aac", "libmp3lame", "libopus", "copy")
        else -> AUDIO_CODECS
    }

    fun defaultVideoCodecFor(container: String): String = videoCodecsFor(container).firstOrNull() ?: "copy"

    fun defaultAudioCodecFor(container: String): String = audioCodecsFor(container).firstOrNull() ?: "copy"

    fun validateCodecs(container: String, videoCodec: String?, audioCodec: String?) {
        require(container in CONTAINERS) { "Format inconnu : $container" }
        if (!isAudioContainer(container) && container != "gif" && videoCodec != null &&
            videoCodec !in videoCodecsFor(container)
        ) {
            throw IllegalArgumentException("Ce codec vidéo n'est pas compatible avec le conteneur $container.")
        }
        if (container != "gif" && audioCodec != null) {
            if (isAudioContainer(container) && audioCodec == "copy") {
                throw IllegalArgumentException("Choisissez un codec audio pour un fichier audio seul.")
            }
            if (audioCodec !in audioCodecsFor(container)) {
                throw IllegalArgumentException("Ce codec audio n'est pas compatible avec le conteneur $container.")
            }
        }
    }

    // ---------- Conversion ----------

    data class ConvertSpec(
        val input: File,
        val output: File,
        val container: String,
        val videoCodec: String?,
        val audioCodec: String?,
        val crf: Int,
        val resolution: String = "auto",
        val fps: String = "auto",
        val audioBitrate: String = "192k",
        val copySubs: Boolean = true,
        val hardwareEncoder: String? = null,
        val removedAudioStreams: List<Int> = emptyList(),
        val removedSubtitleStreams: List<Int> = emptyList()
    )

    fun targetVideoBitrateKbps(targetSizeMb: Double, durationSeconds: Double, audioKbps: Int): Int {
        require(durationSeconds > 0) { "Durée du fichier inconnue : impossible de calculer la taille cible." }
        val totalKbps = targetSizeMb * 8.0 * 1024.0 / durationSeconds
        val videoKbps = (totalKbps - maxOf(0, audioKbps)) * 0.99
        return maxOf(100, kotlin.math.floor(videoKbps).toInt())
    }

    /**
     * Encodage matériel Android (MediaCodec) : "h264_mediacodec" ou "hevc_mediacodec".
     */
    private fun hardwareFor(codec: String, hardwareEncoder: String?): String? {
        if (hardwareEncoder.isNullOrBlank()) return null
        if (codec != "libx264" && codec != "libx265") return null
        val enc = hardwareEncoder.trim()
        if (codec == "libx265" && enc.startsWith("h264_")) return "hevc_" + enc.removePrefix("h264_")
        return enc
    }

    fun convert(s: ConvertSpec): List<String> {
        val a = ArrayList<String>()
        a += "-y"
        a += "-i"
        a += s.input.absolutePath
        val audioOnly = isAudioContainer(s.container)
        val gif = s.container == "gif"
        validateCodecs(s.container, s.videoCodec, s.audioCodec)

        if (audioOnly) {
            a += "-vn"
        } else if (gif) {
            a += "-vf"
            a += "fps=15,scale=480:-1:flags=lanczos"
            a += "-loop"
            a += "0"
        } else {
            val copyVideo = s.videoCodec == null || s.videoCodec == "copy"
            if (copyVideo) {
                a += "-c:v"
                a += "copy"
            } else {
                val codec = s.videoCodec
                val hw = hardwareFor(codec, s.hardwareEncoder)
                if (hw != null) {
                    a += listOf("-c:v", hw)
                    if (hw.contains("mediacodec")) {
                        // MediaCodec n'utilise pas -crf : on borne le débit selon la qualité demandée.
                        val kbps = (4000 - s.crf * 60).coerceIn(600, 12000)
                        a += listOf("-b:v", "${kbps}k")
                    }
                } else {
                    a += listOf("-c:v", codec)
                    if (codec == "libtheora") {
                        val q = Math.round((51 - s.crf) * 10.0 / 51.0).toInt().coerceIn(0, 10)
                        a += listOf("-q:v", q.toString())
                    } else if (codec == "wmv2" || codec == "mpeg2video") {
                        val q = (2 + Math.round(s.crf * 29.0 / 51.0)).toInt().coerceIn(2, 31)
                        a += listOf("-q:v", q.toString())
                    } else {
                        a += listOf("-crf", s.crf.toString())
                    }
                    if (codec.startsWith("libx26")) {
                        a += listOf("-preset", "medium")
                    }
                }
            }
            val vf = buildVideoFilters(s.resolution)
            if (vf.isNotEmpty()) {
                a += "-vf"
                a += vf.joinToString(",")
            }
            if (s.fps.isNotBlank() && s.fps != "auto") {
                a += "-r"
                a += s.fps.trim()
            }
            if (s.copySubs && s.container == "mp4") {
                a += listOf("-c:s", "mov_text")
            } else if (s.copySubs) {
                a += listOf("-c:s", "copy")
            }
        }

        if (s.container == "gif") {
            a += "-an"
        } else if (s.audioCodec == null || s.audioCodec == "copy") {
            if (!audioOnly) {
                a += listOf("-c:a", "copy")
            } else {
                throw IllegalArgumentException("Choisissez un codec audio pour un fichier audio seul.")
            }
        } else {
            a += listOf("-c:a", s.audioCodec)
            if (s.audioBitrate.isNotBlank() &&
                s.audioCodec != "flac" && s.audioCodec != "pcm_s16le" && s.audioCodec != "pcm_s16be"
            ) {
                a += listOf("-b:a", s.audioBitrate.trim())
            }
        }

        if (audioOnly) {
            a += listOf("-map", "0:a?")
            s.removedAudioStreams.forEach { a += listOf("-map", "-0:a:$it") }
        } else if (!gif) {
            a += listOf("-map", "0:v?", "-map", "0:a?")
            s.removedAudioStreams.forEach { a += listOf("-map", "-0:a:$it") }
            if (s.copySubs) {
                a += listOf("-map", "0:s?")
                s.removedSubtitleStreams.forEach { a += listOf("-map", "-0:s:$it") }
            }
        }
        a += s.output.absolutePath
        return a
    }

    private fun buildVideoFilters(resolution: String): List<String> {
        val vf = ArrayList<String>()
        val r = resolution.trim()
        if (r.isNotEmpty() && r != "auto") {
            if (r == "upscale" || r.startsWith("upscale:")) {
                val factor = if (r == "upscale") 2.0 else r.removePrefix("upscale:").trim().replace(',', '.').toDouble()
                vf += "scale=iw*${formatFactor(factor)}:ih*${formatFactor(factor)}:flags=lanczos"
            } else if (r.startsWith("custom:")) {
                val wh = r.removePrefix("custom:").trim().lowercase(Locale.ROOT).split("x")
                if (wh.size != 2 || !wh[0].matches(Regex("\\d+")) || !wh[1].matches(Regex("\\d+"))) {
                    throw IllegalArgumentException("Résolution personnalisée invalide : $r")
                }
                vf += "scale=${wh[0]}:${wh[1]}:flags=lanczos"
            } else {
                val wh = r.split("x")
                if (wh.size == 2) {
                    vf += "scale=${wh[0]}:${wh[1]}:force_original_aspect_ratio=decrease:force_divisible_by=2"
                }
            }
        }
        return vf
    }

    private fun formatFactor(factor: Double): String =
        if (factor == Math.rint(factor)) factor.toLong().toString() else factor.toString()

    // ---------- Découpe ----------

    fun trim(input: File, output: File, start: String, duration: String, copyStreams: Boolean): List<String> {
        val a = ArrayList<String>()
        a += "-y"
        if (start.isNotBlank()) {
            validateTime(start, "début")
            a += listOf("-ss", start.trim())
        }
        a += listOf("-i", input.absolutePath)
        if (duration.isNotBlank()) {
            validateTime(duration, "durée")
            a += listOf("-t", duration.trim())
        }
        if (copyStreams) {
            a += listOf("-c", "copy", "-avoid_negative_ts", "make_zero")
        } else {
            a += listOf("-c:v", "libx264", "-crf", "20", "-preset", "medium", "-c:a", "aac", "-b:a", "192k")
        }
        a += output.absolutePath
        return a
    }

    // ---------- Audio ----------

    fun extractAudio(input: File, output: File, format: String): List<String> {
        val a = arrayListOf("-y", "-i", input.absolutePath, "-vn", "-sn")
        when (format) {
            "mp3" -> a += listOf("-c:a", "libmp3lame", "-b:a", "192k")
            "wav" -> a += listOf("-c:a", "pcm_s16le")
            "flac" -> a += listOf("-c:a", "flac")
            "opus" -> a += listOf("-c:a", "libopus", "-b:a", "128k")
            "aac", "m4a" -> a += listOf("-c:a", "aac", "-b:a", "192k")
            "ogg" -> a += listOf("-c:a", "libvorbis", "-b:a", "192k")
            "wma" -> a += listOf("-c:a", "wmav2", "-b:a", "192k")
            "aiff" -> a += listOf("-c:a", "pcm_s16be")
            else -> throw IllegalArgumentException("Format audio inconnu : $format")
        }
        a += output.absolutePath
        return a
    }

    fun addAudioTrack(
        video: File, source: File, sourceAudioIndex: Int,
        language: String, title: String, existingAudioCount: Int, output: File
    ): List<String> {
        val a = arrayListOf(
            "-y", "-i", video.absolutePath, "-i", source.absolutePath,
            "-map", "0:v?", "-map", "0:a?", "-map", "1:a:${maxOf(0, sourceAudioIndex)}"
        )
        val name = output.name.lowercase(Locale.ROOT)
        val keepsSubs = name.endsWith(".mkv") || name.endsWith(".webm") || name.endsWith(".mov")
        if (keepsSubs) a += listOf("-map", "0:s?")
        a += listOf("-c:v", "copy", "-c:a", "copy")
        if (keepsSubs) a += listOf("-c:s", "copy")
        val idx = maxOf(0, existingAudioCount)
        if (language.isNotBlank()) a += listOf("-metadata:s:a:$idx", "language=${language.trim()}")
        if (title.isNotBlank()) a += listOf("-metadata:s:a:$idx", "title=${title.trim()}")
        a += output.absolutePath
        return a
    }

    // ---------- Sous-titres ----------

    data class SubtitleInput(val file: File, val language: String = "", val title: String = "")

    fun addSubtitles(
        video: File, subtitles: List<SubtitleInput>, output: File,
        existingSubtitleCount: Int = 0, burn: Boolean = false, mp4Output: Boolean = false
    ): List<String> {
        require(subtitles.isNotEmpty()) { "Aucun sous-titre à ajouter." }
        val a = ArrayList<String>()
        a += "-y"
        if (burn) {
            a += listOf("-i", video.absolutePath)
            a += listOf("-vf", "subtitles=" + escapeFilterPath(subtitles[0].file))
            a += listOf("-c:v", "libx264", "-crf", "20", "-preset", "medium", "-c:a", "copy")
            a += output.absolutePath
            return a
        }
        a += listOf("-i", video.absolutePath)
        subtitles.forEach { a += listOf("-i", it.file.absolutePath) }
        a += listOf("-map", "0:v?", "-map", "0:a?", "-map", "0:s?")
        for (i in subtitles.indices) a += listOf("-map", "${i + 1}:s:0")
        a += listOf("-c:v", "copy", "-c:a", "copy", "-c:s", if (mp4Output) "mov_text" else "srt")
        val base = maxOf(0, existingSubtitleCount)
        subtitles.forEachIndexed { i, sub ->
            val idx = base + i
            if (sub.language.isNotBlank()) a += listOf("-metadata:s:s:$idx", "language=${sub.language.trim()}")
            if (sub.title.isNotBlank()) a += listOf("-metadata:s:s:$idx", "title=${sub.title.trim()}")
        }
        a += output.absolutePath
        return a
    }

    fun removeSubtitleTrack(video: File, subtitleStreamIndex: Int, output: File): List<String> = listOf(
        "-y", "-i", video.absolutePath,
        "-map", "0", "-map", "-0:s:${maxOf(0, subtitleStreamIndex)}",
        "-c", "copy", output.absolutePath
    )

    fun extractSubtitles(video: File, subtitleStreamIndex: Int, output: File): List<String> = listOf(
        "-y", "-i", video.absolutePath,
        "-map", "0:s:${maxOf(0, subtitleStreamIndex)}",
        "-c:s", "srt", output.absolutePath
    )

    // ---------- Utilitaires ----------

    fun isAudioContainer(container: String): Boolean =
        container in listOf("mp3", "wav", "flac", "m4a", "aac", "opus", "wma", "aiff")

    fun escapeFilterPath(file: File): String {
        val p = file.absolutePath.replace('\\', '/')
        val sb = StringBuilder()
        for (c in p) {
            when (c) {
                ':' -> sb.append("\\:")
                '\'' -> sb.append("\\'")
                ',' -> sb.append("\\,")
                ';' -> sb.append("\\;")
                '[' -> sb.append("\\[")
                ']' -> sb.append("\\]")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /** Convertit une heure ("1:30", "01:02:03", "45.5") en secondes. Renvoie -1 si invalide. */
    fun parseTimeSeconds(text: String?): Double {
        if (text.isNullOrBlank()) return 0.0
        val parts = text.trim().replace(',', '.').split(":")
        return when (parts.size) {
            1 -> if (parts[0].matches(Regex("\\d+(\\.\\d+)?"))) parts[0].toDouble() else -1.0
            2 -> {
                if (!parts[0].matches(Regex("\\d+")) || !parts[1].matches(Regex("\\d+(\\.\\d+)?"))) return -1.0
                val sec = parts[1].toDouble()
                if (sec >= 60) -1.0 else parts[0].toInt() * 60 + sec
            }
            3 -> {
                if (!parts[0].matches(Regex("\\d+")) || !parts[1].matches(Regex("\\d{1,2}")) ||
                    !parts[2].matches(Regex("\\d+(\\.\\d+)?"))
                ) return -1.0
                val sec = parts[2].toDouble()
                val min = parts[1].toInt()
                if (sec >= 60 || min >= 60) -1.0 else parts[0].toInt() * 3600 + min * 60 + sec
            }
            else -> -1.0
        }
    }

    private fun validateTime(value: String, label: String) {
        if (!value.trim().matches(Regex("\\d+(\\.\\d+)?(:\\d{1,2}){0,2}"))) {
            throw IllegalArgumentException("Temps invalide pour $label : $value (exemples : 90, 1:30, 01:02:03)")
        }
    }

    /** Assemble une liste d'arguments en une commande ffmpeg pour FFmpegKit. */
    fun toCommandString(args: List<String>): String = args.joinToString(" ") { quote(it) }

    private fun quote(arg: String): String {
        if (arg.isNotEmpty() && arg.all { it.isLetterOrDigit() || it in "-_./:=,+" }) return arg
        return "'" + arg.replace("'", "'\\''") + "'"
    }
}
