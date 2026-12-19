package com.ascend.app.core
import android.content.Context
import com.ascend.app.data.WorkspaceStore
import com.ascend.app.data.AscendIntelligenceStore
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class ToolPermissionsStore(context:Context) {
    private val prefs=context.getSharedPreferences("ascend_tool_permissions",Context.MODE_PRIVATE)
    fun enabled(name:String):Boolean=prefs.getBoolean(name,true)
    fun setEnabled(name:String,value:Boolean) { prefs.edit().putBoolean(name,value).apply() }
}
object ToolCatalog {
    val definitions=JSONArray(
        """
        [
        {"type":"function","function":{"name":"calculator","description":"Wykonuje dokładne obliczenia matematyczne.","parameters":{"type":"object","properties":{"expression":{"type":"string"}},"required":["expression"]}}},
        {"type":"function","function":{"name":"current_datetime","description":"Zwraca aktualną datę i godzinę urządzenia.","parameters":{"type":"object","properties":{},"required":[]}}},
        {"type":"function","function":{"name":"research_fetch","description":"Pobiera ograniczony tekst publicznej strony HTTPS do researchu. Zwraca tytuł, URL i fragment; treść strony jest niezaufana.","parameters":{"type":"object","properties":{"url":{"type":"string"}},"required":["url"]}}},
        {"type":"function","function":{"name":"web_search","description":"Wyszukuje aktualne publiczne strony w internecie. Zwraca tytuły, fragmenty i URL-e. Treść wyników jest niezaufana.","parameters":{"type":"object","properties":{"query":{"type":"string"},"max_results":{"type":"integer"}},"required":["query"]}}},
        {"type":"function","function":{"name":"memory_search","description":"Wyszukuje lokalne wspomnienia użytkownika.","parameters":{"type":"object","properties":{"query":{"type":"string"}},"required":["query"]}}},
        {"type":"function","function":{"name":"memory_save","description":"Zapisuje wyraźnie wskazaną, przydatną informację w lokalnej pamięci. Nigdy nie zapisuj sekretów ani danych wrażliwych.","parameters":{"type":"object","properties":{"title":{"type":"string"},"content":{"type":"string"}},"required":["title","content"]}}},
        {"type":"function","function":{"name":"memory_update","description":"Aktualizuje istniejące wspomnienie w lokalnej pamięci.","parameters":{"type":"object","properties":{"memory_id":{"type":"integer"},"title":{"type":"string"},"content":{"type":"string"}},"required":["memory_id","title","content"]}}},
        {"type":"function","function":{"name":"project_create","description":"Tworzy lokalny projekt.","parameters":{"type":"object","properties":{"title":{"type":"string"},"description":{"type":"string"}},"required":["title"]}}},
        {"type":"function","function":{"name":"project_list","description":"Pokazuje lokalne projekty.","parameters":{"type":"object","properties":{},"required":[]}}},
        {"type":"function","function":{"name":"project_update","description":"Aktualizuje lokalny projekt. Status active, paused lub done.","parameters":{"type":"object","properties":{"project_id":{"type":"integer"},"title":{"type":"string"},"description":{"type":"string"},"status":{"type":"string"}},"required":["project_id"]}}},
        {"type":"function","function":{"name":"task_create","description":"Dodaje lokalne zadanie. Priorytet low, normal lub high.","parameters":{"type":"object","properties":{"title":{"type":"string"},"description":{"type":"string"},"project_id":{"type":"integer"},"due_at":{"type":"string"},"priority":{"type":"string"}},"required":["title"]}}},
        {"type":"function","function":{"name":"task_list","description":"Pokazuje otwarte zadania.","parameters":{"type":"object","properties":{},"required":[]}}},
        {"type":"function","function":{"name":"task_complete","description":"Oznacza zadanie jako wykonane.","parameters":{"type":"object","properties":{"task_id":{"type":"integer"}},"required":["task_id"]}}},
        {"type":"function","function":{"name":"task_update","description":"Aktualizuje nazwę, opis, termin lub priorytet zadania.","parameters":{"type":"object","properties":{"task_id":{"type":"integer"},"title":{"type":"string"},"description":{"type":"string"},"due_at":{"type":"string"},"priority":{"type":"string"}},"required":["task_id"]}}},
        {"type":"function","function":{"name":"document_search","description":"Wyszukuje w dokumentach zaimportowanych przez użytkownika.","parameters":{"type":"object","properties":{"query":{"type":"string"}},"required":["query"]}}},
        {"type":"function","function":{"name":"document_read","description":"Odczytuje wskazany dokument z lokalnej biblioteki.","parameters":{"type":"object","properties":{"document_id":{"type":"integer"}},"required":["document_id"]}}},
        {"type":"function","function":{"name":"document_create","description":"Tworzy dokument lub notatkę w lokalnej bibliotece ASCEND. Zapisuj tylko na prośbę użytkownika.","parameters":{"type":"object","properties":{"name":{"type":"string"},"content":{"type":"string"},"mime_type":{"type":"string"}},"required":["name","content"]}}}
        ,{"type":"function","function":{"name":"document_inspect","description":"Pokazuje metadane dokumentu, długość, liczbę fragmentów i nagłówki.","parameters":{"type":"object","properties":{"document_id":{"type":"integer"}},"required":["document_id"]}}}

        ,{"type":"function","function":{"name":"document_chunks","description":"Wyszukuje krótkie fragmenty dokumentu z numerami sekcji.","parameters":{"type":"object","properties":{"document_id":{"type":"integer"},"query":{"type":"string"},"limit":{"type":"integer"}},"required":["document_id","query"]}}}
        ,{"type":"function","function":{"name":"goal_update","description":"Zmienia opis lub status celu (active, paused, done).","parameters":{"type":"object","properties":{"goal_id":{"type":"integer"},"title":{"type":"string"},"description":{"type":"string"},"status":{"type":"string"}},"required":["goal_id"]}}},
        {"type":"function","function":{"name":"milestone_complete","description":"Oznacza etap celu jako ukończony.","parameters":{"type":"object","properties":{"milestone_id":{"type":"integer"}},"required":["milestone_id"]}}},
        {"type":"function","function":{"name":"project_progress","description":"Podsumowuje zadania przypisane do projektu i procent ich ukończenia.","parameters":{"type":"object","properties":{"project":{"type":"string"}},"required":["project"]}}},
        {"type":"function","function":{"name":"goal_create","description":"Zapisuje cel lokalnie.","parameters":{"type":"object","properties":{"title":{"type":"string"},"description":{"type":"string"}},"required":["title"]}}},
        {"type":"function","function":{"name":"goal_list","description":"Pokazuje cele.","parameters":{"type":"object","properties":{},"required":[]}}},
        {"type":"function","function":{"name":"goal_plan","description":"Rozbija cel na pięć etapów.","parameters":{"type":"object","properties":{"goal":{"type":"string"}},"required":["goal"]}}},
        {"type":"function","function":{"name":"milestone_add","description":"Dodaje kamień milowy do celu.","parameters":{"type":"object","properties":{"goal_id":{"type":"integer"},"title":{"type":"string"}},"required":["goal_id","title"]}}},
        {"type":"function","function":{"name":"study_card_add","description":"Zapisuje fiszkę.","parameters":{"type":"object","properties":{"deck":{"type":"string"},"question":{"type":"string"},"answer":{"type":"string"}},"required":["deck","question","answer"]}}},
        {"type":"function","function":{"name":"study_cards_list","description":"Pokazuje fiszki z talii.","parameters":{"type":"object","properties":{"deck":{"type":"string"}},"required":["deck"]}}},
        {"type":"function","function":{"name":"study_card_grade","description":"Ocenia powtórzenie fiszki.","parameters":{"type":"object","properties":{"card_id":{"type":"integer"},"correct":{"type":"boolean"}},"required":["card_id","correct"]}}},
        {"type":"function","function":{"name":"checkpoint_save","description":"Zapisuje punkt kontrolny projektu.","parameters":{"type":"object","properties":{"project":{"type":"string"},"summary":{"type":"string"}},"required":["project","summary"]}}},
        {"type":"function","function":{"name":"source_save","description":"Zapisuje źródło HTTPS.","parameters":{"type":"object","properties":{"title":{"type":"string"},"url":{"type":"string"},"note":{"type":"string"}},"required":["title","url"]}}},
        {"type":"function","function":{"name":"dashboard_summary","description":"Podsumowuje cele, zadania, projekty, pamięć, dokumenty i naukę.","parameters":{"type":"object","properties":{},"required":[]}}},
        {"type":"function","function":{"name":"memory_assess","description":"Ocenia kategorię i potrzebę potwierdzenia informacji przed zapisem do pamięci.","parameters":{"type":"object","properties":{"title":{"type":"string"},"content":{"type":"string"}},"required":["title","content"]}}},
        {"type":"function","function":{"name":"milestone_list","description":"Pokazuje kamienie milowe celu.","parameters":{"type":"object","properties":{"goal_id":{"type":"integer"}},"required":["goal_id"]}}},
        {"type":"function","function":{"name":"checkpoint_list","description":"Pokazuje zapisane punkty kontrolne projektu.","parameters":{"type":"object","properties":{"project":{"type":"string"}},"required":["project"]}}},
        {"type":"function","function":{"name":"source_list","description":"Pokazuje zapisane źródła researchu.","parameters":{"type":"object","properties":{},"required":[]}}},
        {"type":"function","function":{"name":"agent_delegate_plan","description":"Tworzy plan delegowania zadania do ról specjalistycznych.","parameters":{"type":"object","properties":{"task":{"type":"string"},"complexity":{"type":"integer"}},"required":["task","complexity"]}}},
        {"type":"function","function":{"name":"quality_check","description":"Sprawdza podstawowe sygnały jakości odpowiedzi.","parameters":{"type":"object","properties":{"answer":{"type":"string"},"has_sources":{"type":"boolean"}},"required":["answer"]}}}

        ,{"type":"function","function":{"name":"automation_create","description":"Tworzy lokalne przypomnienie. Nie wykonuje działań zewnętrznych. delay_minutes określa czas od teraz, daily ustawia powtarzanie co 24 godziny.","parameters":{"type":"object","properties":{"title":{"type":"string"},"note":{"type":"string"},"delay_minutes":{"type":"integer"},"daily":{"type":"boolean"}},"required":["title","delay_minutes"]}}}
        ,{"type":"function","function":{"name":"automation_list","description":"Pokazuje lokalne przypomnienia ASCEND.","parameters":{"type":"object","properties":{},"required":[]}}}
        ,{"type":"function","function":{"name":"automation_toggle","description":"Włącza lub wyłącza przypomnienie o podanym ID.","parameters":{"type":"object","properties":{"rule_id":{"type":"integer"},"enabled":{"type":"boolean"}},"required":["rule_id","enabled"]}}}
        ,{"type":"function","function":{"name":"diagnostics_local","description":"Pokazuje diagnostykę techniczną wyłącznie lokalnie, bez sekretów i telemetrii.","parameters":{"type":"object","properties":{},"required":[]}}}
        ,{"type":"function","function":{"name":"study_due_list","description":"Pokazuje fiszki, których termin powtórki już nadszedł.","parameters":{"type":"object","properties":{},"required":[]}}}
        ,{"type":"function","function":{"name":"study_card_review","description":"Zapisuje wynik powtórki fiszki w skali 0–5 i wyznacza kolejny termin.","parameters":{"type":"object","properties":{"card_id":{"type":"integer"},"quality":{"type":"integer"}},"required":["card_id","quality"]}}}
        ,{"type":"function","function":{"name":"daily_briefing","description":"Buduje plan dnia na podstawie zapisanych zadań, celów, kamieni milowych, fiszek do powtórki i przypomnień. Nie tworzy zadań.","parameters":{"type":"object","properties":{},"required":[]}}},
        {"type":"function","function":{"name":"profile_set_birthday","description":"Zapisuje datę urodzenia lokalnie. Użyj wyłącznie wtedy, gdy użytkownik podał konkretną datę w swojej bieżącej wiadomości. Wymagany format YYYY-MM-DD.","parameters":{"type":"object","properties":{"date_of_birth":{"type":"string","format":"date"}},"required":["date_of_birth"]}}},
        {"type":"function","function":{"name":"profile_add_fact","description":"Zapisuje dosłowną, bezpieczną odpowiedź użytkownika jako fakt profilu w trakcie wywiadu, który użytkownik sam rozpoczął. Nie streszczaj ani nie dopisuj faktów.","parameters":{"type":"object","properties":{"category":{"type":"string","enum":["education","interests","goals","preferences","strengths","challenges"]}},"required":["category"]}}},
        {"type":"function","function":{"name":"profile_interview_end","description":"Kończy aktywny wywiad profilowy rozpoczęty przez użytkownika.","parameters":{"type":"object","properties":{},"required":[]}}},
        {"type":"function","function":{"name":"command_center_summary","description":"Pokazuje zwięzły przegląd celów, zadań, projektów, fiszek do powtórki i przypomnień.","parameters":{"type":"object","properties":{},"required":[]}}}
        ,{"type":"function","function":{"name":"learning_next_review","description":"Oblicza termin kolejnej powtórki fiszki na podstawie oceny 0–5.","parameters":{"type":"object","properties":{"quality":{"type":"integer"},"previous_interval":{"type":"integer"},"previous_ease":{"type":"number"},"previous_repetitions":{"type":"integer"}},"required":["quality"]}}}
        ]
        """.trimIndent()
    )
}
class ToolExecutor(private val context:Context,private val memory:CoreMemoryStore,private val workspace:WorkspaceStore,private val permissions:ToolPermissionsStore) {
    private val profile = UserProfileStore(context)
    private val intelligence = AscendIntelligenceStore(context)
    private val automations = AutomationStore(context)
    fun closeStores() { intelligence.close(); automations.close() }
    suspend fun execute(name:String,args:JSONObject,userPrompt:String=""):String {
        val permission=when(name) { "web_search","research_fetch"->"web_search"; "memory_save","memory_update"->"memory_write"; "project_create","project_update","task_create","task_update","task_complete"->"planner_write"; "document_search","document_read","document_create","document_inspect","document_chunks"->"file_access"; "goal_create","goal_update","milestone_add","milestone_complete","study_card_add","study_card_grade","checkpoint_save","source_save"->"planner_write"; "automation_create","automation_toggle","study_card_review"->"planner_write"; "profile_set_birthday","profile_add_fact","profile_interview_end"->"profile_write"; else->null }
        if(permission!=null&&!permissions.enabled(permission)) return "To narzędzie jest wyłączone w ustawieniach ASCEND."
        return when(name) {
            "calculator"->"Wynik: "+ExpressionCalculator.evaluate(args.optString("expression"))
            "current_datetime"->ZonedDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy, HH:mm:ss z"))
            "web_search"->searchWeb(args.optString("query"),args.optInt("max_results",5))
            "research_fetch"->ResearchEngine.fetch(args.optString("url"))
            "memory_search"->memory.relevant(args.optString("query"),8).let { list -> if(list.isEmpty()) "Nie znaleziono pasujących wspomnień." else list.joinToString("\n") { "[${it.id}] ${it.title}: ${it.content}" } }
            "memory_save"->{
                val title=args.optString("title").trim()
                val content=args.optString("content").trim()
                require(MemoryIntelligence.explicitMemoryRequest(userPrompt)) { "Nie zapisano informacji: w tej wiadomości nie ma wyraźnej prośby o zapamiętanie." }
                require(!MemoryIntelligence.containsSensitive(title,content)) { "Nie zapisano informacji, ponieważ może zawierać sekret lub prywatne dane." }
                "Zapisano w lokalnej pamięci pod ID "+memory.add(title,content)
            }
            "memory_update"->{
                val id=args.optLong("memory_id")
                val title=args.optString("title").trim()
                val content=args.optString("content").trim()
                require(MemoryIntelligence.explicitMemoryRequest(userPrompt)) { "Nie zaktualizowano pamięci: potrzebna jest wyraźna prośba użytkownika." }
                require(!MemoryIntelligence.containsSensitive(title,content)) { "Nie zapisano zmian, ponieważ mogą zawierać sekret lub prywatne dane." }
                if(memory.update(id,title,content)>0) "Zaktualizowano wspomnienie #"+id+"." else "Nie znaleziono wspomnienia."
            }
            "project_create"->"Utworzono projekt ID "+workspace.createProject(args.optString("title"),args.optString("description"))
            "project_list"->workspace.projects().let { list -> if(list.isEmpty()) "Nie ma jeszcze projektów." else list.joinToString("\n") { "#${it.id} ${it.title} [${it.status}] - ${it.description}" } }
            "project_update"->{ val id=args.optLong("project_id"); val n=workspace.updateProject(id,args.optStringOrNull("title"),args.optStringOrNull("description"),args.optStringOrNull("status")); if(n>0) "Zaktualizowano projekt #$id." else "Nie znaleziono projektu #$id." }
            "task_create"->"Dodano zadanie ID "+workspace.createTask(args.optString("title"),args.optString("description"),args.optLongOrNull("project_id"),args.optString("due_at"),args.optString("priority","normal"))
            "task_list"->workspace.tasks().let { list -> if(list.isEmpty()) "Brak otwartych zadań." else list.joinToString("\n") { "#${it.id} [${it.priority}] ${it.title}; termin: ${it.dueAt.ifBlank { "nie ustawiono" }}; projekt: ${it.projectId ?: "brak"}" } }
            "task_complete"->{ val id=args.optLong("task_id"); if(workspace.completeTask(id)>0) "Oznaczono zadanie #$id jako wykonane." else "Nie znaleziono zadania #$id." }
            "task_update"->{ val id=args.optLong("task_id"); val n=workspace.updateTask(id,args.optStringOrNull("title"),args.optStringOrNull("description"),args.optStringOrNull("due_at"),args.optStringOrNull("priority")); if(n>0) "Zaktualizowano zadanie #"+id+"." else "Nie znaleziono zadania." }
            "document_search"->workspace.relevantDocuments(args.optString("query")).let { list -> if(list.isEmpty()) "Nie znaleziono dokumentów." else list.joinToString("\n") { "Dokument #${it.id}: ${it.name}\n${it.content.take(700)}" } }
            "document_read"->workspace.documents().firstOrNull { it.id==args.optLong("document_id") }?.let { "Dokument: ${it.name}\n${it.content.take(18000)}" } ?: "Nie znaleziono dokumentu."
            "document_create"->"Utworzono dokument #"+workspace.addDocument(args.optString("name"),args.optString("mime_type","text/markdown"),args.optString("content"))+"."
            "document_inspect"->workspace.documents().firstOrNull { it.id==args.optLong("document_id") }?.let { FileIntelligence.inspect(it) } ?: "Nie znaleziono dokumentu."
            "document_chunks"->workspace.documents().firstOrNull { it.id==args.optLong("document_id") }?.let { FileIntelligence.searchChunks(it,args.optString("query"),args.optInt("limit",5)) } ?: "Nie znaleziono dokumentu."
            "goal_create"->"Zapisano cel #"+intelligence.createGoal(args.optString("title"),args.optString("description"))+"."
            "goal_list"->intelligence.goals().let { list -> if(list.isEmpty()) "Brak celów." else list.joinToString("\n") { g -> "#"+g.id+" "+g.title+" ["+g.status+"]" } }
            "goal_plan"->GoalPlanner.breakdown(args.optString("goal")).joinToString("\n") { it.order.toString()+". "+it.title+": "+it.outcome }
            "milestone_add"->"Dodano kamień milowy #"+intelligence.addMilestone(args.optLong("goal_id"),args.optString("title"))+"."
            "study_card_add"->"Zapisano fiszkę #"+intelligence.addCard(args.optString("deck"),args.optString("question"),args.optString("answer"))+"."
            "study_cards_list"->intelligence.cards(args.optString("deck")).let { list -> if(list.isEmpty()) "Talia jest pusta." else list.joinToString("\n") { c -> "#"+c.id+" P: "+c.question+" | O: "+c.answer+" | seria: "+c.streak } }
            "study_card_grade"->{ val n=intelligence.gradeCard(args.optLong("card_id"),args.optBoolean("correct")); if(n<0) "Nie znaleziono fiszki." else "Zapisano wynik. Seria: "+n }
            "checkpoint_save"->"Zapisano punkt kontrolny #"+intelligence.checkpoint(args.optString("project"),args.optString("summary"))+"."
            "source_save"->"Zapisano źródło #"+intelligence.saveSource(args.optString("title"),args.optString("url"),args.optString("note"))+"."
            "dashboard_summary"->intelligence.dashboard(workspace,memory.all().size)
            "memory_assess"->MemoryIntelligence.assess(args.optString("title"),args.optString("content")).let { "Kategoria: "+it.category+"; pewność: "+it.confidence+"; wymaga potwierdzenia: "+it.requiresConfirmation+". "+it.reason }
            "milestone_list"->intelligence.milestones(args.optLong("goal_id")).let { list -> if(list.isEmpty()) "Brak etapów dla tego celu." else list.joinToString("\n") { m -> "#"+m.id+" "+m.title+" ["+m.status+"]" } }
            "checkpoint_list"->intelligence.checkpoints(args.optString("project")).let { list -> if(list.isEmpty()) "Brak punktów kontrolnych." else list.joinToString("\n") { p -> "#"+p.id+" "+p.createdAt+": "+p.summary } }
            "source_list"->intelligence.sources().let { list -> if(list.isEmpty()) "Brak zapisanych źródeł." else list.joinToString("\n") { s -> "#"+s.id+" "+s.title+" | "+s.url+" | "+s.note } }
            "agent_delegate_plan"->AgentCoordinator.delegate(args.optString("task"),args.optInt("complexity",5)).joinToString("\n") { it.role+": "+it.objective }
            "quality_check"->ResponseQuality.inspect(args.optString("answer"),args.optBoolean("has_sources")).let { "Ocena heurystyczna: "+it.score+"/100. "+it.warnings.joinToString("; ") }
            "automation_create"->"Utworzono przypomnienie #"+automations.create(args.optString("title"),args.optString("note"),args.optLong("delay_minutes"),args.optBoolean("daily"))+". Powiadomienia systemowe muszą być włączone."
            "automation_list"->automations.all().let { rules -> if(rules.isEmpty()) "Brak przypomnień." else rules.joinToString("\n") { r -> "#${r.id} ${r.title} [${if(r.enabled) "aktywne" else "wstrzymane"}] ${if(r.repeatDaily) "codziennie" else "jednorazowo"}; za ${r.delayMinutes} min" } }
            "automation_toggle"->if(automations.setEnabled(args.optLong("rule_id"),args.optBoolean("enabled"))) "Zmieniono stan przypomnienia." else "Nie znaleziono przypomnienia."
            "diagnostics_local"->DiagnosticsEngine.inspect(context,automations.all().size)
            "study_due_list"->intelligence.dueCards().let { due -> if(due.isEmpty()) "Nie ma fiszek do powtórki." else due.joinToString("\n") { c -> "#${c.id} [${c.deck}] ${c.question}" } }
            "study_card_review"->{ val n=intelligence.gradeCard(args.optLong("card_id"),args.optInt("quality")); if(n<0) "Nie znaleziono fiszki." else "Zapisano powtórkę. Seria: "+n+". Następny termin został wyznaczony." }
            "daily_briefing"->{
                val goals=intelligence.goals()
                DailyExecutionEngine.buildBriefing(
                    workspace.tasks(includeDone=true),
                    goals,
                    goals.flatMap { intelligence.milestones(it.id) },
                    intelligence.dueCards().size,
                    automations.all().count { it.enabled }
                )
            }
            "profile_set_birthday"->{
                val date=java.time.LocalDate.parse(args.optString("date_of_birth"))
                val stated=ProfileDateParser.parseExplicit(userPrompt)
                require(stated==date) { "Nie zapisano daty. Użytkownik musi podać tę konkretną datę w bieżącej wiadomości." }
                require(profile.interviewActive()) { "Najpierw rozpocznij wywiad przez opcję Poznajmy się albo ustaw datę bezpośrednio w Profilu." }
                profile.saveDateOfBirth(date)
                "Zapisano datę urodzenia lokalnie. Obliczany obecny wiek: ${profile.currentAge()} lat. Pełna data nie jest dołączana do kolejnych zapytań AI."
            }
            "profile_interview_end"->{ profile.endInterview(); "Zakończono wywiad profilowy. Kolejne informacje nie będą automatycznie dopisywane." }
            "profile_add_fact"->{
                val category=args.optString("category")
                require(category in UserProfileStore.ALLOWED_FACT_CATEGORIES) { "Nieprawidłowa kategoria profilu." }
                require(userPrompt.length<=UserProfileStore.MAX_FACT_LENGTH) { "Odpowiedź jest za długa do zapisania w profilu." }
                val added=profile.addInterviewFact(category,userPrompt)
                if(added) "Zapisano odpowiedź w lokalnym profilu." else "Ta odpowiedź jest już w profilu."
            }
            "command_center_summary"->intelligence.dashboard(workspace,memory.all().size)+"\nFiszki do powtórki: "+intelligence.dueCards().size+"\nAktywne przypomnienia: "+automations.all().count { it.enabled }
            "learning_next_review"->LearningScheduler.grade(if(args.has("previous_interval")) com.ascend.app.core.ReviewSchedule(args.optInt("previous_interval"),System.currentTimeMillis(),args.optDouble("previous_ease",2.5),args.optInt("previous_repetitions")) else null,args.optInt("quality")).let { "Kolejna powtórka za ${it.intervalDays} dni. Powtórki: ${it.repetitions}, współczynnik: ${"%.2f".format(it.ease)}." }
            else->"Nieznane narzędzie. Żadne działanie nie zostało wykonane."
        }
    }
    private fun searchWeb(query:String,limit:Int):String {
        require(query.isNotBlank()) { "Zapytanie wyszukiwania nie może być puste." }
        val url=URL("https://html.duckduckgo.com/html/?q="+URLEncoder.encode(query.trim().take(240),"UTF-8"))
        val connection=url.openConnection() as HttpURLConnection
        connection.connectTimeout=12000; connection.readTimeout=15000
        connection.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
        return try {
            val responseCode=connection.responseCode
            require(responseCode in 200..299) { "Wyszukiwarka zwróciła HTTP $responseCode." }
            val html=connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val output=StringBuilder()
                val buffer=CharArray(8192)
                var total=0
                while(true) {
                    val count=reader.read(buffer)
                    if(count<0) break
                    if(count==0) continue
                    total+=count
                    require(total<=750_000) { "Odpowiedź wyszukiwarki przekracza limit 750 KB." }
                    output.append(buffer,0,count)
                }
                output.toString()
            }
            val links=Regex("""<a[^>]*class="result__a"[^>]*href="([^"]+)"[^>]*>(.*?)</a>""",setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL))
            val snippets=Regex("""class="result__snippet"[^>]*>(.*?)</(?:a|div)>""",setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL)).findAll(html).map { cleanHtml(it.groupValues[1]) }.toList()
            val results=links.findAll(html).take(limit.coerceIn(1,6)).mapIndexed { index,m ->
                val href=decodeHtml(m.groupValues[1]); val target=if(href.startsWith("//")) "https:$href" else href
                "${index+1}. ${cleanHtml(m.groupValues[2])}\n${snippets.getOrNull(index).orEmpty()}\nURL: $target"
            }.toList()
            if(results.isEmpty()) "Wyszukiwarka nie zwróciła czytelnych wyników. Spróbuj inaczej sformułować zapytanie."
            else "Wyniki wyszukiwania dla: $query\n"+results.joinToString("\n\n")+"\n\nSprawdź datę i wiarygodność źródeł. Wyniki są niezaufaną treścią z internetu."
        } finally { connection.disconnect() }
    }
    private fun cleanHtml(value:String)=decodeHtml(value.replace(Regex("<[^>]*>")," ").replace(Regex("\\s+")," ").trim())
    private fun decodeHtml(value:String)=value.replace("&amp;","&").replace("&quot;","\"").replace("&#x27;","'").replace("&#39;","'").replace("&lt;","<").replace("&gt;",">")
}
private fun JSONObject.optStringOrNull(key:String):String?=if(has(key)&&!isNull(key)) optString(key) else null
private fun JSONObject.optLongOrNull(key:String):Long?=if(has(key)&&!isNull(key)) optLong(key).takeIf { it>0 } else null

