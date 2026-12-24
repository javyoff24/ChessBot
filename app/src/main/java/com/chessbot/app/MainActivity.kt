package com.chessbot.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.chessbot.app.data.ApiKeyStore
import com.chessbot.app.ui.theme.ChessBotTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val keyStore = ApiKeyStore(applicationContext)
        setContent {
            ChessBotTheme {
                ChessBotHome(
                    onSaveKey = { keyStore.save(it) },
                    onLoadKey = { keyStore.read() },
                    onClearKey = { keyStore.clear() }
                )
            }
        }
    }
}

@Composable
private fun ChessBotHome(
    onSaveKey: suspend (String) -> Unit,
    onLoadKey: suspend () -> String?,
    onClearKey: suspend () -> Unit
) {
    var apiKey by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Training mode · Screen capture is not implemented yet") }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        runCatching { onLoadKey() }
            .onSuccess { apiKey = it.orEmpty() }
            .onFailure { status = "Secure storage unavailable: ${it.message ?: "unknown error"}" }
    }

    Scaffold(
        containerColor = Color(0xFF0E1726),
        topBar = {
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
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (showSettings) {
                Text("Gemini API", color = Color.White, style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Your Gemini API key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Button(
                    onClick = {
                        scope.launch {
                            saving = true
                            runCatching { onSaveKey(apiKey.trim()) }
                                .onSuccess { status = "Gemini API key saved securely on this device." }
                                .onFailure { status = "Could not save API key: ${it.message ?: "unknown error"}" }
                            saving = false
                        }
                    },
                    enabled = apiKey.isNotBlank() && !saving,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB703))
                ) {
                    Text(if (saving) "Saving…" else "Save API key", color = Color(0xFF101828))
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            runCatching { onClearKey() }
                                .onSuccess {
                                    apiKey = ""
                                    status = "Saved API key removed from this device."
                                }
                                .onFailure { status = "Could not remove API key: ${it.message ?: "unknown error"}" }
                        }
                    }
                ) { Text("Remove saved key", color = Color(0xFFFFB703)) }
                Text(
                    "The key is encrypted at rest on this device. A key stored in a client app cannot be fully hidden from its device owner.",
                    color = Color(0xFF9EADC0)
                )
                Text(status, color = Color(0xFF9EADC0), style = MaterialTheme.typography.bodySmall)
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2A3D)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("YOUR TRAINING SPACE", color = Color(0xFFFFB703), style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("Improve your next move.", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Practice positions, understand tactics, and learn with your AI coach.",
                            color = Color(0xFFB8C5D6)
                        )
                    }
                }
                Text("Practice board preview", color = Color.White, style = MaterialTheme.typography.titleLarge)
                PracticeBoard()
                Text(status, color = Color(0xFF9EADC0), style = MaterialTheme.typography.bodySmall)
                Text(
                    "This is an early UI scaffold. Screen capture, board recognition, legal chess logic and Stockfish are not implemented yet.",
                    color = Color(0xFF9EADC0),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun PracticeBoard() {
    val pieces = listOf(
        "♜","♞","♝","♛","♚","♝","♞","♜",
        "♟","♟","♟","♟","♟","♟","♟","♟",
        "","","","","","","","",
        "","","","","","","","",
        "","","","","","","","",
        "","","","","","","","",
        "♙","♙","♙","♙","♙","♙","♙","♙",
        "♖","♘","♗","♕","♔","♗","♘","♖"
    )
    LazyVerticalGrid(
        columns = GridCells.Fixed(8),
        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        userScrollEnabled = false
    ) {
        items(pieces.indices.toList()) { index ->
            val row = index / 8
            val col = index % 8
            Box(
                Modifier.aspectRatio(1f).background(
                    if ((row + col) % 2 == 0) Color(0xFFF0D9B5) else Color(0xFFB58863)
                ),
                contentAlignment = Alignment.Center
            ) {
                Text(pieces[index], style = MaterialTheme.typography.headlineSmall, color = Color(0xFF17202B))
            }
        }
    }
}
