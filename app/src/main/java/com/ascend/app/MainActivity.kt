package com.ascend.app

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.ascend.app.core.MemoryEntry
import com.ascend.app.data.AscendPreferences
import com.ascend.app.data.AscendRepository
import com.ascend.app.data.ChatItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AscendChatApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AscendChatApp() {
    val context = LocalContext.current
    val repo = remember { AscendRepository(context.applicationContext) }
    val preferences = remember { AscendPreferences(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var chat by remember { mutableStateOf(emptyList<ChatItem>()) }
    var memories by remember { mutableStateOf(emptyList<MemoryEntry>()) }
    var input by remember { mutableStateOf("") }
    var model by remember { mutableStateOf(preferences.model()) }
    var instructions by remember { mutableStateOf(preferences.instructions()) }
    var apiKeyInput by remember { mutableStateOf("") }
    var memoryTitle by remember { mutableStateOf("") }
    var memoryContent by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var memoryOpen by remember { mutableStateOf(false) }
    var clearConfirm by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    fun refreshChat() {
        scope.launch(Dispatchers.IO) {
            val result = repo.db.chat()
            withContext(Dispatchers.Main) { chat = result }
        }
    }

    fun refreshMemories() {
        scope.launch(Dispatchers.IO) {
            val result = repo.memory.all()
            withContext(Dispatchers.Main) { memories = result }
        }
    }

    suspend fun sendMessage(raw: String) {
        val prompt = raw.trim()
        if (prompt.isBlank() || busy) return
        busy = true
        status = null
        lastFailedPrompt = null
        input = ""
        try {
            withContext(Dispatchers.IO) { repo.db.addChat("user", prompt) }
            refreshChat()
            val answer = repo.ask(prompt, model, instructions)
            withContext(Dispatchers.IO) { repo.db.addChat("assistant", answer) }
            refreshChat()
        } catch (e: Exception) {
            status = e.message ?: "Nie udało się uzyskać odpowiedzi AI."
        } finally {
            busy = false
        }
    }

    LaunchedEffect(Unit) {
        refreshChat()
        refreshMemories()
        tts = TextToSpeech(context) { result ->
            if (result == TextToSpeech.SUCCESS) tts?.language = Locale("pl", "PL")
        }
    }
    DisposableEffect(Unit) { onDispose { tts?.shutdown() } }
    LaunchedEffect(chat.size, busy) {
        if (chat.isNotEmpty()) listState.animateScrollToItem(chat.lastIndex)
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) input = listOf(input.trim(), spoken).filter { it.isNotBlank() }.joinToString(" ")
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = androidx.compose.ui.graphics.Color(0xFF9BB5FF),
            secondary = androidx.compose.ui.graphics.Color(0xFF91DCC4)
        )
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("ASCEND AI", fontWeight = FontWeight.Bold)
                            Text("Jeden czat. Cała moc AI.", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    actions = {
                        IconButton(onClick = { memoryOpen = true; refreshMemories() }) {
                            Icon(Icons.Default.Psychology, contentDescription = "Pamięć AI")
                        }
                        IconButton(onClick = { settingsOpen = true }) {
                            Icon(Icons.Default.Tune, contentDescription = "Ustawienia AI")
                        }
                        IconButton(onClick = { clearConfirm = true }) {
                            Icon(Icons.Default.AddComment, contentDescription = "Nowa rozmowa")
                        }
                    }
                )
            },
            bottomBar = {
                Surface(tonalElevation = 3.dp) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Napisz do swojego AI…") },
                                maxLines = 5,
                                enabled = !busy
                            )
                            IconButton(
                                enabled = !busy,
                                onClick = {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pl-PL")
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Powiedz, co mam zrobić")
                                    }
                                    runCatching { speechLauncher.launch(intent) }
                                        .onFailure { status = "Rozpoznawanie mowy nie jest dostępne na tym urządzeniu." }
                                }
                            ) { Icon(Icons.Default.Mic, contentDescription = "Dyktuj") }
                            IconButton(enabled = !busy && input.isNotBlank(), onClick = { scope.launch { sendMessage(input) } }) {
                                Icon(Icons.Default.Send, contentDescription = "Wyślij")
                            }
                        }
                        Text(
                            "Model: $model",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 3.dp)
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                status?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                }
                if (chat.isEmpty()) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("W czym mogę pomóc?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Nauka, pomysły, analiza, pisanie, planowanie i rozwiązywanie problemów. Wszystko zaczyna się tutaj.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(20.dp))
                        listOf(
                            "Wyjaśnij mi trudny temat krok po kroku",
                            "Pomóż mi stworzyć dobry plan działania",
                            "Przeanalizuj mój pomysł i znajdź jego słabe punkty",
                            "Przepytaj mnie i sprawdź, co już umiem"
                        ).forEach { suggestion ->
                            OutlinedButton(
                                onClick = { input = suggestion },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            ) { Text(suggestion) }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Dodaj klucz OpenRouter w ustawieniach, aby rozpocząć.", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(chat, key = { it.id }) { message ->
                            ChatMessageCard(
                                item = message,
                                onCopy = { clipboard.setText(AnnotatedString(message.message)); status = "Skopiowano wiadomość." },
                                onSpeak = { tts?.speak(message.message, TextToSpeech.QUEUE_FLUSH, null, "ascend_reply") }
                            )
                        }
                        if (busy) {
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("ASCEND myśli…", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (settingsOpen) {
        AlertDialog(
            onDismissRequest = { settingsOpen = false },
            title = { Text("Ustawienia AI") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Połączenie", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Klucz OpenRouter") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Identyfikator modelu") },
                        singleLine = true
                    )
                    Divider()
                    Text("Jak AI ma z Tobą pracować", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it.take(2_000) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Twoje instrukcje dla AI") },
                        minLines = 3,
                        maxLines = 6,
                        placeholder = { Text("Np. tłumacz prosto, zadawaj pytania i pomagaj mi myśleć samodzielnie.") }
                    )
                    Text(
                        "Klucz jest szyfrowany lokalnie. Nie wpisuj go do repozytorium ani do zwykłej rozmowy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        if (apiKeyInput.isNotBlank()) repo.secrets.saveApiKey(apiKeyInput.trim())
                        preferences.saveModel(model)
                        preferences.saveInstructions(instructions)
                        apiKeyInput = ""
                        status = "Ustawienia AI zapisane na tym urządzeniu."
                        settingsOpen = false
                    }.onFailure { status = it.message ?: "Nie udało się zapisać ustawień." }
                }) { Text("Zapisz") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        repo.secrets.saveApiKey("")
                        apiKeyInput = ""
                        status = "Usunięto zapisany klucz API."
                    }) { Text("Usuń klucz") }
                    TextButton(onClick = { settingsOpen = false }) { Text("Zamknij") }
                }
            }
        )
    }

    if (memoryOpen) {
        AlertDialog(
            onDismissRequest = { memoryOpen = false },
            title = { Text("Pamięć Twojego AI") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Zapisane informacje pomagają AI dopasować odpowiedzi. Dodawaj tylko rzeczy, które chcesz zachować.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(memoryTitle, { memoryTitle = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Tytuł wspomnienia") }, singleLine = true)
                    OutlinedTextField(memoryContent, { memoryContent = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Co AI ma pamiętać?") }, minLines = 2)
                    Button(
                        enabled = memoryTitle.isNotBlank() && memoryContent.isNotBlank(),
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                repo.memory.add(memoryTitle, memoryContent)
                                val updated = repo.memory.all()
                                withContext(Dispatchers.Main) { memories = updated; memoryTitle = ""; memoryContent = "" }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Zapisz w pamięci") }
                    Divider()
                    if (memories.isEmpty()) Text("Pamięć jest na razie pusta.")
                    memories.forEach { memory ->
                        Card {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(memory.title, fontWeight = FontWeight.SemiBold)
                                Text(memory.content, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = {
                                    scope.launch(Dispatchers.IO) {
                                        repo.memory.delete(memory.id)
                                        val updated = repo.memory.all()
                                        withContext(Dispatchers.Main) { memories = updated }
                                    }
                                }) { Text("Usuń wspomnienie") }
                            }
                        }
                    }
                    if (memories.isNotEmpty()) {
                        TextButton(onClick = {
                            scope.launch(Dispatchers.IO) {
                                repo.memory.clear()
                                withContext(Dispatchers.Main) { memories = emptyList() }
                            }
                        }) { Text("Wyczyść całą pamięć") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { memoryOpen = false }) { Text("Gotowe") } }
        )
    }

    if (clearConfirm) {
        AlertDialog(
            onDismissRequest = { clearConfirm = false },
            title = { Text("Rozpocząć nową rozmowę?") },
            text = { Text("Historia czatu zostanie wyczyszczona. Zapisane wspomnienia i ustawienia AI pozostaną bez zmian.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch(Dispatchers.IO) {
                        repo.db.clearChat()
                        withContext(Dispatchers.Main) { chat = emptyList(); status = null; clearConfirm = false }
                    }
                }) { Text("Nowa rozmowa") }
            },
            dismissButton = { TextButton(onClick = { clearConfirm = false }) { Text("Anuluj") } }
        )
    }
}

@Composable
private fun ChatMessageCard(item: ChatItem, onCopy: () -> Unit, onSpeak: () -> Unit) {
    val isUser = item.role == "user"
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isUser) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (isUser) "TY" else "ASCEND AI", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Kopiuj", modifier = Modifier.size(18.dp))
                }
                if (!isUser) {
                    IconButton(onClick = onSpeak, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Odczytaj", modifier = Modifier.size(18.dp))
                    }
                }
            }
            SelectionContainer { Text(item.message, style = MaterialTheme.typography.bodyLarge) }
        }
    }
}
