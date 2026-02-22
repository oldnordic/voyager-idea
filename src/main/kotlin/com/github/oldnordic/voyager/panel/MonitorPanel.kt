package com.github.oldnordic.voyager.panel

import com.github.oldnordic.voyager.VoyagerService
import com.github.oldnordic.voyager.util.MagellanRunner
import com.intellij.openapi.project.Project
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.BorderFactory
import javax.swing.JButton
import javax.swing.JSeparator
import javax.swing.SwingConstants
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * Monitor panel showing database statistics.
 * 
 * ⚠️ EXPERIMENTAL - NOT PRODUCTION READY
 */
class MonitorPanel(private val project: Project) : JBPanel<MonitorPanel>(BorderLayout()) {
    
    private val statusLabel = JBLabel("Not initialized")
    private val filesLabel = JBLabel("-")
    private val symbolsLabel = JBLabel("-")
    private val referencesLabel = JBLabel("-")
    private val callsLabel = JBLabel("-")
    private val refreshButton = JButton("Refresh")
    private val initButton = JButton("Initialize Project")
    
    private var refreshTimer: Timer? = null
    
    init {
        border = JBUI.Borders.empty(10)
        buildUi()
        startAutoRefresh()
        refreshStats()
    }
    
    private fun buildUi() {
        val mainPanel = JBPanel<MonitorPanel>(GridBagLayout())
        val constraints = GridBagConstraints()
        
        // Title
        constraints.gridx = 0
        constraints.gridy = 0
        constraints.gridwidth = 2
        constraints.fill = GridBagConstraints.HORIZONTAL
        constraints.insets = JBUI.insetsBottom(10)
        
        val titleLabel = JBLabel("Voyager Monitor", SwingConstants.CENTER)
        titleLabel.font = titleLabel.font.deriveFont(16f)
        mainPanel.add(titleLabel, constraints)
        
        // Separator
        constraints.gridy++
        mainPanel.add(JSeparator(), constraints)
        
        // Status section
        constraints.gridy++
        constraints.insets = JBUI.insets(10, 0, 5, 0)
        mainPanel.add(JBLabel("Status:"), constraints)
        
        constraints.gridy++
        constraints.insets = JBUI.insets(0, 20, 10, 0)
        mainPanel.add(statusLabel, constraints)
        
        // Stats section
        constraints.gridy++
        constraints.insets = JBUI.insets(10, 0, 5, 0)
        mainPanel.add(JBLabel("Database Statistics:"), constraints)
        
        // Files
        constraints.gridy++
        constraints.insets = JBUI.insets(2, 20, 2, 0)
        mainPanel.add(createStatRow("Files:", filesLabel), constraints)
        
        // Symbols
        constraints.gridy++
        mainPanel.add(createStatRow("Symbols:", symbolsLabel), constraints)
        
        // References
        constraints.gridy++
        mainPanel.add(createStatRow("References:", referencesLabel), constraints)
        
        // Calls
        constraints.gridy++
        mainPanel.add(createStatRow("Calls:", callsLabel), constraints)
        
        // Buttons
        constraints.gridy++
        constraints.insets = JBUI.insets(20, 0, 10, 0)
        constraints.gridwidth = 2
        
        val buttonPanel = JBPanel<MonitorPanel>(BorderLayout())
        buttonPanel.add(refreshButton, BorderLayout.WEST)
        buttonPanel.add(initButton, BorderLayout.EAST)
        mainPanel.add(buttonPanel, constraints)
        
        // Fill remaining space
        constraints.gridy++
        constraints.weighty = 1.0
        constraints.fill = GridBagConstraints.VERTICAL
        mainPanel.add(JBPanel<MonitorPanel>(), constraints)
        
        // Scroll pane
        add(JBScrollPane(mainPanel), BorderLayout.CENTER)
        
        // Button actions
        refreshButton.addActionListener { refreshStats() }
        initButton.addActionListener { initializeProject() }
    }
    
    private fun createStatRow(label: String, valueLabel: JBLabel): JBPanel<MonitorPanel> {
        val panel = JBPanel<MonitorPanel>(BorderLayout())
        panel.add(JBLabel(label), BorderLayout.WEST)
        panel.add(valueLabel, BorderLayout.EAST)
        return panel
    }
    
    private fun startAutoRefresh() {
        refreshTimer = Timer(5000) { refreshStats() }
        refreshTimer?.start()
    }
    
    fun stopAutoRefresh() {
        refreshTimer?.stop()
    }
    
    fun refreshStats() {
        SwingUtilities.invokeLater {
            val service = VoyagerService.getInstance(project)
            
            if (!service.isInitialized()) {
                statusLabel.text = "Not initialized - Run 'Initialize Voyager'"
                filesLabel.text = "-"
                symbolsLabel.text = "-"
                referencesLabel.text = "-"
                callsLabel.text = "-"
                return@invokeLater
            }
            
            val dbPath = service.getDbPath() ?: return@invokeLater
            val runner = MagellanRunner(dbPath.toString())
            
            val result = runner.status()
            if (result.success && result.data != null) {
                val status = result.data
                statusLabel.text = "Connected"
                filesLabel.text = status.files.toString()
                symbolsLabel.text = status.symbols.toString()
                referencesLabel.text = status.references.toString()
                callsLabel.text = status.calls.toString()
            } else {
                statusLabel.text = "Error: ${result.error?.message ?: "Unknown"}"
            }
        }
    }
    
    private fun initializeProject() {
        val basePath = project.basePath ?: return
        val service = VoyagerService.getInstance(project)
        
        object : com.intellij.openapi.progress.Task.Backgroundable(
            project,
            "Initializing Voyager",
            false
        ) {
            override fun run(indicator: com.intellij.openapi.progress.ProgressIndicator) {
                indicator.text = "Indexing project..."
                
                val dbPath = service.getDbPath()?.toString() 
                    ?: "$basePath/.codemcp/codegraph.db"
                val runner = MagellanRunner(dbPath)
                
                val result = runner.init(basePath, listOf("src", "lib"))
                
                com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater {
                    if (result.success) {
                        service.refreshDatabase()
                        com.intellij.notification.NotificationGroupManager.getInstance()
                            .getNotificationGroup("Voyager")
                            ?.createNotification(
                                "Voyager initialized successfully",
                                com.intellij.notification.NotificationType.INFORMATION
                            )
                            ?.notify(project)
                        refreshStats()
                    } else {
                        com.intellij.notification.NotificationGroupManager.getInstance()
                            .getNotificationGroup("Voyager")
                            ?.createNotification(
                                "Failed to initialize: ${result.error?.message}",
                                com.intellij.notification.NotificationType.ERROR
                            )
                            ?.notify(project)
                    }
                }
            }
        }.queue()
    }
    
    override fun removeNotify() {
        super.removeNotify()
        stopAutoRefresh()
    }
}
