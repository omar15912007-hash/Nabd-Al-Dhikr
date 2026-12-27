package com.nabdaldhikr.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * يعيد جدولة تذكيرات الأذكار الفلكية تلقائياً عند إعادة تشغيل الهاتف أو تغيير المنطقة الزمنية أو الوقت أو تحديث التطبيق.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            ReminderScheduler.rescheduleIfEnabled(context)
        }
    }
}
