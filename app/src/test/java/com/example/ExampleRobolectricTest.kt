package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DeXLinkPreferences
import com.example.model.ConnectionProfile
import com.example.model.NetworkMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun appName_isArabicBrandName() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ديكس لينك", appName)
    }

    @Test
    fun preferences_persistModeProfileAndChecklist() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = DeXLinkPreferences(context)

        val customProfile = ConnectionProfile(
            id = "car_1",
            name = "شاشة سيارتي الصينية",
            subtitle = "Miracast 5GHz",
            mode = NetworkMode.P2P_5GHZ,
            targetDeviceName = "CarScreen-5G",
            isBuiltIn = false,
        )

        prefs.setSelectedMode(NetworkMode.P2P_24GHZ)
        prefs.saveCustomProfiles(listOf(customProfile))
        prefs.toggleTipChecked("tip_5ghz_bt")
        prefs.toggleFavoriteMac("AA:11:22:33:44:55")
        prefs.setLastWinningMode(NetworkMode.P2P_5GHZ, "نجح الاتصال على 5180 MHz")

        val stored = prefs.preferencesFlow.first()
        assertEquals(NetworkMode.P2P_24GHZ, stored.selectedMode)
        assertEquals(1, stored.customProfiles.size)
        assertEquals("شاشة سيارتي الصينية", stored.customProfiles.first().name)
        assertTrue(stored.checkedTipIds.contains("tip_5ghz_bt"))
        assertTrue(stored.favoriteMacs.contains("AA:11:22:33:44:55"))
        assertEquals(NetworkMode.P2P_5GHZ, stored.lastWinningMode)

        prefs.clearLastWinningMode()
        assertEquals(null, prefs.preferencesFlow.first().lastWinningMode)
    }
}
