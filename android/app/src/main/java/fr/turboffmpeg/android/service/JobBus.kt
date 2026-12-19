package fr.turboffmpeg.android.service

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

data class JobTask(
    val label: String,
    val args: List<String>,
    val outputFile: File,
    val isAudio: Boolean,
    val durationMs: Long = 0L
)

sealed interface JobState {
    data object Idle : JobState
    data class Running(
        val label: String,
        val index: Int,
        val total: Int,
        val progress: Double,
        val log: String
    ) : JobState

    data class Success(
        val exports: List<Pair<String, Uri?>>,
        val log: String
    ) : JobState

    data class Failed(val label: String, val message: String, val log: String) : JobState
}

/** File de tâches et état courant, partagés entre l'interface et le service de conversion. */
object JobBus {
    private val _state = MutableStateFlow<JobState>(JobState.Idle)
    val state: StateFlow<JobState> = _state

    val queue = ArrayDeque<JobTask>()
    var running: Boolean = false
        private set

    @Synchronized
    fun setRunning(value: Boolean) {
        running = value
    }

    fun update(state: JobState) {
        _state.value = state
    }

    fun reset() {
        if (!running) _state.value = JobState.Idle
    }
}
