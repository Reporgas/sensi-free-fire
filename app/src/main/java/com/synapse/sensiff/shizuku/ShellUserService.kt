package com.synapse.sensiff.shizuku

import android.util.Log
import com.synapse.sensiff.IShellUserService
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Executed inside the Shizuku privileged shell process (UID 2000 / ADB) without Root.
 * Enforces strict regex allowlisting and process timeouts so arbitrary shell commands are impossible.
 */
class ShellUserService : IShellUserService.Stub() {

    override fun runCommand(command: String): String {
        val trimmed = command.trim()
        if (!isCommandAllowed(trimmed)) {
            return "ERROR: Command blocked by SynapseSensiFF safety policy"
        }
        return try {
            val process = ProcessBuilder("sh", "-c", trimmed)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return "ERROR: Shell command timed out"
            }
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                reader.readText().trim()
            }
        } catch (e: Exception) {
            Log.e("ShellUserService", "Command failed: $trimmed", e)
            "ERROR: ${e.message}"
        }
    }

    override fun destroy() {
        exitProcess(0)
    }

    companion object {
        private const val COMMAND_TIMEOUT_SECONDS = 5L

        private val ALLOWED_PATTERNS = listOf(
            Regex("^wm size$"),
            Regex("^wm density$"),
            Regex("^wm density reset$"),
            Regex("^wm density \\d{3}$"),
            Regex("^settings (get|delete) (system|global|secure) [a-zA-Z0-9_]+$"),
            Regex("^settings put (system|global|secure) [a-zA-Z0-9_]+ -?[a-zA-Z0-9._]+$"),
            Regex("^cmd game mode (performance|standard) com\\.dts\\.freefire(th|max)$")
        )

        fun isCommandAllowed(cmd: String): Boolean {
            if (cmd.isEmpty() || cmd.contains('\n') || cmd.contains('\r')) return false
            return ALLOWED_PATTERNS.any { it.matches(cmd) }
        }
    }
}
