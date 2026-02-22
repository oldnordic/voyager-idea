package com.github.oldnordic.voyager.panel

import com.github.oldnordic.voyager.VoyagerService
import com.github.oldnordic.voyager.util.MirageRunner
import com.intellij.openapi.project.Project
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JButton
import javax.swing.SwingUtilities

/**
 * CFG (Control Flow Graph) visualization panel.
 * 
 * ⚠️ EXPERIMENTAL - NOT PRODUCTION READY
 */
class CfgPanel(private val project: Project) : JBPanel<CfgPanel>(BorderLayout()) {
    
    private val functionField = JBTextField()
    private val loadButton = JButton("Load CFG")
    private val pathsButton = JButton("Show Paths")
    private val graphPanel = GraphPanel()
    private val statusLabel = JBLabel("Enter function name to visualize")
    
    private var currentFunction: String = ""
    private var currentGraph: GraphData? = null
    
    init {
        border = JBUI.Borders.empty(10)
        buildUi()
        setupListeners()
    }
    
    private fun buildUi() {
        // Input panel
        val inputPanel = JBPanel<CfgPanel>(FlowLayout(FlowLayout.LEFT))
        inputPanel.border = JBUI.Borders.emptyBottom(10)
        
        val label = JBLabel("Function:")
        functionField.preferredSize = Dimension(200, 30)
        functionField.emptyText.text = "e.g., process_request"
        
        inputPanel.add(label)
        inputPanel.add(functionField)
        inputPanel.add(loadButton)
        inputPanel.add(pathsButton)
        
        add(inputPanel, BorderLayout.NORTH)
        
        // Graph panel with scroll
        val scrollPane = JBScrollPane(graphPanel)
        scrollPane.border = BorderFactory.createEtchedBorder()
        add(scrollPane, BorderLayout.CENTER)
        
        // Status bar
        statusLabel.border = JBUI.Borders.emptyTop(5)
        add(statusLabel, BorderLayout.SOUTH)
    }
    
