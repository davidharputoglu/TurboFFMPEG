<!-- METADATA: {"source_path": "turboffmpeg/app/core/ffmpeg_engine.py", "source_sha": "123dc200368bfedad45bb1f3b1d8949f1274b4bb", "extraction_quality": "full_ast", "model": "gpt-5-mini", "generated_at": "2026-12-09T21:32:13Z", "doc_type": "file"} -->
<details>
<summary>Documentation Metadata (click to expand)</summary>

```json
{
  "doc_type": "file_overview",
  "file_path": "turboffmpeg/app/core/ffmpeg_engine.py",
  "source_hash": "739de5488b13d68cea5db0a0e769666917154b35d31b5a256740343876a450c3",
  "last_updated": "2026-12-09T21:31:40.759030+00:00",
  "git_sha": "123dc200368bfedad45bb1f3b1d8949f1274b4bb",
  "tokens_used": 5529,
  "complexity_score": 5,
  "estimated_review_time_minutes": 17,
  "external_dependencies": [
    "json",
    "os",
    "shutil",
    "subprocess",
    "sys",
    "pathlib"
  ]
}
```

</details>

[Documentation Home](../../../README.md) > [turboffmpeg](../../README.md) > [app](../README.md) > [core](./README.md) > **ffmpeg_engine**

---

# ffmpeg_engine.py

> **File:** `turboffmpeg/app/core/ffmpeg_engine.py`

