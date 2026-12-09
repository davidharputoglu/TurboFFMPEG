<!-- METADATA: {"source_path": "turboffmpeg/app/ui/pages_queue.py", "source_sha": "5f457112a525b7dd9dd5c8f40bc071f83759b69b", "extraction_quality": "full_ast", "model": "gpt-5-mini", "generated_at": "2026-12-09T21:32:13Z", "doc_type": "file"} -->
<details>
<summary>Documentation Metadata (click to expand)</summary>

```json
{
  "doc_type": "file_overview",
  "file_path": "turboffmpeg/app/ui/pages_queue.py",
  "source_hash": "0193b481ad57abb8cbc443b38c96d46054e141ce1ee4b203c98c73b6d5e9a77e",
  "last_updated": "2026-12-09T21:31:43.132126+00:00",
  "git_sha": "5f457112a525b7dd9dd5c8f40bc071f83759b69b",
  "tokens_used": 5937,
  "complexity_score": 2,
  "estimated_review_time_minutes": 9,
  "external_dependencies": [
    "threading",
    "PyQt6.QtCore",
    "PyQt6.QtWidgets"
  ]
}
```

</details>

[Documentation Home](../../../README.md) > [turboffmpeg](../../README.md) > [app](../README.md) > [ui](./README.md) > **pages_queue**

---

# pages_queue.py

> **File:** `turboffmpeg/app/ui/pages_queue.py`

