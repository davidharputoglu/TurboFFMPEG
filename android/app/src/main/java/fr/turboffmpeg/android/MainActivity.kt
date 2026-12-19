package fr.turboffmpeg.android

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.arthenica.ffmpegkit.FFprobeKit
import fr.turboffmpeg.android.engine.CommandBuilder
import fr.turboffmpeg.android.engine.Presets
import fr.turboffmpeg.android.engine.SubtitleTiming
import fr.turboffmpeg.android.service.ConversionService
import fr.turboffmpeg.android.service.JobBus
import fr.turboffmpeg.android.service.JobState
import fr.turboffmpeg.android.service.JobTask
import fr.turboffmpeg.android.service.Storage
import fr.turboffmpeg.android.ui.AboutScreen
import fr.turboffmpeg.android.ui.AudioScreen
import fr.turboffmpeg.android.ui.BatchScreen
import fr.turboffmpeg.android.ui.ConvertScreen
import fr.turboffmpeg.android.ui.FormState
import fr.turboffmpeg.android.ui.RuneRingOverlay
import fr.turboffmpeg.android.ui.SelectedFile
import fr.turboffmpeg.android.ui.SettingsScreen
import fr.turboffmpeg.android.ui.SubsScreen
import fr.turboffmpeg.android.ui.TurboTheme
import fr.turboffmpeg.android.ui.TrimScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var sharedUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("turboffmpeg", MODE_PRIVATE)
        applyLanguage(prefs.getString("language", "system") ?: "system", false)
        sharedUri = intent?.let { extractSharedUri(it) }
        setContent {
            var theme by remember { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
            TurboTheme(theme) {
                AppContent(
                    theme = theme,
                    onTheme = {
                        theme = it
                        prefs.edit().putString("theme", it).apply()
                    },
                    onLanguage = { lang ->
                        prefs.edit().putString("language", lang).apply()
                        applyLanguage(lang, true)
                    },
                    sharedUri = sharedUri,
                    onSharedConsumed = { sharedUri = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractSharedUri(intent)?.let { sharedUri = it }
    }

    private fun extractSharedUri(intent: Intent): Uri? {
        return when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            }
            else -> null
        }
    }

    private fun applyLanguage(lang: String, recreate: Boolean) {
        val locale = when (lang) {
            "fr", "en", "tr" -> Locale(lang)
            else -> Locale.getDefault()
        }
        Locale.setDefault(locale)
        val config = Configuration(resources.configuration)
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
        if (recreate) recreate()
    }
}

private enum class Tab { CONVERT, TRIM, AUDIO, SUBS, BATCH }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppContent(
    theme: String,
    onTheme: (String) -> Unit,
    onLanguage: (String) -> Unit,
    sharedUri: Uri?,
    onSharedConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val model = remember { FormState() }
    val jobState by JobBus.state.collectAsState()
    var tab by remember { mutableStateOf(Tab.CONVERT) }
    var overlay by remember { mutableStateOf<String?>(null) }
    val prefs = remember { context.getSharedPreferences("turboffmpeg", Context.MODE_PRIVATE) }
    var language by remember { mutableStateOf(prefs.getString("language", "system") ?: "system") }

    fun importAsync(uri: Uri, onDone: (SelectedFile) -> Unit) {
        scope.launch {
            val f = withContext(Dispatchers.IO) { importOne(context, uri) }
            f?.let(onDone)
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importAsync(uri) { model.video = it }
    }
    val sourcePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importAsync(uri) { model.audioSource = it }
    }
    val subsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val files = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri -> runCatching { importSubtitle(context, uri) }.getOrNull() }
                }
                model.subs = files
            }
        }
    }
    val batchPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val files = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri -> runCatching { importOne(context, uri) }.getOrNull() }
                }
                model.batch = files
            }
        }
    }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    fun askPermissions() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT < 29 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    fun startJobs(tasks: List<JobTask>) {
        if (JobBus.running) return
        askPermissions()
        ConversionService.start(context, tasks)
    }

    fun outFile(name: String, suffix: String, ext: String): File {
        val dir = File(context.cacheDir, "out")
        dir.mkdirs()
        val base = name.substringBeforeLast('.').ifBlank { "sortie" }
        return Storage.uniqueFile(dir, Storage.sanitize("$base$suffix.$ext"))
    }

    fun convertTask(selected: SelectedFile, suffix: String = ""): JobTask? {
        val preset = Presets.byId(model.presetId)
        val audioOnly = CommandBuilder.isAudioContainer(model.container)
        val vCodec = if (audioOnly || model.container == "gif") null else model.vcodec
        val out = outFile(selected.name, suffix, model.container)
        return try {
            val args = CommandBuilder.convert(
                CommandBuilder.ConvertSpec(
                    input = selected.file,
                    output = out,
                    container = model.container,
                    videoCodec = vCodec,
                    audioCodec = model.acodec,
                    crf = model.crf,
                    resolution = model.resolution,
                    audioBitrate = model.abitrate,
                    copySubs = model.copySubs && !audioOnly,
                    hardwareEncoder = if (model.hw && vCodec != null) "h264_mediacodec" else null
                )
            )
            JobTask("${selected.name} → ${out.name} (${preset.label})", args, out, audioOnly, selected.durationMs)
        } catch (e: Exception) {
            ConversionService.start(context, emptyList())
            JobBus.update(JobState.Failed(selected.name, e.message ?: e.toString(), ""))
            null
        }
    }

    val onConvertLaunch: () -> Unit = {
        model.video?.let { v -> convertTask(v)?.let { startJobs(listOf(it)) } }
    }
    val onTrimLaunch: () -> Unit = {
        val v = model.video
        if (v != null) {
            val start = CommandBuilder.parseTimeSeconds(model.start)
            val end = CommandBuilder.parseTimeSeconds(model.end)
            if (start < 0 || end < 0 || (model.end.isNotBlank() && end <= start)) {
                JobBus.update(JobState.Failed(v.name, "Temps invalide. Exemples : 00:01:30, 1:30, 90", ""))
            } else {
                val duration = if (model.end.isBlank() && v.durationMs > 0) {
                    val remaining = v.durationMs / 1000.0 - start
                    if (remaining <= 0) {
                        JobBus.update(JobState.Failed(v.name, "Début après la fin de la vidéo.", ""))
                        null
                    } else formatTime(remaining)
                } else if (model.end.isBlank()) "" else formatTime(end - start)
                if (duration != null) {
                    val out = outFile(v.name, ".cut", Storage.extension(v.name))
                    try {
                        val args = CommandBuilder.trim(v.file, out, formatTime(start), duration, model.trimFast)
                        val durMs = if (duration.isNotBlank()) (CommandBuilder.parseTimeSeconds(duration) * 1000).toLong() else v.durationMs
                        startJobs(listOf(JobTask("${v.name} → ${out.name}", args, out, CommandBuilder.isAudioContainer(Storage.extension(v.name)), durMs)))
                    } catch (e: Exception) {
                        JobBus.update(JobState.Failed(v.name, e.message ?: e.toString(), ""))
                    }
                }
            }
        }
    }
    val onExtractAudio: () -> Unit = {
        model.video?.let { v ->
            val out = outFile(v.name, "", model.extractFormat)
            try {
                val args = CommandBuilder.extractAudio(v.file, out, model.extractFormat)
                startJobs(listOf(JobTask("${v.name} → ${out.name}", args, out, true, v.durationMs)))
            } catch (e: Exception) {
                JobBus.update(JobState.Failed(v.name, e.message ?: e.toString(), ""))
            }
        }
    }
    val onAddTrack: () -> Unit = {
        val v = model.video
        val s = model.audioSource
        if (v != null && s != null) {
            val out = outFile(v.name, ".multi", Storage.extension(v.name))
            try {
                val args = CommandBuilder.addAudioTrack(v.file, s.file, 0, model.trackLang, model.trackTitle, 1, out)
                startJobs(listOf(JobTask("${v.name} + audio → ${out.name}", args, out, false, v.durationMs)))
            } catch (e: Exception) {
                JobBus.update(JobState.Failed(v.name, e.message ?: e.toString(), ""))
            }
        }
    }
    val onAddSubs: () -> Unit = {
        val v = model.video
        if (v != null && model.subs.isNotEmpty()) {
            val shift = model.subShift.replace(',', '.').toDoubleOrNull() ?: 0.0
            val ext = Storage.extension(v.name).let { if (it in listOf("mp4", "mov", "m4v")) "mp4" else if (it == "mkv") "mkv" else "mp4" }
            val out = outFile(v.name, ".subs", ext)
            val inputs = model.subs.map { s ->
                var f = s.file
                if (shift != 0.0 && (s.name.endsWith(".srt", true) || s.name.endsWith(".vtt", true))) {
                    runCatching {
                        val shifted = SubtitleTiming.shift(f.readText(Charsets.UTF_8), shift)
                        val tmp = File(context.cacheDir, "subs-shift").apply { mkdirs() }
                        val suffix = if (s.name.endsWith(".vtt", true)) ".vtt" else ".srt"
                        val tf = Storage.uniqueFile(tmp, Storage.sanitize(s.name.substringBeforeLast('.') + ".shift" + suffix))
                        tf.writeText(shifted, Charsets.UTF_8)
                        f = tf
                    }
                }
                CommandBuilder.SubtitleInput(f, model.trackLang, model.trackTitle)
            }
            try {
                val args = CommandBuilder.addSubtitles(
                    v.file, inputs, out, existingSubtitleCount = 0,
                    burn = model.subBurn, mp4Output = out.name.endsWith(".mp4")
                )
                startJobs(listOf(JobTask("${v.name} + sous-titres → ${out.name}", args, out, false, v.durationMs)))
            } catch (e: Exception) {
                JobBus.update(JobState.Failed(v.name, e.message ?: e.toString(), ""))
            }
        }
    }
    val onRemoveTrack: () -> Unit = {
        model.video?.let { v ->
            val idx = model.subIndex.toIntOrNull() ?: 0
            val out = outFile(v.name, ".nosub", Storage.extension(v.name))
            try {
                val args = CommandBuilder.removeSubtitleTrack(v.file, idx, out)
                startJobs(listOf(JobTask("${v.name} − sous-titre $idx → ${out.name}", args, out, false, v.durationMs)))
            } catch (e: Exception) {
                JobBus.update(JobState.Failed(v.name, e.message ?: e.toString(), ""))
            }
        }
    }
    val onExtractSubs: () -> Unit = {
        model.video?.let { v ->
            val idx = model.subIndex.toIntOrNull() ?: 0
            val out = outFile(v.name, ".track$idx", "srt")
            try {
                val args = CommandBuilder.extractSubtitles(v.file, idx, out)
                startJobs(listOf(JobTask("${v.name} : sous-titre $idx → ${out.name}", args, out, false, 0)))
            } catch (e: Exception) {
                JobBus.update(JobState.Failed(v.name, e.message ?: e.toString(), ""))
            }
        }
    }
    val onRunBatch: () -> Unit = {
        if (model.batch.isNotEmpty()) {
            val tasks = model.batch.mapNotNull { f -> convertTask(f).takeIf { it != null } }
            if (tasks.isNotEmpty()) startJobs(tasks)
        }
    }

    LaunchedEffect(sharedUri) {
        val uri = sharedUri
        if (uri != null) {
            onSharedConsumed()
            val f = withContext(Dispatchers.IO) { runCatching { importOne(context, uri) }.getOrNull() }
            if (f != null) {
                model.video = f
                tab = Tab.CONVERT
                overlay = null
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                val compact = maxWidth < 600.dp
                val screenWidth = maxWidth
                val pageTitle = when {
                    overlay == "settings" -> stringResource(R.string.nav_settings)
                    overlay == "about" -> stringResource(R.string.nav_about)
                    else -> when (tab) {
                        Tab.CONVERT -> stringResource(R.string.tab_convert)
                        Tab.TRIM -> stringResource(R.string.tab_trim)
                        Tab.AUDIO -> stringResource(R.string.tab_audio)
                        Tab.SUBS -> stringResource(R.string.tab_subs)
                        Tab.BATCH -> stringResource(R.string.tab_batch)
                    }
                }
                val page: @Composable () -> Unit = {
                    when {
                        overlay == "settings" -> SettingsScreen(theme, language, onTheme, { lang ->
                            language = lang
                            onLanguage(lang)
                        })
                        overlay == "about" -> AboutScreen()
                        else -> when (tab) {
                            Tab.CONVERT -> ConvertScreen(model, { videoPicker.launch(arrayOf("video/*", "audio/*")) }, onConvertLaunch)
                            Tab.TRIM -> TrimScreen(model, { videoPicker.launch(arrayOf("video/*", "audio/*")) }, onTrimLaunch)
                            Tab.AUDIO -> AudioScreen(
                                model,
                                { videoPicker.launch(arrayOf("video/*", "audio/*")) },
                                { sourcePicker.launch(arrayOf("video/*", "audio/*")) },
                                onExtractAudio,
                                onAddTrack
                            )
                            Tab.SUBS -> SubsScreen(
                                model,
                                { videoPicker.launch(arrayOf("video/*", "audio/*")) },
                                { subsPicker.launch(arrayOf("*/*")) },
                                onAddSubs,
                                onRemoveTrack,
                                onExtractSubs
                            )
                            Tab.BATCH -> BatchScreen(
                                model,
                                { batchPicker.launch(arrayOf("video/*", "audio/*")) },
                                onRunBatch,
                                { model.batch = emptyList() }
                            )
                        }
                    }
                }

                if (compact) {
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                title = { Text(pageTitle, fontWeight = FontWeight.SemiBold) },
                                actions = {
                                    IconButton(onClick = { overlay = if (overlay == "settings") null else "settings" }) {
                                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.nav_settings))
                                    }
                                    IconButton(onClick = { overlay = if (overlay == "about") null else "about" }) {
                                        Icon(Icons.Default.Info, contentDescription = stringResource(R.string.nav_about))
                                    }
                                }
                            )
                        },
                        bottomBar = {
                            NavigationBar {
                                BottomTab(Icons.Default.VideoLibrary, stringResource(R.string.tab_convert), tab == Tab.CONVERT && overlay == null) { overlay = null; tab = Tab.CONVERT }
                                BottomTab(Icons.Default.ContentCut, stringResource(R.string.tab_trim), tab == Tab.TRIM && overlay == null) { overlay = null; tab = Tab.TRIM }
                                BottomTab(Icons.Default.Audiotrack, stringResource(R.string.tab_audio), tab == Tab.AUDIO && overlay == null) { overlay = null; tab = Tab.AUDIO }
                                BottomTab(Icons.Default.Subtitles, stringResource(R.string.tab_subs), tab == Tab.SUBS && overlay == null) { overlay = null; tab = Tab.SUBS }
                                BottomTab(Icons.Default.PlaylistPlay, stringResource(R.string.tab_batch), tab == Tab.BATCH && overlay == null) { overlay = null; tab = Tab.BATCH }
                            }
                        }
                    ) { padding ->
                        Column(Modifier.padding(padding).fillMaxSize()) {
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                Box(Modifier.fillMaxSize().widthIn(max = 760.dp), contentAlignment = Alignment.TopCenter) { page() }
                                RuneRingOverlay(jobState is JobState.Running)
                            }
                            JobPanel(jobState, onCancel = { ConversionService.cancel(context) })
                        }
                    }
                } else {
                    Row(Modifier.fillMaxSize()) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Turbo",
                                modifier = Modifier.padding(horizontal = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            RailTab(Icons.Default.VideoLibrary, stringResource(R.string.tab_convert), tab == Tab.CONVERT && overlay == null) { overlay = null; tab = Tab.CONVERT }
                            RailTab(Icons.Default.ContentCut, stringResource(R.string.tab_trim), tab == Tab.TRIM && overlay == null) { overlay = null; tab = Tab.TRIM }
                            RailTab(Icons.Default.Audiotrack, stringResource(R.string.tab_audio), tab == Tab.AUDIO && overlay == null) { overlay = null; tab = Tab.AUDIO }
                            RailTab(Icons.Default.Subtitles, stringResource(R.string.tab_subs), tab == Tab.SUBS && overlay == null) { overlay = null; tab = Tab.SUBS }
                            RailTab(Icons.Default.PlaylistPlay, stringResource(R.string.tab_batch), tab == Tab.BATCH && overlay == null) { overlay = null; tab = Tab.BATCH }
                            Spacer(Modifier.height(16.dp))
                            RailTab(Icons.Default.Settings, stringResource(R.string.nav_settings), overlay == "settings") { overlay = "settings" }
                            RailTab(Icons.Default.Info, stringResource(R.string.nav_about), overlay == "about") { overlay = "about" }
                        }
                        Column(Modifier.weight(1f).fillMaxHeight()) {
                            TopAppBar(title = { Text(pageTitle, fontWeight = FontWeight.SemiBold) })
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                Row(Modifier.fillMaxSize()) {
                                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) { page() }
                                    if (screenWidth >= 840.dp) {
                                        // Aperçu / aide à droite sur tablette.
                                        Surface(
                                            modifier = Modifier.width(260.dp).fillMaxHeight().padding(end = 12.dp, bottom = 12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            shape = MaterialTheme.shapes.medium
                                        ) {
                                            Column(Modifier.padding(14.dp).verticalScroll(rememberScrollState())) {
                                                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                Spacer(Modifier.height(8.dp))
                                                Text(stringResource(R.string.export_note), style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                                RuneRingOverlay(jobState is JobState.Running)
                            }
                            JobPanel(jobState, onCancel = { ConversionService.cancel(context) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.BottomTab(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label, maxLines = 1) }
    )
}

@Composable
private fun ColumnScope.RailTab(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label, maxLines = 1) }
    )
}

@Composable
private fun JobPanel(state: JobState, onCancel: () -> Unit) {
    val context = LocalContext.current
    when (state) {
        is JobState.Idle -> Unit
        is JobState.Running -> {
            Card(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.running), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
                    }
                    Text(state.label, maxLines = 1, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { state.progress.toFloat() }, modifier = Modifier.fillMaxWidth())
                    if (state.total > 1) {
                        Text("${state.index} / ${state.total}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        is JobState.Success -> {
            Card(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(stringResource(R.string.result_done), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.export_note), style = MaterialTheme.typography.bodySmall)
                    state.exports.forEach { (name, uri) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(name, modifier = Modifier.weight(1f), maxLines = 1, style = MaterialTheme.typography.bodySmall)
                            if (uri != null) {
                                IconButton(onClick = {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = context.contentResolver.getType(uri) ?: "*/*"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, null))
                                }) { Icon(Icons.Default.Share, contentDescription = stringResource(R.string.action_share)) }
                                IconButton(onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, context.contentResolver.getType(uri) ?: "*/*")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching { context.startActivity(intent) }
                                }) { Icon(Icons.Default.OpenInNew, contentDescription = stringResource(R.string.open_folder)) }
                            }
                        }
                    }
                    TextButton(onClick = { JobBus.reset() }) { Text(stringResource(R.string.action_ok)) }
                }
            }
        }
        is JobState.Failed -> {
            Card(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(stringResource(R.string.result_failed), fontWeight = FontWeight.SemiBold)
                    Text(state.message, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { JobBus.reset() }) { Text(stringResource(R.string.action_ok)) }
                }
            }
        }
    }
}

private fun formatTime(seconds: Double): String {
    val total = seconds.toLong().coerceAtLeast(0)
    return String.format(Locale.ROOT, "%02d:%02d:%02d", total / 3600, (total % 3600) / 60, total % 60)
}

private fun importOne(context: Context, uri: Uri): SelectedFile {
    val file = Storage.copyUriToDir(context, uri, File(context.cacheDir, "in"), "video.mp4")
    val durationMs = probeDurationMs(file)
    return SelectedFile(file.name, file, file.length(), durationMs)
}

private fun importSubtitle(context: Context, uri: Uri): SelectedFile {
    val file = Storage.copyUriToDir(context, uri, File(context.cacheDir, "in"), "subtitle.srt")
    return SelectedFile(file.name, file, file.length(), 0)
}

private fun probeDurationMs(file: File): Long {
    return try {
        val session = FFprobeKit.getMediaInformation(file.absolutePath)
        val info = session?.mediaInformation
        val seconds = info?.duration?.toDoubleOrNull() ?: 0.0
        (seconds * 1000).toLong()
    } catch (e: Exception) {
        0L
    }
}
