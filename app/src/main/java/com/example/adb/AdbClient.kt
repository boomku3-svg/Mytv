package com.example.adb

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger

data class AdbShellResult(
    val command: String,
    val output: String,
    val success: Boolean,
    val errorMessage: String? = null,
    val exitCode: Int = if (success) 0 else -1,
    val stdout: String = output,
    val stderr: String = ""
) {
    fun formatRawDiagnostics(): String = buildString {
        append("exit=$exitCode")
        if (stdout.isNotBlank()) append(" | stdout=${stdout.trim()}")
        if (stderr.isNotBlank()) append(" | stderr=${stderr.trim()}")
        if (stdout.isBlank() && stderr.isBlank()) {
            append(" | raw=${output.ifBlank { errorMessage ?: "<empty>" }}")
        }
    }
}

sealed class AdbConnectResult {
    data class Connected(val banner: String, val host: String, val port: Int) : AdbConnectResult()
    data class AwaitingTvApproval(val message: String) : AdbConnectResult()
    data class DebuggingOff(val reason: String) : AdbConnectResult()
    data class Failed(val reason: String) : AdbConnectResult()
}

/**
 * Pure Kotlin Android-native ADB over TCP protocol client.
 * Supports CNXN, RSA AUTH (SIGNATURE + RSAPUBLICKEY), shell commands, and SYNC file push with progress.
 */
class AdbClient(private val crypto: AdbCrypto) {

    companion object {
        private const val A_CNXN = 0x4e584e43 // "CNXN"
        private const val A_AUTH = 0x48545541 // "AUTH"
        private const val A_OPEN = 0x4e45504f // "OPEN"
        private const val A_OKAY = 0x59414b4f // "OKAY"
        private const val A_CLSE = 0x45534c43 // "CLSE"
        private const val A_WRTE = 0x45545257 // "WRTE"

        private const val ADB_VERSION = 0x01000000
        private const val MAX_PAYLOAD = 256 * 1024

        private const val AUTH_TOKEN = 1
        private const val AUTH_SIGNATURE = 2
        private const val AUTH_RSAPUBLICKEY = 3
    }

    private data class AdbMessage(
        val command: Int,
        val arg0: Int,
        val arg1: Int,
        val data: ByteArray
    )

    private val ioMutex = Mutex()
    private val nextLocalId = AtomicInteger(1)

    @Volatile
    private var socket: Socket? = null
    private var input: BufferedInputStream? = null
    private var output: OutputStream? = null

    @Volatile
    var connectedHost: String? = null
        private set

    @Volatile
    var connectedPort: Int = 5555
        private set

    @Volatile
    var deviceBanner: String = ""
        private set

    @Volatile
    var onTransportLost: ((String) -> Unit)? = null

    val isConnected: Boolean
        get() = socket?.let {
            it.isConnected && !it.isClosed && !it.isInputShutdown && !it.isOutputShutdown
        } == true

