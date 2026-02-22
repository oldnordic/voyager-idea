package com.github.oldnordic.voyager.util

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.intellij.openapi.diagnostic.logger
import java.io.File
import java.nio.file.Path
import java.nio.file.Paths
import java.util.concurrent.TimeUnit

/**
 * CLI Runner for executing SQLiteGraph tools.
 * 
 * ⚠️ EXPERIMENTAL - NOT PRODUCTION READY
 */
open class CliRunner(private val dbPath: String) {
    
    private val LOG = logger<CliRunner>()
    private val gson = Gson()
    private val timeoutMs = 30000L
    
    /**
     * Tool types.
     */
    enum class Tool {
        MAGELLAN, LLMGREP, MIRAGE, SPLICE
    }
    
    /**
     * CLI result wrapper.
     */
    data class CliResult<T>(
        val success: Boolean,
        val data: T? = null,
        val error: CliError? = null
    )
    
    data class CliError(
        val error: String,
        val message: String,
        val code: String,
        val remediation: String? = null
    )
    
    /**
     * Run a CLI command and return parsed result.
     */
    fun <T> run(tool: Tool, args: List<String>, clazz: Class<T>): CliResult<T> {
        val binaryPath = getBinaryPath(tool)
        val allArgs = buildArgs(args)
        
        return try {
            val process = ProcessBuilder(binaryPath, *allArgs.toTypedArray())
                .redirectErrorStream(true)
                .start()
            
            val output = process.inputStream.bufferedReader().readText()
            val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            
            if (!finished) {
                process.destroyForcibly()
                return CliResult(false, error = CliError(
                    "Timeout",
                    "Command timed out after ${timeoutMs}ms",
                    "E_TIMEOUT"
                ))
            }
            
            if (process.exitValue() != 0) {
                @Suppress("UNCHECKED_CAST")
                return parseError(output, tool) as CliResult<T>
            }
            
            val data = gson.fromJson(output, clazz)
            CliResult(true, data)
            
        } catch (e: Exception) {
            LOG.error("Failed to run $tool", e)
            CliResult(false, error = CliError(
                "Exception",
                e.message ?: "Unknown error",
                "E_EXCEPTION"
            ))
        }
    }
    
    /**
     * Run command returning raw JsonObject.
     */
    fun runJson(tool: Tool, args: List<String>): CliResult<JsonObject> {
        return run(tool, args, JsonObject::class.java)
    }
    
    /**
     * Synchronous execution for simple queries.
     */
    fun runSync(tool: Tool, args: List<String>): String? {
        val binaryPath = getBinaryPath(tool)
        val allArgs = buildArgs(args)
        
        return try {
            val process = ProcessBuilder(binaryPath, *allArgs.toTypedArray())
                .redirectErrorStream(true)
                .start()
            
            val output = process.inputStream.bufferedReader().readText()
            process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            
            if (process.exitValue() == 0) output else null
        } catch (e: Exception) {
            LOG.error("Failed to run $tool", e)
            null
        }
    }
    
    /**
     * Build command arguments with database.
     */
    private fun buildArgs(args: List<String>): List<String> {
        val result = mutableListOf<String>()
        
        // Add provided args
        result.addAll(args)
        
        // Add database if not present
        if (!args.contains("--db") && !args.contains("-d")) {
            result.add("--db")
            result.add(dbPath)
        }
        
        // Add JSON output if not present
        if (!args.contains("--output")) {
            result.add("--output")
            result.add("json")
        }
        
        return result
    }
    
    /**
     * Get binary path for tool.
     */
    private fun getBinaryPath(tool: Tool): String {
        val toolName = tool.name.toLowerCase()
        
        // Check for bundled binary first
        val bundled = getBundledBinaryPath(toolName)
        if (bundled != null) {
            return bundled
        }
        
        // Fall back to PATH
        return toolName
    }
    
    /**
     * Find bundled binary.
     */
    private fun getBundledBinaryPath(toolName: String): String? {
        val osName = System.getProperty("os.name").toLowerCase()
        val platform = when {
            osName.contains("win") -> "windows"
            osName.contains("mac") -> "darwin"
            else -> "linux"
        }
        
        val extension = if (platform == "windows") ".exe" else ""
        
        // Look in plugin directory
        val pluginDir = getPluginDirectory()
        val binaryPath = Paths.get(pluginDir, "binaries", platform, "$toolName$extension")
        
        return if (binaryPath.toFile().exists()) {
            binaryPath.toString()
        } else null
    }
    
