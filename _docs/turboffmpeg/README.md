<details><summary>Directory Metadata (for smart change detection)</summary>

```json
{
  "doc_type": "directory_index",
  "directory_path": "_docs/turboffmpeg",
  "directory_hash": "c89748f649de1c80e3bade22b77d2fe0c381f1cfc80868b85ad1f7b035c93934",
  "file_count": 3,
  "file_hashes": {
    "cli.py": "313e51ba3ae5eb8b",
    "main.py": "07156e8892eaa7e2",
    "setup.py": "e60ba2b73a46d28c"
  }
}
```

</details>

[Documentation Home](../README.md) > [turboffmpeg](./README.md) > **turboffmpeg**

---

# 📁 turboffmpeg

> **Purpose:** Repository root for the TurboFFMPEG project: contains the program entrypoint, a headless CLI module, and packaging/setup scripts alongside the application package and packaging/tooling subdirectories.
> 

![Organization: Hierarchical](https://img.shields.io/badge/Organization-Hierarchical-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Subdirectories](#subdirectories)
- [All Files](#all-files)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)

---

## Overview

The turboffmpeg directory bundles the top-level artifacts required to run, install, and package the TurboFFMPEG application. At the repository root there are three primary Python modules: main.py which provides the program entrypoint, cli.py which implements a headless command-line interface intended for servers, containers and automated pipelines, and setup.py which configures package metadata and installation behavior using setuptools. These root files provide the immediate entry points for running the application, integrating into automation, and producing an installable package.

Beneath the root, the app/ subdirectory houses the application package and core implementation: package-level metadata (via __init__.py) and the main application layers including the core engine and a PyQt6-based UI that implement media probing, encoding tasks, settings, and the GUI. The packaging/ directory contains scripts and assets used to produce distributable installers (for example AppImage and Debian packages) and the tools/ directory provides focused utility scripts for repository maintenance and asset generation (an icon generator and a rename helper). Together, the root scripts and these subdirectories form a cohesive layout where runtime entrypoints, packaging logic, and maintenance utilities are separated but work together: main.py and cli.py drive execution, app/ implements the application logic and UI, packaging/ turns the code into distributables, and tools/ supports repository maintenance and asset generation.

Other repository-level files and folders (such as .gitignore, CHANGELOG.md, CONTRIBUTING.md, LICENSE, README.md, requirements.txt and subdirectories like .github, assets, docker, docs) are present at the root but are not described in detail here; they hold policies, assets, CI workflows, container support and documentation for the project.


### File Organization

Top-level entry points and packaging scripts live at the repository root (main.py, cli.py, setup.py). The application implementation is contained in app/, packaging-related build scripts in packaging/, and repository utilities in tools/. This separation keeps runtime code, installer/build scripts, and maintenance utilities distinct and easier to navigate.

## 📂 Subdirectories

This directory contains the following subdirectories:

### [📁 app](./app/README.md)

**Purpose:** Houses the TurboFFMPEG application package: package-level metadata and the main application layers (core engine and PyQt6 UI) that implement media probing, encoding tasks, settings, and the GUI.

![Files: 1](https://img.shields.io/badge/Files-1-blue)

---

### [📁 packaging](./packaging/README.md)

**Purpose:** Contains scripts and assets for producing distributable TurboFFMPEG packages and installers for Linux and other target platforms.

![Files: 4](https://img.shields.io/badge/Files-4-blue)

---

### [📁 tools](./tools/README.md)

**Purpose:** Utility scripts for repository maintenance and asset generation, providing a CLI icon generator and a repo-wide rename helper.

![Files: 2](https://img.shields.io/badge/Files-2-blue)

---
## 📂 All Files

| File | Type |
| --- | --- |
| [cli.py](./cli.py.md) | 🐍 Python |
| [main.py](./main.py.md) | 🐍 Python |
| [setup.py](./setup.py.md) | 🐍 Python |

## Dependencies

### External Dependencies

| Dependency | Usage |
| --- | --- |
| `setuptools` | Used by setup.py to configure package metadata and installation behavior. |
| `PyQt6` | Used by the app/ package for the GUI layer (as stated in the app/ description). |

### Internal Dependencies

| Dependency | Usage |
| --- | --- |
| `app package` | Provides the core application logic and package-level metadata consumed by main.py, the CLI, and packaging scripts. |

## Architecture Notes

- Clear separation between runtime entrypoints (main.py, cli.py), application implementation (app/), packaging scripts (packaging/), and maintenance tools (tools/) to keep responsibilities isolated.
- setup.py centralizes packaging metadata so installers and distribution scripts can operate consistently.

---

## Navigation

**↑ Parent Directory:** [Go up](../README.md)
**🔗 Related:** [app](./app/README.md) • [packaging](./packaging/README.md) • [tools](./tools/README.md)

---

*Generated by Woden Docbot*