package com.ascend.app

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ascend.app.core.CoreMemoryStore
import com.ascend.app.data.AscendRepository
import com.ascend.app.data.BackupManager
import com.ascend.app.data.ReviewCard
import com.ascend.app.learning.ReviewState
import com.ascend.app.learning.SpacedRepetition
import com.ascend.app.research.WikipediaResearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ResearchScreen(repo: AscendRepository) {
    val context= LocalContext.current
    val scope= rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<com.ascend.app.research.ResearchResult>()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var savedNotes by remember { mutableStateOf(repo.db.notes()) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text("Research",style=MaterialTheme.typography.headlineMedium)
        Text("Wyszukiwanie w Wikipedii jest punktem startowym. Weryfikuj informacje w źródłach pierwotnych.")
        OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),label={Text("Temat")},singleLine=true)
        Button(enabled=query.isNotBlank()&&!loading,onClick={
            loading=true;error=null
            scope.launch {
                try { results=withContext(Dispatchers.IO){WikipediaResearch().search(query)} }
                catch(e:Exception){error=e.message ?: "Błąd wyszukiwania"}
                loading=false
            }
        },modifier=Modifier.fillMaxWidth()){Text(if(loading)"Szukam…" else "Szukaj źródeł")}
        error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            items(results){ item ->
                Card { Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Text(item.title,style=MaterialTheme.typography.titleMedium)
                    Text(item.summary)
                    Text(item.url,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
                    TextButton(onClick={context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(item.url)))}){Text("Otwórz źródło")}
                    TextButton(onClick={scope.launch(Dispatchers.IO){repo.db.addNote(item.title,item.summary,item.url);savedNotes=repo.db.notes()}}){Text("Zapisz w notatkach")}
                } }
            }
            item { Text("Zapisane notatki",style=MaterialTheme.typography.titleMedium) }
            items(savedNotes,key={it.id}) { note ->
                Card { Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text(note.title,style=MaterialTheme.typography.titleSmall)
                    Text(note.body,maxLines=4)
                    Text(note.url,style=MaterialTheme.typography.labelSmall)
                    TextButton(onClick={scope.launch(Dispatchers.IO){repo.db.deleteNote(note.id);savedNotes=repo.db.notes()}}){Text("Usuń notatkę")}
                } }
            }
        }
    }
}

@Composable
fun MemoryScreen(repo: AscendRepository) {
    val store= remember { repo.memory }
    var entries by remember { mutableStateOf(store.all()) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<Long?>(null) }
    Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("Pamięć CORE",style=MaterialTheme.typography.headlineMedium)
        Text("Zapisuj tylko informacje, które chcesz, aby asystent wykorzystywał w kolejnych rozmowach.")
        OutlinedTextField(title,{title=it},Modifier.fillMaxWidth(),label={Text("Tytuł")})
        OutlinedTextField(body,{body=it},Modifier.fillMaxWidth(),label={Text("Treść")},minLines=2)
        Button(enabled=title.isNotBlank()&&body.isNotBlank(),onClick={if(editingId==null) store.add(title,body) else store.update(editingId!!,title,body);title="";body="";editingId=null;entries=store.all()},modifier=Modifier.fillMaxWidth()){Text(if(editingId==null)"Zapisz wspomnienie" else "Zapisz zmiany")}
        TextButton(onClick={entries=store.all()}){Text("Odśwież")}
        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){
            items(entries,key={it.id}){entry->
                Card { Column(Modifier.fillMaxWidth().padding(12.dp)){
                    Text(entry.title,style=MaterialTheme.typography.titleMedium)
                    Text(entry.content)
                    Row { TextButton(onClick={editingId=entry.id;title=entry.title;body=entry.content}){Text("Edytuj")} ; TextButton(onClick={store.delete(entry.id);entries=store.all();if(editingId==entry.id){editingId=null;title="";body=""}}){Text("Usuń")} }
                } }
            }
        }
        TextButton(onClick={store.clear();entries=emptyList();editingId=null;title="";body=""}){Text("Usuń całą pamięć CORE")}
    }
}

