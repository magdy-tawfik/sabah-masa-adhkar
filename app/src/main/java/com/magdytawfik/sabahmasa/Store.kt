package com.magdytawfik.sabahmasa

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import java.time.*
import javax.inject.Inject
import javax.inject.Singleton

@HiltAndroidApp class SabahApp : Application()

enum class Group(val title: String, val arabic: String, val defaultMinutes: Int) {
    MORNING("أذكار الصباح", "الصباح", 420), EVENING("أذكار المساء", "المساء", 1080);
    val key get() = name.lowercase(java.util.Locale.ROOT)
    companion object { fun parse(key: String?) = entries.firstOrNull { it.key == key } }
}

@Entity(tableName="dhikr") data class Dhikr(@PrimaryKey val id: String, val category: String, val seq: Int, val text: String, val repeat: Int, val virtue: String, val note: String)
@Entity(tableName="progress", primaryKeys=["id","day"]) data class Progress(val id: String, val day: String, val counted: Int)
data class Item(@Embedded val dhikr: Dhikr, val counted: Int) {
    val remaining get() = dhikr.repeat - counted
}

@Entity(tableName="habit",primaryKeys=["category","day"]) data class Habit(val category:String,val day:String,val minute:Int)

data class HistoryRow(val day:String,val completed:Int,val total:Int)

@Dao interface DhikrDao {
    @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun recordHabit(value:Habit)
    @Query("SELECT minute FROM habit WHERE category=:category AND day >= :from AND day <= :today ORDER BY day") suspend fun habit(category:String,from:String,today:String):List<Int>
    @Query("DELETE FROM habit WHERE day < :before") suspend fun trimHabit(before:String)
    @Query("SELECT progress.day AS day, SUM(CASE WHEN progress.counted >= dhikr.`repeat` THEN 1 ELSE 0 END) AS completed, (SELECT COUNT(*) FROM dhikr) AS total FROM progress JOIN dhikr ON progress.id=dhikr.id GROUP BY progress.day") fun history(): Flow<List<HistoryRow>>
    @Query("SELECT dhikr.*, MIN(dhikr.`repeat`, COALESCE(progress.counted, 0)) AS counted FROM dhikr LEFT JOIN progress ON dhikr.id = progress.id AND progress.day = :day ORDER BY dhikr.seq")
    fun observe(day: String): Flow<List<Item>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun seed(items: List<Dhikr>)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun start(row: Progress)
    @Query("UPDATE progress SET counted = counted + 1 WHERE id = :id AND day = :day AND counted < :target") suspend fun tick(id: String, day: String, target: Int): Int
    @Query("SELECT counted FROM progress WHERE id=:id AND day=:day") suspend fun counted(id: String, day: String): Int
    // Two statements in a transaction support Android 8's older SQLite, unlike ON CONFLICT DO UPDATE.
    @Transaction suspend fun decrement(id: String, day: String, target: Int): Int? {
        start(Progress(id, day, 0)); return if(tick(id, day, target)==1) counted(id,day) else null
    }
    @Query("DELETE FROM progress WHERE day = :day AND id IN (SELECT id FROM dhikr WHERE category = :category)") suspend fun reset(day: String, category: String)
    @Query("SELECT COUNT(*) FROM dhikr LEFT JOIN progress ON dhikr.id = progress.id AND progress.day = :day WHERE category = :category AND COALESCE(progress.counted,0) < dhikr.`repeat`") suspend fun unfinished(day: String, category: String): Int
    @Query("SELECT COUNT(*) FROM dhikr WHERE category = :category") suspend fun size(category: String): Int
}
@Database(entities=[Dhikr::class, Progress::class, Habit::class], version=2) abstract class SabahDb : RoomDatabase() { abstract fun dao(): DhikrDao }
@Module @InstallIn(SingletonComponent::class) object StoreModule {
    private val migration=object: androidx.room.migration.Migration(1,2) {
        override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase) { db.execSQL("CREATE TABLE IF NOT EXISTS habit (category TEXT NOT NULL, day TEXT NOT NULL, minute INTEGER NOT NULL, PRIMARY KEY(category,day))") }
    }
    @Provides @Singleton fun db(@ApplicationContext c: Context): SabahDb = Room.databaseBuilder(c, SabahDb::class.java, "sabah.db").addMigrations(migration).build()
}

class DayProvider(private val clock: Clock = Clock.systemUTC(), private val zone: () -> ZoneId = { ZoneId.systemDefault() }) {
    fun now(): ZonedDateTime = ZonedDateTime.ofInstant(clock.instant(), zone())
    fun today(): String = now().toLocalDate().toString()
}
private val Context.settingsData by preferencesDataStore("settings")

