<!-- METADATA: {"source_path": "turboffmpeg/app/ui/pages_settings.py", "source_sha": "4f47f4aca92244ce7d959118f2fcb67b3ac737f6", "extraction_quality": "full_ast", "model": "gpt-5-mini", "generated_at": "2026-12-09T21:32:13Z", "doc_type": "file"} -->
<details>
<summary>Documentation Metadata (click to expand)</summary>

```json
{
  "doc_type": "file_overview",
  "file_path": "turboffmpeg/app/ui/pages_settings.py",
  "source_hash": "ef596be77fa43a11c3d376115c1603ac547085e4d389bae5d2c58521fa6ff120",
  "last_updated": "2026-12-09T21:32:01.166091+00:00",
  "git_sha": "4f47f4aca92244ce7d959118f2fcb67b3ac737f6",
  "tokens_used": 8512,
  "complexity_score": 5,
  "estimated_review_time_minutes": 16,
  "external_dependencies": [
    "PyQt6.QtCore",
    "PyQt6.QtGui",
    "PyQt6.QtWidgets",
    "pathlib",
    "subprocess",
    "sys",
    "os"
  ]
}
```

</details>

[Documentation Home](../../../README.md) > [turboffmpeg](../../README.md) > [app](../README.md) > [ui](./README.md) > **pages_settings**

---

# pages_settings.py

> **File:** `turboffmpeg/app/ui/pages_settings.py`