@Composable
fun LearningScreen(repo: AscendRepository, model: String) {
    val scope= rememberCoroutineScope()
    val lessons=listOf(
        "Chemia • Budowa atomu" to "Atom składa się z jądra zawierającego protony i neutrony oraz elektronów. Liczba protonów to liczba atomowa.",
        "Chemia • Układ okresowy" to "Pierwiastki są uporządkowane według rosnącej liczby atomowej. Właściwości pierwiastków w grupach są podobne.",
        "Matematyka • Ułamki i procenty" to "Procent oznacza setną część. Aby zamienić procent na ułamek, podziel jego wartość przez 100 i skróć.",
        "Matematyka • Równania" to "W równaniu wykonujemy te same działania po obu stronach. Celem jest wyznaczenie niewiadomej.",
        "Matematyka • Potęgi" to "Potęga opisuje wielokrotne mnożenie tej samej podstawy. Przy mnożeniu potęg o tej samej podstawie dodajemy wykładniki.",
        "Fizyka • Prędkość" to "Prędkość średnia to droga podzielona przez czas: v = s/t. Jednostką SI jest metr na sekundę.",
        "Geografia • Skala mapy" to "Skala 1:n oznacza, że jedna jednostka na mapie odpowiada n takim samym jednostkom w terenie.",
        "Historia • Rozbiory Polski" to "Rozbiory były procesem stopniowego podziału terytorium Rzeczypospolitej przez sąsiednie mocarstwa w XVIII wieku.",
        "Historia • Konstytucja 3 maja" to "Ustawa z 1791 roku reformowała ustrój Rzeczypospolitej i była próbą wzmocnienia państwa.",
        "Biologia • Komórka" to "Komórka jest podstawową jednostką budowy i funkcjonowania organizmów. Różne organella pełnią wyspecjalizowane funkcje.",
        "Język polski • Środki stylistyczne" to "Metafora, porównanie, epitet i personifikacja służą budowaniu obrazowości i znaczeń tekstu.",
        "Angielski • Past Simple" to "Past Simple opisuje zakończone zdarzenia w przeszłości. W zdaniach twierdzących regularne czasowniki zwykle otrzymują końcówkę -ed."
    )
    var selected by remember { mutableIntStateOf(0) }
    var answer by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("Learning",style=MaterialTheme.typography.headlineMedium)
        Text("Kursy startowe dla szkoły podstawowej. Wybierz lekcję, przeczytaj wyjaśnienie i sprawdź zrozumienie z CORE.")
        lessons.forEachIndexed{index,lesson->FilterChip(selected=selected==index,onClick={selected=index;feedback=null;answer=""},label={Text(lesson.first)})}
        Card { Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(lessons[selected].first,style=MaterialTheme.typography.titleLarge)
            Text(lessons[selected].second)
        } }
        OutlinedTextField(answer,{answer=it;feedback=null},Modifier.fillMaxWidth(),label={Text("Wyjaśnij własnymi słowami")},minLines=3)
        Button(enabled=answer.isNotBlank()&&!busy,onClick={
            busy=true;feedback=null
            scope.launch{
                try{
                    feedback=repo.askStandalone("Jesteś cierpliwym nauczycielem dla ucznia klasy 7. Lekcja: ${lessons[selected].first}. Materiał: ${lessons[selected].second}. Oceń odpowiedź ucznia: $answer. Wskaż, co jest poprawne, co wymaga poprawy, i podaj krótkie wyjaśnienie. Nie wystawiaj oceny szkolnej i nie wymyślaj błędów.",model)
                } catch(e:Exception){feedback=e.message ?: "Nie udało się sprawdzić odpowiedzi."}
                busy=false
            }
        },modifier=Modifier.fillMaxWidth()){Text(if(busy)"CORE analizuje odpowiedź…" else "Sprawdź odpowiedź z CORE")}
        if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        feedback?.let{Card{Text(it,Modifier.padding(14.dp))}}
        TextButton(onClick={repo.db.addReviewCard("Wyjaśnij: ${lessons[selected].first}",lessons[selected].second)}){Text("Dodaj temat do powtórek")}
    }
}

