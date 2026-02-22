package com.github.oldnordic.voyager.panel

import com.github.oldnordic.voyager.VoyagerService
import com.github.oldnordic.voyager.util.LlmGrepRunner
import com.github.oldnordic.voyager.util.SearchMatch
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.ui.ColoredTreeCellRenderer
import com.intellij.ui.SimpleTextAttributes
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextField
import com.intellij.ui.treeStructure.Tree
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.BorderFactory
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.SwingUtilities
import javax.swing.tree.DefaultMutableTreeNode
import javax.swing.tree.DefaultTreeModel

/**
 * Search panel for semantic symbol search.
 * 
 * ⚠️ EXPERIMENTAL - NOT PRODUCTION READY
 */
class SearchPanel(private val project: Project) : JBPanel<SearchPanel>(BorderLayout()) {
    
    private val searchField = JBTextField()
    private val searchButton = JButton("Search")
    private val clearButton = JButton("Clear")
    private val tree: Tree
    private val treeModel: DefaultTreeModel
    private val rootNode = DefaultMutableTreeNode("Results")
    
    init {
        border = JBUI.Borders.empty(10)
        
        // Setup tree
        treeModel = DefaultTreeModel(rootNode)
        tree = Tree(treeModel)
        tree.isRootVisible = false
        tree.cellRenderer = SearchResultRenderer()
        
        buildUi()
        setupListeners()
    }
    
    private fun buildUi() {
        // Search input panel
        val inputPanel = JPanel(BorderLayout())
        inputPanel.border = JBUI.Borders.emptyBottom(10)
        
        searchField.emptyText.text = "Search for symbols..."
        searchField.preferredSize = Dimension(200, 30)
        inputPanel.add(searchField, BorderLayout.CENTER)
        
        val buttonPanel = JPanel()
        buttonPanel.add(searchButton)
        buttonPanel.add(clearButton)
        inputPanel.add(buttonPanel, BorderLayout.EAST)
        
        add(inputPanel, BorderLayout.NORTH)
        
        // Tree panel
        add(JBScrollPane(tree), BorderLayout.CENTER)
    }
    
    private fun setupListeners() {
        // Search on Enter key
        searchField.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                if (e.keyCode == KeyEvent.VK_ENTER) {
                    performSearch()
                }
            }
        })
        
        // Search button
        searchButton.addActionListener { performSearch() }
        
        // Clear button
        clearButton.addActionListener {
            searchField.text = ""
            rootNode.removeAllChildren()
            treeModel.reload()
        }
        
        // Tree double-click to navigate
        tree.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2) {
                    navigateToSelected()
                }
            }
        })
    }
    
    private fun performSearch() {
        val query = searchField.text.trim()
        if (query.isEmpty()) return
        
        val service = VoyagerService.getInstance(project)
        if (!service.isInitialized()) {
            rootNode.removeAllChildren()
            rootNode.add(DefaultMutableTreeNode("Not initialized - Run 'Initialize Voyager' first"))
            treeModel.reload()
            return
        }
        
        val dbPath = service.getDbPath()?.toString() ?: return
        val runner = LlmGrepRunner(dbPath)
        
        val result = runner.search(query)
        
        SwingUtilities.invokeLater {
            rootNode.removeAllChildren()
            
            if (!result.success || result.data == null) {
                rootNode.add(DefaultMutableTreeNode("Error: ${result.error?.message ?: "Unknown"}"))
                treeModel.reload()
                return@invokeLater
            }
            
            val results = result.data.results
            if (results.isEmpty()) {
                rootNode.add(DefaultMutableTreeNode("No results found"))
                treeModel.reload()
                return@invokeLater
            }
            
            // Group by file
            val byFile = results.groupBy { it.file_path }
            
            for ((filePath, matches) in byFile) {
                val fileName = filePath.substringAfterLast('/', filePath)
                val fileNode = DefaultMutableTreeNode(FileNode(fileName, filePath))
                
                for (match in matches) {
                    fileNode.add(DefaultMutableTreeNode(SymbolNode(match)))
                }
                
                rootNode.add(fileNode)
            }
            
            treeModel.reload()
            
            // Expand all
            for (i in 0 until rootNode.childCount) {
                tree.expandPath(javax.swing.tree.TreePath((rootNode.getChildAt(i) as DefaultMutableTreeNode).path))
            }
        }
    }
    
    private fun navigateToSelected() {
        val selectedNode = tree.lastSelectedPathComponent as? DefaultMutableTreeNode ?: return
        val userObject = selectedNode.userObject
        
        when (userObject) {
            is SymbolNode -> navigateToSymbol(userObject.match)
            is FileNode -> navigateToFile(userObject.path)
        }
    }
    
    private fun navigateToSymbol(match: SearchMatch) {
        val virtualFile = LocalFileSystem.getInstance().findFileByPath(match.file_path) ?: return
        
        SwingUtilities.invokeLater {
            FileEditorManager.getInstance(project).openTextEditor(
                com.intellij.openapi.fileEditor.OpenFileDescriptor(
                    project,
                    virtualFile,
                    match.line - 1,  // Convert to 0-indexed
                    match.column
                ),
                true
            )
        }
    }
    
    private fun navigateToFile(path: String) {
        val virtualFile = LocalFileSystem.getInstance().findFileByPath(path) ?: return
        SwingUtilities.invokeLater {
            FileEditorManager.getInstance(project).openFile(virtualFile, true)
        }
    }
    
    // Data classes for tree nodes
    data class FileNode(val name: String, val path: String) {
        override fun toString() = name
    }
    
    data class SymbolNode(val match: SearchMatch) {
        override fun toString() = "${match.name} (${match.kind}) Line ${match.line}"
    }
    
    // Custom renderer
    inner class SearchResultRenderer : ColoredTreeCellRenderer() {
        override fun customizeCellRenderer(
            tree: javax.swing.JTree,
            value: Any,
            selected: Boolean,
            expanded: Boolean,
            leaf: Boolean,
            row: Int,
            hasFocus: Boolean
        ) {
            val node = value as? DefaultMutableTreeNode ?: return
            
            when (val obj = node.userObject) {
                is String -> append(obj)
                is FileNode -> {
                    append(obj.name, SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES)
                    append(" ")
                    append(obj.path, SimpleTextAttributes.GRAYED_ATTRIBUTES)
                    icon = com.intellij.icons.AllIcons.FileTypes.Any_type
                }
                is SymbolNode -> {
                    append(obj.match.name)
                    append(" ")
                    append("(${obj.match.kind})", SimpleTextAttributes.GRAYED_ATTRIBUTES)
                    icon = when (obj.match.kind.lowercase()) {
                        "function", "method" -> com.intellij.icons.AllIcons.Nodes.Method
                        "struct", "class" -> com.intellij.icons.AllIcons.Nodes.Class
                        "trait", "interface" -> com.intellij.icons.AllIcons.Nodes.Interface
                        "enum" -> com.intellij.icons.AllIcons.Nodes.Enum
                        else -> com.intellij.icons.AllIcons.Nodes.Field
                    }
                }
            }
        }
    }
}
