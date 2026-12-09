<!-- METADATA: {"source_path": "turboffmpeg/app/core/themes.py", "source_sha": "13a557ba8cb657152144c4bdeae029bbbfd8ed4e", "extraction_quality": "full_ast", "model": "gpt-5-mini", "generated_at": "2026-12-09T21:32:13Z", "doc_type": "file"} -->
<details>
<summary>Documentation Metadata (click to expand)</summary>

```json
{
  "doc_type": "file_overview",
  "file_path": "turboffmpeg/app/core/themes.py",
  "source_hash": "051cd3a5d3b0445774c3e82aa6e5ec3a12e3de9c2c4a3b07ff3a9e8257cbcbca",
  "last_updated": "2026-12-09T21:31:20.065800+00:00",
  "git_sha": "13a557ba8cb657152144c4bdeae029bbbfd8ed4e",
  "tokens_used": 2013,
  "complexity_score": 3,
  "estimated_review_time_minutes": 10,
  "external_dependencies": []
}
```

</details>

[Documentation Home](../../../README.md) > [turboffmpeg](../../README.md) > [app](../README.md) > [core](./README.md) > **themes**

---

# themes.py

> **File:** `turboffmpeg/app/core/themes.py`

![Complexity: Low](https://img.shields.io/badge/Complexity-Low-green) ![Review Time: 10min](https://img.shields.io/badge/Review_Time-10min-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)
- [Maintenance Notes](#maintenance-notes)
- [Functions and Classes](#functions-and-classes)

---

## Overview

Ce module centralise la gestion des thèmes visuels pour TurboFFMPEG. Il définit un ensemble de clés de palette attendues (PALETTE_KEYS), une collection de thèmes intégrés (BUILTIN_THEMES) et un nom de thème par défaut (DEFAULT_THEME_NAME). Le module expose trois fonctions utilitaires : all_theme_names pour énumérer les noms des thèmes disponibles, get_palette pour récupérer la palette de couleur associée à un nom de thème, et build_qss pour générer un stylesheet Qt complet (QSS) à partir d'une palette fournie.

Les thèmes sont décrits comme des dictionnaires de couleurs (hex) conformes aux clés de palette, et la fonction build_qss transforme ces valeurs en feuille de style utilisable dans l'interface graphique ainsi qu'en couleurs d'aperçu pour un éditeur de thèmes. Le module sert donc d'unique point d'entrée pour consulter, récupérer et rendre exploitables les palettes de couleurs intégrées ou personnalisées de l'application.

## Dependencies

No dependencies identified.

## 📁 Directory

This file is part of the **core** directory. View the [directory index](./README.md) to see all files in this module.

## Architecture Notes

- Centralisation des thèmes en constantes module-level (PALETTE_KEYS, BUILTIN_THEMES, DEFAULT_THEME_NAME)
- Fonctions utilitaires pures pour accès et transformation des données de thème (énumération, récupération, génération de QSS)

## Maintenance Notes

- Déclarer les clés attendues d'une palette de couleurs via PALETTE_KEYS.
- Fournir une collection de thèmes intégrés stockée dans BUILTIN_THEMES et un nom de thème par défaut DEFAULT_THEME_NAME.
- Lister les noms de thèmes disponibles avec all_theme_names().
- Récupérer la palette associée à un nom de thème via get_palette().
- Générer un stylesheet Qt complet à partir d'une palette avec build_qss().


---

## Constants

| Name | Type | Value |
| --- | --- | --- |
| `PALETTE_KEYS` | — | `['bg', 'bg_alt', 'surface', 'fg', 'fg_muted', 'accent', 'accent_hover', 'accent_text', 'b…` |
| `BUILTIN_THEMES` | — | `{'Turquoise (défaut)': {'bg': '#eef7f6', 'bg_alt': '#dceeea', 'surface': '#ffffff', 'fg':…` |
| `DEFAULT_THEME_NAME` | — | `'Turquoise (défaut)'` |



---

## Functions and Classes


### all_theme_names

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def all_theme_names(settings=None) -> list:
```

#### Description

Return a list of all available theme names.

The function collects and returns the names of themes that the application can use, optionally influenced by provided settings.


settings is an optional configuration object (or mapping) that, if provided, may affect which theme names are discovered or returned; it defaults to None.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `settings` = `None` | `Unknown` | ❌ | — |

#### Returns

**Type:** `list`

—

#### Complexity

Not analyzed

---



### get_palette

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def get_palette(name: str, settings=None) -> dict:
```

#### Description

Load or construct a color palette for a given theme name.

The function looks up or builds a palette (as a mapping/dictionary) associated with the provided theme identifier, optionally using runtime settings to influence or override values.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `name` | `str` | ✅ | — |
| `settings` = `None` | `Unknown` | ❌ | — |

#### Returns

**Type:** `dict`

—

#### Complexity

Not analyzed

---



### build_qss

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def build_qss(palette: dict) -> str:
```

#### Description

Generate a complete Qt stylesheet (QSS) string based on a provided color palette.

The function takes the palette dictionary and builds the corresponding stylesheet contents to style Qt widgets consistently according to those colors.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `palette` | `dict` | ✅ | — |

#### Returns

**Type:** `str`

—

#### Complexity

Not analyzed

---



---

## Navigation

**↑ Parent Directory:** [Go up](./README.md)

---

*This documentation was automatically generated by AI ([Woden DocBot](https://github.com/marketplace/ai-document-creator)) and may contain errors. It is the responsibility of the user to validate the accuracy and completeness of this documentation.*
