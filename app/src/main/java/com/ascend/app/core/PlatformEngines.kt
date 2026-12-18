package com.ascend.app.core

import android.content.Context
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import java.util.concurrent.TimeUnit
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import java.security.SecureRandom
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class AutomationRule(val id:Long,val title:String,val note:String,val enabled:Boolean,val repeatDaily:Boolean,val delayMinutes:Long,val createdAt:Long)

/** Small local rule store. Rules only create reminders; they cannot perform external actions. */
class AutomationStore(context:Context) : SQLiteOpenHelper(context,"ascend_automations.db",null,1) {
    private val app=context.applicationContext
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE rules(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,note TEXT NOT NULL,enabled INTEGER NOT NULL,daily INTEGER NOT NULL,delay_minutes INTEGER NOT NULL,created INTEGER NOT NULL)")
    }
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) {}
    fun create(title:String,note:String,delayMinutes:Long,daily:Boolean):Long {
        require(title.isNotBlank() && title.length<=100) { "Tytuł przypomnienia musi mieć 1–100 znaków." }
        require(delayMinutes in 1..525600) { "Termin musi mieścić się w zakresie 1 minuty–365 dni." }
        val id=writableDatabase.insertOrThrow("rules",null,ContentValues().apply {
            put("title",title.trim());put("note",note.trim().take(500));put("enabled",1);put("daily",if(daily)1 else 0);put("delay_minutes",delayMinutes);put("created",System.currentTimeMillis())
        })
        schedule(id,title.trim(),note.trim(),delayMinutes,daily)
        return id
    }
    fun all():List<AutomationRule> = readableDatabase.rawQuery("SELECT id,title,note,enabled,daily,delay_minutes,created FROM rules ORDER BY id DESC",null).use { c ->
        buildList { while(c.moveToNext()) add(AutomationRule(c.getLong(0),c.getString(1),c.getString(2),c.getInt(3)==1,c.getInt(4)==1,c.getLong(5),c.getLong(6))) }
    }
    fun setEnabled(id:Long,enabled:Boolean):Boolean {
        val rule=all().firstOrNull { it.id==id } ?: return false
        writableDatabase.update("rules",ContentValues().apply { put("enabled",if(enabled)1 else 0) },"id=?",arrayOf(id.toString()))
        val manager=WorkManager.getInstance(app); manager.cancelUniqueWork("ascend-reminder-$id")
        if(enabled) schedule(id,rule.title,rule.note,remaining(rule),rule.repeatDaily)
        return true
    }
    fun markCompleted(id:Long) { writableDatabase.update("rules",ContentValues().apply { put("enabled",0) },"id=?",arrayOf(id.toString())) }
    fun rescheduleAll() { all().filter { it.enabled }.forEach { rule -> schedule(rule.id,rule.title,rule.note,remaining(rule),rule.repeatDaily) } }
    private fun remaining(rule:AutomationRule):Long = ((rule.createdAt+rule.delayMinutes*60_000L-System.currentTimeMillis()).coerceAtLeast(if(rule.repeatDaily) 1L else 60_000L)/60_000L).coerceAtLeast(1L)
    private fun schedule(id:Long,title:String,note:String,delay:Long,daily:Boolean) {
        val data=workDataOf("rule_id" to id,"title" to title,"note" to note,"daily" to daily)
        val manager=WorkManager.getInstance(app)
        if(daily) {
            val request=PeriodicWorkRequestBuilder<ReminderWorker>(24,TimeUnit.HOURS).setInitialDelay(delay,TimeUnit.MINUTES).setInputData(data).build()
            manager.enqueueUniquePeriodicWork("ascend-reminder-$id",ExistingPeriodicWorkPolicy.UPDATE,request)
        } else {
            val request=OneTimeWorkRequestBuilder<ReminderWorker>().setInitialDelay(delay,TimeUnit.MINUTES).setInputData(data).build()
            manager.enqueueUniqueWork("ascend-reminder-$id",ExistingWorkPolicy.REPLACE,request)
        }
    }
}

class ReminderWorker(context:Context,params:WorkerParameters):Worker(context,params) {
    override fun doWork():Result {
        val title=inputData.getString("title") ?: return Result.failure()
        val note=inputData.getString("note").orEmpty()
        if(NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            val manager=applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if(Build.VERSION.SDK_INT>=26) manager.createNotificationChannel(NotificationChannel("ascend_reminders","ASCEND przypomnienia",NotificationManager.IMPORTANCE_DEFAULT))
            val notification=NotificationCompat.Builder(applicationContext,"ascend_reminders")
                .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title)
                .setContentText(note.ifBlank { "Czas na zaplanowane przypomnienie." }).setStyle(NotificationCompat.BigTextStyle().bigText(note.ifBlank { "Czas na zaplanowane przypomnienie." }))
                .setAutoCancel(true).build()
            manager.notify(inputData.getLong("rule_id",0L).toInt(),notification)
        }
        if(!inputData.getBoolean("daily",false)) {
            val store=AutomationStore(applicationContext)
            store.markCompleted(inputData.getLong("rule_id",0L))
            store.close()
        }
        return Result.success()
    }
}

