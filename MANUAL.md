# Voyager IntelliJ Plugin - User Manual

> **⚠️ EXPERIMENTAL SOFTWARE - NOT PRODUCTION READY**

## Table of Contents

1. [Installation](#installation)
2. [Getting Started](#getting-started)
3. [Features](#features)
4. [Troubleshooting](#troubleshooting)

---

## Installation

### From Disk

1. Download the plugin `.zip` or `.jar` file
2. Open IntelliJ IDEA
3. Go to **File** → **Settings** → **Plugins** (or **IntelliJ IDEA** → **Preferences** → **Plugins** on macOS)
4. Click the gear icon ⚙️ → **Install Plugin from Disk**
5. Select the downloaded file
6. Restart IntelliJ IDEA

### From Source

See [Building from Source](#building-from-source) in README.md

---

## Getting Started

### 1. Open Your Project

Open a workspace containing Rust, C, C++, or Java code.

### 2. Initialize the Database

Go to **Tools** → **Initialize Voyager**

Or use the **Initialize Project** button in the Monitor panel.

This creates a `.codemcp/codegraph.db` file with indexed symbols.

### 3. View the Monitor Panel

Open the Voyager tool window from the right sidebar.

The Monitor tab shows:
- Database status
- Symbol count
- Reference count
- Call count

### 4. Search Your Code

Press `Ctrl+Shift+F` (or **Search Code Graph** from Find menu)

Type any symbol name to search. Results appear in the Search tab.

---

## Features

### Monitor Panel

The Monitor panel shows live statistics:

| Item | Description |
|------|-------------|
| Files | Number of indexed source files |
| Symbols | Total symbols (functions, structs, etc.) |
| References | Symbol reference relationships |
| Calls | Function call relationships |

### Search

**Shortcut:** `Ctrl+Shift+F`

Type any symbol name to search. Results are grouped by file.

Double-click a result to jump to that location.

### CFG Viewer

**Shortcut:** `Ctrl+Shift+G`

Shows the Control Flow Graph for a function:

1. Place cursor on a function name
2. Press `Ctrl+Shift+G`
3. The CFG appears in the CFG tab

The graph shows:
- Basic blocks (code sections)
- Control flow edges
- Entry (green) and exit (red) points

### Find References

Right-click any symbol → **Find References (Voyager)**

Shows all places where the symbol is used.

### Impact Analysis

Right-click any symbol → **Show Impact Analysis**

Shows what other code would be affected if you change this symbol.

---

## Troubleshooting

### "Not initialized" message

Run **Tools** → **Initialize Voyager** to create the database.

### Binary not found errors

The plugin tries to find binaries in this order:
1. Bundled binaries in plugin directory
2. System PATH

If bundled binaries don't work, install tools via cargo:
```bash
cargo install magellan mirage llmgrep-cli splice-cli
```

### Indexing is slow

Large codebases may take time. Progress is shown in the status bar.

### CFG doesn't render

Make sure the function was found in the database. Try re-indexing.

---

## Building from Source

### Prerequisites

- JDK 21+
- Gradle

### Build

```bash
./gradlew buildPlugin
```

Plugin will be in `build/distributions/`

### Development Mode

```bash
./gradlew runIde
```

This launches a new IntelliJ instance with the plugin installed.

---

## Support

This is an experimental project. No official support is provided.

GitHub: https://github.com/oldnordic/voyager-idea
