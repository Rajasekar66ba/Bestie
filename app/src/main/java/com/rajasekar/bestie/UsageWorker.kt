
package com.rajasekar.bestie

import android.app.usage.UsageStatsManager
import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.Calendar

class UsageWorker(c: Context, p: WorkerParameters) : Worker(c, p) {

    private val social = setOf(
        "com.instagram.android",
        "com.google.android.youtube",
        "com.whatsapp",
        "com.facebook.katana",
        "com.twitter.android",
        "com.snapchat.android",
        "com.zhiliaoapp.musically",
        "org.telegram.messenger"
    )

    override fun doWork(): Result {
        val ctx = applicationContext
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)

        if (hour < 7 || hour >= 23) return Result.success()

        val now = System.currentTimeMillis()
        val prefs = ctx.getSharedPreferences("cfg", 0)

        val usm = ctx.getSystemService(
            Context.USAGE_STATS_SERVICE
        ) as UsageStatsManager

        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)

        val stats = usm.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            cal.timeInMillis,
            now
        )

        val mins = stats
            .filter { it.packageName in social }
            .sumOf { it.totalTimeInForeground } / 60000

        if (
            mins >= 60 &&
            now - prefs.getLong("lastNudge", 0) > 2 * 3600_000L
        ) {
            val history = listOf(
                "user" to "I spent $mins minutes on social media today. Give me a short, caring reminder."
            )

            val line = Api.ask(ctx, history, "Bestie")
            Bestie.show(ctx, line)

            prefs.edit().putLong("lastNudge", now).apply()

        } else if (
            hour in 9..21 &&
            now - prefs.getLong("lastWater", 0) > 3 * 3600_000L
        ) {
            Bestie.show(
                ctx,
                "Thanni kudichiya da? 💧 Konjam kudi, apdiye stretch pannu!"
            )

            prefs.edit().putLong("lastWater", now).apply()
        }

        return Result.success()
    }
}
