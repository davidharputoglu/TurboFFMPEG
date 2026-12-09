<!-- METADATA: {"source_path": "turboffmpeg/app/ui/pages_tools.py", "source_sha": "8c0aa6c6ceb24d960ee91945a597fecbcb4c51bd", "extraction_quality": "full_ast", "model": "gpt-5-mini", "generated_at": "2026-12-09T21:32:13Z", "doc_type": "file"} -->
<details>
<summary>Documentation Metadata (click to expand)</summary>

```json
{
  "doc_type": "file_overview",
  "file_path": "turboffmpeg/app/ui/pages_tools.py",
  "source_hash": "3be6f2870ccdd55ef426db57575e3779b09bced825382496cdd4d3882097094b",
  "last_updated": "2026-12-09T21:32:13.892987+00:00",
  "git_sha": "8c0aa6c6ceb24d960ee91945a597fecbcb4c51bd",
  "tokens_used": 9426,
  "complexity_score": 5,
  "estimated_review_time_minutes": 15,
  "external_dependencies": [
    "tempfile",
    "pathlib",
    "PyQt6.QtCore",
    "PyQt6.QtWidgets"
  ]
}
```

</details>

[Documentation Home](../../../README.md) > [turboffmpeg](../../README.md) > [app](../README.md) > [ui](./README.md) > **pages_tools**

---

# pages_tools.py

> **File:** `turboffmpeg/app/ui/pages_tools.py`

