package com.ascend.app.core

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import java.util.UUID

enum class ProposalStatus { DRAFT, APPROVED, APPLIED, REJECTED, ROLLED_BACK }
data class StoredAppChange(val id:String,val title:String,val description:String,val type:UiChangeType,val files:List<String>,val status:ProposalStatus,val createdAt:Long,val updatedAt:Long)

/** Approval ledger only. Generated code is never executed by this store. */
class AppChangeStore(context:Context):SQLiteOpenHelper(context,"ascend_app_changes.db",null,1) {
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE app_changes(id TEXT PRIMARY KEY,title TEXT NOT NULL,description TEXT NOT NULL,type TEXT NOT NULL,files_json TEXT NOT NULL,status TEXT NOT NULL,created_at INTEGER NOT NULL,updated_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) = Unit
    fun propose(proposal:UiChangeProposal):StoredAppChange {
        val errors=AppChangePolicy.validate(proposal);require(errors.isEmpty()) { errors.joinToString(" ") }
        val id=UUID.randomUUID().toString();val now=System.currentTimeMillis()
        val files=JSONArray().apply { proposal.files.forEach { put(it) } }.toString()
        writableDatabase.insertOrThrow("app_changes",null,ContentValues().apply {
            put("id",id);put("title",proposal.title.trim());put("description",proposal.description.trim());put("type",proposal.type.name)
            put("files_json",files);put("status",ProposalStatus.DRAFT.name);put("created_at",now);put("updated_at",now)
        })
        return get(id)!!
    }
    fun get(id:String):StoredAppChange? = readableDatabase.rawQuery("SELECT id,title,description,type,files_json,status,created_at,updated_at FROM app_changes WHERE id=?",arrayOf(id)).use { c ->
        if(!c.moveToFirst()) null else decode(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getString(5),c.getLong(6),c.getLong(7))
    }
    fun list(limit:Int=50):List<StoredAppChange> = readableDatabase.rawQuery("SELECT id,title,description,type,files_json,status,created_at,updated_at FROM app_changes ORDER BY updated_at DESC LIMIT ?",arrayOf(limit.coerceIn(1,200).toString())).use { c ->
        buildList { while(c.moveToNext()) add(decode(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getString(5),c.getLong(6),c.getLong(7))) }
    }
    fun approve(id:String)=move(id,ProposalStatus.DRAFT,ProposalStatus.APPROVED)
    fun reject(id:String)=move(id,ProposalStatus.DRAFT,ProposalStatus.REJECTED)
    /** A trusted preview/build pipeline must validate the exact approved revision before this call. */
    fun markApplied(id:String,approvedRevision:String):Boolean {
        require(approvedRevision.isNotBlank() && approvedRevision.length<=160)
        val row=get(id) ?: return false
        require(AppChangePolicy.validate(UiChangeProposal(row.title,row.description,row.type,row.files,true)).isEmpty())
        return move(id,ProposalStatus.APPROVED,ProposalStatus.APPLIED)
    }
    /** Records a successful external rollback; does not claim to revert files by itself. */
    fun markRolledBack(id:String,rollbackRevision:String):Boolean {
        require(rollbackRevision.isNotBlank() && rollbackRevision.length<=160)
        return move(id,ProposalStatus.APPLIED,ProposalStatus.ROLLED_BACK)
    }
    private fun move(id:String,from:ProposalStatus,to:ProposalStatus):Boolean =
        writableDatabase.update("app_changes",ContentValues().apply { put("status",to.name);put("updated_at",System.currentTimeMillis()) },"id=? AND status=?",arrayOf(id,from.name))>0
    private fun decode(id:String,title:String,description:String,type:String,files:String,status:String,created:Long,updated:Long):StoredAppChange {
        val array=JSONArray(files)
        return StoredAppChange(id,title,description,runCatching { UiChangeType.valueOf(type) }.getOrDefault(UiChangeType.COMPONENT),
            buildList { for(i in 0 until array.length()) add(array.getString(i)) },
            runCatching { ProposalStatus.valueOf(status) }.getOrDefault(ProposalStatus.REJECTED),created,updated)
    }
}