    private fun setupListeners() {
        functionField.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                if (e.keyCode == KeyEvent.VK_ENTER) {
                    loadCfg()
                }
            }
        })
        
        loadButton.addActionListener { loadCfg() }
        pathsButton.addActionListener { showPaths() }
    }
    
    fun setFunction(functionName: String) {
        functionField.text = functionName
        loadCfg()
    }
    
    private fun loadCfg() {
        val functionName = functionField.text.trim()
        if (functionName.isEmpty()) return
        
        currentFunction = functionName
        
        val service = VoyagerService.getInstance(project)
        if (!service.isInitialized()) {
            statusLabel.text = "Not initialized - Run 'Initialize Voyager' first"
            return
        }
        
        statusLabel.text = "Loading CFG for $functionName..."
        
        SwingUtilities.invokeLater {
            val dbPath = service.getDbPath()?.toString() ?: return@invokeLater
            val runner = MirageRunner(dbPath)
            
            val result = runner.cfg(functionName)
            
            if (!result.success || result.data == null) {
                statusLabel.text = "Error: ${result.error?.message ?: "Failed to load CFG"}"
                currentGraph = null
                graphPanel.repaint()
                return@invokeLater
            }
            
            val cfg = result.data
            currentGraph = convertToGraphData(cfg)
            statusLabel.text = "CFG loaded: ${cfg.blocks.size} blocks, ${cfg.edges.size} edges"
            graphPanel.repaint()
        }
    }
    
    private fun showPaths() {
        if (currentFunction.isEmpty()) {
            statusLabel.text = "Please load a function first"
            return
        }
        
        val service = VoyagerService.getInstance(project)
        val dbPath = service.getDbPath()?.toString() ?: return
        val runner = MirageRunner(dbPath)
        
        val result = runner.paths(currentFunction)
        
        if (result.success && result.data != null) {
            val paths = result.data.paths
            statusLabel.text = "Found ${paths.size} execution path(s) through $currentFunction"
        } else {
            statusLabel.text = "Failed to get paths: ${result.error?.message}"
        }
    }
    
    private fun convertToGraphData(cfg: com.github.oldnordic.voyager.util.CfgResult): GraphData {
        val nodes = mutableMapOf<Int, Node>()
        val edges = mutableListOf<Edge>()
        
        for (block in cfg.blocks) {
            nodes[block.id] = Node(
                id = block.id,
                x = 0,  // Layout calculated later
                y = 0,
                width = 100,
                height = 60,
                label = "Block ${block.id}",
                isEntry = block.is_entry,
                isExit = block.is_exit
            )
        }
        
        for (edge in cfg.edges) {
            edges.add(Edge(edge.from, edge.to, edge.kind))
        }
        
        // Simple layout - arrange in a grid
        var x = 50
        var y = 50
        var rowHeight = 0
        
        for ((_, node) in nodes) {
            node.x = x
            node.y = y
            
            x += node.width + 50
            rowHeight = maxOf(rowHeight, node.height)
            
            if (x > 800) {
                x = 50
                y += rowHeight + 50
                rowHeight = 0
            }
        }
        
        return GraphData(nodes, edges)
    }
    
    // Graph data classes
    data class Node(
        val id: Int,
        var x: Int,
        var y: Int,
        val width: Int,
        val height: Int,
        val label: String,
        val isEntry: Boolean,
        val isExit: Boolean
    )
    
    data class Edge(
        val from: Int,
        val to: Int,
        val kind: String
    )
    
    data class GraphData(
        val nodes: Map<Int, Node>,
        val edges: List<Edge>
    )
    
    // Custom graph panel
    inner class GraphPanel : JBPanel<GraphPanel>() {
        
        init {
            preferredSize = Dimension(1000, 800)
            background = java.awt.Color.WHITE
        }
        
        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val g2d = g as Graphics2D
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            
            val graph = currentGraph ?: return
            
            // Draw edges first
            g2d.color = java.awt.Color.DARK_GRAY
            for (edge in graph.edges) {
                val from = graph.nodes[edge.from] ?: continue
                val to = graph.nodes[edge.to] ?: continue
                
                val x1 = from.x + from.width / 2
                val y1 = from.y + from.height / 2
                val x2 = to.x + to.width / 2
                val y2 = to.y + to.height / 2
                
                // Dashed for conditional
                if (edge.kind == "conditional") {
                    g2d.stroke = java.awt.BasicStroke(1f, java.awt.BasicStroke.CAP_BUTT, 
                        java.awt.BasicStroke.JOIN_BEVEL, 0f, floatArrayOf(5f), 0f)
                } else {
                    g2d.stroke = java.awt.BasicStroke(2f)
                }
                
                g2d.drawLine(x1, y1, x2, y2)
                
                // Arrow head
                drawArrowHead(g2d, x1, y1, x2, y2)
            }
            
            // Draw nodes
            for ((_, node) in graph.nodes) {
                // Background
                g2d.color = when {
                    node.isEntry -> java.awt.Color(144, 238, 144)  // Light green
                    node.isExit -> java.awt.Color(240, 128, 128)   // Light coral
                    else -> java.awt.Color(173, 216, 230)          // Light blue
                }
                g2d.fillRoundRect(node.x, node.y, node.width, node.height, 10, 10)
                
                // Border
                g2d.color = java.awt.Color.BLACK
                g2d.stroke = java.awt.BasicStroke(2f)
                g2d.drawRoundRect(node.x, node.y, node.width, node.height, 10, 10)
                
                // Label
                g2d.color = java.awt.Color.BLACK
                val fm = g2d.fontMetrics
                val textWidth = fm.stringWidth(node.label)
                val textX = node.x + (node.width - textWidth) / 2
                val textY = node.y + (node.height + fm.ascent) / 2 - 5
                g2d.drawString(node.label, textX, textY)
            }
        }
        
        private fun drawArrowHead(g2d: Graphics2D, x1: Int, y1: Int, x2: Int, y2: Int) {
            val dx = x2 - x1
            val dy = y2 - y1
            val angle = Math.atan2(dy.toDouble(), dx.toDouble())
            val arrowLength = 10
            val arrowAngle = Math.PI / 6
            
            val x3 = (x2 - arrowLength * Math.cos(angle - arrowAngle)).toInt()
            val y3 = (y2 - arrowLength * Math.sin(angle - arrowAngle)).toInt()
            val x4 = (x2 - arrowLength * Math.cos(angle + arrowAngle)).toInt()
            val y4 = (y2 - arrowLength * Math.sin(angle + arrowAngle)).toInt()
            
            g2d.fillPolygon(intArrayOf(x2, x3, x4), intArrayOf(y2, y3, y4), 3)
        }
    }
}