    /**
     * Get plugin installation directory.
     */
    private fun getPluginDirectory(): String {
        // This is a simplified approach - in production use PluginManager
        val classPath = CliRunner::class.java.protectionDomain.codeSource.location.path
        return File(classPath).parentFile.parentFile.absolutePath
    }
    
    /**
     * Parse error from CLI output.
     */
    private fun parseError(output: String, tool: Tool): CliResult<Nothing> {
        return try {
            val error = gson.fromJson(output, CliError::class.java)
            CliResult(false, error = error)
        } catch (e: Exception) {
            CliResult(false, error = CliError(
                "CommandFailed",
                output.take(200),
                "E_FAIL"
            ))
        }
    }
}

/**
 * Magellan-specific runner.
 */
class MagellanRunner(dbPath: String) : CliRunner(dbPath) {
    
    fun status(): CliResult<MagellanStatus> = run(Tool.MAGELLAN, listOf("status"), MagellanStatus::class.java)
    
    fun init(rootPath: String, include: List<String>? = null, force: Boolean = false): CliResult<InitResult> {
        val args = mutableListOf("init", "--root", rootPath)
        include?.forEach { args.addAll(listOf("--include", it)) }
        if (force) args.add("--force")
        return run(Tool.MAGELLAN, args, InitResult::class.java)
    }
    
    fun find(name: String, path: String? = null): CliResult<FindResult> {
        val args = mutableListOf("find", "--name", name)
        path?.let { args.addAll(listOf("--path", it)) }
        return run(Tool.MAGELLAN, args, FindResult::class.java)
    }
}

/**
 * llmgrep-specific runner.
 */
class LlmGrepRunner(dbPath: String) : CliRunner(dbPath) {
    
    fun search(query: String, mode: String = "symbols"): CliResult<SearchResult> {
        return run(Tool.LLMGREP, listOf("search", "--query", query, "--mode", mode), SearchResult::class.java)
    }
}

/**
 * Mirage-specific runner.
 */
class MirageRunner(dbPath: String) : CliRunner(dbPath) {
    
    fun cfg(functionName: String): CliResult<CfgResult> {
        return run(Tool.MIRAGE, listOf("cfg", "--function", functionName), CfgResult::class.java)
    }
    
    fun paths(functionName: String): CliResult<PathsResult> {
        return run(Tool.MIRAGE, listOf("paths", "--function", functionName), PathsResult::class.java)
    }
    
    fun impact(symbolName: String, depth: Int = 2): CliResult<ImpactResult> {
        return run(Tool.MIRAGE, listOf("impact", "--symbol", symbolName, "--depth", depth.toString()), ImpactResult::class.java)
    }
}

// Data classes for responses

data class MagellanStatus(
    val files: Int,
    val symbols: Int,
    val references: Int,
    val calls: Int,
    val database_path: String,
    val schema_version: String
)

data class InitResult(
    val symbol_count: Int
)

data class FindResult(
    val results: List<SymbolMatch>
)

data class SymbolMatch(
    val id: String,
    val name: String,
    val kind: String,
    val path: String,
    val line: Int,
    val column: Int
)

data class SearchResult(
    val results: List<SearchMatch>
)

data class SearchMatch(
    val name: String,
    val kind: String,
    val file_path: String,
    val line: Int,
    val column: Int,
    val score: Double
)

data class CfgResult(
    val function: String,
    val blocks: List<CfgBlock>,
    val edges: List<CfgEdge>
)

data class CfgBlock(
    val id: Int,
    val line_start: Int,
    val line_end: Int,
    val is_entry: Boolean,
    val is_exit: Boolean
)

data class CfgEdge(
    val from: Int,
    val to: Int,
    val kind: String
)

data class PathsResult(
    val paths: List<ExecutionPath>
)

data class ExecutionPath(
    val id: String,
    val blocks: List<Int>,
    val length: Int
)

data class ImpactResult(
    val affected_symbols: List<SymbolMatch>,
    val impact_level: String
)
