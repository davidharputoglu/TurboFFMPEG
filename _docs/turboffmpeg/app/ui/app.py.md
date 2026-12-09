<!-- METADATA: {"source_path": "turboffmpeg/app/ui/app.py", "source_sha": "00f45b6c1fd4f8548d02c8e9f9f8408819bd39f1", "extraction_quality": "full_ast", "model": "gpt-5-mini", "generated_at": "2026-12-09T21:32:13Z", "doc_type": "file"} -->
<details>
<summary>Documentation Metadata (click to expand)</summary>

```json
{
  "doc_type": "file_overview",
  "file_path": "turboffmpeg/app/ui/app.py",
  "source_hash": "24b2fb7b74df55393f8fc4ed90cb23f943095236b5ddd38d080fbe9ea0c8c953",
  "last_updated": "2026-12-09T21:31:27.576300+00:00",
  "git_sha": "00f45b6c1fd4f8548d02c8e9f9f8408819bd39f1",
  "tokens_used": 3591,
  "complexity_score": 1,
  "estimated_review_time_minutes": 8,
  "external_dependencies": [
    "sys",
    "pathlib",
    "PyQt6.QtCore",
    "PyQt6.QtGui",
    "PyQt6.QtWidgets"
  ]
}
```

</details>

[Documentation Home](../../../README.md) > [turboffmpeg](../../README.md) > [app](../README.md) > [ui](./README.md) > **app**

---

# app.py

> **File:** `turboffmpeg/app/ui/app.py`