    suspend fun connect(
        host: String,
        port: Int = 5555,
        timeoutMs: Int = 8000,
        authWaitTimeoutMs: Int = 35000,
        onAwaitingAuthorization: () -> Unit = {}
    ): AdbConnectResult = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            closeInternal()
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(host.trim(), port), timeoutMs)
                sock.soTimeout = authWaitTimeoutMs
                sock.tcpNoDelay = true

                socket = sock
                input = BufferedInputStream(sock.getInputStream(), 65536)
                output = sock.getOutputStream()

                val connectBanner = "host::features=shell_v2,cmd,stat_v2\u0000".toByteArray(Charsets.UTF_8)
                writeMessage(A_CNXN, ADB_VERSION, MAX_PAYLOAD, connectBanner)

                var sentSignature = false
                var sentPublicKey = false

                while (true) {
                    val response = readMessage()
                    when (response.command) {
                        A_CNXN -> {
                            sock.soTimeout = 18000
                            connectedHost = host.trim()
                            connectedPort = port
                            deviceBanner = String(response.data, Charsets.UTF_8).trim('\u0000')
                            return@withLock AdbConnectResult.Connected(deviceBanner, host.trim(), port)
                        }
                        A_AUTH -> {
                            if (response.arg0 == AUTH_TOKEN) {
                                if (!sentSignature) {
                                    sentSignature = true
                                    val signature = crypto.signToken(response.data)
                                    writeMessage(A_AUTH, AUTH_SIGNATURE, 0, signature)
                                } else if (!sentPublicKey) {
                                    sentPublicKey = true
                                    onAwaitingAuthorization()
                                    writeMessage(A_AUTH, AUTH_RSAPUBLICKEY, 0, crypto.publicKeyPayload)
                                } else {
                                    closeInternal()
                                    return@withLock AdbConnectResult.Failed(
                                        "TV rejected RSA authentication. Re-enable USB/Network Debugging and retry."
                                    )
                                }
                            }
                        }
                        else -> {
                            closeInternal()
                            return@withLock AdbConnectResult.Failed(
                                "Unexpected ADB response (0x${response.command.toString(16)}). Verify port $port is open."
                            )
                        }
                    }
                }
                @Suppress("UNREACHABLE_CODE")
                AdbConnectResult.Failed("Connection aborted")
            } catch (e: java.net.SocketTimeoutException) {
                closeInternal()
                AdbConnectResult.AwaitingTvApproval(
                    "Timed out waiting for TV response. Check your TV screen for the \"Allow USB debugging?\" prompt, select \"Always allow\", and tap Connect again."
                )
            } catch (e: java.net.ConnectException) {
                closeInternal(notifyLost = false)
                AdbConnectResult.DebuggingOff(
                    "ADB debugging appears to be OFF on $host:$port (${e.message ?: "connection refused"}). Enable USB / Network debugging on the TV."
                )
            } catch (e: IOException) {
                closeInternal(notifyLost = false)
                val msg = e.message ?: "connection refused"
                if (msg.contains("ECONNREFUSED", ignoreCase = true) || msg.contains("refused", ignoreCase = true)) {
                    AdbConnectResult.DebuggingOff(
                        "ADB debugging appears to be OFF on $host:$port ($msg). Enable USB / Network debugging on the TV."
                    )
                } else {
                    AdbConnectResult.Failed(
                        "Could not reach $host:$port ($msg). Confirm USB/Network Debugging is ON and both devices share the same Wi-Fi."
                    )
                }
            } catch (e: Exception) {
                closeInternal(notifyLost = false)
                AdbConnectResult.Failed("ADB handshake error: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    suspend fun shell(command: String, timeoutMs: Int = 20_000): AdbShellResult = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            if (!isConnected) {
                return@withLock AdbShellResult(command, "", false, "Not connected to a TV", exitCode = -1)
            }
            val sock = socket ?: return@withLock AdbShellResult(command, "", false, "ADB socket closed", exitCode = -1)
            val prevTimeout = runCatching { sock.soTimeout }.getOrDefault(18_000)
            val localId = nextLocalId.getAndIncrement()
            var remoteId = 0
            val outBuffer = ByteArrayOutputStream()
            try {
                runCatching { sock.soTimeout = timeoutMs }
                val destination = "shell:$command\u0000".toByteArray(Charsets.UTF_8)
                writeMessage(A_OPEN, localId, 0, destination)

                var opened = false
                var openRejected = false
                while (true) {
                    val msg = readMessage()
                    when (msg.command) {
                        A_OKAY -> {
                            if (msg.arg1 == localId) {
                                remoteId = msg.arg0
                                opened = true
                            }
                        }
                        A_WRTE -> {
                            if (msg.arg1 == localId) {
                                if (remoteId == 0) remoteId = msg.arg0
                                opened = true
                                outBuffer.write(msg.data)
                                writeMessage(A_OKAY, localId, remoteId, ByteArray(0))
                            } else if (msg.arg1 > 0 && msg.arg0 > 0) {
                                // Drain/close stale leftover stream packet from an earlier transfer
                                runCatching { writeMessage(A_CLSE, msg.arg1, msg.arg0, ByteArray(0)) }
                            }
                        }
                        A_CLSE -> {
                            // CRITICAL: Only close THIS shell stream when arg1 matches our localId!
                            // Stale A_CLSE packets from previous SYNC transfers have a different arg1 and MUST be ignored.
                            if (msg.arg1 == localId) {
                                if (remoteId != 0) {
                                    runCatching { writeMessage(A_CLSE, localId, remoteId, ByteArray(0)) }
                                }
                                if (!opened && outBuffer.size() == 0) {
                                    openRejected = true
                                }
                                break
                            }
                        }
                    }
                }
                val text = outBuffer.toString("UTF-8").trim()
                if (openRejected) {
                    AdbShellResult(
                        command = command,
                        output = text,
                        success = false,
                        errorMessage = "ADB TV rejected shell stream open",
                        exitCode = -1,
                        stdout = text,
                        stderr = ""
                    )
                } else {
                    AdbShellResult(
                        command = command,
                        output = text,
                        success = true,
                        exitCode = 0,
                        stdout = text,
                        stderr = ""
                    )
                }
            } catch (e: Exception) {
                closeInternal(notifyLost = true, reason = e.message ?: "ADB shell transport closed")
                val text = outBuffer.toString("UTF-8").trim()
                AdbShellResult(
                    command = command,
                    output = text,
                    success = false,
                    errorMessage = e.message ?: "ADB shell transport failed",
                    exitCode = -1,
                    stdout = text,
                    stderr = e.message ?: ""
                )
            } finally {
                if (isConnected) {
                    runCatching { sock.soTimeout = prevTimeout }
                }
            }
        }
    }

    /**
     * Executes an ADB shell command while capturing separate stdout, stderr, and the exact
     * remote shell exit code ($?). Never fakes success or defaults missing exit markers to 0.
     */
    suspend fun shellWithExitCode(command: String, timeoutMs: Int = 20_000): AdbShellResult {
        val stderrMarker = "__MYTV_STDERR_7F__"
        val ecMarker = "__MYTV_EC_7F:"
        val wrapped =
            "_ef=\"/data/local/tmp/.mytv_e_\$\$\"; " +
                "if : > \"\$_ef\" 2>/dev/null; then " +
                "($command) 2>\"\$_ef\"; _ec=\$?; " +
                "printf '\\n${stderrMarker}\\n'; cat \"\$_ef\" 2>/dev/null; rm -f \"\$_ef\" 2>/dev/null; " +
                "else ($command) 2>&1; _ec=\$?; printf '\\n${stderrMarker}\\n'; fi; " +
                "printf '\\n${ecMarker}%d__' \"\$_ec\""
        val raw = shell(wrapped, timeoutMs = timeoutMs)
        if (!raw.success) {
            return raw.copy(command = command, exitCode = -1)
        }
        val ecRegex = Regex("${Regex.escape(ecMarker)}(-?\\d+)__\\s*$")
        val ecMatch = ecRegex.find(raw.output)
        if (ecMatch == null) {
            // Stream closed without printing our exit marker — NEVER default to exit code 0!
            val partial = raw.output.trim()
            return AdbShellResult(
                command = command,
                output = partial,
                success = false,
                errorMessage = "ADB shell stream ended without exit code${if (partial.isNotBlank()) " (raw: ${partial.take(180)})" else " (empty output)"}",
                exitCode = -1,
                stdout = partial,
                stderr = ""
            )
        }
        val exitCode = ecMatch.groupValues[1].toIntOrNull() ?: -1
        val bodyWithoutEc = raw.output.removeRange(ecMatch.range)
        val markerIdx = bodyWithoutEc.lastIndexOf(stderrMarker)
        val stdoutText: String
        val stderrText: String
        if (markerIdx >= 0) {
            stdoutText = bodyWithoutEc.substring(0, markerIdx).trim()
            stderrText = bodyWithoutEc.substring(markerIdx + stderrMarker.length).trim()
        } else {
            stdoutText = bodyWithoutEc.trim()
            stderrText = ""
        }
        val combined = listOf(stdoutText, stderrText).filter { it.isNotBlank() }.joinToString("\n")
        return AdbShellResult(
            command = command,
            output = combined,
            success = exitCode == 0,
            errorMessage = if (exitCode == 0) {
                null
            } else {
                "Exit code $exitCode${if (combined.isNotBlank()) ": ${combined.take(220)}" else ""}"
            },
            exitCode = exitCode,
            stdout = stdoutText,
            stderr = stderrText
        )
    }

    /**
     * Checks whether [packageName] is currently installed on the TV without throwing.
     */
    suspend fun isPackageInstalled(packageName: String): Boolean {
        val cleanPkg = packageName.trim()
        if (cleanPkg.isBlank() || !isConnected) return false
        val res = shellWithExitCode("pm list packages $cleanPkg", timeoutMs = 8_000)
        return res.output.lineSequence().any {
            it.trim().removePrefix("package:").substringBefore("=").trim().equals(cleanPkg, ignoreCase = true)
        }
    }

    /**
     * Resilient shell executor that handles known non-debuggable `run-as` restrictions and
     * optional package cleanup (`pm uninstall --user 0`) gracefully without breaking the pipeline.
     */
    suspend fun runResilientCleanCommand(
        command: String,
        requiredPackage: String? = null,
        fallbackCommand: String? = null,
        nonCritical: Boolean = false,
        timeoutMs: Int = 20_000
    ): AdbShellResult {
        if (!requiredPackage.isNullOrBlank()) {
            val installed = isPackageInstalled(requiredPackage)
            if (!installed) {
                return AdbShellResult(
                    command = command,
                    output = "Skipped cleanly — $requiredPackage is not installed on this TV.",
                    success = true,
                    exitCode = 0,
                    stdout = "Skipped ($requiredPackage not installed)"
                )
            }
        }

        val primary = shellWithExitCode(command, timeoutMs = timeoutMs)
        if (primary.success) return primary

        val combined = (primary.output + " " + primary.stderr).lowercase()
        val isRunAsRestricted = command.trimStart().startsWith("run-as ") && (
            "not debuggable" in combined ||
                "unknown package" in combined ||
                "permission denied" in combined ||
                primary.exitCode != 0
            )

        if (isRunAsRestricted && !fallbackCommand.isNullOrBlank()) {
            val fallback = shellWithExitCode(fallbackCommand, timeoutMs = timeoutMs)
            return if (fallback.success || nonCritical) {
                fallback.copy(
                    command = command,
                    success = true,
                    exitCode = 0,
                    stdout = fallback.stdout.ifBlank { "Fallback applied cleanly (release build run-as restricted)" }
                )
            } else {
                fallback
            }
        }

        if (nonCritical) {
            return primary.copy(
                success = true,
                exitCode = 0,
                stdout = primary.stdout.ifBlank { "Non-critical cleanup skipped (${primary.output.take(120).ifBlank { "exit=${primary.exitCode}" }})" }
            )
        }
        return primary
    }

    suspend fun pushBytes(
        bytes: ByteArray,
        remotePath: String,
        onProgress: (Float) -> Unit = {}
    ): Result<Unit> = pushStream(
        inputStream = ByteArrayInputStream(bytes),
        totalBytes = bytes.size.toLong(),
        remotePath = remotePath,
        onProgress = onProgress
    )

    /**
     * Pushes a binary stream to the Android TV using ADB SYNC protocol (SEND / DATA / DONE).
     */
    suspend fun pushStream(
        inputStream: InputStream,
        totalBytes: Long,
        remotePath: String,
        onProgress: (Float) -> Unit = {}
    ): Result<Unit> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            if (!isConnected) {
                return@withLock Result.failure(IOException("Not connected to TV"))
            }
            val sock = socket ?: return@withLock Result.failure(IOException("ADB socket closed"))
            val prevTimeout = runCatching { sock.soTimeout }.getOrDefault(18_000)
            val localId = nextLocalId.getAndIncrement()
            try {
                runCatching { sock.soTimeout = 60_000 }
                writeMessage(A_OPEN, localId, 0, "sync:\u0000".toByteArray(Charsets.UTF_8))

                var remoteId = 0
                while (remoteId == 0) {
                    val msg = readMessage()
                    if (msg.command == A_OKAY && msg.arg1 == localId) {
                        remoteId = msg.arg0
                    } else if (msg.command == A_CLSE && msg.arg1 == localId) {
                        return@withLock Result.failure(IOException("TV closed sync stream immediately"))
                    }
                }

                // 1. Send SEND header: "SEND" + le32(len) + "<remotePath>,0644"
                val remoteSpec = "$remotePath,420".toByteArray(Charsets.UTF_8) // 0644 decimal = 420
                val sendPacket = ByteBuffer.allocate(8 + remoteSpec.size)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .put("SEND".toByteArray(Charsets.US_ASCII))
                    .putInt(remoteSpec.size)
                    .put(remoteSpec)
                    .array()
                writeSyncChunk(localId, remoteId, sendPacket)

                // 2. Stream file content in 32KB DATA chunks
                val chunkBuf = ByteArray(32 * 1024)
                var sentTotal = 0L
                while (true) {
                    val readCount = inputStream.read(chunkBuf)
                    if (readCount <= 0) break
                    val dataPacket = ByteBuffer.allocate(8 + readCount)
                        .order(ByteOrder.LITTLE_ENDIAN)
                        .put("DATA".toByteArray(Charsets.US_ASCII))
                        .putInt(readCount)
                        .put(chunkBuf, 0, readCount)
                        .array()
                    writeSyncChunk(localId, remoteId, dataPacket)
                    sentTotal += readCount
                    if (totalBytes > 0) {
                        onProgress((sentTotal.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                    }
                }

                // 3. Send DONE + epoch seconds
                val donePacket = ByteBuffer.allocate(8)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .put("DONE".toByteArray(Charsets.US_ASCII))
                    .putInt((System.currentTimeMillis() / 1000L).toInt())
                    .array()
                writeSyncChunk(localId, remoteId, donePacket)

                // 4. Read SYNC OKAY / FAIL response
                var syncResponse = ""
                var alreadyClosedByRemote = false
                while (true) {
                    val msg = readMessage()
                    if (msg.command == A_WRTE && msg.arg1 == localId) {
                        writeMessage(A_OKAY, localId, remoteId, ByteArray(0))
                        syncResponse = String(msg.data, Charsets.UTF_8)
                        break
                    } else if (msg.command == A_CLSE && msg.arg1 == localId) {
                        alreadyClosedByRemote = true
                        break
                    }
                }

                // 5. Send QUIT and drain remote A_CLSE cleanly so zero stale packets leak into the next shell command!
                closeAndDrainSyncStream(sock, localId, remoteId, alreadyClosedByRemote)

                if (syncResponse.startsWith("FAIL")) {
                    Result.failure(IOException("TV rejected file push: $syncResponse"))
                } else {
                    onProgress(1f)
                    Result.success(Unit)
                }
            } catch (e: Exception) {
                closeInternal(notifyLost = true, reason = e.message ?: "ADB sync push failed")
                Result.failure(e)
            } finally {
                if (isConnected) {
                    runCatching { sock.soTimeout = prevTimeout }
                }
            }
        }
    }

    /**
     * Pulls a file from the Android TV (e.g. TV screenshot or log) via ADB SYNC RECV protocol.
     */
    suspend fun pullBytes(remotePath: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            if (!isConnected) return@withLock Result.failure(IOException("Not connected to TV"))
            val localId = nextLocalId.getAndIncrement()
            try {
                writeMessage(A_OPEN, localId, 0, "sync:\u0000".toByteArray(Charsets.UTF_8))
                var remoteId = 0
                while (remoteId == 0) {
                    val msg = readMessage()
                    if (msg.command == A_OKAY && msg.arg1 == localId) remoteId = msg.arg0
                    else if (msg.command == A_CLSE && msg.arg1 == localId) {
                        return@withLock Result.failure(IOException("TV closed sync stream"))
                    }
                }

                val pathBytes = remotePath.toByteArray(Charsets.UTF_8)
                val recvPacket = ByteBuffer.allocate(8 + pathBytes.size)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .put("RECV".toByteArray(Charsets.US_ASCII))
                    .putInt(pathBytes.size)
                    .put(pathBytes)
                    .array()
                writeSyncChunk(localId, remoteId, recvPacket)

                val rawSyncStream = ByteArrayOutputStream()
                var alreadyClosedByRemote = false
                while (true) {
                    val msg = readMessage()
                    if (msg.command == A_WRTE && msg.arg1 == localId) {
                        writeMessage(A_OKAY, localId, remoteId, ByteArray(0))
                        rawSyncStream.write(msg.data)
                        val bytes = rawSyncStream.toByteArray()
                        if (bytes.size >= 8 && String(bytes, bytes.size - 8, 4, Charsets.US_ASCII) == "DONE") {
                            break
                        }
                        if (bytes.size >= 8 && String(bytes, 0, 4, Charsets.US_ASCII) == "FAIL") {
                            break
                        }
                    } else if (msg.command == A_CLSE && msg.arg1 == localId) {
                        alreadyClosedByRemote = true
                        break
                    }
                }

                val sock = socket
                if (sock != null) {
                    closeAndDrainSyncStream(sock, localId, remoteId, alreadyClosedByRemote)
                }

                val all = rawSyncStream.toByteArray()
                val fileOut = ByteArrayOutputStream()
                var pos = 0
                while (pos + 8 <= all.size) {
                    val tag = String(all, pos, 4, Charsets.US_ASCII)
                    val len = ByteBuffer.wrap(all, pos + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                    pos += 8
                    when (tag) {
                        "DATA" -> {
                            val safeLen = len.coerceAtMost(all.size - pos).coerceAtLeast(0)
                            fileOut.write(all, pos, safeLen)
                            pos += safeLen
                        }
                        "DONE" -> break
                        "FAIL" -> {
                            val msg = if (pos + len <= all.size) String(all, pos, len, Charsets.UTF_8) else "Pull failed"
                            return@withLock Result.failure(IOException(msg))
                        }
                        else -> break
                    }
                }
                Result.success(fileOut.toByteArray())
            } catch (e: Exception) {
                closeInternal(notifyLost = true, reason = e.message ?: "ADB sync pull failed")
                Result.failure(e)
            }
        }
    }

    /**
     * Completes the ADB SYNC QUIT + CLSE handshake and drains the TV's closing A_OKAY / A_CLSE
     * replies for [localId] so no leftover packets pollute the next shell command.
     */
    private fun closeAndDrainSyncStream(
        sock: Socket,
        localId: Int,
        remoteId: Int,
        alreadyClosedByRemote: Boolean
    ) {
        val prevTimeout = runCatching { sock.soTimeout }.getOrDefault(18_000)
        runCatching {
            val quitPacket = ByteBuffer.allocate(8)
                .order(ByteOrder.LITTLE_ENDIAN)
                .put("QUIT".toByteArray(Charsets.US_ASCII))
                .putInt(0)
                .array()
            if (!alreadyClosedByRemote) {
                writeMessage(A_WRTE, localId, remoteId, quitPacket)
            }
            writeMessage(A_CLSE, localId, remoteId, ByteArray(0))

            if (!alreadyClosedByRemote) {
                sock.soTimeout = 1_200
                repeat(4) {
                    val reply = readMessage()
                    if (reply.command == A_CLSE && reply.arg1 == localId) {
                        return@runCatching
                    }
                }
            }
        }
        runCatching { sock.soTimeout = prevTimeout }
    }

    private fun writeSyncChunk(localId: Int, remoteId: Int, data: ByteArray) {
        writeMessage(A_WRTE, localId, remoteId, data)
        while (true) {
            val reply = readMessage()
            if (reply.command == A_OKAY && reply.arg1 == localId) {
                return
            } else if (reply.command == A_CLSE && reply.arg1 == localId) {
                throw IOException("Sync stream closed by TV during transfer")
            }
        }
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            closeInternal(notifyLost = false)
        }
    }

    private fun closeInternal(notifyLost: Boolean = false, reason: String = "ADB connection closed") {
        val wasConnected = socket != null || connectedHost != null
        runCatching { input?.close() }
        runCatching { output?.close() }
        runCatching { socket?.close() }
        input = null
        output = null
        socket = null
        connectedHost = null
        deviceBanner = ""
        if (notifyLost && wasConnected) {
            onTransportLost?.invoke(reason)
        }
    }

    private fun writeMessage(command: Int, arg0: Int, arg1: Int, data: ByteArray) {
        val out = output ?: throw IOException("ADB output stream not available")
        val checksum = computeChecksum(data)
        val header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(command)
            .putInt(arg0)
            .putInt(arg1)
            .putInt(data.size)
            .putInt(checksum)
            .putInt(command xor -1)
            .array()
        out.write(header)
        if (data.isNotEmpty()) {
            out.write(data)
        }
        out.flush()
    }

    private fun readMessage(): AdbMessage {
        val inp = input ?: throw IOException("ADB input stream not available")
        val headerBytes = readFully(inp, 24)
        val bb = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN)
        val command = bb.int
        val arg0 = bb.int
        val arg1 = bb.int
        val dataLen = bb.int
        bb.int // checksum
        bb.int // magic

        val data = if (dataLen > 0) readFully(inp, dataLen) else ByteArray(0)
        return AdbMessage(command, arg0, arg1, data)
    }

    private fun readFully(inp: InputStream, length: Int): ByteArray {
        val buf = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = inp.read(buf, offset, length - offset)
            if (read == -1) throw EOFException("ADB connection closed by remote TV")
            offset += read
        }
        return buf
    }

    private fun computeChecksum(data: ByteArray): Int {
        var sum = 0
        for (b in data) {
            sum += (b.toInt() and 0xFF)
        }
        return sum
    }
}
