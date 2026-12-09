<!-- METADATA: {"source_path": "turboffmpeg/app/ui/pages_about.py", "source_sha": "3fb3abef0e90e71d7c2507db9a1be8bf0ff31565", "extraction_quality": "full_ast", "model": "gpt-5-mini", "generated_at": "2026-12-09T21:32:13Z", "doc_type": "file"} -->
<details>
<summary>Documentation Metadata (click to expand)</summary>

```json
{
  "doc_type": "file_overview",
  "file_path": "turboffmpeg/app/ui/pages_about.py",
  "source_hash": "8b912657a63e1b0d43821544eb4e274c26f9717edc73c42e9c06e6f4e3d3b182",
  "last_updated": "2026-12-09T21:31:23.135223+00:00",
  "git_sha": "3fb3abef0e90e71d7c2507db9a1be8bf0ff31565",
  "tokens_used": 1990,
  "complexity_score": 1,
  "estimated_review_time_minutes": 5,
  "external_dependencies": [
    "PyQt6.QtWidgets",
    "PyQt6.QtCore",
    "pathlib"
  ]
}
```

</details>

[Documentation Home](../../../README.md) > [turboffmpeg](../../README.md) > [app](../README.md) > [ui](./README.md) > **pages_about**

---

# pages_about.py

> **File:** `turboffmpeg/app/ui/pages_about.py`

![Complexity: Low](https://img.shields.io/badge/Complexity-Low-green) ![Review Time: 5min](https://img.shields.io/badge/Review_Time-5min-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)
- [Maintenance Notes](#maintenance-notes)
- [Functions and Classes](#functions-and-classes)

---

## Overview

This module implements an "About" page as a PyQt6 QWidget that displays application metadata such as credits, license, version and runtime environment. It defines an ABOUT_HTML constant containing the HTML content used on the page and provides an AboutPage class that constructs the visual layout using QVBoxLayout, QLabel, QPushButton, QMessageBox and QScrollArea. The page integrates with the application's ffmpeg engine by importing and calling ffmpeg_version and find_ffmpeg to show information about the installed ffmpeg binary when requested.

The AboutPage class encapsulates the UI assembly and user interactions for the about screen: arranging the static HTML content, exposing a control to query ffmpeg details, and presenting results or error messages in the interface. The widget applies Qt alignment and scrollable content to ensure the about information is presented cleanly within the main application window.

## Dependencies

### External Dependencies

| Module | Usage |
| --- | --- |
| `PyQt6.QtWidgets` | from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QLabel, QPushButton, QMessageBox, QScrollArea,
) |
| `PyQt6.QtCore` |         from PyQt6.QtCore import Qt as _Qt |
| `pathlib` |         from pathlib import Path |

### Internal Dependencies

| Module | Usage |
| --- | --- |
| `app.core.ffmpeg_engine` | from app.core.ffmpeg_engine import ffmpeg_version, find_ffmpeg |

## 📁 Directory

This file is part of the **ui** directory. View the [directory index](./README.md) to see all files in this module.

## Architecture Notes

- PyQt6 widget-based UI construction using QVBoxLayout, QLabel, QPushButton, QMessageBox and QScrollArea
- Integration with an application core module (app.core.ffmpeg_engine) to obtain runtime tool information
- HTML-formatted static content used for rich text presentation within a QLabel

## Maintenance Notes

- Provide a QWidget-based AboutPage that presents application credits, license, version and environment information.
- Embed predefined HTML content (ABOUT_HTML) into the page layout for formatted presentation.
- Expose a user control to query ffmpeg details by calling find_ffmpeg and ffmpeg_version from the application's ffmpeg engine.
- Display ffmpeg information or error messages to the user via QMessageBox and inline UI elements.


---

## Constants

| Name | Type | Value |
| --- | --- | --- |
| `ABOUT_HTML` | — | `'\n<h2 style="color:#14b8a6;">⚡ TurboFFMPEG</h2>\n<p><b>Version 1.0.0</b> — Suite graphiq…` |



---

## Functions and Classes


### AboutPage

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Methods: 2](https://img.shields.io/badge/Methods-2-blue)

#### Description

AboutPage is a QWidget subclass that implements the application's About page UI.

Within pages_about.py, AboutPage serves as the concrete widget for the About screen of the application, grouping initialization logic and a dedicated action to show the disclaimer as part of the module's UI components.

Responsibilities:
- Construct and configure the About page user interface during initialization (__init__).
- Provide a mechanism to display the application's disclaimer content to the user (_show_disclaimer).
- Encapsulate About-page specific behavior and interactions within a single QWidget-derived component.

#### Inheritance

**Inherits from:** `QWidget`

#### Methods

##### Public Methods

| Method | Type | Description |
| --- | --- | --- |
| `__init__` | instance | Method __init__.<br>**Signature:** `def __init__(self):` |

##### Protected Methods

| Method | Type | Description |
| --- | --- | --- |
| `_show_disclaimer` | instance | Method _show_disclaimer.<br>**Signature:** `def _show_disclaimer(self):` |

---



### __init__

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def __init__(self):
```

#### Description

Constructor for the AboutPage class; it initializes a new AboutPage instance, setting up the page's initial state and UI components when the object is created.

#### Complexity

Not analyzed

---



### _show_disclaimer

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _show_disclaimer(self):
```

#### Description

Display the application's disclaimer text to the user from the About page.

This private helper method handles presenting the disclaimer content (e.g., in a dialog or UI element) when the AboutPage requests it.

#### Complexity

Not analyzed

---



---

## Navigation

**↑ Parent Directory:** [Go up](./README.md)

---

*This documentation was automatically generated by AI ([Woden DocBot](https://github.com/marketplace/ai-document-creator)) and may contain errors. It is the responsibility of the user to validate the accuracy and completeness of this documentation.*
