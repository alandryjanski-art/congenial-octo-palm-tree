package com.ascend.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ascend.app.data.AscendRepository
import com.ascend.app.data.FocusSession
import com.ascend.app.focus.FocusAnalytics
import com.ascend.app.focus.FocusTimerState
import com.ascend.app.focus.FocusTimerStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private data class FocusProgressSnapshot(
    val sessions: List<FocusSession>,
    val tasks: List<com.ascend.app.data.TaskItem>,
    val projects: List<com.ascend.app.data.ProjectItem>,
    val dueReviews: Int
)

@Composable
fun FocusProgressScreen(repo: AscendRepository, model: String) {
    val context = LocalContext.current
    val timerStore = remember { FocusTimerStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var timer by remember(timerStore) { mutableStateOf(timerStore.load()) }
    var sessions by remember { mutableStateOf(emptyList<FocusSession>()) }
    var tasks by remember { mutableStateOf(emptyList<com.ascend.app.data.TaskItem>()) }
    var projects by remember { mutableStateOf(emptyList<com.ascend.app.data.ProjectItem>()) }
    var dueReviews by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var weeklyInsight by remember { mutableStateOf<String?>(null) }
    var insightBusy by remember { mutableStateOf(false) }

    suspend fun refreshData() {
        val snapshot = withContext(Dispatchers.IO) {
            FocusProgressSnapshot(
                sessions = repo.db.focusSessions(1_000),
                tasks = repo.db.tasks(),
                projects = repo.db.projects(),
                dueReviews = repo.db.dueReviewCards().size
            )
        }
        sessions = snapshot.sessions
        tasks = snapshot.tasks
        projects = snapshot.projects
        dueReviews = snapshot.dueReviews
    }

    suspend fun finishSession() {
        if (saving) return
        val current = timer
        saving = true
        try {
            if (current.startedAt > 0L && current.elapsedSeconds >= 60) {
                withContext(Dispatchers.IO) {
                    repo.db.addFocusSession(
                        current.label.trim().take(80),
                        current.elapsedSeconds.coerceAtMost(14_400),
                        current.startedAt
                    )
                }
                refreshData()
                status = "Sesja zapisana w historii."
            } else {
                status = "Sesja krótsza niż minuta nie została zapisana."
            }
        } catch (e: Exception) {
            status = e.message ?: "Nie udało się zapisać sesji."
        } finally {
            timer = FocusTimerState(selectedMinutes = current.selectedMinutes)
            saving = false
        }
    }

    LaunchedEffect(Unit) { refreshData() }
    LaunchedEffect(timer) { timerStore.save(timer) }

    // The timer is persisted locally and catches up from its last tick when
    // this screen is reopened, including after switching tabs or restarting.
    LaunchedEffect(timer.running) {
        while (timer.running) {
            if (timer.remainingSeconds <= 0) {
                finishSession()
                break
            }
            delay(1_000)
            val latest = timer
            if (latest.running) {
                timer = latest.advanceTo(System.currentTimeMillis())
            }
        }
    }

    val summary = remember(sessions) { FocusAnalytics.summarize(sessions) }
    val projectProgress = if (projects.isEmpty()) 0 else projects.map { it.progress }.average().toInt()
    val completedTasks = tasks.count { it.done }
    val totalMinutes = summary.totalSeconds / 60
    val todayMinutes = summary.todaySeconds / 60

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Skupienie i postępy", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "Jedno miejsce do pracy w skupieniu i uczciwego sprawdzania postępów. Statystyki obejmują ostatnie 7 dni.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("TRYB SKUPIENIA", style = MaterialTheme.typography.labelLarge)
                Text(
                    "%02d:%02d".format(timer.remainingSeconds / 60, timer.remainingSeconds % 60),
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Czas pracy: ${timer.elapsedSeconds / 60} min ${timer.elapsedSeconds % 60} s",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = timer.label,
                    onValueChange = { timer = timer.copy(label = it.take(80)) },
                    enabled = timer.startedAt == 0L && !saving,
                    label = { Text("Nad czym pracujesz?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(25, 50, 90).forEach { minutes ->
                        FilterChip(
                            selected = timer.selectedMinutes == minutes,
                            onClick = {
                                timer = timer.copy(
                                    selectedMinutes = minutes,
                                    remainingSeconds = minutes * 60,
                                    lastUpdatedAt = System.currentTimeMillis()
                                )
                            },
                            enabled = timer.startedAt == 0L && !saving,
                            label = { Text("${minutes} min") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !saving,
                        onClick = {
                            val now = System.currentTimeMillis()
                            timer = if (timer.startedAt == 0L) {
                                timer.copy(
                                    startedAt = now,
                                    elapsedSeconds = 0,
                                    remainingSeconds = timer.selectedMinutes * 60,
                                    running = true,
                                    lastUpdatedAt = now
                                )
                            } else {
                                timer.copy(running = !timer.running, lastUpdatedAt = now)
                            }
                            status = null
                        }
                    ) {
                        Text(when {
                            timer.running -> "Pauza"
                            timer.startedAt > 0L -> "Wznów"
                            else -> "Start"
                        })
                    }
                    OutlinedButton(
                        enabled = timer.startedAt > 0L && !saving,
                        onClick = {
                            timer = timer.copy(running = false, lastUpdatedAt = System.currentTimeMillis())
                            scope.launch { finishSession() }
                        }
                    ) { Text("Zakończ i zapisz") }
                }
                if (timer.startedAt > 0L && !timer.running) {
                    TextButton(
                        enabled = !saving,
                        onClick = {
                            timer = FocusTimerState(selectedMinutes = timer.selectedMinutes)
                            status = "Bieżąca sesja została odrzucona."
                        }
                    ) { Text("Odrzuć sesję i zresetuj timer") }
                }
                if (timer.running) LinearProgressIndicator(
                    progress = { timer.elapsedSeconds.toFloat() / (timer.selectedMinutes * 60).coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth()
                )
                status?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            }
        }

        Text("Twój tydzień", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("Skupienie", "${totalMinutes / 60} h ${totalMinutes % 60} min", Modifier.weight(1f))
            MetricCard("Dzisiaj", "$todayMinutes min", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("Sesje", summary.sessionCount.toString(), Modifier.weight(1f))
            MetricCard("Aktywne dni", "${summary.activeDays}/7", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("Zadania", "$completedTasks/${tasks.size}", Modifier.weight(1f))
            MetricCard("Postęp projektów", "$projectProgress%", Modifier.weight(1f))
        }
        MetricCard("Powtórki na dziś", dueReviews.toString(), Modifier.fillMaxWidth())

        Card {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Przegląd tygodnia z CORE", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Raport wysyła podane tu statystyki. Standardowy kontekst CORE może dodatkowo zawierać pasujące wspomnienia z Twojej pamięci; nie dołącza nazw zadań, treści notatek ani historii czatu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    enabled = !insightBusy,
                    onClick = {
                        insightBusy = true
                        weeklyInsight = null
                        val prompt = """
                            Przygotuj krótki, życzliwy i konkretny przegląd tygodnia dla ucznia.
                            Oprzyj się na tych danych zbiorczych:
                            czas skupienia: $totalMinutes minut; dzisiaj: $todayMinutes minut;
                            liczba sesji: ${summary.sessionCount}; dni z aktywnością: ${summary.activeDays};
                            ukończone zadania: $completedTasks z ${tasks.size};
                            średni postęp projektów: $projectProgress%;
                            fiszki oczekujące na dziś: $dueReviews.
                            Podaj jedną rzecz, która idzie dobrze, jeden obszar do poprawy i trzy małe kroki na kolejny tydzień.
                            Nie oceniaj wartości ucznia, nie wywołuj presji i nie wymyślaj danych.
                        """.trimIndent()
                        scope.launch {
                            try {
                                weeklyInsight = repo.askStandalone(prompt, model)
                            } catch (e: Exception) {
                                status = e.message ?: "Nie udało się przygotować przeglądu."
                            } finally {
                                insightBusy = false
                            }
                        }
                    }
                ) { Text(if (insightBusy) "CORE analizuje…" else "Przygotuj mój przegląd") }
                if (insightBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
                weeklyInsight?.let { Text(it) }
            }
        }

        Text("Ostatnie sesje", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (sessions.isEmpty()) {
            Text("Nie ma jeszcze zapisanych sesji. Pierwszą możesz rozpocząć wyżej.")
        } else {
            sessions.take(8).forEach { session ->
                Card {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(session.label.ifBlank { "Sesja skupienia" }, fontWeight = FontWeight.SemiBold)
                            Text(
                                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(session.startedAt)),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text("${session.durationSeconds / 60} min")
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
