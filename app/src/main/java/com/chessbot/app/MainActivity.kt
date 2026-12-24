package com.chessbot.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.chessbot.app.capture.ScreenCaptureContract
import com.chessbot.app.capture.ScreenCaptureService
import com.chessbot.app.capture.FloatingAssistantService
import com.chessbot.app.chess.ChessGame
import com.chessbot.app.data.ApiKeyStore
import com.chessbot.app.data.GeminiCoachRepository
import com.chessbot.app.engine.StockfishInstaller
import com.chessbot.app.engine.StockfishUciEngine
import com.chessbot.app.recognition.GeminiBoardRecognition
import com.chessbot.app.training.TrainingMoveRunner
import com.chessbot.app.ui.theme.ChessBotTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val keyStore = ApiKeyStore(applicationContext)
        setContent { ChessBotTheme { ChessBotHome(keyStore) } }
    }
}

@Composable
private fun ChessBotHome(keyStore: ApiKeyStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var apiKey by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Ready · Local training board") }
    var saving by remember { mutableStateOf(false) }
    var game by remember { mutableStateOf(ChessGame()) }
    var fen by remember { mutableStateOf(game.fen()) }
    var move by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("Explain the current position and the main tactical ideas.") }
    var coachAnswer by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var recognizedFen by remember { mutableStateOf("") }
    var stockfishInstalled by remember { mutableStateOf(StockfishInstaller.isInstalled(context)) }

    LaunchedEffect(Unit) {
        runCatching { keyStore.read() }.onSuccess { apiKey = it.orEmpty() }
            .onFailure { status = "Secure storage unavailable: ${it.message ?: "unknown error"}" }
    }

    val captureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == android.app.Activity.RESULT_OK && data != null) {
            val intent = Intent(context, ScreenCaptureService::class.java).apply {
                action = ScreenCaptureService.ACTION_START_FLOATING
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_DATA, data)
            }
            ContextCompat.startForegroundService(context, intent)
            ContextCompat.startForegroundService(context, Intent(context, FloatingAssistantService::class.java))
            status = "Floating assistant is active. Open a study board and tap the chess icon."
        } else status = "Screen capture cancelled."
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val path = intent?.getStringExtra(ScreenCaptureService.EXTRA_FILE) ?: return
                val bitmap = BitmapFactory.decodeFile(path) ?: run { status = "Could not read captured frame."; return }
                scope.launch {
                    busy = true
                    GeminiBoardRecognition(keyStore).recognize(bitmap)
                        .onSuccess { recognized ->
                            recognizedFen = recognized
                            runCatching { ChessGame(recognized) }.onSuccess {
                                game = it
                                fen = it.fen()
                                status = "Board recognized."
                                if (StockfishInstaller.isInstalled(context)) {
                                    StockfishUciEngine(StockfishInstaller.engineFile(context)).bestMove(it.fen())
                                        .onSuccess { best ->
                                            context.sendBroadcast(Intent(FloatingAssistantService.ACTION_MOVE_RESULT)
                                                .setPackage(context.packageName)
                                                .putExtra(FloatingAssistantService.EXTRA_MOVE, best))
                                            status = "Best move: $best"
                                        }
                                        .onFailure { error -> status = error.message ?: "Stockfish analysis failed." }
                                } else {
                                    status = "Board recognized. Install Stockfish to get a best move."
                                }
                            }.onFailure { status = "Recognized position failed validation: ${it.message}" }
                        }
                        .onFailure { status = it.message ?: "Board recognition failed." }
                    bitmap.recycle()
                    busy = false
                }
            }
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(ScreenCaptureService.ACTION_CAPTURED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    Scaffold(containerColor = Color(0xFF0E1726), topBar = {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("ChessBot", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("AI chess training coach", color = Color(0xFF9EADC0))
            }
            TextButton(onClick = { showSettings = !showSettings }) {
                Text(if (showSettings) "Home" else "Settings", color = Color(0xFFFFB703))
            }
        }
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (showSettings) {
                Text("Gemini API", color = Color.White, style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = apiKey, onValueChange = { apiKey = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Your Gemini API key") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Button(onClick = {
                    scope.launch {
                        saving = true
                        runCatching { keyStore.save(apiKey.trim()) }
                            .onSuccess { status = "Gemini API key saved securely on this device." }
                            .onFailure { status = "Could not save API key: ${it.message}" }
                        saving = false
                    }
                }, enabled = apiKey.isNotBlank() && !saving,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB703))) {
                    Text(if (saving) "Saving…" else "Save API key", color = Color(0xFF101828))
                }
                OutlinedButton(onClick = {
                    scope.launch {
                        runCatching { keyStore.clear() }.onSuccess {
                            apiKey = ""; status = "Saved API key removed."
                        }.onFailure { status = "Could not remove key: ${it.message}" }
                    }
                }) { Text("Remove saved key", color = Color(0xFFFFB703)) }
                Text(
                    "The key is encrypted at rest on this device. A client-side key cannot be completely hidden from the device owner.",
                    color = Color(0xFF9EADC0)
                )
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2A3D)),
                    shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("YOUR TRAINING SPACE", color = Color(0xFFFFB703), style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("Improve your next move.", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(6.dp))
                        Text("Practice locally, inspect positions and learn with your AI coach.", color = Color(0xFFB8C5D6))
                    }
                }
                Text("Training board", color = Color.White, style = MaterialTheme.typography.titleLarge)
                PracticeBoard(fen)
                Text("FEN: $fen", color = Color(0xFF9EADC0), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = move, onValueChange = { move = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("UCI move (e.g. e2e4)") }, singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        runCatching { fen = game.playUci(move); status = "Move applied."; move = "" }
                            .onFailure { status = it.message ?: "Illegal move." }
                    }, enabled = move.isNotBlank()) { Text("Apply move") }
                    OutlinedButton(onClick = {
                        game = ChessGame(); fen = game.fen(); status = "Board reset."
                    }) { Text("Reset") }
                }
                Button(onClick = {
                    scope.launch {
                        busy = true
                        status = "Downloading and verifying official Stockfish 19 (about 80 MB)…"
                        runCatching { StockfishInstaller.downloadAndInstall(context) }
                            .onSuccess {
                                stockfishInstalled = true
                                status = "Stockfish 19 installed and checksum verified."
                            }
                            .onFailure { status = it.message ?: "Stockfish installation failed." }
                        busy = false
                    }
                }, enabled = !busy && !stockfishInstalled,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2DD4BF))) {
                    Text(if (stockfishInstalled) "Stockfish installed" else "Download & install Stockfish", color = Color(0xFF101828))
                }
                Button(onClick = {
                    scope.launch {
                        busy = true
                        TrainingMoveRunner(StockfishUciEngine(StockfishInstaller.engineFile(context)))
                            .playEngineMove(game)
                            .onSuccess { fen = it; status = "Stockfish training move applied." }
                            .onFailure { status = it.message ?: "Stockfish failed." }
                        busy = false
                    }
                }, enabled = !busy && stockfishInstalled) {
                    Text("Stockfish training move")
                }
                Text("Stockfish runs only on ChessBot's local training board.", color = Color(0xFF9EADC0),
                    style = MaterialTheme.typography.bodySmall)
                Button(onClick = {
                    if (android.os.Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(context)) {
                        context.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:${context.packageName}")))
                        status = "Allow ChessBot to display over other apps, then tap Enable floating assistant again."
                    } else {
                        captureLauncher.launch(ScreenCaptureContract.createConsentIntent(context))
                    }
                }, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB703))) {
                    Text("Enable floating assistant", color = Color(0xFF101828))
                }
                if (recognizedFen.isNotBlank()) Text("Recognized FEN: $recognizedFen", color = Color(0xFF9EADC0))
                Divider(color = Color(0xFF34445A))
                Text("Gemini coach", color = Color.White, style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = question, onValueChange = { question = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Ask about this position") })
                Button(onClick = {
                    scope.launch {
                        busy = true
                        GeminiCoachRepository(keyStore).explainPosition(fen, question)
                            .onSuccess { coachAnswer = it; status = "Gemini response received." }
                            .onFailure { status = it.message ?: "Gemini request failed." }
                        busy = false
                    }
                }, enabled = !busy && question.isNotBlank()) { Text("Ask Gemini") }
                if (coachAnswer.isNotBlank()) Text(coachAnswer, color = Color.White)
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(status, color = Color(0xFF9EADC0), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PracticeBoard(fen: String) {
    val symbols = mapOf(
        'r' to "♜", 'n' to "♞", 'b' to "♝", 'q' to "♛", 'k' to "♚", 'p' to "♟",
        'R' to "♖", 'N' to "♘", 'B' to "♗", 'Q' to "♕", 'K' to "♔", 'P' to "♙"
    )
    val squares = remember(fen) {
        val ranks = fen.substringBefore(' ').split("/")
        ranks.flatMap { rank ->
            buildList {
                rank.forEach { char ->
                    if (char.isDigit()) repeat(char.digitToInt()) { add("") }
                    else add(symbols[char].orEmpty())
                }
            }
        }.take(64).let { if (it.size == 64) it else List(64) { "" } }
    }
    LazyVerticalGrid(columns = GridCells.Fixed(8), modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        userScrollEnabled = false) {
        items(squares.indices.toList()) { index ->
            val row = index / 8
            val col = index % 8
            Box(Modifier.aspectRatio(1f).background(
                if ((row + col) % 2 == 0) Color(0xFFF0D9B5) else Color(0xFFB58863)
            ), contentAlignment = Alignment.Center) {
                Text(squares[index], style = MaterialTheme.typography.headlineSmall, color = Color(0xFF17202B))
            }
        }
    }
}
