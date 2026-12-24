package com.chessbot.app.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** Timeout-safe UCI bridge for the locally installed Android engine. */
class StockfishUciEngine(private val engineFile: File) {
    suspend fun bestMove(fen: String, depth: Int = 14): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(engineFile.isFile && engineFile.canExecute()) {
                "Stockfish binary is missing or not executable. Reinstall Stockfish."
            }
            require(depth in 1..24) { "Depth must be between 1 and 24." }
            require(fen.trim().split(Regex("\\s+")).size == 6) { "Invalid FEN position." }

            val process = ProcessBuilder(engineFile.absolutePath)
                .directory(engineFile.parentFile)
                .redirectErrorStream(true)
                .start()
            val output = LinkedBlockingQueue<String>()
            val readerThread = Thread({
                runCatching {
                    process.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { output.offer(it) }
                    }
                }
            }, "ChessBot-Stockfish-output").apply { isDaemon = true; start() }

            fun send(command: String) {
                process.outputStream.write((command + "\n").toByteArray(Charsets.UTF_8))
                process.outputStream.flush()
            }
            fun readUntil(prefix: String, timeoutSeconds: Long): String {
                val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSeconds)
                val collected = StringBuilder()
                while (true) {
                    val remaining = deadline - System.nanoTime()
                    if (remaining <= 0) error("Stockfish timed out waiting for $prefix.")
                    val line = output.poll(remaining, TimeUnit.NANOSECONDS)
                        ?: error("Stockfish stopped responding.")
                    collected.append(line).append('\n')
                    if (line.startsWith(prefix)) return collected.toString()
                    if (!process.isAlive && output.isEmpty()) error("Stockfish process exited unexpectedly.")
                }
            }
            try {
                send("uci")
                readUntil("uciok", 15)
                send("setoption name Threads value 1")
                send("setoption name Hash value 64")
                send("isready")
                readUntil("readyok", 10)
                send("position fen ${fen.trim()}")
                send("go depth $depth")
                val response = readUntil("bestmove ", 90)
                val best = response.lineSequence().last { it.startsWith("bestmove ") }
                    .substringAfter("bestmove ").substringBefore(' ').trim()
                require(best.matches(Regex("[a-h][1-8][a-h][1-8][qrbn]?"))) {
                    "Stockfish did not return a valid move."
                }
                best
            } finally {
                runCatching { send("quit") }
                if (!process.waitFor(2, TimeUnit.SECONDS)) process.destroyForcibly()
                readerThread.join(500)
            }
        }
    }
}
