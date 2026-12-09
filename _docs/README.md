# 📚 TurboFFMPEG Documentation

Welcome to the complete documentation for this repository. This documentation is automatically generated and maintained by Woden Docbot.

![Files Documented: 21](https://img.shields.io/badge/Files_Documented-21-blue) ![Coverage: 91%](https://img.shields.io/badge/Coverage-91%-green) ![Last Updated: 2026-12-09](https://img.shields.io/badge/Last_Updated-2026--12--09-gray)

## 🔗 Quick Links

[📂 turboffmpeg](./turboffmpeg/README.md)
[📋 Dependencies](./DEPENDENCIES.md)


---

> A Python-based graphical front end and headless CLI for FFmpeg with packaging and repository tooling.



## 📖 Overview

TurboFFMPEG is a Python application that provides a PyQt6-based graphical interface alongside a headless command-line mode for working with FFmpeg-related tasks. The repository includes runtime entrypoints, packaging scripts and maintenance tools composed to support development, installation and automation.

At the top level main.py is the GUI entrypoint, cli.py implements a headless interface for servers/containers/automation, and setup.py drives installable package metadata. The app/ package contains the core engine and the PyQt6 UI for media probing, encoding tasks and settings; packaging/ holds scripts and assets to build distributables (AppImage, Debian) and tools/ contains utility scripts used for repository maintenance.


### 🧩 Key Components

| Component | Purpose | Technologies |
| --- | --- | --- |
| **main.py** | Program entrypoint that launches the graphical application. | `Python`, `PyQt6` |
| **cli.py** | Headless command-line interface intended for servers, containers and automated pipelines. | `Python` |
| **setup.py** | Sets package metadata and installation behavior for setuptools-based packaging. | `Python`, `setuptools` |
| **app/** | Application package containing the core engine and the PyQt6-based UI implementing media probing, encoding tasks and settings. | `Python`, `PyQt6` |
| **packaging/** | Scripts and assets used to produce distributable installers (examples include AppImage and Debian packages). | `Shell`, `Docker` |
| **tools/** | Repository maintenance and asset generation utilities (e.g., icon generator, rename helper). | `Python`, `Shell` |




**Component Architecture:**

```mermaid
graph TD
    C0[main.py]
    C1[cli.py]
    C2[setup.py]
    C3[app/]
    C4[packaging/]
    C5[tools/]
    C0 --> C1
    C1 --> C2
    C2 --> C3
```

### 🏗️ Architecture

The repo separates runtime entrypoints (main.py, cli.py), the application package (app/) implementing core and UI, packaging scripts (packaging/) for installers, and utility scripts (tools/) for maintenance—all driven by Python and a PyQt6 UI with setuptools for packaging.

### 💡 Use Cases

- ✦ Graphical front end for working with FFmpeg via a PyQt6 UI
- ✦ Headless command-line operation for servers, containers, or automated pipelines
- ✦ Building distributable installers (AppImage, Debian) using the packaging scripts



### 🔧 Technologies


**Languages:** ![Python: ](https://img.shields.io/badge/Python--blue)
![PyQt6: ](https://img.shields.io/badge/PyQt6--blue) ![setuptools: ](https://img.shields.io/badge/setuptools--blue) ![Docker: ](https://img.shields.io/badge/Docker--blue) ![Docker Compose: ](https://img.shields.io/badge/Docker_Compose--blue) ![Shell: ](https://img.shields.io/badge/Shell--blue) ![Batch: ](https://img.shields.io/badge/Batch--blue)

### 📦 External Dependencies

The following external packages are used across the project:

- `PyQt5`
- `PyQt6`



---

## 📑 Documentation Sections

### [turboffmpeg](./turboffmpeg/README.md)
Repository root for the TurboFFMPEG project: contains the program entrypoint, a headless CLI module, and packaging/setup scripts alongside the application package and packaging/tooling subdirectories.


The turboffmpeg directory bundles the top-level artifacts required to run, install, and package the TurboFFMPEG application.

![Files: 3](https://img.shields.io/badge/Files-3-blue)

---

## 📊 Documentation Statistics

- **Files Documented**: 21
- **Directories**: 7
- **Coverage**: 91%
- **Eligible Source Files**: 23
- **Last Updated**: 2026-12-09

---

## 🧭 How to Navigate

> ℹ️ **INFO**
> Each directory has its own README.md with detailed information about that section. Use the breadcrumb navigation at the top of each page to navigate back to parent directories.

### Navigation Features

- **Breadcrumbs** - At the top of each page, showing your current location
- **Directory READMEs** - Each folder has a comprehensive overview
- **File Documentation** - Click through to individual file documentation
- **Search** - Use GitHub's search or your IDE's search functionality

---

## 🤖 About Woden DocBot

This documentation is automatically generated and kept up-to-date by Woden DocBot, an AI-powered documentation assistant. DocBot analyzes code on every pull request and updates documentation to reflect changes.

### Features

- **Automatic Updates** - Documentation updates on every PR
- **Comprehensive Coverage** - Files, functions, classes, and directories
- **Smart Navigation** - Breadcrumbs, related files, and parent links
- **AI-Powered** - Uses Azure GPT models for intelligent documentation generation

---

*Generated by Woden DocBot for TurboFFMPEG*