data class Reminder(val enabled: Boolean, val minutes: Int, val kind:String="clock")
data class UserSettings(val font: Float = 1f, val haptic: Boolean = true, val theme: String = "system", val exact: Boolean = false,
    val morning: Reminder = Reminder(false,420), val evening: Reminder = Reminder(false,1080), val dynamicColor:Boolean = false) {
    fun reminder(g: Group) = if(g == Group.MORNING) morning else evening
}
@Singleton class Store @Inject constructor(@ApplicationContext private val context: Context, db: SabahDb) {
    val dao = db.dao()
    val local = DayProvider()
    private val sync = kotlinx.coroutines.sync.Mutex()
    private var initialized = false
    val settings = context.settingsData.data.map { p ->
        UserSettings(p[floatPreferencesKey("font")] ?: 1f, p[booleanPreferencesKey("haptic")] ?: true,
            p[stringPreferencesKey("theme")] ?: "system", p[booleanPreferencesKey("exact")] ?: false,
            reminder(p,Group.MORNING), reminder(p,Group.EVENING),p[booleanPreferencesKey("dynamic_color")] ?: false)
    }
    private fun reminder(p: Preferences,g: Group) = Reminder(p[booleanPreferencesKey("${g.key}_enabled")] ?: false, p[intPreferencesKey("${g.key}_minutes")] ?: g.defaultMinutes,p[stringPreferencesKey("${g.key}_kind")] ?: "clock")
    val resumeGroup = context.settingsData.data.map { Group.parse(it[stringPreferencesKey("resume_group")]) }
    suspend fun saveResume(g: Group?) { context.settingsData.edit { p ->
        if(g==null) p.remove(stringPreferencesKey("resume_group")) else p[stringPreferencesKey("resume_group")]=g.key
    } }
    suspend fun setDynamicColor(v:Boolean) { context.settingsData.edit { it[booleanPreferencesKey("dynamic_color")] = v } }
    suspend fun setFont(v: Float) { context.settingsData.edit { it[floatPreferencesKey("font")] = v } }
    suspend fun setHaptic(v: Boolean) { context.settingsData.edit { it[booleanPreferencesKey("haptic")] = v } }
    suspend fun setTheme(v: String) { context.settingsData.edit { it[stringPreferencesKey("theme")] = v } }
    suspend fun setExact(v: Boolean) { context.settingsData.edit { it[booleanPreferencesKey("exact")] = v } }
    suspend fun setReminder(g: Group, enabled: Boolean? = null, minutes: Int? = null, kind:String?=null) {
        context.settingsData.edit { p ->
            enabled?.let { p[booleanPreferencesKey("${g.key}_enabled")] = it }
            minutes?.let { p[intPreferencesKey("${g.key}_minutes")] = it }
            kind?.let { p[stringPreferencesKey("${g.key}_kind")] = it }
        }
    }
    suspend fun ensureSeed() {
        sync.lock()
        try {
            if(initialized) return
            if(context.settingsData.data.first()[intPreferencesKey("catalog_revision")] != 1) {
                val arr = withContext(Dispatchers.IO) { JSONArray(context.assets.open("adhkar.json").bufferedReader().use { it.readText() }) }
                val items = (0 until arr.length()).map { i ->
                    val j = arr.getJSONObject(i)
                    Dhikr(j.getString("id"), j.getString("category"), i, j.getString("text"), j.getInt("repeat"), j.getString("virtue"), j.optString("note"))
                }
                dao.seed(items)
                context.settingsData.edit { it[intPreferencesKey("catalog_revision")] = 1 }
            }
            initialized = true
        } finally { sync.unlock() }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel class SabahViewModel @Inject constructor(private val store: Store, val scheduler: ReminderScheduler, private val feedback: CountFeedback): ViewModel() {
    private val dates = MutableStateFlow(store.local.today())
    val minute = MutableStateFlow(store.local.now().toLocalTime())
    val settings = store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())
    val error = MutableStateFlow(false)
    val history = store.dao.history().map { list -> list.filter{it.completed>0 && it.total>0}.associate { java.time.LocalDate.parse(it.day) to it.completed.toFloat()/it.total } }.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyMap())
    val rows = flow {
        try { store.ensureSeed() } catch (e: Exception) { if (e is CancellationException) throw e; error.value = true; return@flow }
        emitAll(dates.flatMapLatest(store.dao::observe))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    init { viewModelScope.launch { while(isActive) { refresh(); delay(1000L * (60 - store.local.now().second)) } } }
    fun refresh() { dates.value = store.local.today(); minute.value = store.local.now().toLocalTime() }
    suspend fun previousGroup() = store.resumeGroup.first()
    fun rememberSession(g: Group?) = viewModelScope.launch { store.saveResume(g) }
    fun tap(i: Item) = viewModelScope.launch {
        val now=store.local.now()
        val day=now.toLocalDate().toString()
        refresh()
        val count=store.dao.decrement(i.dhikr.id,day,i.dhikr.repeat) ?: return@launch
        if(settings.value.haptic) feedback.play(pulseFor(count,i.dhikr.repeat))
        if(count==i.dhikr.repeat) Group.parse(i.dhikr.category)?.let { g ->
            if(store.dao.unfinished(day,g.key)==0) {
                scheduler.clearNotification(g)
                store.dao.recordHabit(Habit(g.key,day,now.hour*60+now.minute))
                store.dao.trimHabit(now.toLocalDate().minusDays(13).toString())
                if(settings.value.reminder(g).enabled) scheduler.schedule(g,skipToday=true)
            }
        }
    }
    fun reset(g: Group) = viewModelScope.launch { val day = store.local.today(); refresh(); store.dao.reset(day,g.key); scheduler.schedule(g) }
    fun dynamicColor(v:Boolean) = viewModelScope.launch { store.setDynamicColor(v) }
    fun font(v: Float) = viewModelScope.launch { store.setFont(v) }
    fun haptic(v: Boolean) = viewModelScope.launch { store.setHaptic(v) }
    fun theme(v: String) = viewModelScope.launch { store.setTheme(v) }
    fun exact(v: Boolean) = viewModelScope.launch { store.setExact(v); scheduler.all() }
    fun reminder(g: Group, enabled: Boolean? = null, time: Int? = null,kind:String?=null) = viewModelScope.launch { store.setReminder(g,enabled,time,kind); scheduler.schedule(g) }
}
