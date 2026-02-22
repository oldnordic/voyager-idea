package com.github.oldnordic.voyager

import com.github.oldnordic.voyager.panel.CfgPanel
import com.github.oldnordic.voyager.panel.MonitorPanel
import com.github.oldnordic.voyager.panel.SearchPanel
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory

/**
 * Factory for Voyager tool window.
 * Creates the main UI with tabs for Monitor, Search, and CFG.
 */
class VoyagerToolWindowFactory : ToolWindowFactory {
    
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val contentFactory = ContentFactory.getInstance()
        
        // Monitor tab
        val monitorPanel = MonitorPanel(project)
        val monitorContent = contentFactory.createContent(
            monitorPanel,
            "Monitor",
            false
        )
        monitorContent.isCloseable = false
        toolWindow.contentManager.addContent(monitorContent)
        
        // Search tab
        val searchPanel = SearchPanel(project)
        val searchContent = contentFactory.createContent(
            searchPanel,
            "Search",
            false
        )
        searchContent.isCloseable = false
        toolWindow.contentManager.addContent(searchContent)
        
        // CFG tab
        val cfgPanel = CfgPanel(project)
        val cfgContent = contentFactory.createContent(
            cfgPanel,
            "CFG",
            false
        )
        cfgContent.isCloseable = false
        toolWindow.contentManager.addContent(cfgContent)
        
        // Set initial selection to Monitor
        toolWindow.contentManager.setSelectedContent(monitorContent)
    }
}
