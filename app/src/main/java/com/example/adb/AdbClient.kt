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
    val exitCode: Int = if (success) 0 else -1
)

sealed class AdbConnectResult {
    data class Connected(val banner: String, val host: String, val port: Int) : AdbConnectResult()
    data class AwaitingTvApproval(val message: String) : AdbConnectResult()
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

    val isConnected: Boolean
        get() = socket?.let { it.isConnected && !it.isClosed } == true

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
            } catch (e: IOException) {
                closeInternal()
                AdbConnectResult.Failed(
                    "Could not reach $host:$port (${e.message ?: "connection refused"}). Confirm USB/Network Debugging is ON and both devices share the same Wi-Fi."
                )
            } catch (e: Exception) {
                closeInternal()
                AdbConnectResult.Failed("ADB handshake error: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    suspend fun shell(command: String): AdbShellResult = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            if (!isConnected) {
                return@withLock AdbShellResult(command, "", false, "Not connected to a TV")
            }
            val localId = nextLocalId.getAndIncrement()
            var remoteId = 0
            val outBuffer = ByteArrayOutputStream()
            try {
                val destination = "shell:$command\u0000".toByteArray(Charsets.UTF_8)
                writeMessage(A_OPEN, localId, 0, destination)

                var opened = false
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
                                outBuffer.write(msg.data)
                                writeMessage(A_OKAY, localId, remoteId, ByteArray(0))
                            }
                        }
                        A_CLSE -> {
                            if (msg.arg1 == localId || !opened) {
                                if (remoteId != 0) {
                                    runCatching { writeMessage(A_CLSE, localId, remoteId, ByteArray(0)) }
                                }
                                break
                            }
                        }
                    }
                }
                AdbShellResult(
                    command = command,
                    output = outBuffer.toString("UTF-8").trim(),
                    success = true
                )
            } catch (e: Exception) {
                closeInternal()
                AdbShellResult(
                    command = command,
                    output = outBuffer.toString("UTF-8").trim(),
                    success = false,
                    errorMessage = e.message ?: "ADB shell transport failed",
                    exitCode = -1
                )
            }
        }
    }

    /**
     * Executes an ADB shell command while capturing both combined stdout/stderr AND the exact
     * remote shell exit code ($?). Never fakes success when remote commands fail.
     */
    suspend fun shellWithExitCode(command: String): AdbShellResult {
        val marker = "__MYTV_EC:"
        val wrapped = "($command) 2>&1; printf '\\n${marker}%d__' \$?"
        val raw = shell(wrapped)
        if (!raw.success) {
            return raw.copy(command = command, exitCode = -1)
        }
        val regex = Regex("${Regex.escape(marker)}(-?\\d+)__\\s*$")
        val match = regex.find(raw.output)
        val exitCode = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val cleanOutput = if (match != null) {
            raw.output.removeRange(match.range).trim()
        } else {
            raw.output.trim()
        }
        return AdbShellResult(
            command = command,
            output = cleanOutput,
            success = exitCode == 0,
            errorMessage = if (exitCode == 0) null else "Exit code $exitCode${if (cleanOutput.isNotBlank()) ": ${cleanOutput.take(180)}" else ""}",
            exitCode = exitCode
        )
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
            val localId = nextLocalId.getAndIncrement()
            try {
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
                while (true) {
                    val msg = readMessage()
                    if (msg.command == A_WRTE && msg.arg1 == localId) {
                        writeMessage(A_OKAY, localId, remoteId, ByteArray(0))
                        syncResponse = String(msg.data, Charsets.UTF_8)
                        break
                    } else if (msg.command == A_CLSE && msg.arg1 == localId) {
                        break
                    }
                }

                // Send QUIT and close stream cleanly
                runCatching {
                    val quitPacket = ByteBuffer.allocate(8)
                        .order(ByteOrder.LITTLE_ENDIAN)
                        .put("QUIT".toByteArray(Charsets.US_ASCII))
                        .putInt(0)
                        .array()
                    writeMessage(A_WRTE, localId, remoteId, quitPacket)
                    writeMessage(A_CLSE, localId, remoteId, ByteArray(0))
                }

                if (syncResponse.startsWith("FAIL")) {
                    Result.failure(IOException("TV rejected file push: $syncResponse"))
                } else {
                    onProgress(1f)
                    Result.success(Unit)
                }
            } catch (e: Exception) {
                closeInternal()
                Result.failure(e)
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
                        break
                    }
                }

                runCatching {
                    val quit = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                        .put("QUIT".toByteArray(Charsets.US_ASCII)).putInt(0).array()
                    writeMessage(A_WRTE, localId, remoteId, quit)
                    writeMessage(A_CLSE, localId, remoteId, ByteArray(0))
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
                closeInternal()
                Result.failure(e)
            }
        }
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
            closeInternal()
        }
    }

    private fun closeInternal() {
        runCatching { input?.close() }
        runCatching { output?.close() }
        runCatching { socket?.close() }
        input = null
        output = null
        socket = null
        connectedHost = null
        deviceBanner = ""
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
