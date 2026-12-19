package com.ascend.app

import android.content.Intent
import android.app.DatePickerDialog
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.OpenableColumns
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ascend.app.core.MemoryEntry
import com.ascend.app.core.AutomationStore
import com.ascend.app.core.BackupEngine
import com.ascend.app.core.DiagnosticsEngine
import com.ascend.app.core.HistoricalMentorEngine
import com.ascend.app.data.AscendIntelligenceStore
import com.ascend.app.data.StudyCardItem
import com.ascend.app.data.AscendPreferences
import com.ascend.app.data.AscendRepository
import com.ascend.app.data.ChatItem
import com.ascend.app.data.ProjectItem
import com.ascend.app.data.DocumentItem
import com.ascend.app.data.TaskItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.time.LocalDate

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
    val automationStore = remember { AutomationStore(context.applicationContext) }
    val learningStore = remember { AscendIntelligenceStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var chat by remember { mutableStateOf(emptyList<ChatItem>()) }
    var activeConversationId by remember { mutableStateOf(0L) }
    var editingMessageId by remember { mutableStateOf<Long?>(null) }
    var memories by remember { mutableStateOf(emptyList<MemoryEntry>()) }
    var profileText by remember { mutableStateOf("") }
    var dateOfBirthText by remember { mutableStateOf(repo.profile.dateOfBirth()?.toString().orEmpty()) }
    var workspaceOpen by remember { mutableStateOf(false) }
    var commandCenterOpen by remember { mutableStateOf(false) }
    var chatMenuExpanded by remember { mutableStateOf(false) }
    var restoreConfirm by remember { mutableStateOf(false) }
    var backupPassword by remember { mutableStateOf("") }
    var automationTitle by remember { mutableStateOf("") }
    var automationNote by remember { mutableStateOf("") }
    var automationDelay by remember { mutableStateOf("60") }
    var automationDaily by remember { mutableStateOf(false) }
    var automationRules by remember { mutableStateOf(emptyList<com.ascend.app.core.AutomationRule>()) }
    var dueCards by remember { mutableStateOf(emptyList<StudyCardItem>()) }
    var diagnosticsText by remember { mutableStateOf("") }
    var projects by remember { mutableStateOf(emptyList<ProjectItem>()) }
    var tasks by remember { mutableStateOf(emptyList<TaskItem>()) }
    var documents by remember { mutableStateOf(emptyList<DocumentItem>()) }
    var projectTitle by remember { mutableStateOf("") }
    var projectDescription by remember { mutableStateOf("") }
    var taskTitle by remember { mutableStateOf("") }
    var allowWebSearch by remember { mutableStateOf(repo.permissions.enabled("web_search")) }
    var allowMemoryWrite by remember { mutableStateOf(repo.permissions.enabled("memory_write")) }
    var allowProfileWrite by remember { mutableStateOf(repo.permissions.enabled("profile_write")) }
    var allowPlannerWrite by remember { mutableStateOf(repo.permissions.enabled("planner_write")) }
    var allowFileAccess by remember { mutableStateOf(repo.permissions.enabled("file_access")) }
    var input by remember { mutableStateOf("") }
    var model by remember { mutableStateOf(preferences.model()) }
    var historyMessages by remember { mutableFloatStateOf(preferences.historyMessages().toFloat()) }
    var historyCharacters by remember { mutableFloatStateOf(preferences.historyCharacters().toFloat()) }
    var responseTokens by remember { mutableFloatStateOf(preferences.responseTokens().toFloat()) }
    var temperature by remember { mutableFloatStateOf(preferences.temperature().toFloat()) }
    var instructions by remember { mutableStateOf(preferences.instructions()) }
    var historicalMentorId by remember { mutableStateOf(preferences.historicalMentorId()) }
    var mentorDropdownExpanded by remember { mutableStateOf(false) }
    var learningModel by remember { mutableStateOf(preferences.agentModel("LEARNING")) }
    var researchModel by remember { mutableStateOf(preferences.agentModel("RESEARCH")) }
    var analysisModel by remember { mutableStateOf(preferences.agentModel("ANALYSIS")) }
    var apiKeyInput by remember { mutableStateOf("") }
    var providerKeys by remember { mutableStateOf(mapOf("openai" to "", "groq" to "", "together" to "", "mistral" to "", "deepseek" to "", "fireworks" to "")) }
    var providerEnabled by remember { mutableStateOf(repo.providerSettings.configs().associate { it.id to it.enabled }) }
    var memoryTitle by remember { mutableStateOf("") }
    var memoryContent by remember { mutableStateOf("") }
    var editingMemoryId by remember { mutableStateOf<Long?>(null) }
    var busy by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var profileOpen by remember { mutableStateOf(false) }
    var profileClearConfirm by remember { mutableStateOf(false) }
    var memoryOpen by remember { mutableStateOf(false) }
    var clearConfirm by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var lastFailedPrompt by remember { mutableStateOf<String?>(null) }
    var streamingText by remember { mutableStateOf("") }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    fun refreshChat() {
        scope.launch(Dispatchers.IO) {
            val result = if (activeConversationId == 0L) emptyList() else repo.db.chat(activeConversationId)
            withContext(Dispatchers.Main) { chat = result }
        }
    }

    fun refreshMemories() {
        scope.launch(Dispatchers.IO) {
            val result = repo.memory.all()
            withContext(Dispatchers.Main) { memories = result }
        }
    }

    fun refreshWorkspace() {
        scope.launch(Dispatchers.IO) {
            val loadedProjects = repo.workspace.projects()
            val loadedTasks = repo.workspace.tasks()
            val loadedDocuments = repo.workspace.documents()
            withContext(Dispatchers.Main) { projects = loadedProjects; tasks = loadedTasks; documents = loadedDocuments }
        }
    }

    suspend fun sendMessage(raw: String) {
        val prompt = raw.trim()
        val conversationId = activeConversationId
        if (prompt.isBlank() || busy || conversationId == 0L) return
        busy = true
        status = null
        lastFailedPrompt = null
        streamingText = ""
        input = ""
        try {
            withContext(Dispatchers.IO) {
                val editingId = editingMessageId
                if (editingId != null) {
                    repo.db.updateMessage(editingId, prompt)
                    repo.db.deleteMessagesAfter(conversationId, editingId)
                } else repo.db.addChat("user", prompt, conversationId)
            }
            editingMessageId = null
            refreshChat()
            val answer = repo.ask(prompt, model, instructions, conversationId) { delta -> streamingText += delta }
            withContext(Dispatchers.IO) { repo.db.addChat("assistant", answer, conversationId) }
            streamingText = ""
            refreshChat()
        } catch (e: Exception) {
            lastFailedPrompt = prompt
            streamingText = ""
            status = e.message ?: "Nie udało się uzyskać odpowiedzi AI."
        } finally {
            busy = false
        }
    }

    suspend fun retryLastPrompt() {
        val prompt = lastFailedPrompt ?: return
        val conversationId = activeConversationId
        if (busy || conversationId == 0L) return
        busy = true
        status = null
        streamingText = ""
        try {
            val answer = repo.ask(prompt, model, instructions, conversationId) { delta -> streamingText += delta }
            withContext(Dispatchers.IO) { repo.db.addChat("assistant", answer, conversationId) }
            lastFailedPrompt = null
            streamingText = ""
            refreshChat()
        } catch (e: Exception) {
            streamingText = ""
            status = e.message ?: "Ponowienie odpowiedzi nie powiodło się."
        } finally {
            busy = false
        }
    }

    suspend fun regenerateLastAnswer() {
        val conversationId = activeConversationId
        if (busy || conversationId == 0L) return
        val lastUser = withContext(Dispatchers.IO) {
            repo.db.chat(conversationId).lastOrNull { it.role == "user" }
        } ?: return
        busy = true
        status = null
        streamingText = ""
        try {
            withContext(Dispatchers.IO) { repo.db.deleteLastAssistantMessage(conversationId) }
            refreshChat()
            val answer = repo.ask(lastUser.message, model, instructions, conversationId) { delta -> streamingText += delta }
            withContext(Dispatchers.IO) { repo.db.addChat("assistant", answer, conversationId) }
            lastFailedPrompt = null
            streamingText = ""
            refreshChat()
        } catch (e: Exception) {
            streamingText = ""
            lastFailedPrompt = lastUser.message
            status = e.message ?: "Nie udało się wygenerować nowej odpowiedzi."
        } finally {
            busy = false
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val mainConversationId = repo.db.ensureSingleMainConversation()
            val savedProfile = repo.profile.profile()
            val messages = repo.db.chat(mainConversationId)
            withContext(Dispatchers.Main) {
                activeConversationId = mainConversationId
                chat = messages
                profileText = savedProfile
                dateOfBirthText = repo.profile.dateOfBirth()?.toString().orEmpty()
            }
        }
        refreshMemories()
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context) { result ->
            if (result == TextToSpeech.SUCCESS) engine.language = Locale("pl", "PL")
        }
        tts = engine
    }
    DisposableEffect(Unit) { onDispose { tts?.shutdown() } }
    LaunchedEffect(activeConversationId, chat.size, busy) {
        if (chat.isNotEmpty()) listState.animateScrollToItem(chat.lastIndex)
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) input = listOf(input.trim(), spoken).filter { it.isNotBlank() }.joinToString(" ")
        }
    }

    val documentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    } ?: "Dokument"
                    val id = withContext(Dispatchers.IO) { repo.workspace.importDocument(context.contentResolver, uri, displayName) }
                    status = "Zaimportowano dokument #" + id + ": " + displayName
                    refreshWorkspace()
                } catch (e: Exception) {
                    status = e.message ?: "Nie udało się zaimportować dokumentu."
                }
            }
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if(uri!=null) scope.launch {
            try {
                val payload=withContext(Dispatchers.IO) { BackupEngine.exportSnapshot(context.applicationContext,backupPassword) }
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(payload) } ?: throw IllegalStateException("Nie można zapisać pliku kopii.") }
                status="Zapisano zaszyfrowaną kopię ASCEND. Zachowaj hasło, bez niego nie da się jej odtworzyć."
            } catch(e:Exception) { status=e.message ?: "Eksport kopii nie powiódł się." }
        }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) scope.launch {
            try {
                val payload=withContext(Dispatchers.IO) {
                    val inputStream=context.contentResolver.openInputStream(uri) ?: throw IllegalStateException("Nie można odczytać kopii.")
                    inputStream.use { input ->
                        val output=java.io.ByteArrayOutputStream(); val buffer=ByteArray(8192); var total=0
                        while(true) { val n=input.read(buffer); if(n<0) break; total+=n; require(total<=60*1024*1024) { "Plik kopii przekracza limit 60 MB." }; output.write(buffer,0,n) }
                        output.toString(Charsets.UTF_8.name())
                    }
                }
                withContext(Dispatchers.IO) {
                    repo.closeStoresForRestore()
                    automationStore.close()
                    learningStore.close()
                    BackupEngine.restoreSnapshot(context.applicationContext,backupPassword,payload)
                    val restoredRules=AutomationStore(context.applicationContext)
                    restoredRules.rescheduleAll()
                    restoredRules.close()
                }
                status="Przywrócono kopię. Aplikacja uruchomi się ponownie."
                val launch=context.packageManager.getLaunchIntentForPackage(context.packageName)
                launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                if(launch!=null) context.startActivity(launch)
                android.os.Process.killProcess(android.os.Process.myPid())
            } catch(e:Exception) { status=e.message ?: "Przywracanie kopii nie powiodło się." }
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status=if(granted) "Powiadomienia zostały włączone." else "Powiadomienia są wyłączone w ustawieniach Androida."
    }
    fun refreshCommandCenter() {
        scope.launch(Dispatchers.IO) {
            val rules=automationStore.all()
            val due=learningStore.dueCards()
            val diagnostic=DiagnosticsEngine.inspect(context.applicationContext,rules.count { it.enabled })
            withContext(Dispatchers.Main) { automationRules=rules; dueCards=due; diagnosticsText=diagnostic }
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
                            Text("Jeden czat. Wszystkie narzędzia.", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    actions = {
                        Box {
                            IconButton(onClick = { chatMenuExpanded = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Narzędzia czatu")
                            }
                            DropdownMenu(expanded = chatMenuExpanded, onDismissRequest = { chatMenuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Pliki, projekty i zadania") }, leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) }, onClick = { chatMenuExpanded=false; workspaceOpen=true; refreshWorkspace() })
                                DropdownMenuItem(text = { Text("Pamięć AI") }, leadingIcon = { Icon(Icons.Default.Psychology, contentDescription = null) }, onClick = { chatMenuExpanded=false; memoryOpen=true; refreshMemories() })
                                DropdownMenuItem(text = { Text("Profil") }, leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) }, onClick = { chatMenuExpanded=false; profileText=repo.profile.profile(); dateOfBirthText=repo.profile.dateOfBirth()?.toString().orEmpty(); profileOpen=true })
                                DropdownMenuItem(text = { Text("Poznajmy się") }, leadingIcon = { Icon(Icons.Default.Face, contentDescription = null) }, onClick = {
                                    chatMenuExpanded=false
                                    repo.profile.startInterview()
                                    scope.launch { sendMessage("Chcę przejść interaktywną rozmowę poznawczą ASCEND. Zadawaj mi jedno pytanie naraz, poznawaj moje zainteresowania, naukę, cele i preferencje. Zacznij od daty urodzenia, jeśli jeszcze jej nie znasz. Zapisuj tylko bezpieczne odpowiedzi w lokalnym profilu.") }
                                })
                                DropdownMenuItem(text = { Text("Mój plan dnia") }, leadingIcon = { Icon(Icons.Default.Today, contentDescription = null) }, onClick = {
                                    chatMenuExpanded=false
                                    scope.launch { sendMessage("Przygotuj mój plan dnia na podstawie rzeczywistych zadań, celów, kamieni milowych i fiszek. Wybierz maksymalnie trzy priorytety, uwzględnij odpoczynek i nie twórz fikcyjnych obowiązków.") }
                                })
                                DropdownMenuItem(text = { Text("Przegląd dnia") }, leadingIcon = { Icon(Icons.Default.CheckCircleOutline, contentDescription = null) }, onClick = {
                                    chatMenuExpanded=false
                                    scope.launch { sendMessage("Przeprowadź ze mną krótki wieczorny przegląd dnia. Zadawaj jedno pytanie naraz: co faktycznie zrobiłem, co przeszkodziło i jaki jest następny krok. Nie zmieniaj statusów zadań bez mojego potwierdzenia.") }
                                })
                                DropdownMenuItem(text = { Text("Przegląd tygodnia") }, leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) }, onClick = {
                                    chatMenuExpanded=false
                                    scope.launch { sendMessage("Przeprowadź interaktywny przegląd tygodnia, po jednym pytaniu naraz. Pomóż mi ocenić naukę, cele, odpoczynek, mocne strony i przeszkody. Nie wymyślaj statystyk ani dat ukończenia.") }
                                })
                                DropdownMenuItem(text = { Text("Przypomnienia, nauka i kopia") }, leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) }, onClick = { chatMenuExpanded=false; commandCenterOpen=true; refreshWorkspace(); refreshCommandCenter() })
                                DropdownMenuItem(text = { Text("Udostępnij rozmowę") }, leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) }, onClick = {
                                    chatMenuExpanded=false
                                    val transcript=chat.joinToString("\n\n") { item -> (if(item.role=="user") "TY" else "ASCEND AI")+":\n"+item.message }
                                    if(transcript.isNotBlank()) {
                                        val shareIntent=Intent(Intent.ACTION_SEND).apply { type="text/plain"; putExtra(Intent.EXTRA_TEXT,transcript) }
                                        context.startActivity(Intent.createChooser(shareIntent,"Udostępnij rozmowę"))
                                    } else status="Nie ma jeszcze wiadomości do udostępnienia."
                                })
                                DropdownMenuItem(text = { Text("Ustawienia AI") }, leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) }, onClick = { chatMenuExpanded=false; historicalMentorId=preferences.historicalMentorId(); settingsOpen=true })
                                DropdownMenuItem(text = { Text("Wyczyść rozmowę") }, leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) }, onClick = { chatMenuExpanded=false; if(!busy) clearConfirm=true })
                            }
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
                                placeholder = { Text(if (editingMessageId != null) "Edytuj wiadomość i wyślij ponownie…" else "Napisz do swojego AI…") },
                                maxLines = 5,
                                enabled = !busy,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = {
                                    val message = input
                                    scope.launch { sendMessage(message) }
                                })
                            )
                            IconButton(
                                enabled = !busy,
                                onClick = { documentLauncher.launch(arrayOf("application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/*", "application/json", "application/xml")) }
                            ) { Icon(Icons.Default.AttachFile, contentDescription = "Dodaj plik do ASCEND") }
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
                status?.let { message ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        if (lastFailedPrompt != null) {
                            TextButton(onClick = { scope.launch { retryLastPrompt() } }, enabled = !busy) {
                                Text("Ponów")
                            }
                        }
                        IconButton(onClick = { status = null }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Zamknij komunikat")
                        }
                    }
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
                                onEdit = { if (message.role == "user" && !busy) { input = message.message; editingMessageId = message.id } },
                                onCopy = { clipboard.setText(AnnotatedString(message.message)); status = "Skopiowano wiadomość." },
                                onSpeak = { tts?.speak(message.message, TextToSpeech.QUEUE_FLUSH, null, "ascend_reply") },
                                onRegenerate = { scope.launch { regenerateLastAnswer() } },
                                showRegenerate = message.role == "assistant" && chat.lastOrNull()?.id == message.id
                            )
                        }
                        if (busy) {
                            item {
                                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Text("ASCEND odpowiada na żywo", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                        if (streamingText.isNotBlank()) SelectionContainer {
                                            Text(markdownMessage(streamingText), style = MaterialTheme.typography.bodyLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }


    if (commandCenterOpen) {
        AlertDialog(
            onDismissRequest = { commandCenterOpen=false },
            title = { Text("Narzędzia czatu") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max=620.dp).verticalScroll(rememberScrollState()), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text("Wszystkie funkcje dodatkowe są dostępne z rozmowy. Nie ma osobnych ekranów głównych ani zakładek.", style=MaterialTheme.typography.bodySmall)
                    Card {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                            Text("Przegląd", fontWeight=FontWeight.Bold)
                            Text("Otwarte zadania: "+tasks.size+" · Projekty: "+projects.size)
                            Text("Fiszki do powtórki: "+dueCards.size+" · Aktywne przypomnienia: "+automationRules.count { it.enabled })
                            TextButton(onClick={ refreshWorkspace(); refreshCommandCenter() }) { Text("Odśwież dane") }
                        }
                    }
                    Divider()
                    Text("Automatyzacje", style=MaterialTheme.typography.titleSmall, fontWeight=FontWeight.Bold)
                    OutlinedTextField(automationTitle,{automationTitle=it.take(100)},modifier=Modifier.fillMaxWidth(),label={Text("Tytuł przypomnienia")},singleLine=true)
                    OutlinedTextField(automationNote,{automationNote=it.take(500)},modifier=Modifier.fillMaxWidth(),label={Text("Notatka (opcjonalnie)")},singleLine=true)
                    OutlinedTextField(automationDelay,{automationDelay=it.filter { ch -> ch.isDigit() }.take(6)},modifier=Modifier.fillMaxWidth(),label={Text("Za ile minut?")},singleLine=true)
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Checkbox(checked=automationDaily,onCheckedChange={automationDaily=it})
                        Text("Powtarzaj co 24 godziny")
                    }
                    Button(enabled=automationTitle.isNotBlank() && (automationDelay.toLongOrNull() ?: 0L) in 1..525600,onClick={
                        scope.launch(Dispatchers.IO) {
                            try {
                                automationStore.create(automationTitle,automationNote,automationDelay.toLong(),automationDaily)
                                withContext(Dispatchers.Main) { automationTitle=""; automationNote=""; status="Dodano przypomnienie."; refreshCommandCenter() }
                            } catch(e:Exception) {
                                withContext(Dispatchers.Main) { status=e.message ?: "Nie udało się dodać przypomnienia." }
                            }
                        }
                    },modifier=Modifier.fillMaxWidth()) { Text("Dodaj przypomnienie") }
                    if(automationRules.isEmpty()) Text("Nie ma jeszcze przypomnień.",style=MaterialTheme.typography.bodySmall)
                    automationRules.forEach { rule ->
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(rule.title,fontWeight=FontWeight.Medium)
                                Text(if(rule.repeatDaily) "Codziennie" else "Jednorazowo",style=MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick={
                                scope.launch(Dispatchers.IO) {
                                    automationStore.setEnabled(rule.id,!rule.enabled)
                                    refreshCommandCenter()
                                }
                            }) { Text(if(rule.enabled) "Wstrzymaj" else "Wznów") }
                        }
                    }
                    Divider()
                    Text("Nauka i powtórki",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold)
                    if(dueCards.isEmpty()) Text("Nie ma fiszek oczekujących na powtórkę.",style=MaterialTheme.typography.bodySmall)
                    dueCards.take(5).forEach { card ->
                        Card {
                            Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                Text(card.deck,style=MaterialTheme.typography.labelSmall)
                                Text(card.question,fontWeight=FontWeight.SemiBold)
                                Text("Odpowiedź: "+card.answer,style=MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick={
                                        scope.launch(Dispatchers.IO) { learningStore.gradeCard(card.id,2); refreshCommandCenter() }
                                    }) { Text("Trudne") }
                                    Button(onClick={
                                        scope.launch(Dispatchers.IO) { learningStore.gradeCard(card.id,4); refreshCommandCenter() }
                                    }) { Text("Umiem") }
                                }
                            }
                        }
                    }
                    Divider()
                    Text("Kopia zapasowa",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold)
                    Text("Kopia obejmuje czaty, projekty, zadania, dokumenty, pamięć, cele, fiszki, przypomnienia, profil i wybrane ustawienia. Klucz API jest pomijany.",style=MaterialTheme.typography.bodySmall)
                    OutlinedTextField(backupPassword,{backupPassword=it.take(128)},modifier=Modifier.fillMaxWidth(),label={Text("Hasło kopii (min. 10 znaków)")},visualTransformation=PasswordVisualTransformation(),singleLine=true)
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled=backupPassword.length>=10,onClick={backupExportLauncher.launch("ASCEND-backup.json")},modifier=Modifier.weight(1f)) { Text("Eksportuj") }
                        OutlinedButton(enabled=backupPassword.length>=10,onClick={restoreConfirm=true},modifier=Modifier.weight(1f)) { Text("Przywróć") }
                    }
                    Text("Użyj tego samego hasła przy przywracaniu. Kopię możesz przenieść na inne urządzenie.",style=MaterialTheme.typography.labelSmall)
                    Divider()
                    Text("Diagnostyka",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold)
                    Text(diagnosticsText.ifBlank { "Naciśnij Odśwież dane, aby wykonać lokalną kontrolę." },style=MaterialTheme.typography.bodySmall)
                    if(Build.VERSION.SDK_INT>=33 && ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) {
                        OutlinedButton(onClick={ notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },modifier=Modifier.fillMaxWidth()) { Text("Włącz powiadomienia") }
                    }
                }
            },
            confirmButton={ TextButton(onClick={ commandCenterOpen=false }) { Text("Gotowe") } }
        )
    }

    if(restoreConfirm) {
        AlertDialog(
            onDismissRequest={restoreConfirm=false},
            title={Text("Przywrócić kopię?")},
            text={Text("Przywracanie zastąpi obecne czaty, projekty, zadania, dokumenty, pamięć i ustawienia objęte kopią. Najpierw upewnij się, że masz aktualną kopię bieżących danych.")},
            confirmButton={ TextButton(onClick={ restoreConfirm=false; backupImportLauncher.launch(arrayOf("application/json","text/*")) }) { Text("Wybierz kopię") } },
            dismissButton={ TextButton(onClick={restoreConfirm=false}) { Text("Anuluj") } }
        )
    }

    if (workspaceOpen) {
        AlertDialog(
            onDismissRequest = { workspaceOpen = false },
            title = { Text("Przestrzeń robocza") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Projekty", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(projectTitle, { projectTitle = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Nazwa nowego projektu") }, singleLine = true)
                    OutlinedTextField(projectDescription, { projectDescription = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Opis (opcjonalnie)") }, minLines = 2)
                    Button(
                        enabled = projectTitle.isNotBlank(),
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                repo.workspace.createProject(projectTitle, projectDescription)
                                val p = repo.workspace.projects()
                                withContext(Dispatchers.Main) { projects = p; projectTitle = ""; projectDescription = "" }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Utwórz projekt") }
                    if (projects.isEmpty()) Text("Nie ma jeszcze projektów.", style = MaterialTheme.typography.bodySmall)
                    projects.forEach { project ->
                        Card {
                            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(project.title, fontWeight = FontWeight.SemiBold)
                                Text(project.description, style = MaterialTheme.typography.bodySmall)
                                Text("Status: " + project.status + " · ID: " + project.id, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Divider()
                    Text("Zadania", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(taskTitle, { taskTitle = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Nowe zadanie") }, singleLine = true)
                    Button(
                        enabled = taskTitle.isNotBlank(),
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                repo.workspace.createTask(taskTitle)
                                val t = repo.workspace.tasks()
                                withContext(Dispatchers.Main) { tasks = t; taskTitle = "" }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Dodaj zadanie") }
                    if (tasks.isEmpty()) Text("Brak otwartych zadań.", style = MaterialTheme.typography.bodySmall)
                    tasks.forEach { task ->
                        Card {
                            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(task.title, fontWeight = FontWeight.SemiBold)
                                    Text("Priorytet: " + task.priority + " · ID: " + task.id, style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = {
                                    scope.launch(Dispatchers.IO) {
                                        repo.workspace.completeTask(task.id)
                                        val t = repo.workspace.tasks()
                                        withContext(Dispatchers.Main) { tasks = t }
                                    }
                                }) { Text("Gotowe") }
                            }
                        }
                    }
                    Divider()
                    Text("Dokumenty", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Importuj PDF, DOCX, TXT, MD, CSV, JSON, XML lub HTML. ASCEND będzie mógł wyszukiwać i analizować ich treść.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = {
                        documentLauncher.launch(arrayOf("application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/*", "application/json", "application/xml"))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.AttachFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Importuj dokument")
                    }
                    documents.forEach { document ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(document.name + " (ID " + document.id + ")", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = document.mimeType.ifBlank { "text/plain" }
                                    putExtra(Intent.EXTRA_TEXT, document.content)
                                }
                                context.startActivity(Intent.createChooser(share, "Udostępnij dokument"))
                            }) { Icon(Icons.Default.Share, contentDescription = "Udostępnij dokument") }
                            IconButton(onClick = {
                                scope.launch(Dispatchers.IO) {
                                    repo.workspace.deleteDocument(document.id)
                                    val updated = repo.workspace.documents()
                                    withContext(Dispatchers.Main) { documents = updated }
                                }
                            }) { Icon(Icons.Default.DeleteOutline, contentDescription = "Usuń dokument") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { workspaceOpen = false }) { Text("Zamknij") } }
        )
    }

    if (profileOpen) {
        AlertDialog(
            onDismissRequest = { profileOpen = false },
            title = { Text("Profil użytkownika") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Profil jest przechowywany na tym urządzeniu. Tekst profilu i sam wiek są dołączane do zapytań AI. Data ustawiona tutaj pozostaje lokalna. Gdy wpiszesz ją w czacie, ta jedna wiadomość trafi do wybranego dostawcy, a później zostanie pominięta w historii kontekstu. Nie wpisuj adresu, telefonu, haseł ani sekretów.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("Aktualny wiek: ${repo.profile.currentAge()} lat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = dateOfBirthText,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Data urodzenia") },
                        placeholder = { Text("Nie podano") }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = {
                            val initial = repo.profile.dateOfBirth() ?: LocalDate.now().minusYears(13)
                            DatePickerDialog(
                                context,
                                { _, year, month, day -> dateOfBirthText = LocalDate.of(year, month + 1, day).toString() },
                                initial.year, initial.monthValue - 1, initial.dayOfMonth
                            ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
                        }) { Text("Ustaw urodziny") }
                        TextButton(onClick = { dateOfBirthText = "" }) { Text("Usuń datę") }
                    }
                    val previewAge = dateOfBirthText.takeIf { it.isNotBlank() }?.let {
                        runCatching { java.time.Period.between(LocalDate.parse(it), LocalDate.now()).years }.getOrNull()
                    }
                    Text(
                        if (previewAge == null) "Bez daty urodzenia ASCEND korzysta z podanego wieku 13 lat."
                        else "Po zapisaniu ASCEND będzie automatycznie obliczać Twój wiek: $previewAge lat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = profileText,
                        onValueChange = { profileText = it.take(5_000) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Co ASCEND powinien o Tobie wiedzieć?") },
                        minLines = 8,
                        maxLines = 14
                    )
                    Text(
                        "Nie wpisuj haseł, kluczy API, adresu domowego ani innych danych, których nie chcesz wysyłać do dostawcy modelu.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        repo.profile.saveProfile(profileText)
                        if (dateOfBirthText.isBlank()) repo.profile.clearDateOfBirth()
                        else repo.profile.saveDateOfBirth(LocalDate.parse(dateOfBirthText))
                        status = "Profil zapisany lokalnie. Wiek jest obliczany automatycznie."
                        profileOpen = false
                    }.onFailure { status = it.message ?: "Nie udało się zapisać profilu." }
                }) { Text("Zapisz profil") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { profileClearConfirm = true }) { Text("Wyczyść") }
                    TextButton(onClick = { profileOpen = false }) { Text("Zamknij") }
                }
            }
        )
    }

    if (profileClearConfirm) {
        AlertDialog(
            onDismissRequest = { profileClearConfirm = false },
            title = { Text("Usunąć profil?") },
            text = { Text("Zapisane informacje o Tobie zostaną usunięte z pamięci aplikacji.") },
            confirmButton = {
                TextButton(onClick = {
                    repo.profile.clearProfile()
                    profileText = ""
                    profileClearConfirm = false
                    profileOpen = false
                    status = "Profil został usunięty."
                }) { Text("Usuń profil") }
            },
            dismissButton = { TextButton(onClick = { profileClearConfirm = false }) { Text("Anuluj") } }
        )
    }

    if (settingsOpen) {
        AlertDialog(
            onDismissRequest = { historicalMentorId=preferences.historicalMentorId(); settingsOpen = false },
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
                    Text("Dodatkowi dostawcy AI", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Włącz dostawcę i wpisz jego własny klucz. Każdy klucz jest szyfrowany osobno. Przy kilku aktywnych dostawcach ASCEND może przełączyć się na kolejny, ale obsługa narzędzi działa obecnie w trybie OpenRouter.", style = MaterialTheme.typography.bodySmall)
                    repo.providerSettings.configs().filter { it.id != "openrouter" }.forEach { provider ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = providerEnabled[provider.id] == true, onCheckedChange = { enabled ->
                                providerEnabled = providerEnabled + (provider.id to enabled)
                            })
                            Text(provider.displayName, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.weight(1f))
                            Text(if (repo.secrets.hasProviderKey(provider.id)) "Klucz zapisany" else "Brak klucza", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedTextField(
                            value = providerKeys[provider.id].orEmpty(),
                            onValueChange = { value -> providerKeys = providerKeys + (provider.id to value.take(512)) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Klucz " + provider.displayName) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Identyfikator modelu") },
                        singleLine = true
                    )
                    Divider()
                    Text("Kontrola generowania", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Głębokość kontekstu: ${historyMessages.toInt()} ostatnich wiadomości", style = MaterialTheme.typography.bodySmall)
                    Slider(value = historyMessages, onValueChange = { historyMessages = it }, valueRange = 4f..40f, steps = 8)
                    Text("Budżet historii: ${historyCharacters.toInt()} znaków", style = MaterialTheme.typography.bodySmall)
                    Slider(value = historyCharacters, onValueChange = { historyCharacters = it }, valueRange = 8_000f..80_000f, steps = 8)
                    Text("Maksymalna długość odpowiedzi: ${responseTokens.toInt()} tokenów", style = MaterialTheme.typography.bodySmall)
                    Slider(value = responseTokens, onValueChange = { responseTokens = it }, valueRange = 512f..8_192f, steps = 14)
                    Text("Kreatywność: ${String.format(java.util.Locale.US, "%.1f", temperature)}", style = MaterialTheme.typography.bodySmall)
                    Slider(value = temperature, onValueChange = { temperature = it }, valueRange = 0f..1.5f, steps = 14)
                    Text("Większy kontekst i dłuższe odpowiedzi mogą zwiększyć koszt zapytań.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Divider()
                    Text("Historyczny mentor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    val selectedMentor = HistoricalMentorEngine.find(historicalMentorId)
                    OutlinedButton(
                        onClick = { mentorDropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Wybrano: ${selectedMentor.name}")
                    }
                    DropdownMenu(
                        expanded = mentorDropdownExpanded,
                        onDismissRequest = { mentorDropdownExpanded = false }
                    ) {
                        HistoricalMentorEngine.all().forEach { mentor ->
                            DropdownMenuItem(
                                text = { Text(mentor.name + " · " + mentor.focus) },
                                onClick = {
                                    historicalMentorId = mentor.id
                                    mentorDropdownExpanded = false
                                }
                            )
                        }
                    }
                    Text(selectedMentor.description, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Mentor to symulacja oparta na źródłach i realiach epoki, nie prawdziwy kontakt z postacią. Wybór zostanie zapisany lokalnie.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    Divider()
                    Text("Automatyczny dobór modeli", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Puste pole oznacza użycie głównego modelu. Wpisz identyfikatory modeli obsługujących tool calling.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = learningModel,
                        onValueChange = { learningModel = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Model do nauki (opcjonalnie)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = researchModel,
                        onValueChange = { researchModel = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Model do researchu (opcjonalnie)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = analysisModel,
                        onValueChange = { analysisModel = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Model do analizy (opcjonalnie)") },
                        singleLine = true
                    )
                    Divider()
                    Text("Uprawnienia narzędzi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Wyłączaj możliwości, z których ASCEND nie ma korzystać. Zmiany zapisują się od razu.", style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = allowWebSearch, onCheckedChange = { allowWebSearch = it; repo.permissions.setEnabled("web_search", it) })
                        Text("Wyszukiwanie w internecie")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = allowFileAccess, onCheckedChange = { allowFileAccess = it; repo.permissions.setEnabled("file_access", it) })
                        Text("Dostęp do zaimportowanych plików")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = allowMemoryWrite, onCheckedChange = { allowMemoryWrite = it; repo.permissions.setEnabled("memory_write", it) })
                        Text("Zapisywanie informacji w pamięci")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = allowProfileWrite, onCheckedChange = { allowProfileWrite = it; repo.permissions.setEnabled("profile_write", it) })
                        Text("Uzupełnianie profilu przez czat")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = allowPlannerWrite, onCheckedChange = { allowPlannerWrite = it; repo.permissions.setEnabled("planner_write", it) })
                        Text("Zmiany w celach, zadaniach, projektach, nauce i przypomnieniach")
                    }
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
                        providerKeys.forEach { (providerId, key) ->
                            if (key.isNotBlank()) repo.secrets.saveProviderKey(providerId, key.trim())
                        }
                        repo.providerSettings.configs().filter { it.id != "openrouter" }.forEach { config ->
                            repo.providerSettings.save(config.copy(enabled = providerEnabled[config.id] == true))
                        }
                        preferences.saveModel(model)
                        preferences.saveHistoryMessages(historyMessages.toInt())
                        preferences.saveHistoryCharacters(historyCharacters.toInt())
                        preferences.saveResponseTokens(responseTokens.toInt())
                        preferences.saveTemperature(temperature.toDouble())
                        preferences.saveInstructions(instructions)
                        preferences.saveHistoricalMentorId(historicalMentorId)
                        preferences.saveAgentModel("LEARNING", learningModel)
                        preferences.saveAgentModel("RESEARCH", researchModel)
                        preferences.saveAgentModel("ANALYSIS", analysisModel)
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
                    TextButton(onClick = { historicalMentorId=preferences.historicalMentorId(); settingsOpen = false }) { Text("Zamknij") }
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
                    OutlinedTextField(memoryTitle, { memoryTitle = it.take(160) }, modifier = Modifier.fillMaxWidth(), label = { Text("Tytuł wspomnienia") }, singleLine = true)
                    OutlinedTextField(memoryContent, { memoryContent = it.take(5_000) }, modifier = Modifier.fillMaxWidth(), label = { Text("Co AI ma pamiętać?") }, minLines = 2)
                    Button(
                        enabled = memoryTitle.isNotBlank() && memoryContent.isNotBlank(),
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val currentId = editingMemoryId
                                    if (currentId == null) repo.memory.add(memoryTitle, memoryContent)
                                    else repo.memory.update(currentId, memoryTitle, memoryContent)
                                    val updated = repo.memory.all()
                                    withContext(Dispatchers.Main) {
                                        memories = updated
                                        memoryTitle = ""
                                        memoryContent = ""
                                        editingMemoryId = null
                                        status = "Zapisano zmianę w pamięci."
                                    }
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        status = e.message ?: "Nie udało się zapisać pamięci."
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (editingMemoryId == null) "Zapisz w pamięci" else "Zapisz zmiany") }
                    Divider()
                    if (memories.isEmpty()) Text("Pamięć jest na razie pusta.")
                    memories.forEach { memory ->
                        Card {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(memory.title, fontWeight = FontWeight.SemiBold)
                                Text(memory.content, style = MaterialTheme.typography.bodySmall)
                                Row {
                                    TextButton(onClick = {
                                        memoryTitle = memory.title
                                        memoryContent = memory.content
                                        editingMemoryId = memory.id
                                    }) { Text("Edytuj") }
                                    TextButton(onClick = {
                                        scope.launch(Dispatchers.IO) {
                                            repo.memory.delete(memory.id)
                                            val updated = repo.memory.all()
                                            withContext(Dispatchers.Main) {
                                                memories = updated
                                                if (editingMemoryId == memory.id) {
                                                    editingMemoryId = null
                                                    memoryTitle = ""
                                                    memoryContent = ""
                                                }
                                            }
                                        }
                                    }) { Text("Usuń") }
                                }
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
            title = { Text("Wyczyścić tę rozmowę?") },
            text = { Text("Wszystkie wiadomości z głównego czatu zostaną usunięte. Profil, pamięć i ustawienia pozostaną bez zmian.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch(Dispatchers.IO) {
                        repo.db.clearChat(activeConversationId)
                        withContext(Dispatchers.Main) { chat = emptyList(); status = null; clearConfirm = false }
                    }
                }) { Text("Wyczyść czat") }
            },
            dismissButton = { TextButton(onClick = { clearConfirm = false }) { Text("Anuluj") } }
        )
    }
}

@Composable
private fun ChatMessageCard(
    item: ChatItem,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onRegenerate: () -> Unit,
    showRegenerate: Boolean
) {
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
                if (isUser) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edytuj wiadomość", modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Kopiuj", modifier = Modifier.size(18.dp))
                }
                if (!isUser) {
                    IconButton(onClick = onSpeak, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Odczytaj", modifier = Modifier.size(18.dp))
                    }
                    if (showRegenerate) {
                        IconButton(onClick = onRegenerate, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Refresh, contentDescription = "Wygeneruj ponownie", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            SelectionContainer { Text(markdownMessage(item.message), style = MaterialTheme.typography.bodyLarge) }
        }
    }
}