![Complexity: Low](https://img.shields.io/badge/Complexity-Low-green) ![Review Time: 8min](https://img.shields.io/badge/Review_Time-8min-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)
- [Maintenance Notes](#maintenance-notes)
- [Functions and Classes](#functions-and-classes)

---

## Overview

This module defines the main graphical user interface for TurboFFMPEG using PyQt6. It provides a QMainWindow subclass named MainWindow that constructs a window with a sidebar navigation and multiple pages, wired into a stacked widget so users can switch between the app's primary sections (conversion, subtitles, tools, etc.). A module-level NAV_ITEMS constant lists the sidebar entries and their internal identifiers, and a run function is provided to start the QApplication and show the main window.

The MainWindow exposes methods for setting up the UI layout, creating the sidebar and page stack, and handling navigation and close events. The implementation relies on standard PyQt6 widgets (QWidget, QHBoxLayout, QVBoxLayout, QPushButton, QStackedWidget, QLabel, QFrame, QStatusBar, QMessageBox) and Qt core primitives, and it manages application-level visuals such as fonts and icons for the main window and its sidebar entries.

## Dependencies

### External Dependencies

| Module | Usage |
| --- | --- |
| `sys` | import sys |
| `pathlib` | from pathlib import Path |
| `PyQt6.QtCore` | from PyQt6.QtCore import Qt |
| `PyQt6.QtGui` | from PyQt6.QtGui import QFont, QIcon |
| `PyQt6.QtWidgets` | from PyQt6.QtWidgets import (
    QApplication, QMainWindow, QWidget, QHBoxLayout, QVBoxLayout, QPushButton,
    QStackedWidget, QLabel, QFrame, QStatusBar, QMessageBox,
) |

### Internal Dependencies

| Module | Usage |
| --- | --- |
| `app.core.themes` | from app.core.themes import BUILTIN_THEMES, get_palette, build_qss, all_theme_names |
| `app.ui.pages_convert` | from app.ui.pages_convert import ConvertPage |
| `app.ui.pages_subtitles` | from app.ui.pages_subtitles import SubtitlesPage |
| `app.ui.pages_tools` | from app.ui.pages_tools import ToolsPage |
| `app.ui.pages_queue` | from app.ui.pages_queue import QueuePage |
| `app.ui.pages_settings` | from app.ui.pages_settings import SettingsPage |
| `app.ui.pages_about` | from app.ui.pages_about import AboutPage |
| `app.core.ffmpeg_engine` |         from app.core.ffmpeg_engine import ffmpeg_version |

## 📁 Directory

This file is part of the **ui** directory. View the [directory index](./README.md) to see all files in this module.

## Architecture Notes

- Uses PyQt6 widgets and layouts to compose the GUI (QMainWindow, QStackedWidget, QPushButton, layouts, QLabel, QStatusBar).
- Sidebar-driven navigation with a stacked widget to switch between named pages.
- Centralized application startup function (run) that instantiates QApplication and the main window.

## Maintenance Notes

- Define the NAV_ITEMS constant that enumerates sidebar entries and their identifiers for the application.
- Provide MainWindow, a QMainWindow subclass that builds the main UI including a sidebar, stacked pages, and status bar.
- Implement methods on MainWindow to construct layouts, handle page switching via the sidebar, and respond to window close events.
- Expose a run() function that initializes the QApplication, creates and shows the MainWindow, and starts the Qt event loop.


---

## Constants

| Name | Type | Value |
| --- | --- | --- |
| `NAV_ITEMS` | — | `[('🎬 Conversion', 'convert'), ('💬 Sous-titres', 'subtitles'), ('🛠 Outils', 'tools'), ("📋…` |



---

## Functions and Classes


### MainWindow

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Methods: 4](https://img.shields.io/badge/Methods-4-blue)

#### Description

MainWindow is a QMainWindow subclass that provides the primary application window and top-level UI entry point for the module.

As the central UI class in the file, MainWindow orchestrates the top-level user interface behavior, handling navigation and theme management for the application. It serves as the primary entry point through which other components interact with the windowed UI.

Responsibilities:
- Initialize and configure the main application window and its initial state (__init__).
- Navigate or switch the visible content or views within the window (goto).
- Apply a visual theme or stylesheet to the window and its contents (apply_theme).
- Refresh or reload the available themes, making updated theme options available to the UI (refresh_themes).

#### Inheritance

**Inherits from:** `QMainWindow`

#### Methods

##### Public Methods

| Method | Type | Description |
| --- | --- | --- |
| `__init__` | instance | Method __init__.<br>**Signature:** `def __init__(self, settings):` |
| `goto` | instance | Method goto.<br>**Signature:** `def goto(self, key: str):` |
| `apply_theme` | instance | Method apply_theme.<br>**Signature:** `def apply_theme(self, name: str):` |
| `refresh_themes` | instance | Method refresh_themes.<br>**Signature:** `def refresh_themes(self):` |

---



### __init__

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def __init__(self, settings):
```

#### Description

Initialize a MainWindow instance for the application's GUI, creating and configuring the window and its child widgets and preparing the UI for use.

It applies the provided settings to control initial state, layout, and behavior and sets up any necessary connections and internal state.


settings is an object or mapping that provides application configuration used during initialization (for example window preferences, default values, or feature toggles) to configure the MainWindow's initial appearance and behavior.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `settings` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### goto

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def goto(self, key: str):
```

#### Description

Navigate the application's main window to a different view or section identified by the given key string.

It triggers the UI to switch context based on that key.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `key` | `str` | ✅ | — |

#### Complexity

Not analyzed

---



### apply_theme

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def apply_theme(self, name: str):
```

#### Description

Apply a visual theme identified by the given name to the application's main window.

This method updates the UI styling so the window and its child widgets reflect the selected theme, typically by loading and applying the corresponding style resources or settings.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `name` | `str` | ✅ | — |

#### Complexity

Not analyzed

---



### refresh_themes

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def refresh_themes(self):
```

#### Description

Refreshes the available UI themes for the MainWindow, updating the application's theme list and applying any changes to the interface so the displayed theme options are current.

#### Complexity

Not analyzed

---



### run

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def run(settings) -> int:
```

#### Description

Start and run the application's UI using the provided settings, performing initialization and entering the main event loop until the application exits.

It coordinates setup, execution, and teardown related to the UI lifecycle and returns an exit status.


settings is a configuration or options object that controls how the application is initialized and run (for example UI preferences, paths, or runtime flags).

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `settings` | `Unknown` | ✅ | — |

#### Returns

**Type:** `int`

—

#### Complexity

Not analyzed

---



---

## Navigation

**↑ Parent Directory:** [Go up](./README.md)

---

*This documentation was automatically generated by AI ([Woden DocBot](https://github.com/marketplace/ai-document-creator)) and may contain errors. It is the responsibility of the user to validate the accuracy and completeness of this documentation.*