![Complexity: Medium](https://img.shields.io/badge/Complexity-Medium-yellow) ![Review Time: 15min](https://img.shields.io/badge/Review_Time-15min-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)
- [Maintenance Notes](#maintenance-notes)
- [Functions and Classes](#functions-and-classes)

---

## Overview

This module defines a ToolsPage user interface component for the application using PyQt6. It implements a QWidget subclass that aggregates a variety of media manipulation tool interfaces — such as cutting, merging, audio extraction, GIF creation, filter application, normalization, and executing custom commands — into a single page. The UI makes use of standard Qt widgets (buttons, labels, sliders, checkboxes, combo boxes, form groups, list widgets and plain text edit) and organizes functionality into logical sections or tabs for user workflows. The module also imports the tempfile module, indicating support for temporary file handling during operations.

## Dependencies

### External Dependencies

| Module | Usage |
| --- | --- |
| `tempfile` | import tempfile |
| `pathlib` | from pathlib import Path |
| `PyQt6.QtCore` | from PyQt6.QtCore import Qt |
| `PyQt6.QtWidgets` | from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QPushButton, QLabel, QFileDialog,
    QLineEdit, QGroupBox, QFormLayout, QComboBox, QTabWidget, QListWidget,
    QMessageBox, QSlider, QCheckBox, QPlainTextEdit,
) |

### Internal Dependencies

| Module | Usage |
| --- | --- |
| `app.core.ffmpeg_engine` | from app.core.ffmpeg_engine import JobSpec |

## 📁 Directory

This file is part of the **ui** directory. View the [directory index](./README.md) to see all files in this module.

## Architecture Notes

- Extensive use of PyQt6 widget classes to build a complex UI.
- ToolsPage is implemented as a QWidget subclass to be embedded in the application's interface.
- Imports indicate a tabbed and grouped UI structure (QTabWidget, QGroupBox, QFormLayout).
- Temporary file handling is supported via the tempfile module.

## Maintenance Notes

- Provide a QWidget-based ToolsPage class that presents multiple media tool operations in the application's UI.
- Compose and arrange PyQt6 widgets (buttons, labels, line edits, combo boxes, sliders, checkboxes, group boxes and tabs) to expose controls for cutting, merging, audio extraction, GIF generation, filters, normalization and custom commands.
- Handle file selection and dialog interactions using QFileDialog to load or save media assets used by the tools.
- Manage temporary files (via the tempfile module) that are needed by intermediate processing steps within the tools page.
- Expose user-editable command input and lists (QPlainTextEdit, QListWidget) to allow custom command execution and selection of tool-specific parameters.


---

## Functions and Classes


### ToolsPage

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Methods: 20](https://img.shields.io/badge/Methods-20-blue)

#### Description

ToolsPage is a QWidget that implements a collection of media utility tools (trim, merge, audio operations, GIF creation, filters, normalization, and custom commands) within the application's UI.

Within the pages_tools.py file, ToolsPage acts as the main QWidget that encapsulates all standalone media-related utilities; it brings together the individual tool UI builders and execution handlers so the rest of the application can present a consolidated tools page.

Responsibilities:
- Provide a tabbed user interface for multiple media tooling workflows: trimming, merging, audio processing, GIF creation, filtering, normalization, and custom commands.
- Handle user file selection and dispatching of user requests via helper methods (_pick and _send) and per-tool execution methods (_run_*).
- Manage the UI construction and interactions for each tool tab (methods ending with _tab) so users can configure options for each operation.
- Support management actions specific to merging (adding entries and reordering via _merge_add and _merge_move) and custom output configuration (_custom_out).

#### Inheritance

**Inherits from:** `QWidget`

#### Methods

##### Public Methods

| Method | Type | Description |
| --- | --- | --- |
| `__init__` | instance | Method __init__.<br>**Signature:** `def __init__(self, settings):` |

##### Protected Methods

| Method | Type | Description |
| --- | --- | --- |
| `_pick` | instance | Method _pick.<br>**Signature:** `def _pick(self, edit, filt='Tous (*)'):` |
| `_send` | instance | Method _send.<br>**Signature:** `def _send(self, label, spec):` |
| `_trim_tab` | instance | Method _trim_tab.<br>**Signature:** `def _trim_tab(self):` |
| `_run_trim` | instance | Method _run_trim.<br>**Signature:** `def _run_trim(self):` |
| `_merge_tab` | instance | Method _merge_tab.<br>**Signature:** `def _merge_tab(self):` |
| `_merge_add` | instance | Method _merge_add.<br>**Signature:** `def _merge_add(self):` |
| `_merge_move` | instance | Method _merge_move.<br>**Signature:** `def _merge_move(self, delta):` |
| `_run_merge` | instance | Method _run_merge.<br>**Signature:** `def _run_merge(self):` |
| `_audio_tab` | instance | Method _audio_tab.<br>**Signature:** `def _audio_tab(self):` |
| `_run_audio` | instance | Method _run_audio.<br>**Signature:** `def _run_audio(self):` |
| `_gif_tab` | instance | Method _gif_tab.<br>**Signature:** `def _gif_tab(self):` |
| `_run_gif` | instance | Method _run_gif.<br>**Signature:** `def _run_gif(self):` |
| `_filters_tab` | instance | Method _filters_tab.<br>**Signature:** `def _filters_tab(self):` |
| `_run_filters` | instance | Method _run_filters.<br>**Signature:** `def _run_filters(self):` |
| `_normalize_tab` | instance | Method _normalize_tab.<br>**Signature:** `def _normalize_tab(self):` |
| `_run_norm` | instance | Method _run_norm.<br>**Signature:** `def _run_norm(self):` |
| `_custom_tab` | instance | Method _custom_tab.<br>**Signature:** `def _custom_tab(self):` |
| `_custom_out` | instance | Method _custom_out.<br>**Signature:** `def _custom_out(self):` |
| `_run_custom` | instance | Method _run_custom.<br>**Signature:** `def _run_custom(self):` |

---



### __init__

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def __init__(self, settings):
```

#### Description

Initialize a ToolsPage instance, storing the provided settings and performing any setup required for the page (such as creating or configuring UI elements and internal state) so the ToolsPage is ready for use within the application.

settings: an application settings/configuration object used by the ToolsPage to configure its behavior and initial state.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `settings` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### _pick

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _pick(self, edit, filt='Tous (*)'):
```

#### Description

Likely opens a picker dialog or selection for the given edit control, using an optional filter.

The method coordinates a selection action related to the UI page's tools.


edit is the target editable control or field that will receive the picked value; filt is an optional file/type filter string (default 'Tous (*)') used to limit selectable items.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `edit` | `Unknown` | ✅ | — |
| `filt` = `'Tous (*)'` | `Unknown` | ❌ | — |

#### Complexity

Not analyzed

---



### _send

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _send(self, label, spec):
```

#### Description

Send or dispatch an action or message from the ToolsPage using a short identifier and an associated specification.

It packages the provided label and spec and forwards them to whatever handler or transport the ToolsPage uses to perform the operation.


label is a short identifier or name for the action being sent; spec is a data structure describing the details or parameters of that action to be transmitted.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `label` | `Unknown` | ✅ | — |
| `spec` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### _trim_tab

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _trim_tab(self):
```

#### Description

Initializes or constructs the "trim" tab user interface within the ToolsPage.

This private method encapsulates the setup and configuration necessary for the trim tool tab (widgets, layout, and event bindings) so the ToolsPage can present trimming functionality to the user.

#### Complexity

Not analyzed

---



### _run_trim

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _run_trim(self):
```

#### Description

Initiates and executes the trim operation for a selected media file within the ToolsPage UI.

It gathers the user-specified start/end times and other options from the page, invokes the underlying trimming logic (likely via ffmpeg), and updates the UI with progress and the result.


Performs the operation as a side effect and does not return a meaningful value (returns None).

#### Complexity

Not analyzed

---



### _merge_tab

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _merge_tab(self):
```

#### Description

Set up and configure the "merge" tab within the ToolsPage UI.

This private helper constructs the widgets, layouts, and any event bindings needed for the merge functionality so the page can present and handle merge-related user interactions.

#### Complexity

Not analyzed

---



### _merge_add

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _merge_add(self):
```

#### Description

Internal helper method on the ToolsPage that handles adding a new item or entry to the merge functionality on the tools UI.

It encapsulates the UI logic required when the user requests to add a file/segment/entry to be merged.


Does not return a value (operates via side effects on the ToolsPage instance, updating UI state and internal lists).

#### Complexity

Not analyzed

---



### _merge_move

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _merge_move(self, delta):
```

#### Description

Internal helper method on the ToolsPage class that adjusts a merge-related element by a provided offset.

It performs the action of moving or updating the merge state by the given delta value.


delta is an offset/amount that determines how far (and in which direction) the merge element should be moved; its exact units depend on the surrounding code (e.g., pixels, frames, or list indices).

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `delta` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### _run_merge

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _run_merge(self):
```

#### Description

Initiates and executes the merge operation for the Tools page UI.

It coordinates the necessary UI state, collects inputs from the page, and runs the merge process (likely combining media or files) when invoked.

#### Complexity

Not analyzed

---



### _audio_tab

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _audio_tab(self):
```

#### Description

Create and configure the "Audio" tab of the Tools page UI for the ToolsPage class.

This method sets up the controls, layout, and event handlers related to audio tools and options within the application's interface.

#### Complexity

Not analyzed

---



### _run_audio

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _run_audio(self):
```

#### Description

Initiates and executes the audio-related operation for the ToolsPage.

When called, it performs whatever audio processing, conversion, or task the ToolsPage provides and coordinates any required UI updates or background execution.

#### Complexity

Not analyzed

---



### _gif_tab

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _gif_tab(self):
```

#### Description

Create and configure the GIF tool tab within the ToolsPage UI.

This private method builds the widgets, layout, and callbacks needed for the user to create or manipulate GIFs from the application's inputs and settings.

#### Complexity

Not analyzed

---



### _run_gif

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _run_gif(self):
```

#### Description

Initiates and runs the GIF generation action in the ToolsPage UI.

This private helper method triggers the logic that takes the currently configured inputs in the page and starts the process to create a GIF (for example, invoking conversion or processing routines and updating the UI/state accordingly).

#### Complexity

Not analyzed

---



### _filters_tab

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _filters_tab(self):
```

#### Description

Create and set up the "Filters" tab UI within the ToolsPage.

It constructs the widgets, layouts, and any associated callbacks or bindings required for users to configure and apply video/audio filters in the tools section of the application.

#### Complexity

Not analyzed

---



### _run_filters

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _run_filters(self):
```

#### Description

Execute the page's configured filter pipeline for the ToolsPage.

It collects the current filter settings from the page instance, runs or applies those filters (for example building/applying the underlying filter chain), and updates the UI or internal job state to reflect the results.

#### Complexity

Not analyzed

---



### _normalize_tab

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _normalize_tab(self):
```

#### Description

Internal helper method on the ToolsPage class that prepares or updates the state of the "normalize" tab in the tools UI.

It centralizes whatever setup, state normalization, or UI updates are needed so the normalize tab is shown and behaves consistently.

#### Complexity

Not analyzed

---



### _run_norm

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _run_norm(self):
```

#### Description

Initiates and runs the "norm" tool or normalization process provided by the ToolsPage UI.

It coordinates whatever UI state and internal logic are required to start and execute the normalization operation when invoked (typically in response to a user action).

#### Complexity

Not analyzed

---



### _custom_tab

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _custom_tab(self):
```

#### Description

Builds and returns the custom tools tab for the ToolsPage UI.

This method assembles the widgets and layout that make up the page's custom tab and integrates any controls or handlers needed for the custom tools interface.


Returns the constructed UI container (e.g., a widget or layout) that represents the custom tab so it can be added to the ToolsPage.

#### Complexity

Not analyzed

---



### _custom_out

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _custom_out(self):
```

#### Description

An instance method on ToolsPage that performs an operation related to a custom output action or behavior for the tools page UI.

It encapsulates the functionality for handling or creating a custom output within the ToolsPage context.

#### Complexity

Not analyzed

---



### _run_custom

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _run_custom(self):
```

#### Description

Instance method on ToolsPage intended to execute a custom action or operation associated with the tools page UI.

It encapsulates the behavior to run that custom operation when invoked.

#### Complexity

Not analyzed

---



---

## Navigation

**↑ Parent Directory:** [Go up](./README.md)

---

*This documentation was automatically generated by AI ([Woden DocBot](https://github.com/marketplace/ai-document-creator)) and may contain errors. It is the responsibility of the user to validate the accuracy and completeness of this documentation.*