![Complexity: Low](https://img.shields.io/badge/Complexity-Low-green) ![Review Time: 9min](https://img.shields.io/badge/Review_Time-9min-blue)

## 📑 Table of Contents


- [Overview](#overview)
- [Dependencies](#dependencies)
- [Architecture Notes](#architecture-notes)
- [Maintenance Notes](#maintenance-notes)
- [Functions and Classes](#functions-and-classes)

---

## Overview

This module implements a Qt-based user interface page for managing a sequential queue of jobs, exposing progress reporting, textual logs and cancellation controls. It defines a lightweight QObject subclass for signals and a QWidget subclass that composes standard PyQt6 widgets (buttons, labels, QListWidget, QProgressBar and QTextEdit) into a page intended to display queued tasks, current progress and runtime logs. The page supports selecting items in the queue, showing per-job or overall progress, streaming log output to a text area and offering user actions such as cancelling or clearing jobs.

The implementation follows Qt conventions: a dedicated _Signals class centralizes custom signals and the QueuePage class provides the visual layout and behaviour, wiring user interface elements to those signals. The module is focused on UI concerns rather than job execution details, exposing the controls and notifications necessary for other parts of the application to drive and respond to queue activity.

## Dependencies

### External Dependencies

| Module | Usage |
| --- | --- |
| `threading` | import threading |
| `PyQt6.QtCore` | from PyQt6.QtCore import Qt, pyqtSignal, QObject |
| `PyQt6.QtWidgets` | from PyQt6.QtWidgets import (
    QWidget, QVBoxLayout, QHBoxLayout, QPushButton, QLabel, QListWidget,
    QProgressBar, QTextEdit, QAbstractItemView,
) |

### Internal Dependencies

| Module | Usage |
| --- | --- |
| `app.core.ffmpeg_engine` | from app.core.ffmpeg_engine import FFRunner, probe |

## 📁 Directory

This file is part of the **ui** directory. View the [directory index](./README.md) to see all files in this module.

## Architecture Notes

- Uses PyQt6 widgets and the Qt signal-slot pattern for UI interaction and event propagation.
- Encapsulates custom signals in a dedicated QObject subclass separate from the widget class.
- Composes the interface from standard Qt widgets (QListWidget, QProgressBar, QTextEdit) to represent queue state and logs.

## Maintenance Notes

- Define and expose custom Qt signals through the _Signals QObject subclass for inter-component communication.
- Compose and manage a QWidget (QueuePage) that displays a list of queued jobs and the currently active job.
- Present progress information via a QProgressBar and textual runtime logs in a QTextEdit.
- Provide user controls (buttons, list selection) to cancel or clear jobs and to interact with the queue.
- Emit and handle updates to the UI based on queue activity, selection changes and progress/log events.


---

## Functions and Classes


### _Signals

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Attributes: 3](https://img.shields.io/badge/Attributes-3-blue)

#### Description

_Signals is a QObject subclass that defines the signal endpoints used by the queue UI.

Within pages_queue, _Signals provides the standardized set of Qt signals used by the queue page to report progress, completion, and logging. It separates signal definitions from task and UI logic so other components can connect to these events cleanly.

Responsibilities:
- Expose a progress signal for reporting progress updates from queued tasks.
- Expose a finished signal to notify when a queued task or the whole queue completes.
- Expose a log signal to deliver log messages or status text from queue processing.
- Act as a thread-safe communication conduit between task-processing code and the UI via Qt signals.

#### Inheritance

**Inherits from:** `QObject`

#### Attributes

| Attribute | Type | Visibility | Description |
| --- | --- | --- | --- |
| `progress` (class) | `Unknown` | 🔓 public | Class attribute progress<br>**Default:** `pyqtSignal(int, float)` |
| `finished` (class) | `Unknown` | 🔓 public | Class attribute finished<br>**Default:** `pyqtSignal(int, int, str)` |
| `log` (class) | `Unknown` | 🔓 public | Class attribute log<br>**Default:** `pyqtSignal(str)` |

---



### QueuePage

![Type: Concrete](https://img.shields.io/badge/Type-Concrete-green) ![Methods: 9](https://img.shields.io/badge/Methods-9-blue)

#### Description

QueuePage is a QWidget that manages and displays a queue of encoding/transcoding jobs, coordinating their execution and reporting progress and completion.

Within pages_queue.py, QueuePage is the main UI component responsible for presenting and controlling the job queue; it ties user actions to background work and keeps the page in sync with job progress and outcomes.

Responsibilities:
- Accept new jobs and add them to the internal queue (add_job).
- Start processing queued jobs and run a worker loop that performs the work (_worker, start_all).
- Handle progress updates and finished signals from the worker to update the UI (_on_progress, _on_finished).
- Cancel the currently running job when requested (cancel_current) and remove completed jobs from the view (clear_done).
- Refresh the visible state of the queue and its items (_refresh).

#### Inheritance

**Inherits from:** `QWidget`

#### Methods

##### Public Methods

| Method | Type | Description |
| --- | --- | --- |
| `__init__` | instance | Method __init__.<br>**Signature:** `def __init__(self, settings):` |
| `add_job` | instance | Method add_job.<br>**Signature:** `def add_job(self, label, spec):` |
| `clear_done` | instance | Method clear_done.<br>**Signature:** `def clear_done(self):` |
| `start_all` | instance | Method start_all.<br>**Signature:** `def start_all(self):` |
| `cancel_current` | instance | Method cancel_current.<br>**Signature:** `def cancel_current(self):` |

##### Protected Methods

| Method | Type | Description |
| --- | --- | --- |
| `_worker` | instance | Method _worker.<br>**Signature:** `def _worker(self, pending_rows):` |
| `_on_progress` | instance | Method _on_progress.<br>**Signature:** `def _on_progress(self, row, pct):` |
| `_on_finished` | instance | Method _on_finished.<br>**Signature:** `def _on_finished(self, row, code, msg):` |
| `_refresh` | instance | Method _refresh.<br>**Signature:** `def _refresh(self):` |

---



### __init__

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def __init__(self, settings):
```

#### Description

Initialize a QueuePage instance, setting up its initial state and any UI components or internal variables needed to display and manage the queue using the provided configuration.

settings: a configuration or settings object that the page uses to configure its behavior and appearance during initialization.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `settings` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### add_job

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def add_job(self, label, spec):
```

#### Description

Adds a new job to the queue UI for the QueuePage.

The method takes a human-readable label and a job specification and registers or displays that job in the page's queue management.


label is a human-readable name for the job to show in the queue UI; spec is the job specification or configuration (e.g., encoding/transcoding parameters) that defines what the job will perform.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `label` | `Unknown` | ✅ | — |
| `spec` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### clear_done

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def clear_done(self):
```

#### Description

Clear completed items from the queue UI managed by the QueuePage.

This method removes or resets entries that are marked as done so the queue view reflects only pending or active tasks.

#### Complexity

Not analyzed

---



### start_all

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def start_all(self):
```

#### Description

Starts processing for all items in the queue managed by this QueuePage instance.

It triggers whatever workflow or worker logic the page uses to begin handling every queued job or task.

#### Complexity

Not analyzed

---



### cancel_current

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def cancel_current(self):
```

#### Description

Cancel the currently active or selected item in the queue UI.

This method triggers whatever logic the QueuePage uses to stop or remove the current job or task that is being processed or highlighted.

#### Complexity

Not analyzed

---



### _worker

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _worker(self, pending_rows):
```

#### Description

Start and run a background worker that processes the given pending queue rows, updating progress and handling completion.

It uses the nested on_prog and on_done callbacks to report per-item progress and finalization while the worker iterates over the pending_rows.


pending_rows is an iterable (likely a list) of queue row objects that the worker should process; the worker will invoke on_prog to report progress for each row and on_done when a row or the whole batch is finished.

None (the method runs the worker actions and reports via the nested callbacks rather than returning a value).

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `pending_rows` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### on_prog

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def on_prog(pct):
```

#### Description

Callback invoked to report progress updates from the worker associated with the queue page.

It receives the current progress value and updates the page's progress indicator/state accordingly.


pct is the progress value reported by the worker, representing how far the current task has progressed (typically a percentage-like numeric value).

None

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `pct` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### on_done

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def on_done(code, msg):
```

#### Description

Callback invoked when the worker finishes its task; it receives a numeric or status code and an associated message and performs any completion handling (such as updating the queue page state, reporting success or error, and triggering UI updates).

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `code` | `Unknown` | ✅ | — |
| `msg` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### _on_progress

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _on_progress(self, row, pct):
```

#### Description

Handle a progress update for an item in the queue, receiving the row that should be updated and the current completion percentage.

It is intended to be called when an operation reports progress so the UI or internal state for that queue row can be updated accordingly.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `row` | `Unknown` | ✅ | — |
| `pct` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### _on_finished

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _on_finished(self, row, code, msg):
```

#### Description

Handle the event when a queued task finishes by updating the UI and internal state for the given row based on the provided exit code and message.

Typically this will mark the row as completed or failed and display the accompanying message to the user.

#### Parameters

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `row` | `Unknown` | ✅ | — |
| `code` | `Unknown` | ✅ | — |
| `msg` | `Unknown` | ✅ | — |

#### Complexity

Not analyzed

---



### _refresh

![Type: Sync](https://img.shields.io/badge/Type-Sync-green)

#### Signature

```python
def _refresh(self):
```

#### Description

Update the QueuePage's displayed state, refreshing any UI elements, lists, or indicators that reflect the current queue and its items.

This method likely re-reads the underlying queue model and updates the page so the user sees the most recent information.

#### Complexity

Not analyzed

---



---

## Navigation

**↑ Parent Directory:** [Go up](./README.md)

---

*This documentation was automatically generated by AI ([Woden DocBot](https://github.com/marketplace/ai-document-creator)) and may contain errors. It is the responsibility of the user to validate the accuracy and completeness of this documentation.*
