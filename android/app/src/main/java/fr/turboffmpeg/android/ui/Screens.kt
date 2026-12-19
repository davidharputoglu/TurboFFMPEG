package fr.turboffmpeg.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.res.stringResource
import fr.turboffmpeg.android.R
import fr.turboffmpeg.android.engine.CommandBuilder
import fr.turboffmpeg.android.engine.Presets

fun formatDuration(ms: Long): String {
    if (ms <= 0) return "—"
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format(java.util.Locale.ROOT, "%d:%02d:%02d", h, m, s)
    else String.format(java.util.Locale.ROOT, "%02d:%02d", m, s)
}

fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "—"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format(java.util.Locale.ROOT, "%.2f Go", mb / 1024) else String.format(java.util.Locale.ROOT, "%.1f Mo", mb)
}

@Composable
fun ScreenColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) { content() }
}

@Composable
fun SectionCard(title: String? = null, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (title != null) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
fun FileRow(label: String, selected: SelectedFile?, onPick: () -> Unit, pickText: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = onPick, modifier = Modifier.fillMaxWidth()) { Text(pickText) }
        if (selected == null) {
            Text(stringResource(R.string.none_selected), style = MaterialTheme.typography.bodySmall)
        } else {
            Text(selected.name, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            val parts = ArrayList<String>()
            if (selected.durationMs > 0) parts += "${stringResource(R.string.media_duration)} : ${formatDuration(selected.durationMs)}"
            if (selected.sizeBytes > 0) parts += "${stringResource(R.string.media_size)} : ${formatSize(selected.sizeBytes)}"
            if (parts.isNotEmpty()) {
                Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChoiceField(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = !open }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        open = false
                    }
                )
            }
        }
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun TextInput(label: String, value: String, onChange: (String) -> Unit, numeric: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun ConvertScreen(model: FormState, onPickVideo: () -> Unit, onLaunch: () -> Unit) {
    val preset = Presets.byId(model.presetId)
    ScreenColumn {
        Text(stringResource(R.string.page_convert_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionCard {
            FileRow("", model.video, onPickVideo, stringResource(R.string.pick_video))
        }
        SectionCard(stringResource(R.string.preset)) {
            ChoiceField(
                stringResource(R.string.preset),
                Presets.devices.map { it.label },
                preset.label,
                onSelect = { label ->
                    val p = Presets.devices.first { it.label == label }
                    model.presetId = p.id
                    model.container = p.container
                    model.vcodec = p.videoCodec ?: "copy"
                    model.acodec = p.audioCodec
                    model.crf = p.crf
                    model.resolution = p.resolution
                    model.abitrate = p.audioBitrate
                    if (p.videoCodec == null) {
                        model.container = p.container
                    }
                }
            )
        }
        SectionCard {
            Button(onClick = onLaunch, modifier = Modifier.fillMaxWidth(), enabled = model.video != null) {
                Text(stringResource(R.string.launch_convert))
            }
        }
        var showAdvanced by remember { mutableStateOf(false) }
        TextButton(onClick = { showAdvanced = !showAdvanced }) {
            Text(stringResource(R.string.advanced) + if (showAdvanced) " ▲" else " ▼")
        }
        if (showAdvanced) {
            SectionCard(stringResource(R.string.advanced)) {
                ChoiceField(
                    stringResource(R.string.container),
                    CommandBuilder.CONTAINERS,
                    model.container,
                    onSelect = { c ->
                        model.container = c
                        val v = CommandBuilder.videoCodecsFor(c)
                        if (v.isNotEmpty() && model.vcodec !in v) model.vcodec = v.first()
                        val a = CommandBuilder.audioCodecsFor(c)
                        if (a.isNotEmpty() && model.acodec !in a) model.acodec = a.first()
                        if (model.resolution == "auto") model.resolution = "auto"
                    }
                )
                val vCodecs = CommandBuilder.videoCodecsFor(model.container)
                if (vCodecs.isNotEmpty()) {
                    ChoiceField(stringResource(R.string.video_codec), vCodecs, model.vcodec, onSelect = { model.vcodec = it })
                }
                val aCodecs = CommandBuilder.audioCodecsFor(model.container)
                if (aCodecs.isNotEmpty()) {
                    ChoiceField(stringResource(R.string.audio_codec), aCodecs, model.acodec, onSelect = { model.acodec = it })
                }
                Column {
                    Text("${stringResource(R.string.quality_crf)} : ${model.crf}", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = model.crf.toFloat(),
                        onValueChange = { model.crf = it.toInt() },
                        valueRange = 0f..51f,
                        steps = 50
                    )
                }
                ChoiceField(
                    stringResource(R.string.resolution_choice),
                    CommandBuilder.RESOLUTIONS,
                    model.resolution,
                    onSelect = { model.resolution = it }
                )
                TextInput(stringResource(R.string.audio_bitrate), model.abitrate, { model.abitrate = it })
                SwitchRow(stringResource(R.string.fast_hw), model.hw) { model.hw = it }
                SwitchRow(stringResource(R.string.copy_subs), model.copySubs) { model.copySubs = it }
            }
        }
    }
}

@Composable
fun TrimScreen(model: FormState, onPickVideo: () -> Unit, onLaunch: () -> Unit) {
    ScreenColumn {
        Text(stringResource(R.string.page_trim_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionCard {
            FileRow("", model.video, onPickVideo, stringResource(R.string.pick_video))
        }
        SectionCard {
            TextInput(stringResource(R.string.trim_start), model.start, { model.start = it })
            TextInput(stringResource(R.string.trim_end), model.end, { model.end = it })
            val fastLabel = stringResource(R.string.trim_fast)
            val preciseLabel = stringResource(R.string.trim_precise)
            ChoiceField(
                stringResource(R.string.trim_mode),
                listOf(fastLabel, preciseLabel),
                if (model.trimFast) fastLabel else preciseLabel,
                onSelect = { model.trimFast = it == fastLabel }
            )
            Button(onClick = onLaunch, modifier = Modifier.fillMaxWidth(), enabled = model.video != null) {
                Text(stringResource(R.string.action_cut))
            }
        }
    }
}

@Composable
fun AudioScreen(model: FormState, onPickVideo: () -> Unit, onPickSource: () -> Unit, onExtract: () -> Unit, onAddTrack: () -> Unit) {
    ScreenColumn {
        Text(stringResource(R.string.page_audio_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionCard {
            FileRow("", model.video, onPickVideo, stringResource(R.string.pick_video))
        }
        SectionCard {
            ChoiceField(
                stringResource(R.string.extract_format),
                CommandBuilder.EXTRACT_FORMATS,
                model.extractFormat,
                onSelect = { model.extractFormat = it }
            )
            Button(onClick = onExtract, modifier = Modifier.fillMaxWidth(), enabled = model.video != null) {
                Text(stringResource(R.string.action_extract))
            }
        }
        SectionCard(stringResource(R.string.add_audio_track)) {
            FileRow("", model.audioSource, onPickSource, stringResource(R.string.pick_source_audio))
            TextInput(stringResource(R.string.track_language), model.trackLang, { model.trackLang = it })
            TextInput(stringResource(R.string.track_title), model.trackTitle, { model.trackTitle = it })
            OutlinedButton(onClick = onAddTrack, modifier = Modifier.fillMaxWidth(), enabled = model.video != null && model.audioSource != null) {
                Text(stringResource(R.string.action_add_track))
            }
        }
    }
}

@Composable
fun SubsScreen(model: FormState, onPickVideo: () -> Unit, onPickSubs: () -> Unit, onAdd: () -> Unit, onRemove: () -> Unit, onExtract: () -> Unit) {
    ScreenColumn {
        Text(stringResource(R.string.page_subs_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionCard {
            FileRow("", model.video, onPickVideo, stringResource(R.string.pick_video))
        }
        SectionCard(stringResource(R.string.tab_subs)) {
            OutlinedButton(onClick = onPickSubs, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.pick_subs)) }
            if (model.subs.isEmpty()) {
                Text(stringResource(R.string.none_selected), style = MaterialTheme.typography.bodySmall)
            } else {
                model.subs.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(s.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TextButton(onClick = { model.subs = model.subs - s }) { Text(stringResource(R.string.action_remove)) }
                    }
                }
            }
            TextInput(stringResource(R.string.sub_shift), model.subShift, { model.subShift = it }, numeric = true)
            SwitchRow(stringResource(R.string.sub_burn), model.subBurn) { model.subBurn = it }
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth(), enabled = model.video != null && model.subs.isNotEmpty()) {
                Text(stringResource(R.string.action_add_subs))
            }
        }
        SectionCard {
            TextInput(stringResource(R.string.sub_index), model.subIndex, { model.subIndex = it }, numeric = true)
            OutlinedButton(onClick = onRemove, modifier = Modifier.fillMaxWidth(), enabled = model.video != null) {
                Text(stringResource(R.string.action_remove_track))
            }
            OutlinedButton(onClick = onExtract, modifier = Modifier.fillMaxWidth(), enabled = model.video != null) {
                Text(stringResource(R.string.action_extract_subs))
            }
        }
    }
}

@Composable
fun BatchScreen(model: FormState, onPickFiles: () -> Unit, onRun: () -> Unit, onClear: () -> Unit) {
    ScreenColumn {
        Text(stringResource(R.string.page_batch_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionCard(stringResource(R.string.preset)) {
            ChoiceField(
                stringResource(R.string.preset),
                Presets.devices.map { it.label },
                Presets.byId(model.presetId).label,
                onSelect = { label ->
                    val p = Presets.devices.first { it.label == label }
                    model.presetId = p.id
                    model.container = p.container
                    model.vcodec = p.videoCodec ?: "copy"
                    model.acodec = p.audioCodec
                    model.crf = p.crf
                    model.resolution = p.resolution
                    model.abitrate = p.audioBitrate
                }
            )
        }
        SectionCard(stringResource(R.string.batch_list)) {
            OutlinedButton(onClick = onPickFiles, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.pick_files)) }
            if (model.batch.isEmpty()) {
                Text(stringResource(R.string.none_selected), style = MaterialTheme.typography.bodySmall)
            } else {
                model.batch.forEach { f ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(f.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatDuration(f.durationMs), style = MaterialTheme.typography.bodySmall)
                    }
                }
                TextButton(onClick = onClear) { Text(stringResource(R.string.action_clear)) }
            }
            Button(onClick = onRun, modifier = Modifier.fillMaxWidth(), enabled = model.batch.isNotEmpty()) {
                Text(stringResource(R.string.action_run_batch))
            }
        }
    }
}

@Composable
fun SettingsScreen(theme: String, language: String, onTheme: (String) -> Unit, onLanguage: (String) -> Unit) {
    ScreenColumn {
        val systemLabel = stringResource(R.string.theme_system)
        val lightLabel = stringResource(R.string.theme_light)
        val darkLabel = stringResource(R.string.theme_dark)
        SectionCard {
            ChoiceField(
                stringResource(R.string.settings_theme),
                listOf(systemLabel, lightLabel, darkLabel),
                when (theme) {
                    "light" -> lightLabel
                    "dark" -> darkLabel
                    else -> systemLabel
                },
                onSelect = { picked ->
                    onTheme(
                        when (picked) {
                            lightLabel -> "light"
                            darkLabel -> "dark"
                            else -> "system"
                        }
                    )
                }
            )
        }
        SectionCard {
            val systemLangLabel = stringResource(R.string.lang_system)
            ChoiceField(
                stringResource(R.string.settings_language),
                listOf(systemLangLabel, "Français", "English", "Türkçe"),
                when (language) {
                    "fr" -> "Français"
                    "en" -> "English"
                    "tr" -> "Türkçe"
                    else -> systemLangLabel
                },
                onSelect = {
                    onLanguage(
                        when (it) {
                            "Français" -> "fr"
                            "English" -> "en"
                            "Türkçe" -> "tr"
                            else -> "system"
                        }
                    )
                }
            )
        }
        Text(stringResource(R.string.export_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun AboutScreen() {
    ScreenColumn {
        SectionCard(stringResource(R.string.app_name)) {
            Text(stringResource(R.string.about_version))
            HorizontalDivider()
            Text(stringResource(R.string.about_credits))
            HorizontalDivider()
            Text(stringResource(R.string.about_third), style = MaterialTheme.typography.bodySmall)
        }
    }
}
