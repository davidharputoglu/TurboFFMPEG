package fr.turboffmpeg.android.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

data class SelectedFile(
    val name: String,
    val file: File,
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L
)

/** État des formulaires, conservé pendant la navigation entre les pages. */
class FormState {
    // Convertir
    var video by mutableStateOf<SelectedFile?>(null)
    var presetId by mutableStateOf("android")
    var container by mutableStateOf("mp4")
    var vcodec by mutableStateOf("libx264")
    var acodec by mutableStateOf("aac")
    var crf by mutableStateOf(23)
    var resolution by mutableStateOf("1920x1080")
    var abitrate by mutableStateOf("192k")
    var hw by mutableStateOf(false)
    var copySubs by mutableStateOf(true)

    // Couper
    var start by mutableStateOf("00:00:00")
    var end by mutableStateOf("")
    var trimFast by mutableStateOf(true)

    // Audio
    var audioSource by mutableStateOf<SelectedFile?>(null)
    var extractFormat by mutableStateOf("mp3")
    var trackLang by mutableStateOf("")
    var trackTitle by mutableStateOf("")

    // Sous-titres
    var subs by mutableStateOf<List<SelectedFile>>(emptyList())
    var subShift by mutableStateOf("0")
    var subIndex by mutableStateOf("0")
    var subBurn by mutableStateOf(false)

    // Lots
    var batch by mutableStateOf<List<SelectedFile>>(emptyList())
}
