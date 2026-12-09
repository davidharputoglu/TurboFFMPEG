<!-- METADATA: {"source_path": "turboffmpeg/cli.py", "source_sha": "92634f5462aa739c5939913126fd27d2c95ef49a", "extraction_quality": "full_ast", "model": "gpt-5-mini", "generated_at": "2026-12-09T21:32:13Z", "doc_type": "file"} -->
<details>
<summary>Documentation Metadata (click to expand)</summary>

```json
{
  "doc_type": "file_overview",
  "file_path": "turboffmpeg/cli.py",
  "source_hash": "ba3171eee4d039d4add38982056a0c1fce765bdb1f3f613661689721911ed1ba",
  "last_updated": "2026-12-09T21:31:37.484975+00:00",
  "git_sha": "92634f5462aa739c5939913126fd27d2c95ef49a",
  "tokens_used": 3566,
  "complexity_score": 1,
  "estimated_review_time_minutes": 9,
  "external_dependencies": [
    "argparse",
    "json",
    "sys",
    "os",
    "app.core.settings",
    "app.core.ffmpeg_engine"
  ]
}
```

</details>

[Documentation Home](../README.md) > [turboffmpeg](./README.md) > **cli**

---

# cli.py

> **File:** `turboffmpeg/cli.py`

![Complexity: Low](https://img.shields.io/badge/Complexity-Low-green) ![Review Time: 9min](https://img.shields.io/badge/Review_Time-9min-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)
- [Maintenance Notes](#maintenance-notes)
- [Functions and Classes](#functions-and-classes)

---

## Overview

This module implements the command-line interface for TurboFFMPEG in a headless (no-GUI) context intended for servers, Docker containers, SSH on Raspberry Pi and automated pipelines. It wires together argument parsing and the core ffmpeg engine components imported from app.core.ffmpeg_engine and Settings from app.core.settings to construct and run media processing jobs such as conversion, subtitle burning, muxing, extraction, and custom ffmpeg commands. The module exposes an entry point that interprets user arguments and delegates actual work to JobSpec and FFRunner, and it can also access helper utilities like probe, ffmpeg_version and find_ffmpeg.

## Dependencies

### External Dependencies

| Module | Usage |
| --- | --- |
| `argparse` | import argparse |
| `json` | import json |
| `sys` | import sys |
| `os` | import os |
| `app.core.settings` | from app.core.settings import Settings |
| `app.core.ffmpeg_engine` | from app.core.ffmpeg_engine import JobSpec, FFRunner, probe, ffmpeg_version, find_ffmpeg |

## 📁 Directory

This file is part of the **turboffmpeg** directory. View the [directory index](./README.md) to see all files in this module.

## Architecture Notes

- Delegates media-processing logic to a separate core module (app.core.ffmpeg_engine) rather than implementing ffmpeg handling in the CLI module.
- Uses argparse for command-line parsing and exposes a main entry function for running the CLI.
- Imports application-level components (Settings, JobSpec, FFRunner, probe, ffmpeg_version, find_ffmpeg) indicating a thin orchestration layer over core functionality.

## Maintenance Notes

- Provide a CLI entry point that parses user commands and options and invokes the appropriate processing flow.
- Translate command-line arguments into JobSpec objects that describe ffmpeg jobs for the core engine to execute.
- Invoke FFRunner to execute ffmpeg jobs and use probe, ffmpeg_version and find_ffmpeg helpers where needed to inspect media and locate or report the ffmpeg binary.
- Load runtime settings from app.core.settings.Settings and apply them to the CLI-run jobs.


---

## Functions and Classes


### _run

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _run(spec: JobSpec, settings: Settings, inputs_desc: str) -> int:
```

#### Description

Execute a transcoding or processing job described by a JobSpec using the provided Settings and a textual description of inputs.

The function coordinates progress, logging, and completion callbacks (on_progress, on_log, on_done) while running the job and returns the job's exit or status code.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `spec` | `JobSpec` | ✅ | — |
| `settings` | `Settings` | ✅ | — |
| `inputs_desc` | `str` | ✅ | — |

#### Returns

**Type:** `int`

—

#### Complexity

Not analyzed

---



### on_progress

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def on_progress(pct):
```

#### Description

Callback invoked to handle or report progress updates during a run.

It receives a single progress value and is intended to be called as progress changes (e.g., to update a progress bar, log progress, or trigger side effects).


pct is the current progress value, provided as a numeric percentage (or progress fraction) representing how far the operation has advanced.

This function does not return a meaningful value and is used for its side effects (returns None).

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `pct` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### on_log

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def on_log(line):
```

#### Description

Receive and handle a single line of log output (most likely from a subprocess such as ffmpeg).

This callback is intended to process, record, or display each incoming log line as it is produced.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `line` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### on_done

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def on_done(code, last):
```

#### Description

Callback invoked when a run finishes; it handles the finalization logic for the run using the process exit code and the last captured output.

The function performs any cleanup or status handling needed after the run completes.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `code` | `Unknown` | ✅ | — |
| `last` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### main

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def main(argv=None) -> int:
```

#### Description

Acts as the command-line entry point for the turboffmpeg package, parsing the provided argv (or using the system arguments) to run the CLI logic and returning an appropriate process exit code.

It contains a nested helper function named common used during command handling.


argv is an optional sequence of command-line arguments; if not provided the function will use the default process arguments (typically sys.argv).

Returns an integer exit code indicating success or failure of the CLI invocation.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `argv` = `None` | `Unknown` | ❌ | — |

#### Returns

**Type:** `int`

Returns an integer exit code indicating success or failure of the CLI invocation.

#### Complexity

Not analyzed

---



### common

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def common(sp):
```

#### Description

Perform common setup or configuration for a parser-like object passed in, typically to add or register shared command-line options or behaviors used by multiple CLI commands.

sp is the parser-like object (for example a subparser or argument group) that will be modified to include the common options or configuration; the function mutates this object rather than returning a new one.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `sp` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



---

## Navigation

**↑ Parent Directory:** [Go up](./README.md)

---

*This documentation was automatically generated by AI ([Woden DocBot](https://github.com/marketplace/ai-document-creator)) and may contain errors. It is the responsibility of the user to validate the accuracy and completeness of this documentation.*
