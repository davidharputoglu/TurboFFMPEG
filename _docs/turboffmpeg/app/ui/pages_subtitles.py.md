<!-- METADATA: {"source_path": "turboffmpeg/app/ui/pages_subtitles.py", "source_sha": "79c924a36a6b8fb19ba8d5fe5c9c2bcaeae0f7e3", "extraction_quality": "full_ast", "model": "gpt-5-mini", "generated_at": "2026-12-09T21:32:13Z", "doc_type": "file"} -->
<details>
<summary>Documentation Metadata (click to expand)</summary>

```json
{
  "doc_type": "file_overview",
  "file_path": "turboffmpeg/app/ui/pages_subtitles.py",
  "source_hash": "5a34aa2f56bc371d83614c23c06c6d2a42a389ce94d04447eeae5c45a27940fe",
  "last_updated": "2026-12-09T21:31:38.900947+00:00",
  "git_sha": "79c924a36a6b8fb19ba8d5fe5c9c2bcaeae0f7e3",
  "tokens_used": 5097,
  "complexity_score": 3,
  "estimated_review_time_minutes": 13,
  "external_dependencies": [
    "pathlib",
    "PyQt6.QtWidgets"
  ]
}
```

</details>

[Documentation Home](../../../README.md) > [turboffmpeg](../../README.md) > [app](../README.md) > [ui](./README.md) > **pages_subtitles**

---

# pages_subtitles.py

> **File:** `turboffmpeg/app/ui/pages_subtitles.py`

