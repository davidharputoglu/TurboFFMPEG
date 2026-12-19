package fr.turboffmpeg.android.engine

data class DevicePreset(
    val id: String,
    val label: String,
    val container: String,
    val videoCodec: String?,
    val audioCodec: String,
    val crf: Int,
    val resolution: String,
    val audioBitrate: String
)

/** Profils d'appareils, équivalents de ceux de la version PC. */
object Presets {
    val devices = listOf(
        DevicePreset("android", "Android (1080p, H.264)", "mp4", "libx264", "aac", 23, "1920x1080", "192k"),
        DevicePreset("android720", "Android (720p, H.264)", "mp4", "libx264", "aac", 24, "1280x720", "160k"),
        DevicePreset("android_hw", "Android rapide (MediaCodec)", "mp4", "libx264", "aac", 23, "1920x1080", "192k"),
        DevicePreset("iphone", "iPhone / iPad (H.264)", "mp4", "libx264", "aac", 22, "1920x1080", "192k"),
        DevicePreset("tv", "TV / grand écran (HEVC)", "mkv", "libx265", "aac", 24, "1920x1080", "192k"),
        DevicePreset("audio", "Audio MP3", "mp3", null, "libmp3lame", 23, "auto", "192k")
    )

    fun byId(id: String): DevicePreset = devices.firstOrNull { it.id == id } ?: devices[0]
}
