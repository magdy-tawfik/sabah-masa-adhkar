package com.magdytawfik.sabahmasa

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.*
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.time.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

const val GROUP_KEY = "collection"
private const val CHANNEL = "adhkar_reminders"
private const val DATE_KEY = "scheduled_day"
internal fun nextReminder(now: ZonedDateTime, minutes: Int): ZonedDateTime {
    val time = LocalTime.of(minutes / 60, minutes % 60)
    val candidate = now.toLocalDate().atTime(time).atZone(now.zone)
    return if(candidate.isAfter(now)) candidate else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
}
@EntryPoint @InstallIn(SingletonComponent::class) interface WorkerDependencies {
    fun scheduler(): ReminderScheduler
    fun store(): Store
}
private fun scheduler(c: Context) = EntryPointAccessors.fromApplication(c.applicationContext, WorkerDependencies::class.java).scheduler()
@Singleton class ReminderScheduler @Inject constructor(@ApplicationContext private val context: Context, private val store: Store) {
    private val alarms get() = context.getSystemService(AlarmManager::class.java)
    private val notifications get() = context.getSystemService(NotificationManager::class.java)
    fun canExact() = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()
    fun canNotify() = notifications.areNotificationsEnabled() && (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    private fun id(g: Group) = 31 + g.ordinal
    private fun workName(g: Group) = "adhkar_${g.key}"
    private fun alarmToken(g: Group, day: String = "") = PendingIntent.getBroadcast(context, id(g), Intent(context, AlarmReceiver::class.java).putExtra(GROUP_KEY,g.key).putExtra(DATE_KEY,day), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    suspend fun all() { Group.entries.forEach { schedule(it) } }
    suspend fun schedule(g: Group, continuation: Boolean = false, skipToday:Boolean=false) {
        val cfg = store.settings.first()
        val reminder = cfg.reminder(g)
        val manager = WorkManager.getInstance(context)
        alarms.cancel(alarmToken(g))
        if (!reminder.enabled) { manager.cancelUniqueWork(workName(g)); notifications.cancel(id(g)); return }
        val now = store.local.now()
        val day=now.toLocalDate()
        val targetStart=if(skipToday) day.plusDays(1).atStartOfDay(now.zone).minusNanos(1) else now
        val minutes=if(reminder.kind=="habit") habitReminder(store.dao.habit(g.key,day.minusDays(13).toString(),day.toString()),reminder.minutes) else reminder.minutes
        val prayer=if(reminder.kind=="prayer") {
            val first=prayerReminder(g,targetStart.toLocalDate(),now.zone)
            if(first!=null && first.isAfter(targetStart)) first else prayerReminder(g,targetStart.toLocalDate().plusDays(1),now.zone)
        } else null
        val at=prayer ?: nextReminder(targetStart,minutes)
        if(cfg.exact && canExact()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), alarmToken(g, at.toLocalDate().toString()))
                if (!continuation) manager.cancelUniqueWork(workName(g))
                return
            } catch (_: SecurityException) { /* device permission changed; fall back to regular scheduling */ }
        }
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(Duration.between(now,at).toMillis().coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(GROUP_KEY to g.key, DATE_KEY to at.toLocalDate().toString())).build()
        manager.enqueueUniqueWork(workName(g), if(continuation) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE,req)
    }
    suspend fun deliver(g: Group, scheduledDay: String) {
        val cfg = store.settings.first()
        if (!cfg.reminder(g).enabled || !canNotify() || scheduledDay != store.local.today()) return
        store.ensureSeed()
        if (store.dao.size(g.key) == 0 || store.dao.unfinished(scheduledDay,g.key) == 0) return
        notifications.createNotificationChannel(NotificationChannel(CHANNEL,"تذكيرات الأذكار",NotificationManager.IMPORTANCE_DEFAULT))
        val open = Intent(context,MainActivity::class.java).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(GROUP_KEY,g.key)
        val pending = PendingIntent.getActivity(context,id(g),open,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        notifications.notify(id(g), Notification.Builder(context,CHANNEL).setSmallIcon(R.drawable.ic_bell).setContentTitle(g.title)
            .setContentText("يمكنك قراءة وردك حين يناسبك").setContentIntent(pending).setAutoCancel(true).build())
    }
    fun clearNotification(g: Group) = notifications.cancel(id(g))
}
class ReminderWorker(c: Context,p: WorkerParameters): CoroutineWorker(c,p) {
    override suspend fun doWork(): Result {
        val g = Group.parse(inputData.getString(GROUP_KEY)) ?: return Result.failure()
        val s = scheduler(applicationContext)
        s.deliver(g,inputData.getString(DATE_KEY).orEmpty())
        s.schedule(g,continuation = true)
        return Result.success()
    }
}
private fun BroadcastReceiver.runAsync(body: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try { withTimeout(8500) { body() } } finally { pending.finish() }
    }
}
class AlarmReceiver: BroadcastReceiver() {
    override fun onReceive(c: Context,i: Intent) {
        val g = Group.parse(i.getStringExtra(GROUP_KEY)) ?: return
        runAsync { val s = scheduler(c); s.deliver(g,i.getStringExtra(DATE_KEY).orEmpty()); s.schedule(g) }
    }
}
class ClockReceiver: BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { runAsync { scheduler(c).all() } }
}
