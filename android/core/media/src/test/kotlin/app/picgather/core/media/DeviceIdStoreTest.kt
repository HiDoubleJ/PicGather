package app.picgather.core.media

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DeviceIdStoreTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun generatedIdMatchesContractPatternAndIsReused() {
        val first = DeviceIdStore(context).deviceId()

        assertTrue(first, Regex("^[A-Za-z0-9_-]{8,64}$").matches(first))
        assertEquals(first, DeviceIdStore(context).deviceId())
    }

    @Test
    fun idIsRandomPerInstallation() {
        val first = DeviceIdStore(context).deviceId()
        context.getSharedPreferences(DeviceIdStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()

        assertNotEquals(first, DeviceIdStore(context).deviceId())
    }
}