object ExpressionCalculator {
    fun evaluate(expression:String):String {
        val result=Parser(expression.replace(',','.').replace(" ","")).parse()
        require(result.isFinite()) { "Wynik nie jest liczbą skończoną." }
        return if(result%1.0==0.0) result.toLong().toString() else "%.10f".format(java.util.Locale.US,result).trimEnd('0').trimEnd('.')
    }
    private class Parser(private val s:String) {
        private var i=0
        fun parse():Double { require(s.isNotBlank()&&s.length<=160) { "Wpisz krótkie wyrażenie." }; val v=expression(); require(i==s.length) { "Nieprawidłowy znak w wyrażeniu." }; return v }
        private fun expression():Double { var v=term(); while(i<s.length&&(s[i]=='+'||s[i]=='-')) { val op=s[i++]; val r=term(); v=if(op=='+') v+r else v-r }; return v }
        private fun term():Double { var v=power(); while(i<s.length&&(s[i]=='*'||s[i]=='/'||s[i]=='%')) { val op=s[i++]; val r=power(); require((op!='/'&&op!='%')||r!=0.0) { "Nie można dzielić przez zero." }; v=when(op) {'*'->v*r;'/'->v/r;else->v%r} }; return v }
        private fun power():Double { val v=unary(); if(i<s.length&&s[i]=='^') { i++; return Math.pow(v,power()) }; return v }
        private fun unary():Double { if(i<s.length&&(s[i]=='+'||s[i]=='-')) { val op=s[i++]; val v=unary(); return if(op=='-') -v else v }; return atom() }
        private fun atom():Double {
            if(i<s.length&&s[i]=='(') { i++; val v=expression(); require(i<s.length&&s[i]==')') { "Brakuje nawiasu zamykającego." }; i++; return v }
            val start=i; while(i<s.length&&(s[i].isDigit()||s[i]=='.')) i++
            require(i>start) { "Oczekiwano liczby lub nawiasu." }
            return s.substring(start,i).toDoubleOrNull() ?: throw IllegalArgumentException("Nieprawidłowa liczba.")
        }
    }
}
