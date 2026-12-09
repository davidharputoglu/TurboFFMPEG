<!-- METADATA: {"source_path": "turboffmpeg/app/core/settings.py", "source_sha": "452be8a348ea81ca8c2ef735022d833421bb976b", "extraction_quality": "full_ast", "model": "gpt-5-mini", "generated_at": "2026-12-09T21:32:13Z", "doc_type": "file"} -->
<details>
<summary>Documentation Metadata (click to expand)</summary>

```json
{
  "doc_type": "file_overview",
  "file_path": "turboffmpeg/app/core/settings.py",
  "source_hash": "0ee1dededf0f71ddaae39fecfcc8690df3a88d25c7a97d9a3ee1ca44468dc1ae",
  "last_updated": "2026-12-09T21:31:35.625519+00:00",
  "git_sha": "452be8a348ea81ca8c2ef735022d833421bb976b",
  "tokens_used": 4633,
  "complexity_score": 2,
  "estimated_review_time_minutes": 6,
  "external_dependencies": [
    "json",
    "os",
    "sys",
    "pathlib"
  ]
}
```

</details>

[Documentation Home](../../../README.md) > [turboffmpeg](../../README.md) > [app](../README.md) > [core](./README.md) > **settings**

---

# settings.py

> **File:** `turboffmpeg/app/core/settings.py`

