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

data class AutomationRule(val id:Long,val title:String,val note:String,val enabled:Boolean,val repeatDaily:Boolean,val delayMinutes:Long)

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
    fun all():List<AutomationRule> = readableDatabase.rawQuery("SELECT id,title,note,enabled,daily,delay_minutes FROM rules ORDER BY id DESC",null).use { c ->
        buildList { while(c.moveToNext()) add(AutomationRule(c.getLong(0),c.getString(1),c.getString(2),c.getInt(3)==1,c.getInt(4)==1,c.getLong(5))) }
    }
    fun setEnabled(id:Long,enabled:Boolean):Boolean {
        val rule=all().firstOrNull { it.id==id } ?: return false
        writableDatabase.update("rules",ContentValues().apply { put("enabled",if(enabled)1 else 0) },"id=?",arrayOf(id.toString()))
        val manager=WorkManager.getInstance(app); manager.cancelUniqueWork("ascend-reminder-$id")
        if(enabled) schedule(id,rule.title,rule.note,rule.delayMinutes,rule.repeatDaily)
        return true
    }
    private fun schedule(id:Long,title:String,note:String,delay:Long,daily:Boolean) {
        val data=workDataOf("rule_id" to id,"title" to title,"note" to note)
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
        if(!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) return Result.success()
        val manager=applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(Build.VERSION.SDK_INT>=26) manager.createNotificationChannel(NotificationChannel("ascend_reminders","ASCEND przypomnienia",NotificationManager.IMPORTANCE_DEFAULT))
        val notification=NotificationCompat.Builder(applicationContext,"ascend_reminders")
            .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title)
            .setContentText(note.ifBlank { "Czas na zaplanowane przypomnienie." }).setStyle(NotificationCompat.BigTextStyle().bigText(note.ifBlank { "Czas na zaplanowane przypomnienie." }))
            .setAutoCancel(true).build()
        manager.notify(inputData.getLong("rule_id",0L).toInt(),notification)
        return Result.success()
    }
}

/** Encrypted backup envelope primitive. Callers must supply an explicit data snapshot; secrets are excluded by design. */
object BackupEngine {
    private const val ALIAS="ascend_backup_key_v1"
    private const val TRANSFORMATION="AES/GCM/NoPadding"
    private fun key():java.security.Key {
        val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        store.getKey(ALIAS,null)?.let { return it }
        val generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }
    fun seal(json:String):String {
        require(json.length<=5_000_000) { "Kopia przekracza limit 5 MB." }
        val parsed=JSONObject(json)
        require(parsed.optInt("schema_version",0)>0) { "Nieznana wersja formatu kopii." }
        val cipher=Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE,key()) }
        val packed=cipher.iv+cipher.doFinal(json.toByteArray(Charsets.UTF_8))
        return JSONObject().put("format","ASCEND_BACKUP").put("version",1).put("payload",Base64.encodeToString(packed,Base64.NO_WRAP)).toString()
    }
    fun open(envelope:String):String {
        require(envelope.length<=7_000_000) { "Plik kopii jest zbyt duży." }
        val wrapper=JSONObject(envelope)
        require(wrapper.optString("format")=="ASCEND_BACKUP" && wrapper.optInt("version")==1) { "Nieobsługiwany format kopii." }
        val packed=Base64.decode(wrapper.getString("payload"),Base64.NO_WRAP)
        require(packed.size>28) { "Uszkodzony plik kopii." }
        val cipher=Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,packed.copyOfRange(0,12))) }
        val json=String(cipher.doFinal(packed.copyOfRange(12,packed.size)),Charsets.UTF_8)
        require(JSONObject(json).optInt("schema_version",0)>0) { "Brak poprawnej wersji danych." }
        return json
    }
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
