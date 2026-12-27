package com.nabdaldhikr.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * يستقبل منبّه AlarmManager المقاوم لوضع توفير الطاقة (Doze)،
 * يعرض إشعار الذكر فوراً ثم يُجدول موعد اليوم التالي فلكياً.
 */
class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val type = intent?.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TYPE) ?: return
        if (!ReminderScheduler.isEnabled(context)) return

        ReminderNotifier.showReminder(context, type)
        ReminderScheduler.scheduleNext(context, type)
    }
}
