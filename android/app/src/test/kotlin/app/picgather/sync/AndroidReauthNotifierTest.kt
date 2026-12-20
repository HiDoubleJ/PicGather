package app.picgather.sync

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** AC-5: 알림 권한이 있으면 "다시 로그인 필요" 알림(탭하면 앱 열기), 없으면 띄우지 않는다. */
@RunWith(RobolectricTestRunner::class)
class AndroidReauthNotifierTest {
    private val app = RuntimeEnvironment.getApplication()
    private val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    @Test
    fun postsNotificationWhenPermitted() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        AndroidReauthNotifier(app).notifyReauthRequired()

        val posted = shadowOf(manager).allNotifications.single()
        assertNotNull(posted.contentIntent)
        assertEquals(AndroidReauthNotifier.CHANNEL_ID, posted.channelId)
    }

    @Test
    fun staysSilentWithoutPermission() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        AndroidReauthNotifier(app).notifyReauthRequired()

        assertEquals(0, shadowOf(manager).allNotifications.size)
    }
}