![Complexity: Medium](https://img.shields.io/badge/Complexity-Medium-yellow) ![Review Time: 16min](https://img.shields.io/badge/Review_Time-16min-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)
- [Maintenance Notes](#maintenance-notes)
- [Functions and Classes](#functions-and-classes)

---

## Overview

This module implements the Settings page user interface for the application, including a dedicated Theme Editor dialog for editing and previewing color palettes. It defines a QWidget-based SettingsPage that organizes general, encoding and theme-related settings into a tabbed/grouped UI using PyQt6 widgets. The ThemeEditorDialog is a QDialog that exposes controls to modify individual colors of a theme and provides a live preview of the resulting palette. The module also provides small helper functions intended to interact with standard Qt dialogs for choosing colors and requesting textual input, and it includes a LABELS constant mapping internal color keys to localized display names.

## Dependencies

### External Dependencies

| Module | Usage |
| --- | --- |
| `PyQt6.QtCore` | from PyQt6.QtCore import Qt |
| `PyQt6.QtGui` | from PyQt6.QtGui import QColor, QPixmap, QPainter |
| `PyQt6.QtWidgets` | from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QPushButton, QLabel, QComboBox,
    QSpinBox, QLineEdit, QFormLayout, QGroupBox, QTabWidget, QListWidget,
    QFileDialog, QMessageBox, QDialog, QDialogButtonBox, QGridLayout,
) |
| `pathlib` |         from pathlib import Path |
| `subprocess` |                 import subprocess, sys, os |
| `sys` |                 import subprocess, sys, os |
| `os` |                 import subprocess, sys, os |

### Internal Dependencies

| Module | Usage |
| --- | --- |
| `app.core.themes` | from app.core.themes import BUILTIN_THEMES, PALETTE_KEYS, get_palette, DEFAULT_THEME_NAME |

## 📁 Directory

This file is part of the **ui** directory. View the [directory index](./README.md) to see all files in this module.

## Architecture Notes

- Extensive use of PyQt6 widget classes (QWidget, QDialog, layouts, buttons, lists and form controls) for building the GUI.
- Separation of concerns between a page widget (SettingsPage) and a specialized modal editor dialog (ThemeEditorDialog).
- Use of a module-level constant (LABELS) to localize or humanize internal keys for presentation in the UI.

## Maintenance Notes

- Present an application SettingsPage composed of grouped controls and tabs for configuring general, encoding and theme options using PyQt6 widgets.
- Provide a ThemeEditorDialog for editing each color in a user-customizable palette and previewing the resulting theme.
- Expose utility dialog wrappers (QColorDialog_getColor and QInputDialog_getText) for obtaining colors and text input through Qt dialog interactions.
- Define a LABELS constant that maps internal palette keys (e.g. 'bg', 'fg') to user-facing labels for the theme editor UI.


---

## Constants

| Name | Type | Value |
| --- | --- | --- |
| `LABELS` | — | `{'bg': 'Fond', 'bg_alt': 'Fond secondaire', 'surface': 'Surface', 'fg': 'Texte', 'fg_mute…` |



---

## Functions and Classes


### ThemeEditorDialog

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Methods: 3](https://img.shields.io/badge/Methods-3-blue)

#### Description

A dialog for editing a color palette: allows the user to modify individual colors and see a live preview of the resulting theme.

Acts as the dedicated UI component within pages_settings.py for theme customization, providing an interactive palette editor and preview functionality used by the settings pages. It encapsulates the dialog logic for color selection and preview rendering.

Responsibilities:
- Initialize and present a modal dialog for palette editing (__init__)
- Allow the user to pick or change individual colors used by the theme (pick)
- Render and update a preview of the theme to reflect color changes (_render_preview)

#### Inheritance

**Inherits from:** `QDialog`

#### Methods

##### Public Methods

| Method | Type | Description |
| --- | --- | --- |
| `__init__` | instance | Method __init__.<br>**Signature:** `def __init__(self, parent, name, palette):` |
| `pick` | instance | Method pick.<br>**Signature:** `def pick(self, key):` |

##### Protected Methods

| Method | Type | Description |
| --- | --- | --- |
| `_render_preview` | instance | Method _render_preview.<br>**Signature:** `def _render_preview(self):` |

---



### __init__

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def __init__(self, parent, name, palette):
```

#### Description

Constructor for the ThemeEditorDialog class that initializes a new theme editor dialog instance.

It sets up the dialog using the provided parent widget, theme name, and palette so the dialog can display and edit the given theme.


parent is the dialog's parent widget in the UI, name is a string identifying the theme to edit, and palette is the theme's color/style data (e.g., a mapping or structure describing colors) that the dialog will present and allow the user to modify.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `parent` | `Unknown` | ✅ | — |
| `name` | `Unknown` | ✅ | — |
| `palette` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### pick

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def pick(self, key):
```

#### Description

Open a picker for the given theme entry and apply the chosen value to that entry in the ThemeEditorDialog.

This method triggers the UI flow to let the user select a new value (for example a color) for the specified theme key and updates the dialog state accordingly.


key is the name/identifier of the theme property being edited (e.g., a color or style attribute) that the picker should operate on.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `key` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### _render_preview

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _render_preview(self):
```

#### Description

Render an updated visual preview of the theme being edited inside the ThemeEditorDialog.

This internal helper updates the dialog's preview area to reflect the current theme settings so the user can see changes in real time.

#### Complexity

Not analyzed

---



### QColorDialog_getColor

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def QColorDialog_getColor(initial, parent, title):
```

#### Description

Open a QColorDialog color picker using the provided initial color, parent widget, and window title so the user can select a color.

It acts as a wrapper to present the standard Qt color selection dialog configured with those inputs.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `initial` | `Unknown` | ✅ | — |
| `parent` | `Unknown` | ✅ | — |
| `title` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### SettingsPage

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Methods: 12](https://img.shields.io/badge/Methods-12-blue)

#### Description

SettingsPage is a QWidget that provides the user interface for viewing and editing application settings.

Within the pages_settings module, SettingsPage acts as the central QWidget that encapsulates all settings-related UI and interactions, tying together the different settings tabs and their save/apply actions for the application.

Responsibilities:
- Build and present the general settings tab and handle selection of output directory via a picker.
- Provide the encode settings tab and persist encode-related preferences when requested.
- Present theme-related controls, allow applying a selected theme, editing theme definitions, and deleting themes.
- Offer a legal/documentation tab and open documentation or legal resources when triggered.

#### Inheritance

**Inherits from:** `QWidget`

#### Methods

##### Public Methods

| Method | Type | Description |
| --- | --- | --- |
| `__init__` | instance | Method __init__.<br>**Signature:** `def __init__(self, settings):` |
| `save_general` | instance | Method save_general.<br>**Signature:** `def save_general(self):` |
| `save_encode` | instance | Method save_encode.<br>**Signature:** `def save_encode(self):` |
| `apply_selected_theme` | instance | Method apply_selected_theme.<br>**Signature:** `def apply_selected_theme(self):` |
| `edit_theme` | instance | Method edit_theme.<br>**Signature:** `def edit_theme(self):` |
| `delete_theme` | instance | Method delete_theme.<br>**Signature:** `def delete_theme(self):` |

##### Protected Methods

| Method | Type | Description |
| --- | --- | --- |
| `_general_tab` | instance | Method _general_tab.<br>**Signature:** `def _general_tab(self):` |
| `_pick_outdir` | instance | Method _pick_outdir.<br>**Signature:** `def _pick_outdir(self):` |
| `_encode_tab` | instance | Method _encode_tab.<br>**Signature:** `def _encode_tab(self):` |
| `_themes_tab` | instance | Method _themes_tab.<br>**Signature:** `def _themes_tab(self):` |
| `_legal_tab` | instance | Method _legal_tab.<br>**Signature:** `def _legal_tab(self):` |
| `_open_doc` | instance | Method _open_doc.<br>**Signature:** `def _open_doc(self, rel):` |

---



### __init__

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def __init__(self, settings):
```

#### Description

Initializes a SettingsPage instance, storing or applying the provided settings and performing any necessary setup for the page.

This constructor prepares the SettingsPage object so it is ready to be used within the application's UI.


settings: an object or structure containing the application or user settings that the page will display and/or edit.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `settings` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### _general_tab

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _general_tab(self):
```

#### Description

Builds and configures the "General" settings tab of the SettingsPage UI.

The method assembles the widgets, layout and any default values or event handlers needed for the page that exposes general application preferences.

#### Complexity

Not analyzed

---



### _pick_outdir

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _pick_outdir(self):
```

#### Description

Opens a directory selection dialog (from the settings page) to allow the user to choose an output directory for processed files, and applies or stores the chosen path in the settings UI.

It is an instance method on the SettingsPage that coordinates the user interaction for picking the output folder and updating any relevant UI state or configuration.

#### Complexity

Not analyzed

---



### save_general

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def save_general(self):
```

#### Description

Save the general settings from the SettingsPage UI into the application's persistent configuration.

This method collects current general-setting values from the page's widgets and writes them to the underlying settings/storage so the changes take effect and persist.

#### Complexity

Not analyzed

---



### _encode_tab

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _encode_tab(self):
```

#### Description

Create and configure the encoding settings tab inside the SettingsPage UI.

The method builds the widgets, arranges their layout and wires up any necessary event handlers or state synchronization for the encoder-related options.


Returns the constructed tab widget/container for the encode settings (or None if the implementation attaches widgets directly to the page without returning a reference).

#### Complexity

Not analyzed

---



### save_encode

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def save_encode(self):
```

#### Description

Collects the current encoding-related options from the settings page UI and persists them to the application's configuration or settings store, typically in response to a user action (e.g., clicking Save).

It updates internal state so the chosen encode settings are retained for future operations.

#### Complexity

Not analyzed

---



### _themes_tab

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _themes_tab(self):
```

#### Description

Builds and configures the 'Themes' settings tab in the SettingsPage UI, assembling the widgets and layout that let the user view and change application theme options.

It encapsulates theme-related controls (such as theme selection, previews, and related toggles) into a single tab panel.


Returns the constructed UI container/widget representing the Themes tab so it can be added to the SettingsPage tabbed interface.

#### Complexity

Not analyzed

---



### apply_selected_theme

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def apply_selected_theme(self):
```

#### Description

Apply the theme currently selected in the settings UI to the application.

This method updates the visual appearance (colors, styles) of the SettingsPage and potentially other UI elements to match the chosen theme.

#### Complexity

Not analyzed

---



### edit_theme

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def edit_theme(self):
```

#### Description

Opens or activates the theme editing workflow for the settings page, allowing the user to change or customize the application's theme.

Typically this will update UI controls or launch a dialog where theme-related options can be modified and applied.

#### Complexity

Not analyzed

---



### delete_theme

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def delete_theme(self):
```

#### Description

Remove the currently selected or specified theme from the application's settings or available themes list.

It performs whatever cleanup or UI updates are needed in the SettingsPage after a theme is deleted.

#### Complexity

Not analyzed

---



### _legal_tab

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _legal_tab(self):
```

#### Description

Create and set up the "Legal" tab of the settings UI for the SettingsPage.

This private helper builds the UI elements and content related to legal information (licenses, credits, disclaimers) within the settings page.

#### Complexity

Not analyzed

---



### _open_doc

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _open_doc(self, rel):
```

#### Description

Open a documentation resource identified by a relative path from the settings page.

This helper resolves the given relative location and opens the corresponding documentation (for example in a browser or file viewer).


rel is a string giving the relative path or identifier of the documentation resource to open (relative to the application's docs location).

None — the method performs the open action as a side effect.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `rel` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### QInputDialog_getText

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def QInputDialog_getText(parent, title, label, text=''):
```

#### Description

Show a modal text input dialog associated with the given parent window, using title and label to prompt the user.

An optional initial text value can be provided to pre-fill the input field.


Likely returns the text entered by the user and a boolean/flag indicating whether the dialog was accepted (e.g., (text, ok)).

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `parent` | `Unknown` | ✅ | — |
| `title` | `Unknown` | ✅ | — |
| `label` | `Unknown` | ✅ | — |
| `text` = `''` | `Unknown` | ❌ | — |

#### Complexity

Not analyzed

---



---

## Navigation

**↑ Parent Directory:** [Go up](./README.md)

---

*This documentation was automatically generated by AI ([Woden DocBot](https://github.com/marketplace/ai-document-creator)) and may contain errors. It is the responsibility of the user to validate the accuracy and completeness of this documentation.*