![Complexity: Low](https://img.shields.io/badge/Complexity-Low-green) ![Review Time: 13min](https://img.shields.io/badge/Review_Time-13min-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)
- [Maintenance Notes](#maintenance-notes)
- [Functions and Classes](#functions-and-classes)

---

## Overview

This module implements a PyQt6-based UI page for handling subtitles within the application. It provides a SubtitlesPage QWidget that presents controls to either burn subtitles into video (incrustation) or include them as an internal muxed subtitle track. The page relies on a LANGS constant to map human-readable language names to three-letter language codes and composes a set of Qt widgets (buttons, radio buttons, combo boxes, file dialogs, labels, line edits and message boxes) to let the user select subtitle files, pick language and track options, and trigger related actions.

The SubtitlesPage encapsulates the interactive elements and logic for subtitle selection and configuration, exposing methods (8 methods in total) used to build UI layout, respond to user actions (file browsing, option selection), validate choices and communicate the selected subtitle settings to the rest of the application. The module is focused on presenting subtitle-related options and collecting the necessary parameters for either burn-in or muxing workflows.

## Dependencies

### External Dependencies

| Module | Usage |
| --- | --- |
| `pathlib` | from pathlib import Path |
| `PyQt6.QtWidgets` | from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QPushButton, QLabel, QFileDialog,
    QLineEdit, QGroupBox, QFormLayout, QRadioButton, QButtonGroup, QComboBox,
    QMessageBox,
) |

### Internal Dependencies

| Module | Usage |
| --- | --- |
| `app.core.ffmpeg_engine` | from app.core.ffmpeg_engine import JobSpec |

## 📁 Directory

This file is part of the **ui** directory. View the [directory index](./README.md) to see all files in this module.

## Architecture Notes

- Defines a mapping constant (LANGS) for human-readable language names to three-letter codes.
- Implements a GUI page as a QWidget subclass using PyQt6 widgets and layouts.
- UI construction and user interaction handling are encapsulated as multiple methods on the SubtitlesPage class.

## Maintenance Notes

- Provide a QWidget (SubtitlesPage) that composes subtitle-related UI controls using PyQt6 widgets.
- Offer user controls to choose between burning subtitles into video or adding them as an internal muxed track.
- Allow browsing and selecting subtitle files and specifying associated metadata such as language.
- Validate user selections and expose or emit the configured subtitle options for downstream processing.


---

## Constants

| Name | Type | Value |
| --- | --- | --- |
| `LANGS` | — | `{'français': 'fre', 'anglais': 'eng', 'espagnol': 'spa', 'allemand': 'ger', 'italien': 'i…` |



---

## Functions and Classes


### SubtitlesPage

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Methods: 8](https://img.shields.io/badge/Methods-8-blue)

#### Description

SubtitlesPage is a GUI page widget that provides an interface for working with subtitle tracks for a video.

Within pages_subtitles.py this class implements the subtitles-focused page of the application's UI, encapsulating all UI controls and actions related to selecting subtitle sources and running subtitle jobs. It serves as the user-facing component that ties subtitle selection, detection, and job submission together.

Responsibilities:
- Initialize and update the page UI and its state (_update_ui, __init__)
- Allow users to select the input video, subtitle file, and desired output location (pick_video, pick_sub, pick_out)
- Detect subtitle tracks or related metadata from the selected video (detect_tracks)
- Start and manage subtitle processing tasks or workflows (run_job)
- Queue or enqueue jobs for later processing (_enqueue)

#### Inheritance

**Inherits from:** `QWidget`

#### Methods

##### Public Methods

| Method | Type | Description |
| --- | --- | --- |
| `__init__` | instance | Method __init__.<br>**Signature:** `def __init__(self, settings):` |
| `detect_tracks` | instance | Method detect_tracks.<br>**Signature:** `def detect_tracks(self):` |
| `pick_video` | instance | Method pick_video.<br>**Signature:** `def pick_video(self):` |
| `pick_sub` | instance | Method pick_sub.<br>**Signature:** `def pick_sub(self):` |
| `pick_out` | instance | Method pick_out.<br>**Signature:** `def pick_out(self):` |
| `run_job` | instance | Method run_job.<br>**Signature:** `def run_job(self):` |

##### Protected Methods

| Method | Type | Description |
| --- | --- | --- |
| `_update_ui` | instance | Method _update_ui.<br>**Signature:** `def _update_ui(self):` |
| `_enqueue` | instance | Method _enqueue.<br>**Signature:** `def _enqueue(self, label, spec):` |

---



### __init__

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def __init__(self, settings):
```

#### Description

Initializes a SubtitlesPage instance, setting up its internal state and UI using the provided configuration.

This constructor prepares the subtitles page so it is ready for use within the application.


settings: an application or page configuration object used to configure the behavior and appearance of the subtitles page.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `settings` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### _update_ui

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _update_ui(self):
```

#### Description

Refreshes or updates the user interface elements of the SubtitlesPage.

It applies current state and data from the SubtitlesPage instance to the visible widgets so the page reflects the latest subtitle-related settings and content.

#### Complexity

Not analyzed

---



### detect_tracks

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def detect_tracks(self):
```

#### Description

Scans the currently loaded media/source for subtitle tracks and updates the subtitles page accordingly.

Typically this will enumerate available subtitle streams, detect their properties (such as language and format), and refresh the UI to present those tracks to the user.

#### Complexity

Not analyzed

---



### pick_video

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def pick_video(self):
```

#### Description

Opens a file-selection flow on the subtitles page to allow the user to choose a video file to work with (e.g., for extracting, adding, or timing subtitles).

It handles the UI interactions required to pick and register the selected video within the SubtitlesPage state.

#### Complexity

Not analyzed

---



### pick_sub

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def pick_sub(self):
```

#### Description

Handles the action of selecting a subtitle within the SubtitlesPage UI.

It is responsible for initiating or performing the subtitle pick operation when the user chooses a subtitle.

#### Complexity

Not analyzed

---



### pick_out

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def pick_out(self):
```

#### Description

Initiates the SubtitlesPage UI action to pick out subtitle data or files.

It is intended to be called in response to a user event and will perform the necessary UI work (for example opening a file picker or starting an extraction) and update the page state accordingly.

#### Complexity

Not analyzed

---



### run_job

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def run_job(self):
```

#### Description

Initiates and executes the subtitle-related processing task for the SubtitlesPage.

It collects the current UI settings and inputs, starts the background job that performs subtitle operations (such as extraction, conversion, or embedding), and updates the page's state or UI with progress and results.

#### Complexity

Not analyzed

---



### _enqueue

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _enqueue(self, label, spec):
```

#### Description

Add or schedule a subtitle-related task to an internal queue for the SubtitlesPage.

The method accepts a human-readable label and a specification object (spec) that describes the subtitle operation to be enqueued and records it so the page can later process or display the pending task.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `label` | `Unknown` | ✅ | — |
| `spec` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



---

## Navigation

**↑ Parent Directory:** [Go up](./README.md)

---

*This documentation was automatically generated by AI ([Woden DocBot](https://github.com/marketplace/ai-document-creator)) and may contain errors. It is the responsibility of the user to validate the accuracy and completeness of this documentation.*
