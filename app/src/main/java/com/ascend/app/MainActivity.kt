package com.ascend.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ascend.app.daily.ReminderScheduler
import com.ascend.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AscendApp() }
    }
}

private enum class Tab(val title: String) { CORE("CORE"), DAILY("Dzień"), PROJECTS("Projekty"), LEARNING("Nauka"), MORE("Więcej") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AscendApp() {
    val context = LocalContext.current
    val repo = remember { AscendRepository(context.applicationContext) }
    val preferences = remember { AscendPreferences(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(Tab.CORE) }
    var subpage by remember { mutableStateOf("Research") }
    var tasks by remember { mutableStateOf(emptyList<TaskItem>()) }
    var projects by remember { mutableStateOf(emptyList<ProjectItem>()) }
    var notes by remember { mutableStateOf(emptyList<NoteItem>()) }
    var chat by remember { mutableStateOf(emptyList<ChatItem>()) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var model by remember { mutableStateOf(preferences.model()) }
    var editingTaskId by remember { mutableStateOf<Long?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var showMilestoneAdd by remember { mutableStateOf(false) }
    var milestoneProjectId by remember { mutableStateOf(0L) }
    var milestoneDependency by remember { mutableStateOf<Long?>(null) }
    var addTitle by remember { mutableStateOf("") }
    var addDetail by remember { mutableStateOf("") }
    var addDue by remember { mutableStateOf("") }
    var apiKeyInput by remember { mutableStateOf("") }
    var councilChoice by remember { mutableStateOf("Józef Piłsudski") }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    fun refresh() {
        scope.launch(Dispatchers.IO) {
            val t = repo.db.tasks(); val p = repo.db.projects(); val n = repo.db.notes(); val c = repo.db.chat()
            withContext(Dispatchers.Main) { tasks=t; projects=p; notes=n; chat=c }
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        refresh()
        ReminderScheduler.schedule(context)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        tts = TextToSpeech(context) { code -> if (code == TextToSpeech.SUCCESS) tts?.language = Locale("pl","PL") }
    }
    DisposableEffect(Unit) { onDispose { tts?.shutdown() } }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) input = spoken
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF8DAAFF), secondary = androidx.compose.ui.graphics.Color(0xFF8EDBC3))) {
        Scaffold(
            topBar = { TopAppBar(title = { Column { Text("ASCEND", fontWeight = FontWeight.Bold); Text("Personal AI Operating System", style = MaterialTheme.typography.labelSmall) } }) },
            bottomBar = {
                NavigationBar {
                    Tab.entries.forEach { item ->
                        val icon = when(item) { Tab.CORE -> Icons.Default.AutoAwesome; Tab.DAILY -> Icons.Default.Today; Tab.PROJECTS -> Icons.Default.TrackChanges; Tab.LEARNING -> Icons.Default.School; Tab.MORE -> Icons.Default.MoreHoriz }
                        NavigationBarItem(selected = tab == item, onClick = { tab=item }, icon = { Icon(icon, null) }, label = { Text(item.title) })
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=16.dp)) {
                status?.let { Text(it, color=MaterialTheme.colorScheme.primary, modifier=Modifier.padding(vertical=6.dp)) }
                when(tab) {
                    Tab.CORE -> {
                        Text("Twój asystent", style=MaterialTheme.typography.headlineMedium, modifier=Modifier.padding(vertical=12.dp))
                        LazyColumn(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            if(chat.isEmpty()) item { InfoCard("CORE 3.0", "Rozmowa, planowanie, nauka i projekty. Dodaj klucz OpenRouter w Więcej → Ustawienia, aby włączyć AI.") }
                            items(chat) { item -> ChatBubble(item, tts) }
                        }
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            OutlinedTextField(input, {input=it}, Modifier.weight(1f), placeholder={Text("Napisz do CORE…")}, maxLines=4)
                            IconButton(onClick={
                                val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE,"pl-PL")
                                }
                                runCatching { speechLauncher.launch(intent) }.onFailure { status="Rozpoznawanie mowy nie jest dostępne na tym urządzeniu." }
                            }) { Icon(Icons.Default.Mic,"Dyktuj") }
                            IconButton(enabled=!busy && input.isNotBlank(), onClick={
                                val prompt=input.trim(); input=""; busy=true; status=null
                                scope.launch {
                                    withContext(Dispatchers.IO) { repo.db.addChat("user",prompt) }
                                    refresh()
                                    try {
                                        val answer=repo.ask(prompt,model)
                                        withContext(Dispatchers.IO) { repo.db.addChat("assistant",answer) }
                                        status=null
                                    } catch(e:Exception) { status=e.message ?: "Nie udało się połączyć z AI." }
                                    refresh(); busy=false
                                }
                            }) { Icon(Icons.Default.Send,"Wyślij") }
                        }
                        if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    Tab.DAILY -> {
                        Header("Plan dnia", "Zadania zapisują się lokalnie na urządzeniu.")
                        Button(onClick={editingTaskId=null;showAdd=true; addTitle=""; addDetail=""; addDue=""}) { Icon(Icons.Default.Add,null); Spacer(Modifier.width(6.dp)); Text("Dodaj zadanie") }
                        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            items(tasks) { task ->
                                Card { Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment=Alignment.CenterVertically) {
                                    Checkbox(task.done,{done -> scope.launch(Dispatchers.IO){repo.db.toggleTask(task.id,done); refresh()}})
                                    Column(Modifier.weight(1f)) { Text(task.title, fontWeight=FontWeight.SemiBold); if(task.detail.isNotBlank()) Text(task.detail, style=MaterialTheme.typography.bodySmall); if(task.due.isNotBlank()) Text("Termin: ${task.due}", style=MaterialTheme.typography.labelSmall) }
                                    IconButton(onClick={editingTaskId=task.id;addTitle=task.title;addDetail=task.detail;addDue=task.due;showAdd=true}) { Icon(Icons.Default.Edit,"Edytuj zadanie") }
                                    IconButton(onClick={scope.launch(Dispatchers.IO){repo.db.deleteTask(task.id);refresh()}}) { Icon(Icons.Default.Delete,"Usuń") }
                                } }
                            }
                        }
                    }
                    Tab.PROJECTS -> {
                        Header("Projekty", "Rozbijaj cele na mierzalny postęp.")
                        Button(onClick={showAdd=true; addTitle=""; addDetail=""}) { Icon(Icons.Default.Add,null); Spacer(Modifier.width(6.dp)); Text("Nowy projekt") }
                        LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            items(projects) { project ->
                                Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                    Text(project.title, style=MaterialTheme.typography.titleMedium)
                                    if(project.detail.isNotBlank()) Text(project.detail)
                                    val milestones = repo.db.milestones(project.id)
                                    Text("Etapy projektu",style=MaterialTheme.typography.labelLarge)
                                    milestones.forEach { milestone ->
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            Checkbox(checked=milestone.done,onCheckedChange={done ->
                                                val changed=repo.db.toggleMilestone(milestone.id,done)
                                                status=if(changed) null else "Najpierw ukończ etap, od którego zależy ten krok."
                                                refresh()
                                            })
                                            Column(Modifier.weight(1f)) {
                                                Text(milestone.title)
                                                if(milestone.detail.isNotBlank()) Text(milestone.detail,style=MaterialTheme.typography.bodySmall)
                                            }
                                            IconButton(onClick={repo.db.deleteMilestone(milestone.id);refresh()}) { Icon(Icons.Default.Delete,"Usuń etap") }
                                        }
                                    }
                                    TextButton(onClick={milestoneProjectId=project.id;showMilestoneAdd=true;milestoneDependency=milestones.lastOrNull()?.id}) {
                                        Icon(Icons.Default.Add,null); Text("Dodaj etap")
                                    }
                                    LinearProgressIndicator(progress={if(milestones.isEmpty()) project.progress/100f else milestones.count{it.done}.toFloat()/milestones.size}, modifier=Modifier.fillMaxWidth())
                                    Row(verticalAlignment=Alignment.CenterVertically) {
                                        Text("${project.progress}%")
                                        Slider(project.progress.toFloat(),{v -> scope.launch(Dispatchers.IO){repo.db.setProjectProgress(project.id,v.toInt());refresh()}},Modifier.weight(1f))
                                        IconButton(onClick={scope.launch(Dispatchers.IO){repo.db.deleteProject(project.id);refresh()}}) { Icon(Icons.Default.Delete,"Usuń") }
                                    }
                                } }
                            }
                        }
                    }
                    Tab.LEARNING -> LearningScreen(repo, model)
                    Tab.MORE -> {
                        Header("Więcej", "Dodatkowe narzędzia ASCEND.")
                        LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            item { Button(onClick={subpage="Skupienie i postępy"},Modifier.fillMaxWidth()) { Icon(Icons.Default.Timer,null); Text("  Skupienie i postępy") } }
                            item { Button(onClick={subpage="Research"},Modifier.fillMaxWidth()) { Icon(Icons.Default.Search,null); Text("  Research i notatki") } }
                            item { Button(onClick={subpage="Pamięć"},Modifier.fillMaxWidth()) { Icon(Icons.Default.Psychology,null); Text("  Pamięć CORE") } }
                            item { Button(onClick={subpage="Powtórki"},Modifier.fillMaxWidth()) { Icon(Icons.Default.Replay,null); Text("  Powtórki i fiszki") } }
                            item { Button(onClick={subpage="Kopie zapasowe"},Modifier.fillMaxWidth()) { Icon(Icons.Default.Backup,null); Text("  Kopie zapasowe") } }
                            item { Button(onClick={subpage="Rada Historyczna"},Modifier.fillMaxWidth()) { Icon(Icons.Default.AccountBalance,null); Text("  Rada Historyczna") } }
                            item { Button(onClick={subpage="Ustawienia"},Modifier.fillMaxWidth()) { Icon(Icons.Default.Settings,null); Text("  Ustawienia AI i bezpieczeństwo") } }
                            item {
                                when(subpage) {
                                    "Skupienie i postępy" -> FocusProgressScreen(repo,model)
                                    "Research" -> ResearchScreen(repo)
                                    "Pamięć" -> MemoryScreen(repo)
                                    "Powtórki" -> ReviewScreen(repo)
                                    "Kopie zapasowe" -> BackupScreen(repo)
                                    "Rada Historyczna" -> {
                                        Header("Rada Historyczna", "Wybierz perspektywę. To współczesna rekonstrukcja poglądów, nie autentyczne wypowiedzi.")
                                        val people=listOf("Józef Piłsudski","Marek Aureliusz","Leonardo da Vinci","Niccolò Machiavelli","Benjamin Franklin","Winston Churchill","Maria Skłodowska-Curie","Mikołaj Kopernik")
                                        people.forEach { name -> FilterChip(selected=councilChoice==name,onClick={councilChoice=name},label={Text(name)}) }
                                        InfoCard(councilChoice, "Rada Historyczna będzie analizować problem przez pryzmat epoki, znanych działań i udokumentowanych poglądów tej postaci. Nie przypisuje jej wymyślonych cytatów.")
                                        OutlinedTextField(input,{input=it},Modifier.fillMaxWidth(),label={Text("Temat do analizy")})
                                        Button(enabled=input.isNotBlank(),onClick={val q="Przeanalizuj temat z perspektywy historycznej postaci: $councilChoice. Temat: $input. Oddziel fakty historyczne od ostrożnej rekonstrukcji."; input=q; tab=Tab.CORE}) { Text("Przekaż temat do CORE") }
                                    }
                                    else -> {
                                        Header("Ustawienia", "Klucz API jest szyfrowany lokalnie przez Android Keystore.")
                                        OutlinedTextField(apiKeyInput,{apiKeyInput=it},Modifier.fillMaxWidth(),label={Text("Klucz OpenRouter")},singleLine=true,visualTransformation=PasswordVisualTransformation())
                                        OutlinedTextField(model,{model=it},Modifier.fillMaxWidth(),label={Text("Identyfikator modelu")},singleLine=true)
                                        Button(enabled=model.isNotBlank(),onClick={if(apiKeyInput.isNotBlank()) repo.secrets.saveApiKey(apiKeyInput);preferences.saveModel(model);apiKeyInput="";status="Zapisano ustawienia lokalnie."}) { Text("Zapisz ustawienia") }
                                        Text("Klucza nie wpisuj do GitHuba ani do rozmowy. W razie błędu sprawdź dostępność modelu i limit dostawcy.",style=MaterialTheme.typography.bodySmall)
                                        TextButton(onClick={repo.secrets.saveApiKey("");status="Usunięto zapisany klucz."}) { Text("Usuń zapisany klucz") }
                                        TextButton(onClick={scope.launch(Dispatchers.IO){repo.db.clearChat();refresh()}}) { Text("Wyczyść historię CORE") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if(showMilestoneAdd) {
        var title by remember { mutableStateOf("") }
        var detail by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest={showMilestoneAdd=false},title={Text("Nowy etap projektu")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(title,{title=it},label={Text("Nazwa etapu")})
            OutlinedTextField(detail,{detail=it},label={Text("Opis")})
            Text(if(milestoneDependency==null) "Brak zależności" else "Nowy etap będzie zależny od poprzedniego etapu.")
        }},confirmButton={TextButton(enabled=title.isNotBlank(),onClick={repo.db.addMilestone(milestoneProjectId,title,detail,dependsOn=milestoneDependency);showMilestoneAdd=false;refresh()}){Text("Dodaj")}},dismissButton={TextButton(onClick={showMilestoneAdd=false}){Text("Anuluj")}})
    }

    if(showAdd) {
        val isProject = tab == Tab.PROJECTS
        val isNote = tab == Tab.MORE && subpage=="Research"
        val isTaskEdit = editingTaskId != null
        AlertDialog(
            onDismissRequest={showAdd=false},
            title={Text(when { isProject -> "Nowy projekt"; isNote -> "Nowa notatka"; isTaskEdit -> "Edytuj zadanie"; else -> "Nowe zadanie" })},
            text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(addTitle,{addTitle=it},label={Text("Tytuł")})
                OutlinedTextField(addDetail,{addDetail=it},label={Text(if(isNote) "Treść" else "Opis")})
                if(isNote) OutlinedTextField(addDue,{addDue=it},label={Text("Adres źródła (opcjonalnie)")})
                else if(!isProject) OutlinedTextField(addDue,{addDue=it},label={Text("Termin (np. 2026-12-20)")})
            }},
            confirmButton={ TextButton(enabled=addTitle.isNotBlank(),onClick={
                scope.launch(Dispatchers.IO) {
                    when { isProject -> repo.db.addProject(addTitle,addDetail); isNote -> repo.db.addNote(addTitle,addDetail,addDue); isTaskEdit -> repo.db.updateTask(editingTaskId!!,addTitle,addDetail,addDue); else -> repo.db.addTask(addTitle,addDetail,addDue) }
                    refresh()
                }
                editingTaskId=null
                showAdd=false
            }) { Text("Zapisz") } },
            dismissButton={TextButton(onClick={showAdd=false}) { Text("Anuluj") }}
        )
    }
}

@Composable private fun Header(title:String, subtitle:String) {
    Column(Modifier.padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(title,style=MaterialTheme.typography.headlineMedium)
        Text(subtitle,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable private fun InfoCard(title:String, body:String) {
    Card { Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) { Text(title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold); Text(body) } }
}
@Composable private fun ChatBubble(item:ChatItem, tts: TextToSpeech?) {
    Card(colors=CardDefaults.cardColors(containerColor=if(item.role=="user") MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(if(item.role=="user") "TY" else "ASCEND",style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Bold)
            Text(item.message)
            if(item.role=="assistant") TextButton(onClick={tts?.speak(item.message,TextToSpeech.QUEUE_FLUSH,null,"ascend_reply")}) { Text("Odczytaj odpowiedź") }
        }
    }
}
