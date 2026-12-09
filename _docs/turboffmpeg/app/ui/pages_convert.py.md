<!-- METADATA: {"source_path": "turboffmpeg/app/ui/pages_convert.py", "source_sha": "07aea9ad6720281ed89c4af8f23a5704d3ddf2da", "extraction_quality": "full_ast", "model": "gpt-5-mini", "generated_at": "2026-12-09T21:32:13Z", "doc_type": "file"} -->
<details>
<summary>Documentation Metadata (click to expand)</summary>

```json
{
  "doc_type": "file_overview",
  "file_path": "turboffmpeg/app/ui/pages_convert.py",
  "source_hash": "0fb2a8399adb928a5bce0e830bb879e9afce626eb31252d77be8a0a0ad8ac41f",
  "last_updated": "2026-12-09T21:31:28.764691+00:00",
  "git_sha": "07aea9ad6720281ed89c4af8f23a5704d3ddf2da",
  "tokens_used": 4275,
  "complexity_score": 1,
  "estimated_review_time_minutes": 10,
  "external_dependencies": [
    "pathlib",
    "PyQt6.QtCore",
    "PyQt6.QtWidgets"
  ]
}
```

</details>

[Documentation Home](../../../README.md) > [turboffmpeg](../../README.md) > [app](../README.md) > [ui](./README.md) > **pages_convert**

---

# pages_convert.py

> **File:** `turboffmpeg/app/ui/pages_convert.py`

