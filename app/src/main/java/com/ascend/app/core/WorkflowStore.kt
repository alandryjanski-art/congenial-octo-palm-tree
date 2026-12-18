package com.ascend.app.core

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.UUID

enum class WorkflowStatus { QUEUED, RUNNING, PAUSED, COMPLETED, FAILED, CANCEL_REQUESTED, CANCELLED }
data class WorkflowRecord(val id:String,val title:String,val status:WorkflowStatus,val input:String,val checkpoint:String,val createdAt:Long,val updatedAt:Long,val error:String)

/** Durable workflow journal. State transitions and checkpoints survive process death. */
class WorkflowStore(context:Context):SQLiteOpenHelper(context,"ascend_workflows.db",null,1) {
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE workflows(id TEXT PRIMARY KEY,title TEXT NOT NULL,status TEXT NOT NULL,input TEXT NOT NULL,checkpoint TEXT NOT NULL DEFAULT '',created_at INTEGER NOT NULL,updated_at INTEGER NOT NULL,error TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE INDEX idx_workflows_status_updated ON workflows(status,updated_at)")
        db.execSQL("CREATE TABLE workflow_events(id INTEGER PRIMARY KEY AUTOINCREMENT,workflow_id TEXT NOT NULL,stage TEXT NOT NULL,detail TEXT NOT NULL,created_at INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX idx_workflow_events_parent ON workflow_events(workflow_id,id)")
    }
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) = Unit
    fun create(title:String,input:String):WorkflowRecord {
        require(title.isNotBlank() && title.length<=160)
        require(input.isNotBlank() && input.length<=20_000)
        val now=System.currentTimeMillis(); val id=UUID.randomUUID().toString()
        writableDatabase.insertOrThrow("workflows",null,ContentValues().apply {
            put("id",id);put("title",title.trim());put("status",WorkflowStatus.QUEUED.name);put("input",input)
            put("checkpoint","");put("created_at",now);put("updated_at",now);put("error","")
        })
        event(id,"created","Workflow utworzony.")
        return get(id)!!
    }
    fun get(id:String):WorkflowRecord? = readableDatabase.rawQuery("SELECT id,title,status,input,checkpoint,created_at,updated_at,error FROM workflows WHERE id=?",arrayOf(id)).use { c ->
        if(!c.moveToFirst()) null else WorkflowRecord(c.getString(0),c.getString(1),runCatching { WorkflowStatus.valueOf(c.getString(2)) }.getOrDefault(WorkflowStatus.FAILED),c.getString(3),c.getString(4),c.getLong(5),c.getLong(6),c.getString(7))
    }
    fun list(limit:Int=50):List<WorkflowRecord> = readableDatabase.rawQuery("SELECT id,title,status,input,checkpoint,created_at,updated_at,error FROM workflows ORDER BY updated_at DESC LIMIT ?",arrayOf(limit.coerceIn(1,200).toString())).use { c ->
        buildList { while(c.moveToNext()) add(WorkflowRecord(c.getString(0),c.getString(1),runCatching { WorkflowStatus.valueOf(c.getString(2)) }.getOrDefault(WorkflowStatus.FAILED),c.getString(3),c.getString(4),c.getLong(5),c.getLong(6),c.getString(7))) }
    }
    fun start(id:String)=transition(id,setOf(WorkflowStatus.QUEUED,WorkflowStatus.PAUSED,WorkflowStatus.FAILED),WorkflowStatus.RUNNING,"started")
    fun pause(id:String)=transition(id,setOf(WorkflowStatus.RUNNING),WorkflowStatus.PAUSED,"paused")
    fun complete(id:String)=transition(id,setOf(WorkflowStatus.RUNNING),WorkflowStatus.COMPLETED,"completed")
    fun fail(id:String,reason:String):Boolean {
        require(reason.length<=1000)
        val changed=writableDatabase.update("workflows",ContentValues().apply { put("status",WorkflowStatus.FAILED.name);put("error",reason);put("updated_at",System.currentTimeMillis()) },"id=? AND status IN (?,?)",arrayOf(id,WorkflowStatus.RUNNING.name,WorkflowStatus.QUEUED.name))>0
        if(changed) event(id,"failed",reason)
        return changed
    }
    fun checkpoint(id:String,stage:String,detail:String):Boolean {
        require(stage.isNotBlank() && stage.length<=100 && detail.length<=8_000)
        val changed=writableDatabase.update("workflows",ContentValues().apply { put("checkpoint",stage+"\n"+detail);put("updated_at",System.currentTimeMillis()) },"id=? AND status=?",arrayOf(id,WorkflowStatus.RUNNING.name))>0
        if(changed) event(id,stage,detail)
        return changed
    }
    fun requestCancel(id:String):Boolean {
        val changed=writableDatabase.update("workflows",ContentValues().apply { put("status",WorkflowStatus.CANCEL_REQUESTED.name);put("updated_at",System.currentTimeMillis()) },"id=? AND status IN (?,?)",arrayOf(id,WorkflowStatus.RUNNING.name,WorkflowStatus.QUEUED.name))>0
        if(changed) event(id,"cancel_requested","Użytkownik poprosił o anulowanie.")
        return changed
    }
    fun acknowledgeCancel(id:String)=transition(id,setOf(WorkflowStatus.CANCEL_REQUESTED),WorkflowStatus.CANCELLED,"cancelled")
    fun recoverInterrupted():Int {
        val changed=writableDatabase.update("workflows",ContentValues().apply { put("status",WorkflowStatus.PAUSED.name);put("updated_at",System.currentTimeMillis()) },"status=?",arrayOf(WorkflowStatus.RUNNING.name))
        return changed
    }
    fun events(id:String):List<String> = readableDatabase.rawQuery("SELECT stage,detail FROM workflow_events WHERE workflow_id=? ORDER BY id",arrayOf(id)).use { c ->
        buildList { while(c.moveToNext()) add(c.getString(0)+": "+c.getString(1)) }
    }
    private fun transition(id:String,from:Set<WorkflowStatus>,to:WorkflowStatus,label:String):Boolean {
        val placeholders=from.joinToString(",") { "?" }
        val changed=writableDatabase.update("workflows",ContentValues().apply { put("status",to.name);put("updated_at",System.currentTimeMillis()) },"id=? AND status IN ($placeholders)",arrayOf(id)+from.map { it.name }.toTypedArray())>0
        if(changed) event(id,label,label)
        return changed
    }
    private fun event(id:String,stage:String,detail:String) {
        writableDatabase.insert("workflow_events",null,ContentValues().apply { put("workflow_id",id);put("stage",stage.take(100));put("detail",detail.take(8_000));put("created_at",System.currentTimeMillis()) })
    }
}
