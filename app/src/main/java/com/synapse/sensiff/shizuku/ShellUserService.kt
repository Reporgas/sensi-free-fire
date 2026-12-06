package com.synapse.sensiff.shizuku

import android.util.Log
import com.synapse.sensiff.IShellUserService
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

/**
 * Executed inside the Shizuku privileged shell process (UID 2000 / ADB) without Root.
 * Only executes allowlisted system settings commands.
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
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                reader.readText()
            }
            process.waitFor()
            output.trim()
        } catch (e: Exception) {
            Log.e("ShellUserService", "Command failed: $trimmed", e)
            "ERROR: ${e.message}"
        }
    }

    override fun destroy() {
        exitProcess(0)
    }

    private fun isCommandAllowed(cmd: String): Boolean {
        val safePrefixes = listOf(
            "wm density",
            "settings get system ",
            "settings put system ",
            "settings delete system ",
            "settings get global ",
            "settings put global ",
            "settings delete global ",
            "settings get secure ",
            "settings put secure ",
            "settings delete secure ",
            "cmd game mode "
        )
        if (cmd.contains(";") || cmd.contains("&&") || cmd.contains("||") || cmd.contains("|") || cmd.contains("`")) {
            return false
        }
        return safePrefixes.any { cmd.startsWith(it) }
    }
}
