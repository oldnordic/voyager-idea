package com.github.oldnordic.voyager.actions

import com.github.oldnordic.voyager.VoyagerService
import com.github.oldnordic.voyager.panel.CfgPanel
import com.github.oldnordic.voyager.util.LlmGrepRunner
import com.github.oldnordic.voyager.util.MagellanRunner
import com.github.oldnordic.voyager.util.MirageRunner
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.wm.ToolWindowManager

/**
 * Search action.
 */
class SearchAction : AnAction("Search Code Graph") {
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        
        // Show tool window and switch to Search tab
        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Voyager")
        toolWindow?.show {
            toolWindow.contentManager.getContent(1)?.let {
                toolWindow.contentManager.setSelectedContent(it)
            }
        }
    }
}

/**
 * Show CFG action.
 */
class ShowCfgAction : AnAction("Show Control Flow Graph") {
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        
        // Get symbol at caret
        val caretModel = editor.caretModel
        val offset = caretModel.offset
        val document = editor.document
        val line = document.getLineNumber(offset)
        val lineStart = document.getLineStartOffset(line)
        val lineEnd = document.getLineEndOffset(line)
        val lineText = document.getText(com.intellij.openapi.util.TextRange(lineStart, lineEnd))
        
        // Simple word extraction - find word at caret
        val column = offset - lineStart
        val functionName = extractWordAt(lineText, column)
        
        if (functionName.isEmpty()) {
            Messages.showWarningDialog(project, "No function name found at cursor", "Voyager")
            return
        }
        
        // Show tool window and load CFG
        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Voyager")
        toolWindow?.show {
            val cfgContent = toolWindow.contentManager.getContent(2)
            if (cfgContent != null) {
                toolWindow.contentManager.setSelectedContent(cfgContent)
                val cfgPanel = cfgContent.component as? CfgPanel
                cfgPanel?.setFunction(functionName)
            }
        }
    }
    
    private fun extractWordAt(text: String, column: Int): String {
        if (column < 0 || column >= text.length) return ""
        
        // Find word boundaries
        var start = column
        var end = column
        
        while (start > 0 && isWordChar(text[start - 1])) start--
        while (end < text.length && isWordChar(text[end])) end++
        
        return text.substring(start, end).trim()
    }
    
    private fun isWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'
}

/**
 * Find References action.
 */
class FindReferencesAction : AnAction("Find References (Voyager)") {
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val service = VoyagerService.getInstance(project)
        
        if (!service.isInitialized()) {
            Messages.showWarningDialog(project, "Voyager not initialized. Run 'Initialize Voyager' first.", "Voyager")
            return
        }
        
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val caretModel = editor.caretModel
        val offset = caretModel.offset
        val document = editor.document
        val line = document.getLineNumber(offset)
        val lineStart = document.getLineStartOffset(line)
        val lineEnd = document.getLineEndOffset(line)
        val lineText = document.getText(com.intellij.openapi.util.TextRange(lineStart, lineEnd))
        
        val column = offset - lineStart
        val symbol = extractWordAt(lineText, column)
        
        if (symbol.isEmpty()) {
            Messages.showWarningDialog(project, "No symbol found at cursor", "Voyager")
            return
        }
        
        val dbPath = service.getDbPath()?.toString() ?: return
        val runner = LlmGrepRunner(dbPath)
        
        ProgressManager.getInstance().run(object : Task.Backgroundable(project, "Finding References", false) {
            override fun run(indicator: com.intellij.openapi.progress.ProgressIndicator) {
                val result = runner.search(symbol, mode = "references")
                
                com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater {
                    if (result.success && result.data != null) {
                        val refs = result.data.results
                        showReferencesInConsole(project, symbol, refs)
                    } else {
                        Messages.showErrorDialog(project, "Error: ${result.error?.message}", "Voyager")
                    }
                }
            }
        })
    }
    
    private fun showReferencesInConsole(project: Project, symbol: String, refs: List<com.github.oldnordic.voyager.util.SearchMatch>) {
        // Simple output to console for now
        val console = com.intellij.execution.impl.ConsoleViewImpl(project, true)
        console.print("References to $symbol:\n", com.intellij.execution.ui.ConsoleViewContentType.NORMAL_OUTPUT)
        console.print("=".repeat(40) + "\n", com.intellij.execution.ui.ConsoleViewContentType.NORMAL_OUTPUT)
        
        for (ref in refs.take(20)) {
            console.print("  ${ref.file_path}:${ref.line}\n", com.intellij.execution.ui.ConsoleViewContentType.NORMAL_OUTPUT)
        }
        
        if (refs.size > 20) {
            console.print("  ... and ${refs.size - 20} more\n", com.intellij.execution.ui.ConsoleViewContentType.NORMAL_OUTPUT)
        }
        
        // Show in a tool window
        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Voyager")
        // Would need to add console to tool window
    }
    
    private fun extractWordAt(text: String, column: Int): String {
        if (column < 0 || column >= text.length) return ""
        var start = column
        var end = column
        while (start > 0 && isWordChar(text[start - 1])) start--
        while (end < text.length && isWordChar(text[end])) end++
        return text.substring(start, end).trim()
    }
    
    private fun isWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'
}