@Composable
fun ReviewScreen(repo: AscendRepository) {
    val scope= rememberCoroutineScope()
    var cards by remember { mutableStateOf(repo.db.dueReviewCards()) }
    var prompt by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var showAnswer by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var allCards by remember { mutableStateOf(emptyList<ReviewCard>()) }
    var showAllCards by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("Powtórki",style=MaterialTheme.typography.headlineMedium)
        Text("Fiszki wracają w odpowiednim odstępie czasu. Oceń, jak łatwo przypomniałeś sobie odpowiedź.")
        OutlinedTextField(prompt,{prompt=it},Modifier.fillMaxWidth(),label={Text("Pytanie / pojęcie")})
        OutlinedTextField(answer,{answer=it},Modifier.fillMaxWidth(),label={Text("Odpowiedź")})
        Button(enabled=prompt.isNotBlank()&&answer.isNotBlank(),onClick={val q=prompt.trim();val a=answer.trim();scope.launch(Dispatchers.IO){repo.db.addReviewCard(q,a);val refreshed=repo.db.dueReviewCards();withContext(Dispatchers.Main){prompt="";answer="";cards=refreshed;status="Fiszka dodana."}}},modifier=Modifier.fillMaxWidth()){Text("Dodaj fiszkę")}
        status?.let{Text(it,color=MaterialTheme.colorScheme.primary)}
        Text("Do powtórki: ${cards.size}")
        TextButton(onClick={scope.launch(Dispatchers.IO){val loaded=repo.db.allReviewCards();withContext(Dispatchers.Main){allCards=loaded;showAllCards=true}}}){Text("Zarządzaj wszystkimi fiszkami")}
        val card=cards.firstOrNull()
        if(card!=null){
            Card { Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text(card.prompt,style=MaterialTheme.typography.titleLarge)
                if(showAnswer) Text(card.answer)
                Button(onClick={showAnswer=!showAnswer}){Text(if(showAnswer)"Ukryj odpowiedź" else "Pokaż odpowiedź")}
                if(showAnswer){
                    Text("Jak łatwo było sobie przypomnieć?")
                    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        (0..5).forEach{quality->TextButton(onClick={
                            val next=SpacedRepetition.review(ReviewState(card.intervalDays,card.ease,card.repetitions,card.dueAt),quality)
                            scope.launch(Dispatchers.IO){repo.db.updateReviewCard(card.copy(intervalDays=next.intervalDays,ease=next.ease,repetitions=next.repetitions,dueAt=next.dueAt));val refreshed=repo.db.dueReviewCards();withContext(Dispatchers.Main){cards=refreshed;showAnswer=false}}
                        }){Text(quality.toString())}}
                    }
                }
                TextButton(onClick={scope.launch(Dispatchers.IO){repo.db.deleteReviewCard(card.id);val refreshed=repo.db.dueReviewCards();withContext(Dispatchers.Main){cards=refreshed;showAnswer=false;status="Usunięto fiszkę."}}}){Icon(Icons.Default.Delete,null);Text("Usuń fiszkę")}
            } }
        } else Text("Na dziś nie ma zaległych fiszek. Możesz dodać nowe powyżej.")
    }
    if(showAllCards) AlertDialog(onDismissRequest={showAllCards=false},title={Text("Wszystkie fiszki (${allCards.size})")},text={LazyColumn(verticalArrangement=Arrangement.spacedBy(6.dp)){items(allCards,key={it.id}){item->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column(Modifier.weight(1f)){Text(item.prompt,style=MaterialTheme.typography.titleSmall);Text("Termin: ${java.text.DateFormat.getDateInstance().format(java.util.Date(item.dueAt))}",style=MaterialTheme.typography.labelSmall)};IconButton(onClick={scope.launch(Dispatchers.IO){repo.db.deleteReviewCard(item.id);val refreshed=repo.db.allReviewCards();val due=repo.db.dueReviewCards();withContext(Dispatchers.Main){allCards=refreshed;cards=due}}}){Icon(Icons.Default.Delete,"Usuń fiszkę")}}}}},confirmButton={TextButton(onClick={showAllCards=false}){Text("Zamknij")}})
}

@Composable
fun BackupScreen(repo: AscendRepository) {
    val context= LocalContext.current
    var status by remember { mutableStateOf<String?>(null) }
    val create= rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        if(uri!=null) runCatching{context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use{it.write(BackupManager.export(repo.db,repo.memory))};status="Kopia zapasowa została wyeksportowana."}.onFailure{status="Nie udało się zapisać kopii: ${it.message}"}
    }
    val open= rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null) runCatching{val json=context.contentResolver.openInputStream(uri)!!.bufferedReader().use{it.readText()};val count=BackupManager.restore(repo.db,repo.memory,json);status="Zaimportowano $count elementów. Import dodaje dane, nie usuwa obecnych."}.onFailure{status="Import nie powiódł się: ${it.message}"}
    }
    Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("Kopie zapasowe",style=MaterialTheme.typography.headlineMedium)
        Text("Eksport obejmuje zadania, projekty, etapy, notatki, fiszki, historię CORE i pamięć. Klucz API nigdy nie trafia do kopii.")
        Button(onClick={create.launch("ASCEND-backup.json")},modifier=Modifier.fillMaxWidth()){Text("Eksportuj kopię JSON")}
        OutlinedButton(onClick={open.launch(arrayOf("application/json","text/json"))},modifier=Modifier.fillMaxWidth()){Text("Importuj kopię JSON")}
        status?.let{Text(it,color=MaterialTheme.colorScheme.primary)}
        Text("Przechowuj kopię w bezpiecznym miejscu. Nie udostępniaj jej publicznie, jeśli zawiera prywatne informacje.")
    }
}
