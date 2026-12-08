package com.example.colourboard.root

import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

enum class RootProvider(val displayName: String) {
    KERNELSU_NEXT("KernelSU-Next"),
    KERNELSU("KernelSU"),
    MAGISK("Magisk"),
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
 * Opt-in root (`su`) helper supporting KernelSU-Next, KernelSU, Magisk, and APatch
 * with full non-root fallback.
 *
 * Security & Reliability:
 * - Never interpolates untrusted user text into shell commands.
 * - Uses multi-path `su` resolution + deadlock-free concurrent stdout/stderr draining.
 * - Captures screenshots by streaming PNG bytes directly from `screencap -p` stdout into
 *   an app-owned private file (eliminating Android 12–16 SELinux root-file permission failures).
 * - Resolves the exact registered Android IME ID from InputMethodManager before `ime enable/set`.
 */
object RootManager {

    private val SAFE_COMPONENT_REGEX = Regex("""^[A-Za-z0-9._/$]+$""")

    private val SU_CANDIDATE_PATHS = listOf(
        "su",
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/data/adb/ksu/bin/su",
        "/data/adb/ap/bin/su",
        "/vendor/bin/su"
    )

    @Volatile
    private var resolvedSuBinary: String? = null

    /**
     * Triggers the superuser grant prompt and identifies KernelSU-Next, KernelSU, Magisk, or APatch
     * in a single clean root shell session (no repeated prompts or pipe deadlocks).
     */
    suspend fun checkAndRequestRoot(): RootCheckResult = withContext(Dispatchers.IO) {
        val probeScript = buildString {
            appendLine("id")
            appendLine("echo '---VER---'")
            appendLine("(ksud -V 2>/dev/null || /data/adb/ksud -V 2>/dev/null || su -v 2>/dev/null || su -V 2>/dev/null || echo su)")
            appendLine("echo '---PROV---'")
            appendLine(
                "if [ -x /data/adb/ksud ] || [ -d /data/adb/ksu ]; then echo KSU; " +
                    "elif [ -x /data/adb/apd ] || [ -d /data/adb/ap ]; then echo APATCH; " +
                    "elif [ -d /data/adb/magisk ] || command -v magisk >/dev/null 2>&1; then echo MAGISK; " +
                    "else echo GENERIC; fi"
            )
        }

        val res = runSuScript(probeScript, timeoutSeconds = 15L)
        if (!res.success || !res.stdout.contains("uid=0")) {
            val detail = when {
                res.timedOut -> "Root request timed out. Grant permission in KernelSU / Magisk / APatch and retry."
                res.notFound -> "No `su` binary found on this device. You can continue cleanly in No Root mode."
                else -> "Superuser access was denied or unavailable. Grant ColourBoard in your root manager and retry."
            }
            return@withContext RootCheckResult(
                granted = false,
                provider = RootProvider.NONE,
                message = detail
            )
        }

        val sections = res.stdout.split("---VER---", "---PROV---")
        val versionText = sections.getOrNull(1)?.lines()?.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val probe = sections.getOrNull(2)?.trim()?.uppercase().orEmpty()

        val provider = when {
            versionText.contains("KernelSU-Next", ignoreCase = true) ||
                versionText.contains("next", ignoreCase = true) && (probe.contains("KSU") || versionText.contains("ksu", ignoreCase = true)) ->
                RootProvider.KERNELSU_NEXT
            probe.contains("KSU") || versionText.contains("KernelSU", ignoreCase = true) || versionText.contains("ksud", ignoreCase = true) ->
                RootProvider.KERNELSU
            probe.contains("APATCH") || versionText.contains("APatch", ignoreCase = true) ->
                RootProvider.APATCH
            probe.contains("MAGISK") || versionText.contains("MAGISK", ignoreCase = true) ->
                RootProvider.MAGISK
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
     * Captures the live screen via `screencap -p` streamed directly over stdout into an app-owned
     * cache file so Android 12–16 SELinux rules never block ML Kit from reading or deleting it.
     */
    suspend fun captureScreenForOcr(context: Context): Pair<File?, String> = withContext(Dispatchers.IO) {
        val outFile = File(context.applicationContext.cacheDir, "cb_root_screencap.png")
        runCatching { if (outFile.exists()) outFile.delete() }

        val binaryRes = runSuBinaryStdout("screencap -p", timeoutSeconds = 10L)
        val bytes = binaryRes.stdoutBytes

        // Validate PNG magic header (89 50 4E 47) and reasonable payload size
        val isValidPng = bytes.size >= 128 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()

        if (!binaryRes.success || !isValidPng) {
            // Fallback: write to /data/local/tmp and cat back if direct stdout was buffered/stripped
            val fallbackRes = runSuBinaryStdout(
                "screencap -p /data/local/tmp/cb_sc.png && cat /data/local/tmp/cb_sc.png; rm -f /data/local/tmp/cb_sc.png",
                timeoutSeconds = 10L
            )
            val fbBytes = fallbackRes.stdoutBytes
            val fbValid = fbBytes.size >= 128 &&
                fbBytes[0] == 0x89.toByte() &&
                fbBytes[1] == 0x50.toByte() &&
                fbBytes[2] == 0x4E.toByte() &&
                fbBytes[3] == 0x47.toByte()

            if (!fbValid) {
                val reason = when {
                    binaryRes.timedOut || fallbackRes.timedOut -> "Screen capture timed out — check root manager"
                    binaryRes.notFound -> "Root `su` binary unavailable"
                    else -> "Screen capture failed — verify root permission"
                }
                return@withContext null to reason
            }
            return@withContext runCatching {
                FileOutputStream(outFile).use { it.write(fbBytes) }
                outFile to "Screen captured"
            }.getOrElse { null to "Failed to save capture image" }
        }

        runCatching {
            FileOutputStream(outFile).use { it.write(bytes) }
            outFile to "Screen captured"
        }.getOrElse { null to "Failed to save capture image" }
    }

    /**
     * Root-assisted IME enable & switch helper (`ime enable` + `ime set`).
     * Queries Android's InputMethodManager first so the exact registered IME ID is always used.
     */
    suspend fun enableAndSelectColourBoardIme(context: Context): RootActionResult = withContext(Dispatchers.IO) {
        val imm = context.applicationContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val registeredId = imm?.inputMethodList
            ?.firstOrNull { it.packageName == context.packageName }
            ?.id
        val imeComponent = registeredId
            ?: "${context.packageName}/com.example.colourboard.ime.ColourBoardInputMethodService"

        if (!SAFE_COMPONENT_REGEX.matches(imeComponent)) {
            return@withContext RootActionResult(false, "Invalid IME component identifier")
        }

        val script = buildString {
            appendLine("(ime enable --user 0 $imeComponent 2>/dev/null || ime enable $imeComponent)")
            appendLine("(ime set --user 0 $imeComponent 2>/dev/null || ime set $imeComponent)")
        }
        val res = runSuScript(script, timeoutSeconds = 8L)

        val activeDefault = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull().orEmpty()
        val isNowDefault = activeDefault.contains(context.packageName, ignoreCase = true)

        if (res.success || isNowDefault) {
            RootActionResult(true, "ColourBoard enabled & activated via root")
        } else {
            val reason = if (res.notFound) {
                "Root `su` unavailable — use Android Input Settings instead"
            } else {
                "Root IME switch failed — use Android Input Settings instead"
            }
            RootActionResult(false, reason)
        }
    }

    private data class ShellExecResult(
        val success: Boolean,
        val stdout: String,
        val stderr: String,
        val notFound: Boolean = false,
        val timedOut: Boolean = false
    )

    private data class BinaryExecResult(
        val success: Boolean,
        val stdoutBytes: ByteArray,
        val stderr: String,
        val notFound: Boolean = false,
        val timedOut: Boolean = false
    )

    private fun candidateBinaries(): List<String> {
        val cached = resolvedSuBinary
        return if (cached != null) {
            listOf(cached) + SU_CANDIDATE_PATHS.filter { it != cached }
        } else {
            SU_CANDIDATE_PATHS
        }
    }

    /**
     * Runs a multi-line script via an interactive `su` session (piped through stdin) with concurrent
     * stdout/stderr readers so pipes can never block or deadlock.
     */
    private fun runSuScript(script: String, timeoutSeconds: Long): ShellExecResult {
        var sawAnyBinary = false
        var lastError = ""
        for (suPath in candidateBinaries()) {
            if (suPath.startsWith("/") && !File(suPath).exists()) continue
            var process: Process? = null
            try {
                process = ProcessBuilder(suPath).start()
                sawAnyBinary = true

                val stdoutBuf = StringBuilder()
                val stderrBuf = StringBuilder()
                val outThread = thread(start = true, isDaemon = true, name = "cb-su-out") {
                    runCatching {
                        process.inputStream.bufferedReader().use { reader ->
                            stdoutBuf.append(reader.readText())
                        }
                    }
                }
                val errThread = thread(start = true, isDaemon = true, name = "cb-su-err") {
                    runCatching {
                        process.errorStream.bufferedReader().use { reader ->
                            stderrBuf.append(reader.readText())
                        }
                    }
                }

                runCatching {
                    process.outputStream.bufferedWriter().use { writer ->
                        writer.write(script)
                        if (!script.endsWith("\n")) writer.newLine()
                        writer.write("exit\n")
                        writer.flush()
                    }
                }

                val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    return ShellExecResult(success = false, stdout = "", stderr = "timeout", timedOut = true)
                }
                outThread.join(500L)
                errThread.join(500L)

                val exitCode = process.exitValue()
                if (exitCode == 0) {
                    resolvedSuBinary = suPath
                    return ShellExecResult(
                        success = true,
                        stdout = stdoutBuf.toString(),
                        stderr = stderrBuf.toString()
                    )
                } else {
                    lastError = stderrBuf.toString().ifBlank { stdoutBuf.toString() }
                    // If su ran and explicitly denied permission, don't spam multiple prompts
                    return ShellExecResult(
                        success = false,
                        stdout = stdoutBuf.toString(),
                        stderr = lastError
                    )
                }
            } catch (e: java.io.IOException) {
                lastError = e.message.orEmpty()
                continue
            } catch (t: Throwable) {
                lastError = t.message.orEmpty()
                return ShellExecResult(success = false, stdout = "", stderr = lastError)
            } finally {
                runCatching { process?.destroy() }
            }
        }
        return ShellExecResult(
            success = false,
            stdout = "",
            stderr = lastError,
            notFound = !sawAnyBinary
        )
    }

    /**
     * Runs a root command whose stdout is raw binary bytes (such as `screencap -p`).
     */
    private fun runSuBinaryStdout(command: String, timeoutSeconds: Long): BinaryExecResult {
        var sawAnyBinary = false
        var lastError = ""
        for (suPath in candidateBinaries()) {
            if (suPath.startsWith("/") && !File(suPath).exists()) continue
            var process: Process? = null
            try {
                process = ProcessBuilder(suPath, "-c", command).start()
                sawAnyBinary = true

                val outStream = ByteArrayOutputStream(256 * 1024)
                val stderrBuf = StringBuilder()

                val outThread = thread(start = true, isDaemon = true, name = "cb-su-bin-out") {
                    runCatching {
                        process.inputStream.use { input ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                outStream.write(buf, 0, read)
                            }
                        }
                    }
                }
                val errThread = thread(start = true, isDaemon = true, name = "cb-su-bin-err") {
                    runCatching {
                        process.errorStream.bufferedReader().use { reader ->
                            stderrBuf.append(reader.readText())
                        }
                    }
                }

                val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    return BinaryExecResult(
                        success = false,
                        stdoutBytes = ByteArray(0),
                        stderr = "timeout",
                        timedOut = true
                    )
                }
                outThread.join(1000L)
                errThread.join(500L)

                val exitCode = process.exitValue()
                if (exitCode == 0) {
                    resolvedSuBinary = suPath
                }
                return BinaryExecResult(
                    success = exitCode == 0,
                    stdoutBytes = outStream.toByteArray(),
                    stderr = stderrBuf.toString()
                )
            } catch (e: java.io.IOException) {
                lastError = e.message.orEmpty()
                continue
            } catch (t: Throwable) {
                return BinaryExecResult(
                    success = false,
                    stdoutBytes = ByteArray(0),
                    stderr = t.message.orEmpty()
                )
            } finally {
                runCatching { process?.destroy() }
            }
        }
        return BinaryExecResult(
            success = false,
            stdoutBytes = ByteArray(0),
            stderr = lastError,
            notFound = !sawAnyBinary
        )
    }
}