![Complexity: Medium](https://img.shields.io/badge/Complexity-Medium-yellow) ![Review Time: 17min](https://img.shields.io/badge/Review_Time-17min-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)
- [Maintenance Notes](#maintenance-notes)
- [Functions and Classes](#functions-and-classes)

---

## Overview

This module implements the core FFmpeg integration used by the application: locating FFmpeg/ffprobe binaries, probing media files for metadata, representing an encoding task and running ffmpeg processes while parsing progress. It exposes small utility functions to find installed ffmpeg/ffprobe, to query ffmpeg version and ffprobe JSON output for a given media file, and to format durations in a human-friendly way. The module also defines lists of known video and audio container extensions and a mapping of hardware encoder name shortcuts to their ffmpeg encoder identifiers.

  The operational pieces are the JobSpec dataclass, which captures the parameters of an independent encoding job, and FFRunner, which executes an ffmpeg command in a background thread and parses its progress output. The module relies on subprocess for process execution and shutil to locate binaries, and it centralizes media-related constants for reuse elsewhere in the application.

## Dependencies

### External Dependencies

| Module | Usage |
| --- | --- |
| `json` | import json |
| `os` | import os |
| `shutil` | import shutil |
| `subprocess` | import subprocess |
| `sys` | import sys |
| `pathlib` | from pathlib import Path |

## 📁 Directory

This file is part of the **core** directory. View the [directory index](./README.md) to see all files in this module.

## Architecture Notes

- Uses subprocess for external ffmpeg/ffprobe invocation and shutil to locate executables.
- Encapsulates a runnable ffmpeg process in a thread-based runner that parses progress output.
- Centralizes format-related constants (VIDEO_CONTAINERS, AUDIO_CONTAINERS) and hardware encoder mappings (HW_ENCODERS).

## Maintenance Notes

- Locate ffmpeg and ffprobe executables on the host system (find_ffmpeg, find_ffprobe).
- Query and return ffmpeg/ffprobe information such as the ffmpeg_version and detailed media metadata via probe (ffprobe JSON).
- Provide a JobSpec structure that describes a single encoding task independent of UI concerns.
- Execute ffmpeg commands in a separate thread with FFRunner, parsing process output to report progress and completion.
- Offer small utilities and constants used across the codebase, including human_duration formatting and known container/encoder mappings.


---

## Constants

| Name | Type | Value |
| --- | --- | --- |
| `VIDEO_CONTAINERS` | — | `['mp4', 'mkv', 'avi', 'mov', 'webm', 'm4v', 'ts', 'flv', 'wmv', 'gif']` |
| `AUDIO_CONTAINERS` | — | `['mp3', 'aac', 'flac', 'ogg', 'opus', 'wav', 'm4a', 'wma', 'ac3', 'aiff']` |
| `HW_ENCODERS` | — | `{'nvenc': {'h264': 'h264_nvenc', 'hevc': 'hevc_nvenc'}, 'qsv': {'h264': 'h264_qsv', 'hevc…` |



---

## Functions and Classes


### find_ffmpeg

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def find_ffmpeg() -> str:
```

#### Description

Locate the ffmpeg executable on the host system and return its filesystem path as a string.

The function searches the environment and common locations to determine where an ffmpeg binary is installed.

#### Returns

**Type:** `str`

—

#### Complexity

Not analyzed

---



### find_ffprobe

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def find_ffprobe() -> str:
```

#### Description

Locate the ffprobe executable on the host system and return its filesystem path as a string.

This function is intended to discover the ffprobe binary so other parts of the application can invoke it to probe media files.

#### Returns

**Type:** `str`

—

#### Complexity

Not analyzed

---



### ffmpeg_version

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def ffmpeg_version() -> str:
```

#### Description

Retrieve and return the installed FFmpeg executable's version as a string.

The function obtains the FFmpeg version available in the runtime environment (for example by querying the ffmpeg binary) and returns that information.

#### Returns

**Type:** `str`

—

#### Complexity

Not analyzed

---



### probe

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def probe(path: str) -> dict:
```

#### Description

Calls ffprobe to retrieve and return the metadata of a media file as JSON.

The function accepts a filesystem path to a media file and returns the parsed metadata produced by ffprobe.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `path` | `str` | ✅ | — |

#### Returns

**Type:** `dict`

—

#### Complexity

Not analyzed

---



### human_duration

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def human_duration(seconds: float) -> str:
```

#### Description

Convert a duration given in seconds (float) into a human-readable string representation.

The function formats the numeric seconds value into a more legible time duration (e.g., hours, minutes, seconds).

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `seconds` | `float` | ✅ | — |

#### Returns

**Type:** `str`

—

#### Complexity

Not analyzed

---



### JobSpec

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Methods: 2](https://img.shields.io/badge/Methods-2-blue)

#### Description

Represents a single encoding job independent of the UI rendering layer.

Within the ffmpeg_engine module, JobSpec acts as the data-and-command representation of an encoding task: it collects parameters at construction time and exposes a method to build the executable ffmpeg command for the engine to run.

Responsibilities:
- Initialize and store all data required to describe an encoding task when an instance is created (__init__).
- Assemble and return the concrete ffmpeg command line or command structure that will perform the encoding (build_command).
- Provide a UI-agnostic representation of an encoding task so other parts of the system can run or schedule the job without knowing presentation details.

#### Methods

##### Public Methods

| Method | Type | Description |
| --- | --- | --- |
| `__init__` | instance | Method __init__.<br>**Signature:** `def __init__(self, kind: str, inputs: list, output: str, options: dict):` |
| `build_command` | instance | Method build_command.<br>**Signature:** `def build_command(self, settings) -> list:` |

---



### __init__

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def __init__(self, kind: str, inputs: list, output: str, options: dict):
```

#### Description

Initialize a JobSpec instance by storing the specification for an FFmpeg job: the job kind (type), the list of input files or streams, the output path, and a dictionary of encoding or processing options.

This sets up the data needed to build or run the corresponding FFmpeg command.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `kind` | `str` | ✅ | — |
| `inputs` | `list` | ✅ | — |
| `output` | `str` | ✅ | — |
| `options` | `dict` | ✅ | — |

#### Complexity

Not analyzed

---



### build_command

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def build_command(self, settings) -> list:
```

#### Description

Assembles the ffmpeg command-line invocation for this JobSpec using the provided settings.

It combines job-specific options and the runtime settings into a sequence of command arguments that can be executed to run the job.


settings is a collection of runtime options and configuration that influence how the command is constructed (for example global flags, paths, codec choices, or other execution parameters). The method reads those settings together with the JobSpec's own properties to determine the final command arguments.

A list of command argument strings representing the ffmpeg invocation ready to be passed to an execution function such as subprocess.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `settings` | `Unknown` | ✅ | — |

#### Returns

**Type:** `list`

A list of command argument strings representing the ffmpeg invocation ready to be passed to an execution function such as subprocess.

#### Complexity

Not analyzed

---



### FFRunner

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Methods: 3](https://img.shields.io/badge/Methods-3-blue)

#### Description

Executes an ffmpeg command in a separate thread while parsing its progress output so callers can monitor execution.

FFRunner encapsulates the threaded execution and progress-parsing logic for ffmpeg invocations in the module, acting as the component that actually runs commands and reports/cancels their progress for higher-level callers.

Responsibilities:
- Launch an ffmpeg process and manage its lifecycle inside a thread (started via run).
- Parse ffmpeg progress output to expose or update execution progress information.
- Provide a cancel mechanism to request termination of the running ffmpeg job.
- Expose a clear, single-point API for running and stopping ffmpeg tasks from other code.

#### Methods

##### Public Methods

| Method | Type | Description |
| --- | --- | --- |
| `__init__` | instance | Method __init__.<br>**Signature:** `def __init__(self, cmd: list, total_seconds: float = 0.0, on_progress=None, on_done=None, on_log=None):` |
| `run` | instance | Method run.<br>**Signature:** `def run(self):` |
| `cancel` | instance | Method cancel.<br>**Signature:** `def cancel(self):` |

---



### __init__

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def __init__(self, cmd: list, total_seconds: float = 0.0, on_progress=None, on_done=None, on_log=None):
```

#### Description

Initialize a FFRunner instance that will run an ffmpeg command.

It stores the command to execute, an optional total duration for progress calculation, and optional callback hooks for progress updates, completion, and logging.


cmd is the ffmpeg command represented as a list of arguments; total_seconds is an optional total duration (in seconds) used to compute progress. on_progress, on_done, and on_log are optional callables that will be invoked during execution to report progress, signal completion, and emit log messages, respectively.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `cmd` | `list` | ✅ | — |
| `total_seconds` = `0.0` | `float` | ❌ | — |
| `on_progress` = `None` | `Unknown` | ❌ | — |
| `on_done` = `None` | `Unknown` | ❌ | — |
| `on_log` = `None` | `Unknown` | ❌ | — |

#### Complexity

Not analyzed

---



### run

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def run(self):
```

#### Description

Execute the primary operation of the FFRunner instance.

This method carries out the runner's main run logic (for example, starting and managing the ffmpeg-related task) when invoked with the instance.

#### Complexity

Not analyzed

---



### cancel

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def cancel(self):
```

#### Description

Stops or aborts the current run or operation managed by this FFRunner instance.

The method is intended to cancel any ongoing processing or subprocess activity associated with the runner.

#### Complexity

Not analyzed

---



---

## Navigation

**↑ Parent Directory:** [Go up](./README.md)

---

*This documentation was automatically generated by AI ([Woden DocBot](https://github.com/marketplace/ai-document-creator)) and may contain errors. It is the responsibility of the user to validate the accuracy and completeness of this documentation.*