![Complexity: Low](https://img.shields.io/badge/Complexity-Low-green) ![Review Time: 10min](https://img.shields.io/badge/Review_Time-10min-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)
- [Maintenance Notes](#maintenance-notes)
- [Functions and Classes](#functions-and-classes)

---

## Overview

This module defines a GUI page used for conversion configuration inside a PyQt6 application. It provides a ConvertPage class derived from QWidget that assembles user interface controls for choosing files, selecting a target format, setting quality and encoder presets, and toggling related options. A PRESETS constant supplies a set of preset conversion profiles (for example a "YouTube 1080p" profile) that the page exposes to users to quickly apply common settings.

The ConvertPage encapsulates the widgets and interactions required to collect conversion parameters from the user: file selection, output format selection, sliders and text fields for quality and bitrate influence, and checkboxes for optional behaviors. The page is intended to be integrated into a larger application workflow to start and manage conversion jobs using the configured options.

## Dependencies

### External Dependencies

| Module | Usage |
| --- | --- |
| `pathlib` | from pathlib import Path |
| `PyQt6.QtCore` | from PyQt6.QtCore import Qt |
| `PyQt6.QtWidgets` | from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QPushButton, QLabel, QFileDialog,
    QListWidget, QComboBox, QSlider, QLineEdit, QGroupBox, QFormLayout,
    QCheckBox, QMessageBox,
) |

### Internal Dependencies

| Module | Usage |
| --- | --- |
| `app.core.ffmpeg_engine` | from app.core.ffmpeg_engine import (VIDEO_CONTAINERS, AUDIO_CONTAINERS, probe,
                                    human_duration, JobSpec) |

## 📁 Directory

This file is part of the **ui** directory. View the [directory index](./README.md) to see all files in this module.

## Architecture Notes

- Implements a PyQt6-based GUI: many imports from PyQt6.QtWidgets and PyQt6.QtCore indicate widget construction and event-driven UI.
- Provides a module-level PRESETS dictionary for reusable configuration profiles.
- Encapsulates UI functionality in a single QWidget-derived class (ConvertPage) with multiple methods (7 methods total) for handling the page behavior.

## Maintenance Notes

- Provide a QWidget-based page (ConvertPage) that hosts controls for selecting input files and configuring conversion options.
- Expose UI elements for choosing target format, adjusting quality/preset values, and enabling or disabling conversion-related flags.
- Offer a set of predefined conversion profiles via the PRESETS constant so users can quickly apply common configurations.
- Collect and validate the user-provided conversion settings to be consumed by the rest of the application (e.g., conversion executor).


---

## Constants

| Name | Type | Value |
| --- | --- | --- |
| `PRESETS` | — | `{'Personnalisé': {}, 'YouTube 1080p': {'format': 'mp4', 'crf': 20, 'preset': 'slow', 'aud…` |



---

## Functions and Classes


### ConvertPage

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Methods: 7](https://img.shields.io/badge/Methods-7-blue)

#### Description

ConvertPage is a QWidget that serves as the user interface page for preparing and queuing media conversion tasks.

Within pages_convert.py, ConvertPage encapsulates the conversion preparation UI and interactions, acting as the page component where users assemble and configure conversion jobs before handing them off to the rest of the application. It coordinates user-driven actions related to file selection, output configuration, presets, and job submission.

Responsibilities:
- Allow users to add input files to the conversion list (add_files).
- Remove selected items from the conversion list (remove_selected).
- Provide a dialog or mechanism for selecting the output directory for converted files (pick_output_dir).
- Update UI elements that display file or job information when selections or settings change (_update_info).
- Apply selected conversion presets to the current selection or job configuration (_apply_preset).
- Enqueue prepared conversion jobs so they can be executed by the application's processing pipeline (enqueue).

#### Inheritance

**Inherits from:** `QWidget`

#### Methods

##### Public Methods

| Method | Type | Description |
| --- | --- | --- |
| `__init__` | instance | Method __init__.<br>**Signature:** `def __init__(self, settings):` |
| `add_files` | instance | Method add_files.<br>**Signature:** `def add_files(self):` |
| `remove_selected` | instance | Method remove_selected.<br>**Signature:** `def remove_selected(self):` |
| `pick_output_dir` | instance | Method pick_output_dir.<br>**Signature:** `def pick_output_dir(self):` |
| `enqueue` | instance | Method enqueue.<br>**Signature:** `def enqueue(self):` |

##### Protected Methods

| Method | Type | Description |
| --- | --- | --- |
| `_update_info` | instance | Method _update_info.<br>**Signature:** `def _update_info(self):` |
| `_apply_preset` | instance | Method _apply_preset.<br>**Signature:** `def _apply_preset(self, name):` |

---



### __init__

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def __init__(self, settings):
```

#### Description

Initialize a ConvertPage instance, setting up the page's state and UI-related attributes using the provided settings.

This constructor prepares the object so it is ready for use within the application conversion workflow.


settings: a configuration or settings object used to configure the ConvertPage instance (e.g., application or user preferences that influence page behavior).

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `settings` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### add_files

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def add_files(self):
```

#### Description

Adds one or more files to the ConvertPage's list of files to be processed.

This method is responsible for handling the UI action of selecting or appending files so they appear in the page's conversion queue or file list.

#### Complexity

Not analyzed

---



### remove_selected

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def remove_selected(self):
```

#### Description

Remove the currently selected item or items from the conversion list or UI component managed by the ConvertPage.

This method updates the page state to reflect that those selections are no longer part of the conversion queue.

#### Complexity

Not analyzed

---



### pick_output_dir

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def pick_output_dir(self):
```

#### Description

Opens a user interface control to let the user choose or change the directory where converted files will be placed, and updates the ConvertPage state with the selected output path.

#### Complexity

Not analyzed

---



### _update_info

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _update_info(self):
```

#### Description

Refreshes or recalculates the conversion-related information shown on the ConvertPage UI.

It updates the displayed details (such as estimated output, progress, or metadata) based on the current state of the page and any selected inputs or settings.

#### Complexity

Not analyzed

---



### _apply_preset

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _apply_preset(self, name):
```

#### Description

Apply a saved conversion preset identified by name to the ConvertPage, updating the page's settings and UI to reflect that preset's parameters.

name is the identifier (usually a string) of the preset to apply; the method uses it to look up preset values and populate the page's conversion options accordingly.

None (the method updates the page state/UI in place).

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `name` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### enqueue

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def enqueue(self):
```

#### Description

Adds the current conversion task or job represented by the ConvertPage instance to the application's processing queue so it will be processed later.

This typically collects the selected input, output settings, and any metadata from the page and places them into the encoder/job queue.

#### Complexity

Not analyzed

---



---

## Navigation

**↑ Parent Directory:** [Go up](./README.md)

---

*This documentation was automatically generated by AI ([Woden DocBot](https://github.com/marketplace/ai-document-creator)) and may contain errors. It is the responsibility of the user to validate the accuracy and completeness of this documentation.*
