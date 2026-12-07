package com.example.colourboard.root

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

enum class RootProvider(val displayName: String) {
    MAGISK("Magisk"),
    KERNELSU("KernelSU"),
    APATCH("APatch"),
    GENERIC_SU("Root (su)"),
    NONE("None")
}

data class RootCheckResult(
    val granted: Boolean,
    val provider: RootProvider,
    val versionInfo: String = "",
    val message: String
)

data class RootActionResult(
    val success: Boolean,
    val message: String
)

/**
 * Opt-in root (`su`) helper supporting Magisk, KernelSU, and APatch with full non-root fallback.
 *
 * Security & Reliability:
 * - Never interpolates untrusted user text into shell commands.
 * - All processes execute on Dispatchers.IO with strict timeouts and safe exception handling,
 *   ensuring non-rooted devices never crash or hang.
 */
object RootManager {

    private val SAFE_COMPONENT_REGEX = Regex("""^[A-Za-z0-9._/$]+$""")

    /**
     * Triggers the superuser grant prompt (`su -c id`) and identifies Magisk, KernelSU, or APatch.
     */
    suspend fun checkAndRequestRoot(): RootCheckResult = withContext(Dispatchers.IO) {
        val idResult = runSuCommand("id", timeoutSeconds = 12L)
        if (!idResult.success || !idResult.stdout.contains("uid=0")) {
            val detail = when {
                idResult.timedOut -> "Root request timed out. Grant permission in Magisk / KernelSU / APatch and retry."
                idResult.notFound -> "No `su` binary found on this device. You can continue cleanly in No Root mode."
                else -> "Superuser access was denied or unavailable. Retry or continue without root."
            }
            return@withContext RootCheckResult(
                granted = false,
                provider = RootProvider.NONE,
                message = detail
            )
        }

        val versionRes = runSuCommand("su -v 2>/dev/null || su -V 2>/dev/null || echo su", timeoutSeconds = 4L)
        val versionText = versionRes.stdout.trim()
        val probeRes = runSuCommand(
            "if [ -d /data/adb/ksu ] || [ -x /data/adb/ksud ]; then echo KSU; " +
                "elif [ -d /data/adb/ap ] || [ -x /data/adb/apd ]; then echo APATCH; " +
                "elif [ -d /data/adb/magisk ] || command -v magisk >/dev/null 2>&1; then echo MAGISK; " +
                "else echo GENERIC; fi",
            timeoutSeconds = 4L
        )
        val probe = probeRes.stdout.trim().uppercase()
        val provider = when {
            probe.contains("KSU") || versionText.contains("KernelSU", ignoreCase = true) -> RootProvider.KERNELSU
            probe.contains("APATCH") || versionText.contains("APatch", ignoreCase = true) -> RootProvider.APATCH
            probe.contains("MAGISK") || versionText.contains("MAGISK", ignoreCase = true) -> RootProvider.MAGISK
            else -> RootProvider.GENERIC_SU
        }

        val badge = if (versionText.isNotBlank() && versionText != "su") {
            "${provider.displayName} ($versionText)"
        } else {
            provider.displayName
        }

        RootCheckResult(
            granted = true,
            provider = provider,
            versionInfo = versionText,
            message = "Root access granted via $badge"
        )
    }

    /**
     * Captures the live screen via `su -c screencap -p <private_cache_file>` for on-device OCR.
     * Uses only an app-private fixed cache filename with zero user-supplied shell parameters.
     */
    suspend fun captureScreenForOcr(context: Context): Pair<File?, String> = withContext(Dispatchers.IO) {
        val outFile = File(context.applicationContext.cacheDir, "cb_root_screencap.png")
        runCatching { if (outFile.exists()) outFile.delete() }

        val safePath = outFile.absolutePath
        if (safePath.contains('\'') || safePath.contains('"') || safePath.contains(';') || safePath.contains('`')) {
            return@withContext null to "Unsafe cache path"
        }

        val cmd = "screencap -p '$safePath' && chmod 644 '$safePath'"
        val res = runSuCommand(cmd, timeoutSeconds = 8L)
        if (!res.success || !outFile.exists() || outFile.length() < 128L) {
            runCatching { if (outFile.exists()) outFile.delete() }
            return@withContext null to "Screen capture failed — verify root permission"
        }
        outFile to "Screen captured"
    }

    /**
     * Root-assisted IME enable & switch helper (`ime enable` + `ime set`).
     */
    suspend fun enableAndSelectColourBoardIme(context: Context): RootActionResult = withContext(Dispatchers.IO) {
        val imeComponent = "${context.packageName}/com.example.colourboard.ime.ColourBoardInputMethodService"
        if (!SAFE_COMPONENT_REGEX.matches(imeComponent)) {
            return@withContext RootActionResult(false, "Invalid IME component identifier")
        }

        val res = runSuCommand("ime enable $imeComponent && ime set $imeComponent", timeoutSeconds = 8L)
        if (res.success) {
            RootActionResult(true, "ColourBoard enabled & activated via root")
        } else {
            RootActionResult(false, "Root IME switch failed — use Android Input Settings instead")
        }
    }

    private data class ShellExecResult(
        val success: Boolean,
        val stdout: String,
        val stderr: String,
        val notFound: Boolean = false,
        val timedOut: Boolean = false
    )

    private fun runSuCommand(command: String, timeoutSeconds: Long): ShellExecResult {
        var process: Process? = null
        return try {
            process = ProcessBuilder("su", "-c", command).start()
            val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return ShellExecResult(success = false, stdout = "", stderr = "timeout", timedOut = true)
            }
            val stdout = process.inputStream.bufferedReader().use { it.readText() }
            val stderr = process.errorStream.bufferedReader().use { it.readText() }
            ShellExecResult(
                success = process.exitValue() == 0,
                stdout = stdout,
                stderr = stderr
            )
        } catch (e: java.io.IOException) {
            ShellExecResult(
                success = false,
                stdout = "",
                stderr = e.message.orEmpty(),
                notFound = true
            )
        } catch (e: Throwable) {
            ShellExecResult(
                success = false,
                stdout = "",
                stderr = e.message.orEmpty()
            )
        } finally {
            runCatching { process?.destroy() }
        }
    }
}
