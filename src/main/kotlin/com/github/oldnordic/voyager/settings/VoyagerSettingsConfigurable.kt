package com.github.oldnordic.voyager.settings

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.project.Project
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.JBUI
import javax.swing.JComponent
import javax.swing.JPanel
import java.awt.BorderLayout
import java.awt.GridBagConstraints
import java.awt.GridBagLayout

/**
 * Settings page for Voyager plugin.
 */
class VoyagerSettingsConfigurable(private val project: Project) : Configurable {
    
    private var mainPanel: JPanel? = null
    private val dbPathField = JBTextField()
    private val autoIndexCheckbox = JBCheckBox("Auto-index on save")
    private val showNotificationsCheckbox = JBCheckBox("Show notifications")
    
    override fun getDisplayName(): String = "Voyager"
    
    override fun createComponent(): JComponent? {
        mainPanel = JPanel(GridBagLayout())
        val constraints = GridBagConstraints()
        
        constraints.gridx = 0
        constraints.gridy = 0
        constraints.fill = GridBagConstraints.HORIZONTAL
        constraints.insets = JBUI.insets(5)
        
        // Database path
        mainPanel?.add(JBLabel("Database Path:"), constraints)
        
        constraints.gridy++
        dbPathField.emptyText.text = "Auto-detect (leave empty)"
        mainPanel?.add(dbPathField, constraints)
        
        constraints.gridy++
        mainPanel?.add(JBLabel("Leave empty to auto-detect .codemcp/codegraph.db"), constraints)
        
        // Checkboxes
        constraints.gridy++
        constraints.insets = JBUI.insets(10, 5, 5, 5)
        mainPanel?.add(autoIndexCheckbox, constraints)
        
        constraints.gridy++
        constraints.insets = JBUI.insets(5)
        mainPanel?.add(showNotificationsCheckbox, constraints)
        
        // Fill remaining space
        constraints.gridy++
        constraints.weighty = 1.0
        constraints.fill = GridBagConstraints.BOTH
        mainPanel?.add(JPanel(), constraints)
        
        loadSettings()
        return mainPanel
    }
    
    override fun isModified(): Boolean {
        // TODO: Compare with stored settings
        return true
    }
    
    override fun apply() {
        // TODO: Save settings
    }
    
    override fun reset() {
        loadSettings()
    }
    
    private fun loadSettings() {
        // TODO: Load from PersistentStateComponent
        autoIndexCheckbox.isSelected = true
        showNotificationsCheckbox.isSelected = true
    }
}