![Complexity: Low](https://img.shields.io/badge/Complexity-Low-green) ![Review Time: 6min](https://img.shields.io/badge/Review_Time-6min-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)
- [Maintenance Notes](#maintenance-notes)
- [Functions and Classes](#functions-and-classes)

---

## Overview

This module implements persistent application settings for TurboFFMPEG, storing configuration as a JSON file in the per-user application configuration directory. It exposes an APP_DIR_NAME constant and DEFAULTS mapping, a utility function config_dir to determine the correct platform-specific configuration folder, and a Settings class that encapsulates reading, writing and managing those persistent settings. The module uses pathlib.Path, os and sys to locate the config directory and json to serialize settings, and follows OS conventions for Windows (%APPDATA%), Linux (~/.config) and macOS (~/Library/Application Support).

## Dependencies

### External Dependencies

| Module | Usage |
| --- | --- |
| `json` | import json |
| `os` | import os |
| `sys` | import sys |
| `pathlib` | from pathlib import Path |

## 📁 Directory

This file is part of the **core** directory. View the [directory index](./README.md) to see all files in this module.

## Architecture Notes

- Persists settings as JSON in the user's application configuration directory.
- Uses pathlib.Path for filesystem path manipulation alongside os and sys for platform checks.
- Centralizes defaults in a module-level DEFAULTS dictionary to initialize or reset stored settings.

## Maintenance Notes

- Provide a platform-aware config directory path via the config_dir function according to OS conventions.
- Define application-wide constants including APP_DIR_NAME and DEFAULTS for initial setting values.
- Encapsulate persistent settings management in the settings.Settings class, including loading from and saving to a JSON file.
- Expose methods on Settings to read, update and persist individual settings and to manage the lifecycle of the configuration file.


---

## Constants

| Name | Type | Value |
| --- | --- | --- |
| `APP_DIR_NAME` | — | `'TurboFFMPEG'` |
| `DEFAULTS` | — | `{'theme': 'turquoise', 'custom_themes': {}, 'disclaimer_accepted': False, 'first_run': Tr…` |



---

## Functions and Classes


### config_dir

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def config_dir() -> Path:
```

#### Description

Return the filesystem path to the application's configuration directory.

This function locates or constructs the Path object pointing to where configuration files for the application are stored.

#### Returns

**Type:** `Path`

—

#### Complexity

Not analyzed

---



### Settings

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Methods: 9](https://img.shields.io/badge/Methods-9-blue)

#### Description

The Settings class manages application configuration and user preferences for the module.

Within the file, Settings centralizes configuration handling and theme management so other parts of the module can query and modify preferences and access theme resources consistently. It acts as the single source of truth for persistent settings and user-customized themes.

Responsibilities:
- Load and save the overall settings state to persistent storage (load, save).
- Get and set individual configuration values at runtime (get, set).
- Provide the filesystem location for themes via the themes_dir property.
- Manage custom themes including saving new themes, loading available custom themes, and deleting custom themes (save_custom_theme, load_custom_themes, delete_custom_theme).

#### Methods

##### Public Methods

| Method | Type | Description |
| --- | --- | --- |
| `__init__` | instance | Method __init__.<br>**Signature:** `def __init__(self):` |
| `load` | instance | Method load.<br>**Signature:** `def load(self):` |
| `save` | instance | Method save.<br>**Signature:** `def save(self):` |
| `get` | instance | Method get.<br>**Signature:** `def get(self, key, default=None):` |
| `set` | instance | Method set.<br>**Signature:** `def set(self, key, value):` |
| `themes_dir` | property | Method themes_dir.<br>**Signature:** `def themes_dir(self) -> Path:` |
| `save_custom_theme` | instance | Method save_custom_theme.<br>**Signature:** `def save_custom_theme(self, name: str, palette: dict):` |
| `load_custom_themes` | instance | Method load_custom_themes.<br>**Signature:** `def load_custom_themes(self) -> dict:` |
| `delete_custom_theme` | instance | Method delete_custom_theme.<br>**Signature:** `def delete_custom_theme(self, name: str):` |

---



### __init__

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def __init__(self):
```

#### Description

Initializes a new Settings instance, creating and configuring the object's internal state and any default configuration values required for the Settings class to operate.

This constructor sets up attributes and prepares the instance for use by other parts of the application.

#### Complexity

Not analyzed

---



### load

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def load(self):
```

#### Description

Load the persistent configuration for this Settings instance into memory, initializing or updating its attributes from whatever backing store (for example a file or environment) the class uses.

This method performs the retrieval and parsing of stored settings so the Settings object reflects the current persisted configuration.

#### Complexity

Not analyzed

---



### save

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def save(self):
```

#### Description

Persist the current settings managed by this Settings instance.

This method writes the in-memory configuration state to the underlying persistent storage (for example a file or database) so changes are preserved.

#### Complexity

Not analyzed

---



### get

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def get(self, key, default=None):
```

#### Description

Retrieve the value associated with a given configuration key from the Settings object.

If the key is not present, return the provided default value instead.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `key` | `Unknown` | ✅ | — |
| `default` = `None` | `Unknown` | ❌ | — |

#### Complexity

Not analyzed

---



### set

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def set(self, key, value):
```

#### Description

Assigns or updates a configuration setting identified by key with the provided value on the Settings instance.

This method stores the given value under the specified key so it can be retrieved later by other parts of the application.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `key` | `Unknown` | ✅ | — |
| `value` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### themes_dir

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def themes_dir(self) -> Path:
```

#### Description

Property that provides the filesystem path to the application's themes directory.

When accessed, it returns a Path object representing where theme resources are stored or looked up by the Settings instance.

#### Returns

**Type:** `Path`

—

#### Complexity

Not analyzed

---



### save_custom_theme

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def save_custom_theme(self, name: str, palette: dict):
```

#### Description

Persist a custom color theme identified by name using the provided palette dictionary into the application's settings.

This method records or updates the saved themes so the named palette can be reused by the application.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `name` | `str` | ✅ | — |
| `palette` | `dict` | ✅ | — |

#### Complexity

Not analyzed

---



### load_custom_themes

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def load_custom_themes(self) -> dict:
```

#### Description

Load any user-provided custom theme definitions into the application's settings.

The method reads and assembles those custom theme entries so they can be used by the rest of the application.


A dictionary containing the loaded custom themes, typically mapping theme identifiers or names to their corresponding theme configuration data.

#### Returns

**Type:** `dict`

A dictionary containing the loaded custom themes, typically mapping theme identifiers or names to their corresponding theme configuration data.

#### Complexity

Not analyzed

---



### delete_custom_theme

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def delete_custom_theme(self, name: str):
```

#### Description

Remove a user-defined custom theme identified by the given name from the application's settings.

This method performs deletion of the stored custom theme entry so it is no longer available for use.


name is the string identifier of the custom theme to remove; it should match the stored theme name exactly.

Returns None (performs the deletion as a side effect).

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `name` | `str` | ✅ | — |

#### Complexity

Not analyzed

---



---

## Navigation

**↑ Parent Directory:** [Go up](./README.md)

---

*This documentation was automatically generated by AI ([Woden DocBot](https://github.com/marketplace/ai-document-creator)) and may contain errors. It is the responsibility of the user to validate the accuracy and completeness of this documentation.*
