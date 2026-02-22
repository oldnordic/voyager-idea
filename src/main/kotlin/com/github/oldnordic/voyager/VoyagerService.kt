package com.github.oldnordic.voyager

import com.github.oldnordic.voyager.util.CliRunner
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import java.nio.file.Path
import java.nio.file.Paths

/**
 * Main service for Voyager plugin.
 * 
 * ⚠️ EXPERIMENTAL - NOT PRODUCTION READY
 */
@Service(Service.Level.PROJECT)
class VoyagerService(private val project: Project) {
    
    private val LOG = logger<VoyagerService>()
    private var cliRunner: CliRunner? = null
    private var dbPath: Path? = null
    
    companion object {
        fun getInstance(project: Project): VoyagerService = project.service()
    }
    
    /**
     * Initialize the service and find database.
     */
    fun initialize() {
        val basePath = project.basePath ?: return
        dbPath = findDatabase(basePath)
        
        if (dbPath != null) {
            cliRunner = CliRunner(dbPath.toString())
            LOG.info("Voyager initialized with database: $dbPath")
        } else {
            LOG.warn("No codegraph.db found. Run Initialize to create one.")
        }
    }
    
    /**
     * Get CLI runner if initialized.
     */
    fun getCliRunner(): CliRunner? = cliRunner
    
    /**
     * Check if database exists.
     */
    fun isInitialized(): Boolean = dbPath != null && cliRunner != null
    
    /**
     * Get database path.
     */
    fun getDbPath(): Path? = dbPath
    
    /**
     * Find database in project.
     */
    private fun findDatabase(basePath: String): Path? {
        val candidates = listOf(
            Paths.get(basePath, ".codemcp", "codegraph.db"),
            Paths.get(basePath, "codegraph.db"),
            Paths.get(basePath, ".forge", "graph.db")
        )
        
        return candidates.firstOrNull { it.toFile().exists() }
    }
    
    /**
     * Refresh database path (called after initialization).
     */
    fun refreshDatabase() {
        initialize()
    }
}
