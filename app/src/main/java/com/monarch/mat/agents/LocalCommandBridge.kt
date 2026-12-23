package com.monarch.mat.agents

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

data class BridgeExecResult(
    val exitCode: Int,
    val output: String,
    val timedOut: Boolean = false
)

/**
 * In-app local command execution bridge for Monarch AI (MAT).
 * Runs shell commands, Debian proot setup scripts, and free CLI agent prompts
 * directly inside the app's workspace and streams stdout/stderr live.
 */
object LocalCommandBridge {

    private const val DEFAULT_TIMEOUT_SECONDS = 120L

    /**
     * Streams stdout/stderr lines live from a shell command executed in [workDir].
     */
    fun stream(
        command: String,
        workDir: File,
        timeoutSeconds: Long = DEFAULT_TIMEOUT_SECONDS
    ): Flow<String> = flow {
        workDir.mkdirs()
        val process = try {
            ProcessBuilder("sh", "-c", command)
                .directory(workDir)
                .redirectErrorStream(true)
                .start()
        } catch (e: Exception) {
            emit("[bridge error] Failed to start command: ${e.message}")
            return@flow
        }

        val reader = process.inputStream.bufferedReader()
        try {
            while (true) {
                val line = reader.readLine() ?: break
                emit(line)
            }
            val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                emit("[bridge timeout] Stopped after ${timeoutSeconds}s.")
            } else {
                emit("[exit code: ${process.exitValue()}]")
            }
        } catch (e: Exception) {
            process.destroyForcibly()
            emit("[bridge error] ${e.message}")
        } finally {
            runCatching { reader.close() }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Executes a shell command in [workDir] and returns the combined output and exit code.
     */
    suspend fun execute(
        command: String,
        workDir: File,
        timeoutSeconds: Long = DEFAULT_TIMEOUT_SECONDS
    ): BridgeExecResult = withContext(Dispatchers.IO) {
        workDir.mkdirs()
        val process = try {
            ProcessBuilder("sh", "-c", command)
                .directory(workDir)
                .redirectErrorStream(true)
                .start()
        } catch (e: Exception) {
            return@withContext BridgeExecResult(-1, "Failed to start: ${e.message}")
        }

        val outputBuilder = StringBuilder()
        val reader = process.inputStream.bufferedReader()
        val lines = mutableListOf<String>()
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            lines.add(line!!)
        }
        val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            outputBuilder.append(lines.joinToString("\n"))
            if (outputBuilder.isNotEmpty()) outputBuilder.append("\n")
            outputBuilder.append("[timeout after ${timeoutSeconds}s]")
            return@withContext BridgeExecResult(-1, outputBuilder.toString(), timedOut = true)
        }
        BridgeExecResult(process.exitValue(), lines.joinToString("\n"))
    }
}