/** Portable, password-protected backup. API keys and encrypted secret stores are never included. */
object BackupEngine {
    private const val ITERATIONS=180_000
    private const val MAX_ARCHIVE=40*1024*1024
    private val databaseNames=setOf("ascend.db","ascend_workspace.db","ascend_memory.db","ascend_intelligence.db","ascend_automations.db")
    private val preferenceNames=setOf("ascend_user_profile.xml","ascend_settings.xml","ascend_tool_permissions.xml")
    fun exportSnapshot(context:Context,password:String):String {
        require(password.length>=10) { "Hasło kopii musi mieć co najmniej 10 znaków." }
        val root=ByteArrayOutputStream()
        val files=mutableListOf<Pair<String,ByteArray>>()
        databaseNames.forEach { name ->
            val file=context.getDatabasePath(name)
            if(file.exists()) {
                val db=SQLiteDatabase.openDatabase(file.absolutePath,null,SQLiteDatabase.OPEN_READWRITE)
                try {
                    val busy=db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)",null).use { if(it.moveToFirst()) it.getInt(0) else 1 }
                    require(busy==0) { "Baza jest zajęta. Zamknij inne operacje i spróbuj ponownie." }
                } finally { db.close() }
                files += ("databases/"+name) to file.readBytes()
            }
        }
        val prefsDir=File(context.applicationInfo.dataDir,"shared_prefs")
        preferenceNames.forEach { name -> File(prefsDir,name).takeIf { it.isFile }?.let { files += ("shared_prefs/"+name) to it.readBytes() } }
        require(files.isNotEmpty()) { "Nie znaleziono danych do skopiowania." }
        val manifest=JSONObject().put("schema_version",2).put("created_at",System.currentTimeMillis())
            .put("files",org.json.JSONArray().apply { files.forEach { (name,bytes) -> put(JSONObject().put("name",name).put("sha256",sha256(bytes)).put("size",bytes.size)) } })
        ZipOutputStream(root).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json")); zip.write(manifest.toString().toByteArray(Charsets.UTF_8)); zip.closeEntry()
            files.forEach { (name,bytes) -> zip.putNextEntry(ZipEntry(name)); zip.write(bytes); zip.closeEntry() }
        }
        val plain=root.toByteArray()
        require(plain.size<=MAX_ARCHIVE) { "Kopia przekracza limit 40 MB." }
        val salt=ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv=ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,derive(password,salt),GCMParameterSpec(128,iv))
        val encrypted=cipher.doFinal(plain)
        return JSONObject().put("format","ASCEND_BACKUP").put("version",2)
            .put("salt",Base64.encodeToString(salt,Base64.NO_WRAP))
            .put("iv",Base64.encodeToString(iv,Base64.NO_WRAP))
            .put("payload",Base64.encodeToString(encrypted,Base64.NO_WRAP)).toString()
    }
    fun restoreSnapshot(context:Context,password:String,envelope:String) {
        require(password.length>=10) { "Hasło kopii musi mieć co najmniej 10 znaków." }
        require(envelope.length<=60*1024*1024) { "Plik kopii jest zbyt duży." }
        val wrapper=JSONObject(envelope)
        require(wrapper.optString("format")=="ASCEND_BACKUP" && wrapper.optInt("version")==2) { "Nieobsługiwany format kopii." }
        val salt=Base64.decode(wrapper.getString("salt"),Base64.NO_WRAP)
        val iv=Base64.decode(wrapper.getString("iv"),Base64.NO_WRAP)
        require(salt.size==16 && iv.size==12) { "Nieprawidłowe parametry szyfrowania." }
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,derive(password,salt),GCMParameterSpec(128,iv))
        val plain=cipher.doFinal(Base64.decode(wrapper.getString("payload"),Base64.NO_WRAP))
        require(plain.size<=MAX_ARCHIVE) { "Rozpakowana kopia przekracza limit." }
        val entries=linkedMapOf<String,ByteArray>()
        ZipInputStream(ByteArrayInputStream(plain)).use { zip ->
            while(true) {
                val entry=zip.nextEntry ?: break
                require(!entry.isDirectory && (entry.name=="manifest.json" ||
                    (entry.name.startsWith("databases/") && entry.name.removePrefix("databases/") in databaseNames) ||
                    (entry.name.startsWith("shared_prefs/") && entry.name.removePrefix("shared_prefs/") in preferenceNames))) { "Kopia zawiera niedozwolony plik." }
                val out=ByteArrayOutputStream(); val buffer=ByteArray(8192); var total=0
                while(true) { val n=zip.read(buffer); if(n<0) break; total+=n; require(total<=MAX_ARCHIVE) { "Wpis kopii jest zbyt duży." }; out.write(buffer,0,n) }
                require(entries.put(entry.name,out.toByteArray())==null) { "Duplikat pliku w kopii." }
                zip.closeEntry()
            }
        }
        val manifest=JSONObject(String(entries["manifest.json"] ?: throw IllegalArgumentException("Brak manifestu kopii."),Charsets.UTF_8))
        require(manifest.optInt("schema_version")==2) { "Nieobsługiwana wersja danych." }
        val listed=manifest.optJSONArray("files") ?: throw IllegalArgumentException("Manifest kopii jest uszkodzony.")
        require(listed.length() in 1..16) { "Nieprawidłowa liczba plików w kopii." }
        val validated=mutableListOf<Pair<String,ByteArray>>()
        for(i in 0 until listed.length()) {
            val item=listed.getJSONObject(i); val name=item.getString("name"); val bytes=entries[name] ?: throw IllegalArgumentException("Brakuje pliku: "+name)
            require(item.getInt("size")==bytes.size && item.getString("sha256")==sha256(bytes)) { "Nie zgadza się suma kontrolna: "+name }
            validated += name to bytes
        }
        require(validated.size==entries.size-1) { "Kopia zawiera nieopisane pliki." }
        val root=File(context.applicationInfo.dataDir)
        val staged=validated.map { (name,bytes) ->
            val target=File(root,name)
            val temp=File(target.parentFile,target.name+".restore")
            target.parentFile?.mkdirs()
            temp.writeBytes(bytes)
            if(target.parentFile?.name=="databases") {
                val checkDb=SQLiteDatabase.openDatabase(temp.absolutePath,null,SQLiteDatabase.OPEN_READONLY)
                val healthy=try { checkDb.rawQuery("PRAGMA quick_check",null).use { it.moveToFirst() && it.getString(0)=="ok" } }
                    finally { checkDb.close() }
                require(healthy) { "Baza danych jest uszkodzona: "+target.name }
            }
            target to temp
        }
        val backups=mutableListOf<Pair<File,File>>()
        val installed=mutableListOf<File>()
        try {
            staged.forEach { (target,temp) ->
                val backup=File(target.parentFile,target.name+".previous")
                if(target.exists()) {
                    require(target.renameTo(backup)) { "Nie można zabezpieczyć obecnego pliku: "+target.name }
                    backups += target to backup
                }
                require(temp.renameTo(target)) { "Nie można przywrócić pliku: "+target.name }
                installed += target
            }
            backups.forEach { it.second.delete() }
            databaseNames.forEach { name ->
                File(context.getDatabasePath(name).absolutePath+"-wal").delete()
                File(context.getDatabasePath(name).absolutePath+"-shm").delete()
                File(context.getDatabasePath(name).absolutePath+"-journal").delete()
            }
            preferenceNames.forEach { name -> File(File(context.applicationInfo.dataDir,"shared_prefs"),name+".bak").delete() }
        } catch(e:Exception) {
            installed.forEach { it.delete() }
            backups.asReversed().forEach { (target,backup) -> if(backup.exists()) backup.renameTo(target) }
            throw e
        } finally { staged.forEach { it.second.delete() } }
    }
    private fun derive(password:String,salt:ByteArray):SecretKeySpec {
        val spec=PBEKeySpec(password.toCharArray(),salt,ITERATIONS,256)
        return try { SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,"AES") }
        finally { spec.clearPassword() }
    }
    private fun sha256(bytes:ByteArray)=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}

