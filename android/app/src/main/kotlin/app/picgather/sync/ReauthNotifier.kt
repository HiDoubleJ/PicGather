package app.picgather.sync

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.picgather.MainActivity
import app.picgather.R

private const val NOTIFICATION_ID = 1001
private const val TAG = "ReauthNotifier"

/** "다시 로그인 필요" 알림 경계 (AC-5). 테스트에서는 Fake로 바꾼다. */
fun interface ReauthNotifier {
    fun notifyReauthRequired()
}

/** 알림 권한이 있을 때만 알림을 띄운다 (탭하면 앱 열기). 없으면 화면 상태(AC-6)로만 알린다. */
class AndroidReauthNotifier(context: Context) : ReauthNotifier {
    private val appContext = context.applicationContext
    private val manager = NotificationManagerCompat.from(appContext)

    override fun notifyReauthRequired() {
        if (!canNotify()) return
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(appContext.getString(R.string.auto_upload_channel_name))
                .build()
        )
        val open = PendingIntent.getActivity(
            appContext,
            0,
            Intent(appContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(appContext.getString(R.string.auto_upload_reauth_title))
            .setContentText(appContext.getString(R.string.auto_upload_reauth_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // 확인 직후 권한이 철회된 경우. 화면 상태(AC-6)는 이미 "다시 로그인 필요"다.
            Log.w(TAG, "notification permission revoked", e)
        }
    }

    private fun canNotify(): Boolean {
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permitted && manager.areNotificationsEnabled()
    }

    companion object {
        const val CHANNEL_ID = "auto_upload_status"
    }
}
