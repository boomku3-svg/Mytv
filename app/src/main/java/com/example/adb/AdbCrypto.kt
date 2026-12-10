package com.example.adb

import android.content.Context
import android.util.Base64
import java.io.File
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher

/**
 * Generates, persists, and uses an RSA-2048 ADB keypair in context.filesDir
 * so the Android TV remembers "Always allow from this computer".
 */
class AdbCrypto(context: Context) {

    private val appContext = context.applicationContext
    private val keyDir by lazy { File(appContext.filesDir, "adb_keys").apply { mkdirs() } }
    private val privateKeyFile by lazy { File(keyDir, "adbkey.pk8") }
    private val publicKeyFile by lazy { File(keyDir, "adbkey.x509") }
    private val adbPubFile by lazy { File(keyDir, "adbkey.pub") }

    private val lock = Any()
    @Volatile
    private var cachedKeyPair: KeyPair? = null
    @Volatile
    private var cachedPublicKeyPayload: ByteArray? = null
    @Volatile
    private var cachedFingerprint: String? = null

    private fun getOrInitKeyPair(): KeyPair {
        cachedKeyPair?.let { return it }
        return synchronized(lock) {
            cachedKeyPair ?: loadOrGenerateKeyPair().also { cachedKeyPair = it }
        }
    }

    val publicKeyPayload: ByteArray
        get() {
            cachedPublicKeyPayload?.let { return it }
            return synchronized(lock) {
                cachedPublicKeyPayload ?: run {
                    val kp = getOrInitKeyPair()
                    val text = if (adbPubFile.exists()) {
                        adbPubFile.readText()
                    } else {
                        val encoded = encodeAdbPublicKey(kp.public as RSAPublicKey, "mytv@android")
                        adbPubFile.writeText(encoded)
                        encoded
                    }
                    (text + "\u0000").toByteArray(Charsets.UTF_8).also { cachedPublicKeyPayload = it }
                }
            }
        }

    val keyFingerprint: String
        get() {
            cachedFingerprint?.let { return it }
            return synchronized(lock) {
                cachedFingerprint ?: computeFingerprint(getOrInitKeyPair()).also { cachedFingerprint = it }
            }
        }

    /**
     * Deletes the persisted RSA-2048 ADB keypair and generates a brand-new keypair at runtime.
     * Returns the fresh SHA-256 fingerprint string.
     */
    fun resetKeyPair(): String = synchronized(lock) {
        runCatching { privateKeyFile.delete() }
        runCatching { publicKeyFile.delete() }
        runCatching { adbPubFile.delete() }
        cachedKeyPair = null
        cachedPublicKeyPayload = null
        cachedFingerprint = null

        val fresh = generateAndSaveKeyPair()
        cachedKeyPair = fresh
        val encoded = encodeAdbPublicKey(fresh.public as RSAPublicKey, "mytv@android")
        adbPubFile.writeText(encoded)
        cachedPublicKeyPayload = (encoded + "\u0000").toByteArray(Charsets.UTF_8)
        computeFingerprint(fresh).also { cachedFingerprint = it }
    }

    private fun computeFingerprint(kp: KeyPair): String {
        val raw = kp.public.encoded
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(raw)
        return digest.take(16).joinToString(":") { "%02X".format(it) }
    }

    /**
     * Signs a 20-byte ADB AUTH token using PKCS#1 v1.5 RSA padding with SHA-1 DigestInfo prefix
     * as expected by Android's adbd daemon.
     */
    fun signToken(token: ByteArray): ByteArray {
        val kp = getOrInitKeyPair()
        val cipher = Cipher.getInstance("RSA/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, kp.private)

        // ASN.1 DigestInfo prefix for SHA-1
        val sha1Prefix = byteArrayOf(
            0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e,
            0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14
        )
        val keySizeBytes = 256 // 2048-bit RSA
        val padded = ByteArray(keySizeBytes)
        val payloadLen = sha1Prefix.size + token.size
        val psLen = keySizeBytes - payloadLen - 3

        padded[0] = 0x00
        padded[1] = 0x01
        for (i in 0 until psLen) {
            padded[2 + i] = 0xFF.toByte()
        }
        padded[2 + psLen] = 0x00
        System.arraycopy(sha1Prefix, 0, padded, 3 + psLen, sha1Prefix.size)
        System.arraycopy(token, 0, padded, 3 + psLen + sha1Prefix.size, token.size)

        return cipher.doFinal(padded)
    }

    private fun loadOrGenerateKeyPair(): KeyPair {
        if (privateKeyFile.exists() && publicKeyFile.exists()) {
            val loaded = runCatching {
                val kf = KeyFactory.getInstance("RSA")
                val priv = kf.generatePrivate(PKCS8EncodedKeySpec(privateKeyFile.readBytes()))
                val pub = kf.generatePublic(X509EncodedKeySpec(publicKeyFile.readBytes()))
                KeyPair(pub, priv)
            }.getOrNull()
            if (loaded != null) return loaded
        }
        return generateAndSaveKeyPair()
    }

    private fun generateAndSaveKeyPair(): KeyPair {
        val generator = KeyPairGenerator.getInstance("RSA")
        generator.initialize(2048)
        val created = generator.generateKeyPair()
        privateKeyFile.writeBytes(created.private.encoded)
        publicKeyFile.writeBytes(created.public.encoded)
        val adbPub = encodeAdbPublicKey(created.public as RSAPublicKey, "mytv@android")
        adbPubFile.writeText(adbPub)
        return created
    }

    /**
     * Converts an RSAPublicKey into Android ADB's RSAPublicKey struct format:
     * uint32 len (64), uint32 n0inv, uint32 n[64], uint32 rr[64], uint32 exponent
     */
    private fun encodeAdbPublicKey(pubKey: RSAPublicKey, identifier: String): String {
        val wordCount = 64 // 2048 / 32
        val r32 = BigInteger.ZERO.setBit(32)
        val n = pubKey.modulus
        val r = BigInteger.ZERO.setBit(wordCount * 32)
        val rr = r.modPow(BigInteger.valueOf(2), n)
        val n0inv = r32.subtract(n.modInverse(r32)).mod(r32)

        val buf = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(wordCount)
        buf.putInt(n0inv.toInt())

        var remN = n
        val nWords = IntArray(wordCount)
        for (i in 0 until wordCount) {
            val divRem = remN.divideAndRemainder(r32)
            remN = divRem[0]
            nWords[i] = divRem[1].toInt()
        }
        nWords.forEach { buf.putInt(it) }

        var remRr = rr
        val rrWords = IntArray(wordCount)
        for (i in 0 until wordCount) {
            val divRem = remRr.divideAndRemainder(r32)
            remRr = divRem[0]
            rrWords[i] = divRem[1].toInt()
        }
        rrWords.forEach { buf.putInt(it) }

        buf.putInt(pubKey.publicExponent.toInt())
        val base64 = Base64.encodeToString(buf.array(), Base64.NO_WRAP)
        return "$base64 $identifier"
    }
}
