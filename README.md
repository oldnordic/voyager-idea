# Voyager - IntelliJ IDEA Plugin

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
[![Version](https://img.shields.io/badge/version-0.1.0-orange.svg)]()
[![Status](https://img.shields.io/badge/status-experimental-red.svg)]()

> **⚠️ EXPERIMENTAL - NOT PRODUCTION READY**
> 
> This plugin was built to help a friend explore code structure. It's not polished, not extensively tested, and may break. Use at your own risk!

An IntelliJ IDEA plugin for exploring code structure through interactive visualizations. Built on the SQLiteGraph ecosystem (magellan, llmgrep, mirage, splice).

**Supported Languages:** Rust, C, C++, Java

## Features

### 🔍 Code Search
- **Semantic symbol search** across your entire codebase
- **Find references** to any symbol
- Results shown in an organized tree view

### 🗺️ Control Flow Graph (CFG) Viewer
- Interactive visualization of function control flow
- See all execution paths through a function
- Built-in graph rendering

### 📊 Monitor Panel
- Real-time database statistics
- Watcher controls for live indexing
- Symbol, reference, and call counts

### 🔧 Code Intelligence
- **Impact Analysis**: See what code is affected by changing a symbol
- **Reference Navigation**: Jump to symbol definitions and usages

## Quick Start

1. **Install the plugin** from disk (Build → Install Plugin from Disk)
2. **Open a project** with Rust, C, C++, or Java code
3. **Initialize Voyager**: Tools → Initialize Voyager
4. **Start exploring**: Use the Voyager tool window (right sidebar)

## Commands

| Command | Shortcut | Description |
|---------|----------|-------------|
| Search Code Graph | `Ctrl+Shift+F` | Search for symbols |
| Show CFG | `Ctrl+Shift+G` | Show control flow graph |
| Find References | - | Find symbol references |
| Show Impact | - | Impact analysis |
| Initialize | Tools menu | Index workspace |

## Requirements

The plugin bundles the SQLiteGraph CLI tools:
- `magellan` - Code indexer
- `llmgrep` - Semantic search
- `mirage` - CFG analysis
- `splice` - Code refactoring

Bundled for Linux (x64) and Windows (x64).

## Building from Source

### Prerequisites

- JDK 21+
- Gradle
- IntelliJ IDEA

### Build

```bash
./gradlew buildPlugin
```

The plugin will be in `build/distributions/`

### Run in Development

```bash
./gradlew runIde
```

## Development

This is a Kotlin-based IntelliJ Platform plugin using:
- IntelliJ Platform SDK
- Swing for UI
- Gson for JSON parsing

## Known Issues

- This is an experimental project - expect bugs!
- Performance may degrade on large codebases
- Limited testing on Windows

## License

GNU General Public License v3.0 - see [LICENSE](LICENSE) file for details.

## Acknowledgments

Built for a friend who wanted to explore code structure. Not meant to be a commercial product.
