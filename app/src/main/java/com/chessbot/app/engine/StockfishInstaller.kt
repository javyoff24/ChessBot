package com.chessbot.app.engine

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

/** Downloads and verifies the official Stockfish 19 Android ARM64 universal release. */
object StockfishInstaller {
    private const val DOWNLOAD_URL =
        "https://github.com/official-stockfish/Stockfish/releases/download/sf_19/stockfish-android-arm64-universal.tar.gz"
    private const val SHA256 = "ebb24051aa4a222b4daaf049b882ecf1163d370c128fe02316602643f4d5e426"
    private val client = OkHttpClient.Builder()
        .callTimeout(5, TimeUnit.MINUTES)
        .connectTimeout(30, TimeUnit.SECONDS)
        .build()

    fun engineFile(context: Context) = File(context.filesDir, "engine/stockfish")

    suspend fun downloadAndInstall(context: Context): File = withContext(Dispatchers.IO) {
        require(Build.SUPPORTED_ABIS.any { it == "arm64-v8a" }) {
            "This Stockfish package requires a 64-bit ARM Android device."
        }
        val directory = File(context.filesDir, "engine").apply { mkdirs() }
        val archive = File(directory, "stockfish-19.tar.gz.part")
        val request = Request.Builder().url(DOWNLOAD_URL).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Stockfish download failed (HTTP ${response.code}).")
            val body = response.body ?: throw IOException("Stockfish download returned an empty file.")
            if (body.contentLength() > 120L * 1024 * 1024) throw IOException("Unexpected Stockfish archive size.")
            body.byteStream().use { input ->
                FileOutputStream(archive).use { output -> input.copyTo(output) }
            }
        }
        try {
            check(sha256(archive).equals(SHA256, ignoreCase = true)) {
                "Stockfish checksum verification failed. The downloaded file was rejected."
            }
            val target = engineFile(context)
            extractEngine(archive, target)
            check(target.setExecutable(true, true) || target.canExecute()) {
                "Could not make Stockfish executable."
            }
            check(target.length() > 1_000_000L) { "Downloaded Stockfish executable is incomplete." }
            target
        } finally {
            archive.delete()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        DigestInputStream(BufferedInputStream(FileInputStream(file)), digest).use { input ->
            val buffer = ByteArray(32 * 1024)
            while (input.read(buffer) != -1) Unit
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun extractEngine(archive: File, target: File) {
        GZIPInputStream(BufferedInputStream(FileInputStream(archive))).use { input ->
            val header = ByteArray(512)
            while (readBlock(input, header)) {
                if (header.all { it == 0.toByte() }) break
                val name = field(header, 0, 100)
                val prefix = field(header, 345, 155)
                val path = if (prefix.isBlank()) name else "$prefix/$name"
                val sizeText = field(header, 124, 12).trim().trim('\u0000').ifBlank { "0" }
                val size = sizeText.toLongOrNull(8) ?: throw IOException("Invalid Stockfish archive entry.")
                val regular = header[156] == 0.toByte() || header[156] == '0'.code.toByte()
                if (regular && path.substringAfterLast('/').startsWith("stockfish") &&
                    !path.endsWith(".nnue", ignoreCase = true)
                ) {
                    target.parentFile?.mkdirs()
                    FileOutputStream(target).use { output -> copyExactly(input, output, size) }
                    skipExactly(input, padding(size))
                    return
                }
                skipExactly(input, size + padding(size))
            }
            throw IOException("Stockfish executable was not found in the official archive.")
        }
    }

    private fun field(bytes: ByteArray, start: Int, length: Int): String =
        bytes.copyOfRange(start, start + length).takeWhile { it != 0.toByte() }
            .toByteArray().toString(Charsets.UTF_8)

    private fun readBlock(input: java.io.InputStream, block: ByteArray): Boolean {
        var offset = 0
        while (offset < block.size) {
            val count = input.read(block, offset, block.size - offset)
            if (count < 0) {
                if (offset == 0) return false
                throw IOException("Truncated Stockfish archive.")
            }
            offset += count
        }
        return true
    }

    private fun copyExactly(input: java.io.InputStream, output: java.io.OutputStream, count: Long) {
        var remaining = count
        val buffer = ByteArray(32 * 1024)
        while (remaining > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
            if (read < 0) throw IOException("Truncated Stockfish executable.")
            output.write(buffer, 0, read)
            remaining -= read
        }
    }

    private fun skipExactly(input: java.io.InputStream, count: Long) {
        var remaining = count
        while (remaining > 0) {
            val skipped = input.skip(remaining)
            if (skipped > 0) remaining -= skipped
            else {
                if (input.read() < 0) throw IOException("Truncated Stockfish archive.")
                remaining--
            }
        }
    }

    private fun padding(size: Long): Long = (512 - (size % 512)) % 512
}