data class ReviewSchedule(val intervalDays:Int,val nextReviewAt:Long,val ease:Double,val repetitions:Int)
/** Conservative SM-2-style review intervals, kept deterministic and testable. */
object LearningScheduler {
    fun grade(previous:ReviewSchedule?,quality:Int,now:Long=System.currentTimeMillis()):ReviewSchedule {
        require(quality in 0..5) { "Ocena musi być w zakresie 0–5." }
        val old=previous ?: ReviewSchedule(0,now,2.5,0)
        val ease=(old.ease+(0.1-(5-quality)*(0.08+(5-quality)*0.02))).coerceAtLeast(1.3).coerceAtMost(3.0)
        val repetitions=if(quality<3) 0 else old.repetitions+1
        val interval=when { quality<3->1; repetitions==1->1; repetitions==2->6; else->(old.intervalDays*ease).toInt().coerceAtLeast(1).coerceAtMost(365) }
        return ReviewSchedule(interval,now+interval*24L*60L*60L*1000L,ease,repetitions)
    }
}

/** Local, non-invasive diagnostics. Does not read secrets or upload telemetry. */
object DiagnosticsEngine {
    fun inspect(context:Context,automationCount:Int):String {
        val notifications=NotificationManagerCompat.from(context).areNotificationsEnabled()
        val free=context.filesDir.usableSpace
        val total=context.filesDir.totalSpace
        return buildString {
            appendLine("ASCEND LOCAL DIAGNOSTICS")
            appendLine("Android API: ${Build.VERSION.SDK_INT}")
            appendLine("Powiadomienia: ${if(notifications) "włączone" else "wyłączone"}")
            appendLine("Reguły automatyzacji: $automationCount")
            appendLine("Pamięć aplikacji: ${free/1024/1024} MB wolne / ${total/1024/1024} MB")
            appendLine("Pakiet aplikacji: ${context.packageName}")
            appendLine("Telemetria: brak; diagnostyka działa lokalnie.")
        }
    }
}
