package com.ascend.app.data
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.content.ContentValues
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.util.zip.ZipInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.Writer

data class ProjectItem(val id: Long,val title: String,val description: String,val status: String,val updatedAt: Long)
data class TaskItem(val id: Long,val projectId: Long?,val title: String,val description: String,val dueAt: String,val priority: String,val status: String)
data class DocumentItem(val id: Long,val name: String,val mimeType: String,val content: String,val createdAt: Long)

class WorkspaceStore(private val context: Context): SQLiteOpenHelper(context,"ascend_workspace.db",null,1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE projects(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,description TEXT NOT NULL,status TEXT NOT NULL,created_at INTEGER NOT NULL,updated_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE tasks(id INTEGER PRIMARY KEY AUTOINCREMENT,project_id INTEGER,title TEXT NOT NULL,description TEXT NOT NULL,due_at TEXT NOT NULL,priority TEXT NOT NULL,status TEXT NOT NULL,created_at INTEGER NOT NULL,updated_at INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX idx_tasks_status ON tasks(status,priority,created_at)")
        db.execSQL("CREATE TABLE documents(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,mime_type TEXT NOT NULL,content TEXT NOT NULL,created_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    fun createProject(title:String,description:String=""):Long {
        require(title.isNotBlank()) { "Nazwa projektu jest wymagana." }; val now=System.currentTimeMillis()
        return writableDatabase.insertOrThrow("projects",null,ContentValues().apply {
            put("title",title.trim().take(100)); put("description",description.trim().take(3000)); put("status","active"); put("created_at",now); put("updated_at",now)
        })
    }
    fun projects():List<ProjectItem> = readableDatabase.rawQuery("SELECT id,title,description,status,updated_at FROM projects ORDER BY updated_at DESC",null).use { c ->
        buildList { while(c.moveToNext()) add(ProjectItem(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getLong(4))) }
    }
    fun updateProject(id:Long,title:String?=null,description:String?=null,status:String?=null):Int {
        val values=ContentValues().apply {
            title?.let { val clean=it.trim(); require(clean.isNotBlank()) { "Nazwa projektu nie może być pusta." }; put("title",clean.take(100)) }
            description?.let { put("description",it.trim().take(3000)) }
            status?.let { require(it in listOf("active","paused","done")); put("status",it) }
        }
        require(values.size()>0) { "Nie podano żadnej zmiany projektu." }
        values.put("updated_at",System.currentTimeMillis())
        return writableDatabase.update("projects",values,"id=?",arrayOf(id.toString()))
    }
    fun createTask(title:String,description:String="",projectId:Long?=null,dueAt:String="",priority:String="normal"):Long {
        require(title.isNotBlank()) { "Nazwa zadania jest wymagana." }; require(priority in listOf("low","normal","high")) { "Nieprawidłowy priorytet." }
        require(dueAt.length<=40) { "Termin zadania jest zbyt długi." }
        if(projectId!=null) require(projects().any { it.id==projectId }) { "Nie znaleziono projektu." }
        val now=System.currentTimeMillis()
        return writableDatabase.insertOrThrow("tasks",null,ContentValues().apply {
            if(projectId==null) putNull("project_id") else put("project_id",projectId)
            put("title",title.trim().take(120)); put("description",description.trim().take(3000)); put("due_at",dueAt.trim().take(40))
            put("priority",priority); put("status","open"); put("created_at",now); put("updated_at",now)
        })
    }
    fun tasks(includeDone:Boolean=false):List<TaskItem> = readableDatabase.rawQuery(
        "SELECT id,project_id,title,description,due_at,priority,status FROM tasks "+(if(includeDone) "" else "WHERE status<>'done' ")+"ORDER BY CASE priority WHEN 'high' THEN 0 WHEN 'normal' THEN 1 ELSE 2 END,created_at DESC",null
    ).use { c -> buildList { while(c.moveToNext()) add(TaskItem(c.getLong(0),if(c.isNull(1)) null else c.getLong(1),c.getString(2),c.getString(3),c.getString(4),c.getString(5),c.getString(6))) } }
    fun completeTask(id:Long):Int = writableDatabase.update("tasks",ContentValues().apply { put("status","done"); put("updated_at",System.currentTimeMillis()) },"id=?",arrayOf(id.toString()))
    fun updateTask(id:Long,title:String?=null,description:String?=null,dueAt:String?=null,priority:String?=null):Int {
        val values=ContentValues().apply {
            title?.let { val clean=it.trim(); require(clean.isNotBlank()) { "Nazwa zadania nie może być pusta." }; put("title",clean.take(120)) }
            description?.let { put("description",it.trim().take(3000)) }
            dueAt?.let { require(it.length<=40) { "Termin zadania jest zbyt długi." }; put("due_at",it.trim()) }
            priority?.let { require(it in listOf("low","normal","high")); put("priority",it) }
        }
        require(values.size()>0) { "Nie podano żadnej zmiany zadania." }
        values.put("updated_at",System.currentTimeMillis())
        return writableDatabase.update("tasks",values,"id=?",arrayOf(id.toString()))
    }
    fun addDocument(name:String,mimeType:String,content:String):Long {
        require(name.isNotBlank()&&content.isNotBlank()) { "Plik nie zawiera czytelnego tekstu." }; require(content.length<=250_000) { "Plik jest zbyt duży do zapisania." }
        return writableDatabase.insertOrThrow("documents",null,ContentValues().apply { put("name",name.take(180)); put("mime_type",mimeType.take(120)); put("content",content); put("created_at",System.currentTimeMillis()) })
    }
    fun deleteDocument(id:Long):Int = writableDatabase.delete("documents","id=?",arrayOf(id.toString()))

    fun documents():List<DocumentItem> = readableDatabase.rawQuery("SELECT id,name,mime_type,content,created_at FROM documents ORDER BY created_at DESC",null).use { c ->
        buildList { while(c.moveToNext()) add(DocumentItem(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getLong(4))) }
    }
    fun relevantDocuments(query:String,limit:Int=5):List<DocumentItem> {
        val terms=query.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length>3 }.toSet()
        if(terms.isEmpty()) return emptyList()
        return documents().map { d -> d to terms.count { term -> (d.name+" "+d.content).lowercase().contains(term) } }.filter { it.second>0 }.sortedByDescending { it.second }.take(limit).map { it.first }
    }
    fun importDocument(resolver:ContentResolver,uri:Uri,displayName:String):Long {
        val mime=resolver.getType(uri) ?: "application/octet-stream"
        val bytes=resolver.openInputStream(uri)?.use { input ->
            val output=java.io.ByteArrayOutputStream(); val buffer=ByteArray(8192); var total=0
            while(true) { val n=input.read(buffer); if(n<0) break; total+=n; require(total<=8*1024*1024) { "Plik przekracza limit 8 MB." }; output.write(buffer,0,n) }
            output.toByteArray()
        } ?: throw IllegalStateException("Nie można otworzyć pliku.")
        val lower=displayName.lowercase()
        val content=when {
            lower.endsWith(".pdf") || mime=="application/pdf" -> {
                PDFBoxResourceLoader.init(context)
                PDDocument.load(bytes).use { document ->
                    require(document.numberOfPages in 1..2_000) { "PDF ma nieobsługiwaną liczbę stron (limit: 2000)." }
                    val writer=BoundedStringWriter(250_000)
                    PDFTextStripper().writeText(document,writer)
                    writer.value()
                }
            }
            lower.endsWith(".docx") || mime.contains("wordprocessingml") -> {
                val xml=ZipInputStream(bytes.inputStream()).use { zip ->
                    var found:String?=null
                    var entries=0
                    var totalUnpacked=0
                    while(true) {
                        val entry=zip.nextEntry ?: break
                        entries++
                        require(entries<=1_000) { "Dokument DOCX zawiera zbyt wiele elementów." }
                        val entryBytes=readBounded(zip,2*1024*1024)
                        totalUnpacked+=entryBytes.size
                        require(totalUnpacked<=8*1024*1024) { "Rozpakowany dokument DOCX przekracza limit 8 MB." }
                        if(entry.name=="word/document.xml") {
                            found=String(entryBytes,Charsets.UTF_8)
                            break
                        }
                    }
                    found ?: throw IllegalArgumentException("Dokument DOCX nie zawiera głównej treści.")
                }
                xml.replace(Regex("(?i)</w:p>"),"\n")
                    .replace(Regex("(?i)<w:tab[^>]*/>"),"\t")
                    .replace(Regex("<[^>]+>")," ")
                    .replace("&amp;","&").replace("&lt;","<").replace("&gt;",">")
                    .replace("&quot;","\"").replace("&apos;","'")
            }
            lower.endsWith(".html") || mime=="text/html" -> extractHtmlText(bytes.toString(Charsets.UTF_8))
            lower.endsWith(".txt")||lower.endsWith(".md")||lower.endsWith(".csv")||lower.endsWith(".json")||lower.endsWith(".xml")||mime.startsWith("text/")||mime=="application/json"||mime=="application/xml" -> bytes.toString(Charsets.UTF_8)
            else -> throw IllegalArgumentException("Obsługiwane pliki: PDF, DOCX, TXT, MD, CSV, JSON, XML i HTML.")
        }
        require(content.length<=250_000) { "Wyodrębniony tekst przekracza limit 250 000 znaków." }
        return addDocument(displayName,mime,content.trim())
    }
}


private fun readBounded(input:InputStream,limit:Int):ByteArray {
    val output=ByteArrayOutputStream()
    val buffer=ByteArray(8192)
    var total=0
    while(true) {
        val count=input.read(buffer)
        if(count<0) break
        total+=count
        require(total<=limit) { "Rozpakowana treść dokumentu przekracza bezpieczny limit." }
        output.write(buffer,0,count)
    }
    return output.toByteArray()
}

private fun extractHtmlText(html:String):String = html
    .replace(Regex("(?is)<!--.*?-->")," ")
    .replace(Regex("(?is)<(script|style|noscript|svg|iframe|object)[^>]*>.*?</\\1>")," ")
    .replace(Regex("(?i)<(br|/p|/div|/li|/h[1-6]|/tr)[^>]*>"),"\n")
    .replace(Regex("<[^>]+>")," ")
    .replace("&nbsp;"," ").replace("&amp;","&").replace("&quot;","\"")
    .replace("&#39;","'").replace("&lt;","<").replace("&gt;",">")
    .replace(Regex("\\s+")," ").trim()

private class BoundedStringWriter(private val limit:Int):Writer() {
    private val buffer=StringBuilder()
    override fun write(chars:CharArray,offset:Int,length:Int) {
        require(buffer.length+length<=limit) { "Tekst wyodrębniony z PDF przekracza limit 250 000 znaków." }
        buffer.append(chars,offset,length)
    }
    override fun flush() = Unit
    override fun close() = Unit
    fun value():String = buffer.toString()
}