/**
 * Show Impact Analysis action.
 */
class ShowImpactAction : AnAction("Show Impact Analysis") {
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val service = VoyagerService.getInstance(project)
        
        if (!service.isInitialized()) {
            Messages.showWarningDialog(project, "Voyager not initialized. Run 'Initialize Voyager' first.", "Voyager")
            return
        }
        
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val caretModel = editor.caretModel
        val offset = caretModel.offset
        val document = editor.document
        val line = document.getLineNumber(offset)
        val lineStart = document.getLineStartOffset(line)
        val lineEnd = document.getLineEndOffset(line)
        val lineText = document.getText(com.intellij.openapi.util.TextRange(lineStart, lineEnd))
        
        val column = offset - lineStart
        val symbol = extractWordAt(lineText, column)
        
        if (symbol.isEmpty()) {
            Messages.showWarningDialog(project, "No symbol found at cursor", "Voyager")
            return
        }
        
        val dbPath = service.getDbPath()?.toString() ?: return
        val runner = MirageRunner(dbPath)
        
        ProgressManager.getInstance().run(object : Task.Backgroundable(project, "Analyzing Impact", false) {
            override fun run(indicator: com.intellij.openapi.progress.ProgressIndicator) {
                val result = runner.impact(symbol)
                
                com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater {
                    if (result.success && result.data != null) {
                        val affected = result.data.affected_symbols
                        val level = result.data.impact_level
                        
                        val message = buildString {
                            append("Impact analysis for $symbol:\n")
                            append("Impact level: $level\n")
                            append("Affected symbols: ${affected.size}\n\n")
                            
                            for (sym in affected.take(20)) {
                                append("  - ${sym.name} (${sym.kind})\n")
                            }
                            
                            if (affected.size > 20) {
                                append("  ... and ${affected.size - 20} more\n")
                            }
                        }
                        
                        Messages.showInfoMessage(project, message, "Voyager Impact Analysis")
                    } else {
                        Messages.showErrorDialog(project, "Error: ${result.error?.message}", "Voyager")
                    }
                }
            }
        })
    }
    
    private fun extractWordAt(text: String, column: Int): String {
        if (column < 0 || column >= text.length) return ""
        var start = column
        var end = column
        while (start > 0 && isWordChar(text[start - 1])) start--
        while (end < text.length && isWordChar(text[end])) end++
        return text.substring(start, end).trim()
    }
    
    private fun isWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'
}

/**
 * Initialize Project action.
 */
class InitializeAction : AnAction("Initialize Voyager") {
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val basePath = project.basePath ?: return
        
        ProgressManager.getInstance().run(object : Task.Backgroundable(project, "Initializing Voyager", false) {
            override fun run(indicator: com.intellij.openapi.progress.ProgressIndicator) {
                indicator.text = "Indexing project..."
                
                val dbPath = "$basePath/.codemcp/codegraph.db"
                val runner = MagellanRunner(dbPath)
                
                val result = runner.init(basePath, listOf("src", "lib"))
                
                com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater {
                    if (result.success) {
                        VoyagerService.getInstance(project).refreshDatabase()
                        
                        com.intellij.notification.NotificationGroupManager.getInstance()
                            .getNotificationGroup("Voyager")
                            .createNotification(
                                "Voyager initialized successfully",
                                com.intellij.notification.NotificationType.INFORMATION
                            )
                            .notify(project)
                    } else {
                        com.intellij.notification.NotificationGroupManager.getInstance()
                            .getNotificationGroup("Voyager")
                            .createNotification(
                                "Failed to initialize: ${result.error?.message}",
                                com.intellij.notification.NotificationType.ERROR
                            )
                            .notify(project)
                    }
                }
            }
        })
    }
}
