package com.stillfocus.app

import android.app.AppOpsManager
import android.app.role.RoleManager
import android.app.usage.UsageStatsManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.telecom.TelecomManager
import com.stillfocus.core.*
import java.time.*

data class Session(val id: Long, val start: Long, val elapsed: Long, val duration: Long, val boot: Int, val subject: String, val strict: Boolean, val premium: Boolean, val kind: String, val finished: Long?, val actual: Long) {
    fun remaining(context: Context) = FocusClock(start,elapsed,duration,boot).remaining(System.currentTimeMillis(),SystemClock.elapsedRealtime(),bootCount(context))
}
data class Task(val id: Long,val title:String,val done:Boolean)
data class Rule(val pkg:String,val limit:Int)
data class Plan(val id:Long,val start:Int,val end:Int,val days:Int)
data class Installed(val pkg:String,val label:String)
data class Usage(val pkg:String,val ms:Long)
fun bootCount(c:Context)=Settings.Global.getInt(c.contentResolver,Settings.Global.BOOT_COUNT,-1)
class Store private constructor(private val c: Context): SQLiteOpenHelper(c,"stillfocus.db",null,1) {
    val prefs = c.getSharedPreferences("settings",Context.MODE_PRIVATE)
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE sessions(id INTEGER PRIMARY KEY AUTOINCREMENT,start INTEGER NOT NULL,elapsed INTEGER NOT NULL,duration INTEGER NOT NULL,boot INTEGER NOT NULL,subject TEXT NOT NULL,strict INTEGER NOT NULL,premium INTEGER NOT NULL,kind TEXT NOT NULL,finished INTEGER,actual INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE UNIQUE INDEX single_active ON sessions((1)) WHERE finished IS NULL")
        db.execSQL("CREATE TABLE rules(pkg TEXT PRIMARY KEY,lim INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE plans(id INTEGER PRIMARY KEY AUTOINCREMENT,start INTEGER NOT NULL,end INTEGER NOT NULL,days INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE tasks(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,done INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE subjects(name TEXT PRIMARY KEY)")
        db.execSQL("INSERT INTO subjects VALUES ('General')")
    }
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) { error("Add explicit migration before changing schema") }
    @Synchronized fun active():Session? { val s=readableDatabase.rawQuery("SELECT * FROM sessions WHERE finished IS NULL",null).use { if(it.moveToFirst()) it.session() else null }; if(s!=null && s.remaining(c)==0L){ finish(s,true);return null }; return s }
    private fun android.database.Cursor.session()=Session(getLong(0),getLong(1),getLong(2),getLong(3),getInt(4),getString(5),getInt(6)==1,getInt(7)==1,getString(8),if(isNull(9))null else getLong(9),getLong(10))
    @Synchronized fun start(minutes:Int,subject:String,strict:Boolean,premium:Boolean,kind:String="focus"):Boolean {
        if(active()!=null || minutes !in 1..180)return false
        return writableDatabase.insert("sessions",null,ContentValues().apply { put("start",System.currentTimeMillis());put("elapsed",SystemClock.elapsedRealtime());put("duration",minutes*MINUTE_MS);put("boot",bootCount(c));put("subject",subject);put("strict",if(strict)1 else 0);put("premium",if(premium)1 else 0);put("kind",kind) })!=-1L
    }
    @Synchronized fun finish(s:Session,complete:Boolean=false){ writableDatabase.update("sessions",ContentValues().apply { put("finished",System.currentTimeMillis());put("actual",if(complete)s.duration else s.duration-s.remaining(c)) },"id=? AND finished IS NULL",arrayOf(s.id.toString())) }
    fun history():List<Session> = readableDatabase.rawQuery("SELECT * FROM sessions WHERE finished IS NOT NULL ORDER BY start DESC",null).use { buildList { while(it.moveToNext())add(it.session()) } }
    fun rules():List<Rule> = readableDatabase.rawQuery("SELECT pkg,lim FROM rules ORDER BY pkg",null).use { buildList { while(it.moveToNext())add(Rule(it.getString(0),it.getInt(1))) } }
    fun rule(pkg:String,limit:Int?){ if(limit==null)writableDatabase.delete("rules","pkg=?",arrayOf(pkg)) else writableDatabase.insertWithOnConflict("rules",null,ContentValues().apply{put("pkg",pkg);put("lim",limit.coerceIn(0,1440))},SQLiteDatabase.CONFLICT_REPLACE) }
    fun plans():List<Plan> = readableDatabase.rawQuery("SELECT * FROM plans ORDER BY start",null).use { buildList { while(it.moveToNext())add(Plan(it.getLong(0),it.getInt(1),it.getInt(2),it.getInt(3))) } }
    fun addPlan(start:Int,end:Int,days:Int){ if(start in 0..1439 && end in 0..1439 && start!=end && days in 1..127)writableDatabase.insert("plans",null,ContentValues().apply{put("start",start);put("end",end);put("days",days)}) }
    fun deletePlan(id:Long){ writableDatabase.delete("plans","id=?",arrayOf(id.toString())) }
    fun scheduleActive() = plans().any { p -> Schedule(p.start,p.end,DayOfWeek.values().filter{ p.days and (1 shl (it.value-1)) !=0 }.toSet()).active(LocalDateTime.now()) }
    fun tasks():List<Task> = readableDatabase.rawQuery("SELECT * FROM tasks ORDER BY done,id DESC",null).use { buildList { while(it.moveToNext())add(Task(it.getLong(0),it.getString(1),it.getInt(2)==1)) } }
    fun addTask(title:String){ if(title.isNotBlank())writableDatabase.insert("tasks",null,ContentValues().apply{put("title",title.trim().take(150))}) }
    fun taskDone(id:Long,done:Boolean){ writableDatabase.update("tasks",ContentValues().apply{put("done",if(done)1 else 0)},"id=?",arrayOf(id.toString())) }
    fun deleteTask(id:Long){writableDatabase.delete("tasks","id=?",arrayOf(id.toString()))}
    fun subjects():List<String> = readableDatabase.rawQuery("SELECT name FROM subjects ORDER BY name",null).use { buildList { while(it.moveToNext())add(it.getString(0)) } }
    fun addSubject(s:String){ if(s.isNotBlank())writableDatabase.insertWithOnConflict("subjects",null,ContentValues().apply{put("name",s.trim().take(60))},SQLiteDatabase.CONFLICT_IGNORE) }
    @Synchronized fun clear(){ val db=writableDatabase;db.beginTransaction();try{listOf("sessions","rules","plans","tasks","subjects").forEach{db.delete(it,null,null)};db.execSQL("INSERT INTO subjects VALUES ('General')");db.setTransactionSuccessful()}finally{db.endTransaction()};prefs.edit().clear().commit() }
    companion object { @Volatile private var instance:Store?=null; fun get(c:Context):Store=instance?:synchronized(this){instance?:Store(c.applicationContext).also{instance=it}} }
}
fun protectedPackages(c:Context):Set<String> = buildSet {
    addAll(listOf("android","com.android.systemui","com.android.settings","com.android.phone","com.android.server.telecom","com.android.permissioncontroller","com.google.android.permissioncontroller","com.android.packageinstaller","com.google.android.packageinstaller","com.android.emergency","com.google.android.dialer","com.android.dialer","com.android.contacts","com.android.incallui"))
    val pm=c.packageManager
    listOf(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),Intent(Intent.ACTION_DIAL),Intent(Settings.ACTION_SETTINGS)).forEach { i -> pm.queryIntentActivities(i,0).forEach{add(it.activityInfo.packageName)} }
    runCatching{c.getSystemService(TelecomManager::class.java).defaultDialerPackage}.getOrNull()?.let{add(it)}
}
fun installed(c:Context):List<Installed> { val safe=protectedPackages(c);val pm=c.packageManager;return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0).map{Installed(it.activityInfo.packageName,it.loadLabel(pm).toString())}.distinctBy{it.pkg}.filter{safePackage(it.pkg,c.packageName,safe)}.sortedBy{it.label.lowercase()} }
fun hasUsage(c:Context):Boolean { val ops=c.getSystemService(AppOpsManager::class.java);return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),c.packageName)==AppOpsManager.MODE_ALLOWED }
fun usage(c:Context):List<Usage> { if(!hasUsage(c))return emptyList();val start=LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();return runCatching{c.getSystemService(UsageStatsManager::class.java).queryAndAggregateUsageStats(start,System.currentTimeMillis()).map{Usage(it.key,it.value.totalTimeInForeground)}.filter{it.ms>0}.sortedByDescending{it.ms}}.getOrDefault(emptyList()) }
fun hasBlocking(c:Context):Boolean = Settings.Secure.getString(c.contentResolver,Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty().split(':').any{android.content.ComponentName.unflattenFromString(it)==android.content.ComponentName(c,FocusAccessibility::class.java)}
